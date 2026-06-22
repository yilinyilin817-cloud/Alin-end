"""
Aialin FastAPI 后端终极生产环境版
包含：Auth认证, 5级VIP兑换, 云端数据同步, 签到与积分系统
"""
from __future__ import annotations

import hashlib
import hmac
import logging
import math
import os
import random
import re
import smtplib
import ssl
import sys
import time
import urllib.parse
from datetime import datetime, timedelta
from email.mime.multipart import MIMEMultipart
from email.mime.text import MIMEText
from typing import List, Optional

import uvicorn
from dotenv import load_dotenv
from fastapi import Depends, FastAPI, Header, HTTPException, Query, Response, status, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from pydantic import BaseModel, EmailStr, field_validator
from passlib.context import CryptContext
from sqlalchemy import BigInteger, Column, DateTime, Integer, String, Text, create_engine, text
from sqlalchemy.exc import IntegrityError, SQLAlchemyError, OperationalError
from sqlalchemy.orm import Session, declarative_base, sessionmaker
from zoneinfo import ZoneInfo

load_dotenv()

# ================= 1. 核心配置区 =================

# 配置日志记录
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    handlers=[
        logging.StreamHandler(sys.stdout)
    ]
)
logger = logging.getLogger("AlinAPI")

def _secret_bytes() -> bytes:
    # ⚠️ 请确保生成器脚本中的密钥与此处保持绝对一致！
    s = os.environ.get("AIALIN_SECRET_KEY", "aialin_super_secret_key_888")
    return s.encode("utf-8") if isinstance(s, str) else s

SECRET_KEY = _secret_bytes()

# 数据库连接 - 使用 SQLite 避免 MySQL 服务依赖问题
SQLALCHEMY_DATABASE_URL = os.environ.get(
    "DATABASE_URL",
    "sqlite:///./aialin.db",
)

# SQLite 不需要连接池配置
DB_POOL_SIZE = 1
DB_MAX_OVERFLOW = 0
DB_POOL_TIMEOUT = 30
DB_POOL_RECYCLE = 1800

TZ_SH = ZoneInfo("Asia/Shanghai")
pwd_context = CryptContext(schemes=["pbkdf2_sha256"], deprecated="auto")

# 完美对齐原始后端的 5 级 VIP 设定
VIP_INFO = {
    1: {"weight": 1, "name": "银卡会员"},
    2: {"weight": 2, "name": "金卡会员"},
    3: {"weight": 3, "name": "白金会员"},
    4: {"weight": 4, "name": "钻石会员"},
    5: {"weight": 5, "name": "黑金尊享"},
}

RECHARGE_PAGE_BASE = os.environ.get("RECHARGE_PAGE_BASE", "https://aialin.cnmv.top/recharge").rstrip("/")
CHECKIN_POINTS_BASE = int(os.environ.get("CHECKIN_POINTS_BASE", "10"))
CHECKIN_POINTS_STREAK_STEP = int(os.environ.get("CHECKIN_POINTS_STREAK_STEP", "2"))
RECHARGE_CALLBACK_TOKEN = os.environ.get("RECHARGE_CALLBACK_TOKEN", "aialin_recharge_callback_secret")

# ================= 2. 数据库引擎 & 模型 =================
# 自动检测数据库类型并配置相应参数
is_sqlite = SQLALCHEMY_DATABASE_URL.startswith("sqlite")
engine_kwargs = {}
if is_sqlite:
    engine_kwargs["connect_args"] = {"check_same_thread": False}
else:
    # MySQL 配置
    engine_kwargs["pool_pre_ping"] = True
    engine_kwargs["pool_recycle"] = DB_POOL_RECYCLE
    engine_kwargs["pool_size"] = DB_POOL_SIZE
    engine_kwargs["max_overflow"] = DB_MAX_OVERFLOW

engine = create_engine(
    SQLALCHEMY_DATABASE_URL,
    echo=False,  # 生产环境关闭SQL日志
    **engine_kwargs
)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)
Base = declarative_base()

# --- 数据库表结构自动演进 (简单模拟 Alembic) ---
def migrate_db():
    logger.info("开始数据库迁移...")
    try:
        # 首先创建所有由 SQLAlchemy 模型定义的表
        # 注意：Base.metadata.create_all 不会修改现有表，只会创建缺失的表
        Base.metadata.create_all(bind=engine)
        logger.info("✓ Base.metadata.create_all 执行成功")

        with engine.connect() as conn:
            # 获取数据库类型
            db_type = engine.name
            logger.info(f"当前数据库类型: {db_type}")

            # 为 user_points 增加 level, exp, last_mode (如果缺失)
            # 这是一个简单的演进逻辑
            cols_to_add = [
                ("level", "INTEGER DEFAULT 1"),
                ("exp", "INTEGER DEFAULT 0"),
                ("last_mode", "INTEGER DEFAULT 0")
            ]

            for col_name, col_def in cols_to_add:
                try:
                    # 不同数据库 ALTER TABLE 语法略有不同，但增加列基本一致
                    conn.execute(text(f"ALTER TABLE user_points ADD COLUMN {col_name} {col_def}"))
                    conn.commit()
                    logger.info(f"✓ 成功为 user_points 增加列: {col_name}")
                except Exception:
                    # 如果列已存在，通常会抛出异常，这里直接跳过
                    conn.rollback()
                    pass

        logger.info("✓ 数据库迁移逻辑处理完成")
    except Exception as e:
        logger.error(f"✗ 数据库迁移失败: {str(e)}", exc_info=True)
        # 这里不建议 raise，因为如果是由于列已存在导致的错误，服务仍可运行
        # 但对于基础表缺失，后续逻辑会自然报错

# migrate_db()  <-- 暂时注释掉这里，移动到所有类定义之后

class UsedCode(Base):
    __tablename__ = "used_codes"
    code = Column(String(50), primary_key=True, index=True)
    used_by = Column(String(50), nullable=False)
    used_at = Column(DateTime, default=datetime.now)

class EmailVerification(Base):
    __tablename__ = "email_verifications"
    id = Column(Integer, primary_key=True, index=True)
    email = Column(String(100), index=True, nullable=False)
    code = Column(String(10), nullable=False)
    expires_at = Column(DateTime, nullable=False)
    is_verified = Column(Integer, default=0) # 0: no, 1: verified

class User(Base):
    __tablename__ = "users"
    id = Column(Integer, primary_key=True, index=True)
    username = Column(String(50), unique=True, index=True, nullable=False)
    password = Column(String(128), nullable=False, default="")
    email = Column(String(100), nullable=True)
    vip_level = Column(Integer, default=0)
    vip_expire_time = Column(DateTime, default=None)

class ChatMessageDB(Base):
    __tablename__ = "chat_messages"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    local_msg_id = Column(String(100), index=True)
    role = Column(String(20))
    content = Column(Text)
    timestamp = Column(BigInteger, index=True)
    send_time = Column(String(30))

class UserCloudDataDB(Base):
    __tablename__ = "user_cloud_data"
    user_id = Column(String(50), primary_key=True, index=True)
    moments_data = Column(Text(length=16777215))

class UserCheckin(Base):
    __tablename__ = "user_checkins"
    username = Column(String(50), primary_key=True, index=True)
    last_checkin_date = Column(String(10), nullable=True)
    streak = Column(Integer, default=0)

class UserPoints(Base):
    __tablename__ = "user_points"
    username = Column(String(50), primary_key=True, index=True)
    total_points = Column(Integer, default=0)
    checkin_points = Column(Integer, default=0)
    recharge_points = Column(Integer, default=0)
    level = Column(Integer, default=1)
    exp = Column(Integer, default=0)
    last_mode = Column(Integer, default=0)

class CharacterSync(Base):
    __tablename__ = "character_sync"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    character_id = Column(BigInteger)
    affinity = Column(Integer, default=0)
    settings_json = Column(Text) # For custom nicknames, etc.

class UserTask(Base):
    __tablename__ = "user_tasks"
    id = Column(Integer, primary_key=True, index=True)
    username = Column(String(50), index=True)
    task_id = Column(String(50)) # e.g. "morning_greet", "like_moment"
    date = Column(String(10))
    is_completed = Column(Integer, default=0) # 0: no, 1: completed
    is_claimed = Column(Integer, default=0) # 0: no, 1: claimed points

class UserMemory(Base):
    __tablename__ = "user_memories"
    id = Column(Integer, primary_key=True, index=True)
    username = Column(String(50), index=True)
    character_id = Column(BigInteger)
    memory_type = Column(String(20)) # "photo", "gift", "milestone"
    content_url = Column(Text)
    description = Column(String(255))
    timestamp = Column(BigInteger)

class UserAchievement(Base):
    __tablename__ = "user_achievements"
    id = Column(Integer, primary_key=True, index=True)
    username = Column(String(50), index=True)
    achievement_id = Column(String(50))
    unlocked_at = Column(DateTime, default=datetime.now)

class SyncProviderDB(Base):
    __tablename__ = "sync_providers"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    provider_id = Column(BigInteger)
    name = Column(String(100))
    base_url = Column(String(500))
    api_key = Column(Text)
    is_active = Column(Integer, default=1)
    auto_sync = Column(Integer, default=1)
    selected_model_id = Column(String(100), nullable=True)

class SyncTtsProviderDB(Base):
    __tablename__ = "sync_tts_providers"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    provider_id = Column(BigInteger)
    name = Column(String(100))
    base_url = Column(String(500))
    api_key = Column(Text)
    model_id = Column(String(100))
    voice_id = Column(String(100))
    speed = Column(Integer, default=100)
    volume = Column(Integer, default=100)
    provider_type = Column(Integer, default=0)
    is_active = Column(Integer, default=1)
    available_voices = Column(Text)
    available_models = Column(Text)
    preset = Column(String(50), default="balance")
    language = Column(String(20), default="auto")
    vivid = Column(Integer, default=0)
    prompt_id = Column(String(100), default="")

class SyncRoleDB(Base):
    __tablename__ = "sync_roles"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    role_id = Column(String(50))
    role_name = Column(String(100))
    permissions = Column(Text)
    priority = Column(Integer, default=0)
    description = Column(Text)

class SyncRelationshipEventDB(Base):
    __tablename__ = "sync_relationship_events"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    event_id = Column(BigInteger)
    character_id = Column(BigInteger)
    type = Column(String(50))
    title = Column(String(200))
    description = Column(Text)
    timestamp = Column(BigInteger)

class SyncLoveTokenDB(Base):
    __tablename__ = "sync_love_tokens"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    token_id = Column(BigInteger)
    character_id = Column(BigInteger)
    name = Column(String(100))
    icon = Column(String(50))
    description = Column(Text)
    obtain_method = Column(String(50))
    rarity = Column(String(20))
    obtained_at = Column(BigInteger)

class SyncAnniversaryDB(Base):
    __tablename__ = "sync_anniversaries"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    anniversary_id = Column(BigInteger)
    character_id = Column(BigInteger)
    title = Column(String(200))
    date = Column(String(20))
    type = Column(String(50))
    description = Column(Text)
    icon = Column(String(50))
    is_recurring = Column(Integer, default=1)
    reminder_days = Column(Integer, default=3)
    timestamp = Column(BigInteger)

class SyncCharacterDiaryDB(Base):
    __tablename__ = "sync_character_diaries"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    diary_id = Column(BigInteger)
    character_id = Column(BigInteger)
    title = Column(String(200))
    content = Column(Text)
    mood = Column(String(50))
    weather = Column(String(50))
    is_shared = Column(Integer, default=0)
    timestamp = Column(BigInteger)

class SyncMiniGameScoreDB(Base):
    __tablename__ = "sync_mini_game_scores"
    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(String(50), index=True)
    score_id = Column(BigInteger)
    character_id = Column(BigInteger)
    game_type = Column(String(50))
    score = Column(Integer, default=0)
    result = Column(String(20))
    details = Column(Text, default="")
    timestamp = Column(BigInteger)

# ================= 3. FastAPI 实例与 Pydantic 模型 =================
app = FastAPI(title="Alin API Unified", version="4.0.0")

# 添加请求日志中间件
@app.middleware("http")
async def log_requests(request: Request, call_next):
    start_time = time.time()
    try:
        response = await call_next(request)
        process_time = time.time() - start_time
        logger.info(f"{request.method} {request.url.path} - 状态码: {response.status_code} - 耗时: {process_time:.3f}s")
        return response
    except Exception as e:
        process_time = time.time() - start_time
        # 不在中间件中处理异常，让异常处理器统一处理
        logger.error(f"{request.method} {request.url.path} - 未处理异常: {str(e)} - 耗时: {process_time:.3f}s", exc_info=True)
        raise

# 全局异常处理器 - HTTPException必须放在最前面
@app.exception_handler(HTTPException)
async def http_exception_handler(request: Request, exc: HTTPException):
    logger.warning(f"HTTP异常: {exc.status_code} - {exc.detail}")
    return JSONResponse(
        status_code=exc.status_code,
        content={"success": False, "message": exc.detail}
    )

@app.exception_handler(SQLAlchemyError)
async def sqlalchemy_exception_handler(request: Request, exc: SQLAlchemyError):
    logger.error(f"数据库异常: {str(exc)}", exc_info=True)
    return JSONResponse(
        status_code=500,
        content={"success": False, "message": "数据库操作失败", "detail": "请稍后重试"}
    )

@app.exception_handler(Exception)
async def general_exception_handler(request: Request, exc: Exception):
    # 如果是HTTPException，让HTTPException处理器处理
    if isinstance(exc, HTTPException):
        return JSONResponse(
            status_code=exc.status_code,
            content={"success": False, "message": exc.detail}
        )
    logger.error(f"未处理异常: {str(exc)}", exc_info=True)
    return JSONResponse(
        status_code=500,
        content={"success": False, "message": "服务器内部错误", "detail": "请联系管理员"}
    )

app.add_middleware(
    CORSMiddleware,
    allow_origins=os.environ.get("CORS_ORIGINS", "*").split(","),
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 启动事件
@app.on_event("startup")
async def startup_event():
    logger.info("=" * 50)
    logger.info("Alin API 服务正在启动...")
    logger.info(f"版本: 4.0.0")
    logger.info(f"数据库连接池大小: {DB_POOL_SIZE}")
    logger.info(f"数据库最大溢出: {DB_MAX_OVERFLOW}")
    try:
        with engine.connect() as conn:
            conn.execute(text("SELECT 1"))
        logger.info("✓ 数据库连接成功")
    except Exception as e:
        logger.error(f"✗ 数据库连接失败: {str(e)}")
    logger.info("=" * 50)

# 关闭事件
@app.on_event("shutdown")
async def shutdown_event():
    logger.info("正在关闭数据库连接池...")
    engine.dispose()
    logger.info("✓ 服务已安全关闭")

# 健康检查端点
@app.get("/health")
async def health_check():
    try:
        with engine.connect() as conn:
            conn.execute(text("SELECT 1"))
        return {
            "status": "healthy",
            "database": "connected",
            "version": "4.0.0",
            "timestamp": datetime.now(TZ_SH).isoformat()
        }
    except Exception as e:
        logger.error(f"健康检查失败: {str(e)}")
        return JSONResponse(
            status_code=503,
            content={
                "status": "unhealthy",
                "database": "disconnected",
                "error": str(e),
                "timestamp": datetime.now(TZ_SH).isoformat()
            }
        )

# --- 认证模型 ---
class RegisterSchema(BaseModel):
    username: str
    password: str
    email: EmailStr
    code: str # 新增验证码字段

class SendEmailRequest(BaseModel):
    email: EmailStr

class ResetPasswordSchema(BaseModel):
    email: EmailStr
    code: str
    new_password: str

class LoginSchema(BaseModel):
    username: str
    password: str

class AuthData(BaseModel):
    user_id: int
    username: str

class AuthResponse(BaseModel):
    code: int
    message: str
    data: Optional[AuthData] = None

class CommonResponse(BaseModel):
    code: int
    message: str

# --- 业务模型 ---
class RedeemRequest(BaseModel):
    username: str
    code: str

class ChatMessageItem(BaseModel):
    local_msg_id: str
    role: str
    content: str
    timestamp: int

class SyncUploadRequest(BaseModel):
    user_id: str
    messages: List[ChatMessageItem]

class SyncResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

class SyncMomentsRequest(BaseModel):
    user_id: str
    moments_data: str

class SyncMomentsResponse(BaseModel):
    success: bool
    message: str
    moments_data: str = ""

class CheckinRequest(BaseModel):
    username: str

class CheckinResponse(BaseModel):
    success: bool
    message: str = ""
    streak: int = 0
    checked_today: bool = False
    points_added: int = 0
    points_total: int = 0

class CheckinStatusResponse(BaseModel):
    success: bool = True
    checked_today: bool = False
    streak: int = 0
    message: str = ""

class RechargeUrlResponse(BaseModel):
    url: Optional[str] = None
    message: str = ""

class PointsInfoResponse(BaseModel):
    total_points: int = 0
    checkin_points: int = 0
    recharge_points: int = 0
    level: int = 1
    exp: int = 0
    last_mode: int = 0

class UpdateModeRequest(BaseModel):
    username: str
    mode: int

class CharacterSyncRequest(BaseModel):
    user_id: str
    character_id: int
    affinity: int
    settings_json: str = "{}"

class TaskStatusResponse(BaseModel):
    task_id: str
    title: str
    points: int
    is_completed: bool
    is_claimed: bool

class TaskCompleteRequest(BaseModel):
    username: str
    task_id: str

class MemoryResponse(BaseModel):
    id: int
    character_id: int
    memory_type: str
    content_url: str
    description: str
    timestamp: int

class AchievementResponse(BaseModel):
    achievement_id: str
    unlocked_at: str

class UnlockAchievementRequest(BaseModel):
    username: str
    achievement_id: str

class ConsumePointsRequest(BaseModel):
    username: str
    amount: int
    reason: str = "consume"

class AddExpRequest(BaseModel):
    username: str
    amount: int

# --- Provider Sync Models ---
class SyncProviderItem(BaseModel):
    providerId: int
    name: str
    baseUrl: str
    apiKey: str
    isActive: bool = True
    autoSync: bool = True
    selectedModelId: Optional[str] = None

class SyncProviderRequest(BaseModel):
    user_id: str
    providers: List[SyncProviderItem]

class SyncProviderResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

class DownloadProviderResponse(BaseModel):
    success: bool
    providers: List[SyncProviderItem] = []
    message: str = ""

# --- TTS Provider Sync Models ---
class SyncTtsProviderItem(BaseModel):
    providerId: int
    name: str
    baseUrl: str
    apiKey: str
    modelId: str
    voiceId: str
    speed: float = 1.0
    volume: float = 1.0
    providerType: int = 0
    isActive: bool = True
    availableVoices: str = ""
    availableModels: str = ""
    preset: str = "balance"
    language: str = "auto"
    vivid: bool = False
    promptId: str = ""

class SyncTtsProviderRequest(BaseModel):
    user_id: str
    ttsProviders: List[SyncTtsProviderItem]

class SyncTtsProviderResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

class DownloadTtsProviderResponse(BaseModel):
    success: bool
    ttsProviders: List[SyncTtsProviderItem] = []
    message: str = ""

# --- Role Sync Models ---
class SyncRoleItem(BaseModel):
    roleId: str
    roleName: str
    permissions: str = "[]"
    priority: int = 0
    description: str = ""

class SyncRoleRequest(BaseModel):
    user_id: str
    roles: List[SyncRoleItem]

class SyncRoleResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

class DownloadRoleResponse(BaseModel):
    success: bool
    roles: List[SyncRoleItem] = []
    message: str = ""

# --- Relationship Events Sync Models ---
class RelationshipEventSyncItem(BaseModel):
    event_id: int
    character_id: int
    type: str
    title: str
    description: str = ""
    timestamp: int

class SyncRelationshipEventsRequest(BaseModel):
    user_id: str
    events: List[RelationshipEventSyncItem]

class SyncRelationshipEventsResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

# --- Love Tokens Sync Models ---
class LoveTokenSyncItem(BaseModel):
    token_id: int
    character_id: int
    name: str
    icon: str
    description: str
    obtain_method: str
    rarity: str
    obtained_at: int

class SyncLoveTokensRequest(BaseModel):
    user_id: str
    tokens: List[LoveTokenSyncItem]

class SyncLoveTokensResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

# --- Anniversaries Sync Models ---
class AnniversarySyncItem(BaseModel):
    anniversary_id: int
    character_id: int
    title: str
    date: str
    type: str
    description: str = ""
    icon: str = "💕"
    is_recurring: bool = True
    reminder_days: int = 3
    timestamp: int

class SyncAnniversariesRequest(BaseModel):
    user_id: str
    anniversaries: List[AnniversarySyncItem]

class SyncAnniversariesResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

# --- Character Diaries Sync Models ---
class CharacterDiarySyncItem(BaseModel):
    diary_id: int
    character_id: int
    title: str
    content: str
    mood: str
    weather: str
    is_shared: bool = False
    timestamp: int

class SyncCharacterDiariesRequest(BaseModel):
    user_id: str
    diaries: List[CharacterDiarySyncItem]

class SyncCharacterDiariesResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

# --- Mini Game Scores Sync Models ---
class MiniGameScoreSyncItem(BaseModel):
    score_id: int
    character_id: int
    game_type: str
    score: int
    result: str
    details: str = ""
    timestamp: int

class SyncMiniGameScoresRequest(BaseModel):
    user_id: str
    scores: List[MiniGameScoreSyncItem]

class SyncMiniGameScoresResponse(BaseModel):
    success: bool
    message: str
    synced_count: int = 0

# --- Full Cloud Sync Models ---
class CharacterSyncItem(BaseModel):
    character_id: int
    name: str
    affinity: int = 0
    settings_json: str = "{}"

class FullCloudSyncRequest(BaseModel):
    user_id: str
    providers: List[SyncProviderItem] = []
    ttsProviders: List[SyncTtsProviderItem] = []
    roles: List[SyncRoleItem] = []
    characters: List[CharacterSyncItem] = []
    relationshipEvents: List[RelationshipEventSyncItem] = []
    loveTokens: List[LoveTokenSyncItem] = []
    anniversaries: List[AnniversarySyncItem] = []
    characterDiaries: List[CharacterDiarySyncItem] = []
    scores: List[MiniGameScoreSyncItem] = []

class FullCloudSyncResponse(BaseModel):
    success: bool
    message: str
    providers_synced: int = 0
    tts_providers_synced: int = 0
    roles_synced: int = 0
    characters_synced: int = 0
    relationship_events_synced: int = 0
    love_tokens_synced: int = 0
    anniversaries_synced: int = 0
    character_diaries_synced: int = 0
    scores_synced: int = 0

class DownloadCloudDataResponse(BaseModel):
    success: bool
    providers: List[SyncProviderItem] = []
    ttsProviders: List[SyncTtsProviderItem] = []
    roles: List[SyncRoleItem] = []
    characters: List[CharacterSyncItem] = []
    relationshipEvents: List[RelationshipEventSyncItem] = []
    loveTokens: List[LoveTokenSyncItem] = []
    anniversaries: List[AnniversarySyncItem] = []
    characterDiaries: List[CharacterDiarySyncItem] = []
    scores: List[MiniGameScoreSyncItem] = []
    message: str = ""

def get_db():
    db = SessionLocal()
    try:
        yield db
    except HTTPException:
        raise
    except SQLAlchemyError as e:
        logger.error(f"数据库错误: {str(e)}", exc_info=True)
        db.rollback()
        raise HTTPException(status_code=500, detail="数据库操作错误")
    except Exception as e:
        logger.error(f"未预期错误: {str(e)}", exc_info=True)
        db.rollback()
        raise HTTPException(status_code=500, detail="服务器内部错误")
    finally:
        try:
            db.close()
        except Exception as e:
            logger.warning(f"关闭数据库连接时出错: {str(e)}")

def today_str_sh() -> str:
    return datetime.now(TZ_SH).strftime("%Y-%m-%d")

def yesterday_str_sh() -> str:
    d = datetime.now(TZ_SH).date() - timedelta(days=1)
    return d.strftime("%Y-%m-%d")

# API 安全签名校验拦截器
def verify_api_signature(
    x_user_id: str = Header(..., alias="x-user-id"),
    x_timestamp: str = Header(..., alias="x-timestamp"),
    x_signature: str = Header(..., alias="x-signature"),
):
    try:
        ts = int(x_timestamp)
    except ValueError:
        raise HTTPException(status_code=403, detail="无效时间戳")

    current_time = int(time.time())
    if abs(current_time - ts) > 300:
        raise HTTPException(status_code=403, detail="请求已过期")

    data_to_sign = f"{x_user_id}{ts}"
    expected_signature = hmac.new(SECRET_KEY, data_to_sign.encode("utf-8"), hashlib.sha256).hexdigest()

    if not hmac.compare_digest(x_signature.lower(), expected_signature.lower()):
        raise HTTPException(status_code=403, detail="非法请求：签名校验失败")

    return x_user_id

# ================= 4. API 接口路由 =================

# ----------------- Auth 模块 -----------------
@app.get("/api/app/check_db", response_model=CommonResponse)
def check_db():
    return CommonResponse(code=200, message="API 核心已进化至 v4.0 - 全功能统一模式")

SMTP_SERVER = "smtp.exmail.qq.com"
SMTP_PORT = 465
SMTP_USER = "Alin@cnmv.top"
SMTP_PASS = "eQaytxczXE6HvdbF"

def send_email(to_email: str, code: str):
    """发送 深度美化且兼容性优化 的验证码邮件"""
    subject = "【ALin】您的注册验证码"

    # 采用更兼容的内联样式和更现代的卡片设计
    html_content = f"""
    <!DOCTYPE html>
    <html>
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
    </head>
    <body style="margin: 0; padding: 0; font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif; background-color: #F9FAFB;">
        <table border="0" cellpadding="0" cellspacing="0" width="100%" style="table-layout: fixed;">
            <tr>
                <td align="center" style="padding: 40px 0;">
                    <table border="0" cellpadding="0" cellspacing="0" width="90%" style="max-width: 500px; background-color: #ffffff; border-radius: 20px; overflow: hidden; box-shadow: 0 10px 25px rgba(0,0,0,0.05); border: 1px solid #EDEDED;">
                        <!-- Header Accent -->
                        <tr>
                            <td height="8" style="background: linear-gradient(90deg, #667EEA 0%, #764BA2 100%);"></td>
                        </tr>
                        <!-- Content -->
                        <tr>
                            <td style="padding: 40px 30px; text-align: center;">
                                <div style="margin-bottom: 25px;">
                                    <span style="font-size: 32px; font-weight: 900; color: #1F2937; letter-spacing: -1px; font-family: 'Arial Black', Gadget, sans-serif;">ALin</span>
                                </div>

                                <h2 style="margin: 0 0 15px; color: #111827; font-size: 20px; font-weight: 700;">身份验证</h2>
                                <p style="margin: 0 0 30px; color: #4B5563; font-size: 15px; line-height: 1.5;">您好！感谢使用 ALin。为了确保账号安全，请在注册页面输入下方的验证码：</p>

                                <!-- Code Box -->
                                <div style="background-color: #F3F4F6; border-radius: 16px; padding: 25px; margin-bottom: 30px; border: 1px dashed #D1D5DB;">
                                    <span style="font-size: 42px; font-weight: 800; color: #4F46E5; letter-spacing: 8px; font-family: 'Courier New', Courier, monospace;">{code}</span>
                                </div>

                                <p style="margin: 0; color: #9CA3AF; font-size: 13px;">验证码有效期为 <b style="color: #6B7280;">10 分钟</b>。如非本人操作，请忽略此邮件。</p>
                            </td>
                        </tr>
                        <!-- Footer -->
                        <tr>
                            <td style="padding: 20px; background-color: #F9FAFB; text-align: center; border-top: 1px solid #F3F4F6;">
                                <p style="margin: 0; color: #9CA3AF; font-size: 12px;">© 2026 ALin Team · 开启您的 AI 伴侣之旅</p>
                            </td>
                        </tr>
                    </table>
                </td>
            </tr>
        </table>
    </body>
    </html>
    """

    message = MIMEMultipart("alternative")
    message["Subject"] = subject
    message["From"] = f"ALin <{SMTP_USER}>"
    message["To"] = to_email

    part = MIMEText(html_content, "html")
    message.attach(part)

    context = ssl.create_default_context()
    with smtplib.SMTP_SSL(SMTP_SERVER, SMTP_PORT, context=context) as server:
        server.login(SMTP_USER, SMTP_PASS)
        server.sendmail(SMTP_USER, to_email, message.as_string())

@app.post("/api/app/send_email_code", response_model=CommonResponse)
def send_email_code(request: SendEmailRequest, db: Session = Depends(get_db)):
    email = request.email.strip().lower()
    logger.info(f"[Auth] 尝试向 {email} 发送验证码")

    try:
        # 1. 生成 6 位随机验证码
        code = "".join([str(random.randint(0, 9)) for _ in range(6)])

        # 2. 存储验证码（覆盖之前的）
        expires_at = datetime.now() + timedelta(minutes=10)
        verification = db.query(EmailVerification).filter(EmailVerification.email == email).first()
        if verification:
            verification.code = code
            verification.expires_at = expires_at
            verification.is_verified = 0
        else:
            verification = EmailVerification(email=email, code=code, expires_at=expires_at)
            db.add(verification)

        db.commit()

        # 3. 发送邮件
        send_email(email, code)

        return CommonResponse(code=200, message="验证码已发送，请检查您的邮箱")
    except Exception as e:
        logger.error(f"[Auth] 发送验证码失败: {str(e)}", exc_info=True)
        return JSONResponse(status_code=500, content={"code": 500, "message": f"发送失败: {str(e)}"})

@app.post("/api/app/send_reset_code", response_model=CommonResponse)
def send_reset_code(request: SendEmailRequest, db: Session = Depends(get_db)):
    email = request.email.strip().lower()
    logger.info(f"[Auth] 尝试向 {email} 发送重置密码验证码")

    try:
        # 1. 检查用户是否存在
        user = db.query(User).filter(User.email == email).first()
        if not user:
            return JSONResponse(status_code=404, content={"code": 404, "message": "该邮箱未注册"})

        # 2. 生成 6 位随机验证码
        code = "".join([str(random.randint(0, 9)) for _ in range(6)])

        # 3. 存储验证码
        expires_at = datetime.now() + timedelta(minutes=10)
        verification = db.query(EmailVerification).filter(EmailVerification.email == email).first()
        if verification:
            verification.code = code
            verification.expires_at = expires_at
            verification.is_verified = 0
        else:
            verification = EmailVerification(email=email, code=code, expires_at=expires_at)
            db.add(verification)

        db.commit()

        # 4. 发送邮件
        subject = "【ALin】重置您的密码"
        html_content = f"""
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
        </head>
        <body style="margin: 0; padding: 0; font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif; background-color: #FFF5F5;">
            <table border="0" cellpadding="0" cellspacing="0" width="100%" style="table-layout: fixed;">
                <tr>
                    <td align="center" style="padding: 40px 0;">
                        <table border="0" cellpadding="0" cellspacing="0" width="90%" style="max-width: 500px; background-color: #ffffff; border-radius: 20px; overflow: hidden; box-shadow: 0 10px 25px rgba(245, 87, 108, 0.1); border: 1px solid #FFE4E6;">
                            <!-- Header Accent (Password Reset Specific) -->
                            <tr>
                                <td height="8" style="background: linear-gradient(90deg, #F093FB 0%, #F5576C 100%);"></td>
                            </tr>
                            <!-- Content -->
                            <tr>
                                <td style="padding: 40px 30px; text-align: center;">
                                    <div style="margin-bottom: 25px;">
                                        <span style="font-size: 32px; font-weight: 900; color: #F5576C; letter-spacing: -1px; font-family: 'Arial Black', Gadget, sans-serif;">ALin</span>
                                    </div>

                                    <h2 style="margin: 0 0 15px; color: #111827; font-size: 20px; font-weight: 700;">找回账号</h2>
                                    <p style="margin: 0 0 30px; color: #4B5563; font-size: 15px; line-height: 1.5;">收到重置您 ALin 账号密码的请求。如确定是本人操作，请使用下方验证码：</p>

                                    <!-- Code Box (Security Color) -->
                                    <div style="background-color: #FFF5F5; border-radius: 16px; padding: 25px; margin-bottom: 30px; border: 1px dashed #FDA4AF;">
                                        <span style="font-size: 42px; font-weight: 800; color: #E11D48; letter-spacing: 8px; font-family: 'Courier New', Courier, monospace;">{code}</span>
                                    </div>

                                    <p style="margin: 0; color: #9CA3AF; font-size: 13px;">请妥善保管验证码，有效期 <b style="color: #F43F5E;">10 分钟</b>。如非本人操作，请务必无视此邮件并确保账号安全。</p>
                                </td>
                            </tr>
                            <!-- Footer -->
                            <tr>
                                <td style="padding: 20px; background-color: #FFF9F9; text-align: center; border-top: 1px solid #FFF1F2;">
                                    <p style="margin: 0; color: #9CA3AF; font-size: 12px;">© 2026 ALin Team · 守护您的每一份信赖</p>
                                </td>
                            </tr>
                        </table>
                    </td>
                </tr>
            </table>
        </body>
        </html>
        """

        message = MIMEMultipart("alternative")
        message["Subject"] = subject
        message["From"] = f"ALin <{SMTP_USER}>"
        message["To"] = email
        message.attach(MIMEText(html_content, "html"))

        context = ssl.create_default_context()
        with smtplib.SMTP_SSL(SMTP_SERVER, SMTP_PORT, context=context) as server:
            server.login(SMTP_USER, SMTP_PASS)
            server.sendmail(SMTP_USER, email, message.as_string())

        return CommonResponse(code=200, message="重置验证码已发送")
    except Exception as e:
        logger.error(f"[Auth] 发送重置验证码失败: {str(e)}", exc_info=True)
        return JSONResponse(status_code=500, content={"code": 500, "message": f"发送失败: {str(e)}"})

@app.post("/api/app/reset_password", response_model=CommonResponse)
def reset_password(data: ResetPasswordSchema, db: Session = Depends(get_db)):
    email = data.email.strip().lower()
    logger.info(f"[Auth] 用户尝试重置密码: {email}")
    try:
        # 1. 验证码校验
        verification = db.query(EmailVerification).filter(
            EmailVerification.email == email,
            EmailVerification.code == data.code.strip()
        ).first()

        if not verification or verification.expires_at < datetime.now():
            return JSONResponse(status_code=400, content={"code": 400, "message": "验证码无效或已过期"})

        # 2. 查找用户
        user = db.query(User).filter(User.email == email).first()
        if not user:
            return JSONResponse(status_code=404, content={"code": 404, "message": "用户不存在"})

        # 3. 更新密码
        user.password = pwd_context.hash(data.new_password)
        verification.is_verified = 1

        db.commit()
        return CommonResponse(code=200, message="密码已成功重置，请使用新密码登录")
    except Exception as e:
        db.rollback()
        logger.error(f"[Auth] 重置密码失败: {str(e)}", exc_info=True)
        return JSONResponse(status_code=500, content={"code": 500, "message": f"重置失败: {str(e)}"})

@app.post("/api/app/register", response_model=AuthResponse)
def register(user: RegisterSchema, response: Response, db: Session = Depends(get_db)):
    logger.info(f"[Auth] 用户 {user.username} 尝试注册")
    try:
        # 1. 验证码校验
        verification = db.query(EmailVerification).filter(
            EmailVerification.email == user.email.strip().lower(),
            EmailVerification.code == user.code.strip()
        ).first()

        if not verification or verification.expires_at < datetime.now():
            logger.warning(f"[Auth] 用户 {user.username} 验证码无效或已过期")
            response.status_code = status.HTTP_400_BAD_REQUEST
            return AuthResponse(code=400, message="验证码无效或已过期")

        # 2. 查重
        existing = db.query(User).filter((User.username == user.username) | (User.email == user.email)).first()
        if existing:
            logger.warning(f"[Auth] 用户 {user.username} 用户名或邮箱已存在")
            response.status_code = status.HTTP_400_BAD_REQUEST
            return AuthResponse(code=400, message="用户名或邮箱已存在")

        logger.info(f"[Auth] 为用户 {user.username} 创建账户...")
        hashed_password = pwd_context.hash(user.password)
        new_user = User(username=user.username, password=hashed_password, email=user.email)
        db.add(new_user)

        # 标记验证码已使用 (可选)
        verification.is_verified = 1

        db.commit()
        logger.info(f"[Auth] 用户 {user.username} 注册成功")
        return AuthResponse(code=200, message="注册成功！")
    except Exception as e:
        db.rollback()
        logger.error(f"[Auth] 用户 {user.username} 注册失败: {str(e)}", exc_info=True)
        response.status_code = status.HTTP_500_INTERNAL_SERVER_ERROR
        return AuthResponse(code=500, message=f"服务器内部错误: {str(e)}")

@app.post("/api/app/login", response_model=AuthResponse)
def login(user: LoginSchema, response: Response, db: Session = Depends(get_db)):
    logger.info(f"[Auth] 用户 {user.username} 尝试登录")
    try:
        user_record = db.query(User).filter(User.username == user.username).first()

        if not user_record:
            logger.warning(f"[Auth] 用户 {user.username} 不存在")
            response.status_code = status.HTTP_401_UNAUTHORIZED
            return AuthResponse(code=401, message="用户不存在")

        logger.info(f"[Auth] 用户 {user.username} 验证密码...")
        if not pwd_context.verify(user.password, user_record.password):
            logger.warning(f"[Auth] 用户 {user.username} 密码错误")
            response.status_code = status.HTTP_401_UNAUTHORIZED
            return AuthResponse(code=401, message="密码错误")

        logger.info(f"[Auth] 用户 {user.username} 登录成功")
        return AuthResponse(
            code=200,
            message="登录成功！",
            data=AuthData(user_id=user_record.id, username=user_record.username)
        )
    except Exception as e:
        logger.error(f"[Auth] 用户 {user.username} 登录失败: {str(e)}", exc_info=True)
        response.status_code = status.HTTP_500_INTERNAL_SERVER_ERROR
        return AuthResponse(code=500, message=f"登录异常: {str(e)}")


# ----------------- VIP 与 兑换码核心模块 -----------------
@app.post("/api/app/redeem")
def redeem_activation_code(request: RedeemRequest, db: Session = Depends(get_db)):
    code = request.code.strip().upper()
    username = request.username.strip()

    logger.info(f"[Redeem] 用户 {username} 尝试兑换码: {code}")

    if not code or not username:
        logger.warning(f"[Redeem] 用户 {username} 参数不完整")
        raise HTTPException(status_code=400, detail="参数不完整")

    # 1. 拆解防伪码: 格式应为 PREFIX-NONCE-SIGNATURE
    parts = code.split("-")
    if len(parts) != 3:
        logger.warning(f"[Redeem] 用户 {username} 兑换码格式无效: {code}")
        raise HTTPException(status_code=400, detail="兑换码格式无效")

    prefix, nonce, user_signature = parts[0], parts[1], parts[2]

    # 2. 校验防伪签名 (验证该码是否由我们的生成器发出)
    data_to_sign = f"{prefix}-{nonce}".encode('utf-8')
    expected_signature = hmac.new(SECRET_KEY, data_to_sign, hashlib.sha256).hexdigest()[:6].upper()

    if not hmac.compare_digest(user_signature, expected_signature):
        logger.warning(f"[Redeem] 用户 {username} 使用了伪造的兑换码: {code}")
        raise HTTPException(status_code=400, detail="无效或伪造的兑换码")

    # 3. 拦截重复使用（利用数据库唯一主键保证防并发）
    try:
        used_record = UsedCode(code=code, used_by=username)
        db.add(used_record)
        db.flush()
    except IntegrityError:
        db.rollback()
        logger.warning(f"[Redeem] 用户 {username} 兑换码已被使用: {code}")
        raise HTTPException(status_code=400, detail="手慢了，该兑换码已被使用过啦")

    user = db.query(User).filter(User.username == username).first()
    if not user:
        db.rollback()
        logger.error(f"[Redeem] 用户 {username} 不存在")
        raise HTTPException(status_code=404, detail="用户不存在，请先重新登录")

    # 4. 解析业务逻辑：积分 (PTS) 还是 VIP (VIP)
    try:
        if prefix.startswith("PTS"):
            # 处理积分: 比如 PTS1000
            try:
                amount = int(prefix.replace("PTS", ""))
            except ValueError:
                logger.warning(f"[Redeem] 用户 {username} 积分兑换码格式错误: {prefix}")
                raise ValueError("积分兑换码格式错误")

            p = db.query(UserPoints).filter(UserPoints.username == username).first()
            if not p:
                p = UserPoints(username=username, total_points=0, checkin_points=0, recharge_points=0)
                db.add(p)

            p.total_points += amount
            p.recharge_points += amount # 将兑换码视为充值积分
            db.commit()

            logger.info(f"[Redeem] 用户 {username} 成功兑换 {amount} 积分")
            return {"success": True, "message": f"兑换成功！已为您增加 {amount} 积分"}

        elif prefix.startswith("VIP"):
            # 处理VIP: 比如 VIP5D30 (5级黑金 30天)
            match = re.match(r"VIP(\d+)D(\d+)", prefix)
            if not match:
                logger.warning(f"[Redeem] 用户 {username} VIP兑换码格式错误: {prefix}")
                raise ValueError("VIP 格式异常")

            try:
                new_level = int(match.group(1))
                add_days = int(match.group(2))
            except ValueError:
                logger.warning(f"[Redeem] 用户 {username} VIP等级或天数解析错误")
                raise ValueError("VIP等级或天数解析错误")

            if new_level not in VIP_INFO:
                logger.warning(f"[Redeem] 用户 {username} 未知的VIP级别: {new_level}")
                raise ValueError("未知的 VIP 级别")

            card_name = VIP_INFO[new_level]["name"]
            now = datetime.now()
            current_level = user.vip_level
            is_vip_active = user.vip_expire_time and user.vip_expire_time > now

            if is_vip_active and current_level > new_level:
                logger.warning(f"[Redeem] 用户 {username} 尝试降级兑换: 当前{current_level}级, 尝试兑换{new_level}级")
                raise HTTPException(status_code=400, detail=f"您已经是更尊贵的会员，无法降级兑换 {card_name}")

            if is_vip_active and current_level == new_level:
                # 同等级续费 - 需要确保 vip_expire_time 不是 None
                if user.vip_expire_time is None:
                    logger.error(f"[Redeem] 用户 {username} VIP过期时间为None，但is_vip_active为True")
                    user.vip_expire_time = now + timedelta(days=add_days)
                else:
                    user.vip_expire_time += timedelta(days=add_days)
            else:
                # 升级或首次开通
                user.vip_level = new_level
                user.vip_expire_time = now + timedelta(days=add_days)

            db.commit()
            logger.info(f"[Redeem] 用户 {username} 成功兑换VIP: {card_name}, 有效期延长{add_days}天")
            return {"success": True, "message": f"兑换成功！已为您开通/续费 {card_name} {add_days} 天"}

        else:
            logger.warning(f"[Redeem] 用户 {username} 无法识别的前缀: {prefix}")
            raise ValueError("无法识别的前缀")

    except HTTPException:
        db.rollback()
        raise
    except ValueError as e:
        db.rollback()
        logger.warning(f"[Redeem] 用户 {username} 兑换码验证失败: {str(e)}")
        raise HTTPException(status_code=400, detail=str(e))
    except Exception as e:
        db.rollback()
        logger.error(f"[Redeem] 用户 {username} 兑换失败: {str(e)}", exc_info=True)
        raise HTTPException(status_code=400, detail="兑换码解析失败，无法兑换")


@app.get("/api/user/{username}/vip")
def get_user_vip(username: str, db: Session = Depends(get_db)):
    logger.info(f"[VIP] 查询用户 {username} 的VIP状态")
    try:
        user = db.query(User).filter(User.username == username).first()
        if not user:
            logger.warning(f"[VIP] 用户 {username} 不存在")
            return {"vip_level": 0, "vip_name": "普通用户", "expire_time": None}

        now = datetime.now()
        is_active = user.vip_expire_time and user.vip_expire_time > now

        if not is_active or user.vip_level == 0:
            logger.info(f"[VIP] 用户 {username} 不是VIP或VIP已过期")
            return {"vip_level": 0, "vip_name": "普通用户", "expire_time": None}

        # 匹配 1-5 级 VIP 名字
        v_name = "VIP会员"
        if user.vip_level in VIP_INFO:
            v_name = VIP_INFO[user.vip_level]["name"]

        logger.info(f"[VIP] 用户 {username} VIP状态: {v_name}, 过期时间: {user.vip_expire_time}")
        return {
            "vip_level": user.vip_level,
            "vip_name": v_name,
            "expire_time": user.vip_expire_time.strftime("%Y-%m-%d %H:%M:%S"),
        }
    except Exception as e:
        logger.error(f"[VIP] 查询用户 {username} VIP状态失败: {str(e)}", exc_info=True)
        return {"vip_level": 0, "vip_name": "普通用户", "expire_time": None}

# ----------------- 同步模块 -----------------
@app.post("/api/sync/upload", response_model=SyncResponse)
def upload_messages(
    request: SyncUploadRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    try:
        if request.user_id != verified_user_id:
            raise HTTPException(status_code=403, detail="身份不匹配")
        if not request.messages:
            return SyncResponse(success=True, message="无须备份", synced_count=0)

        existing_ids_query = db.query(ChatMessageDB.local_msg_id).filter(ChatMessageDB.user_id == request.user_id).all()
        existing_ids = {item[0] for item in existing_ids_query}

        new_messages = []
        for msg in request.messages:
            if msg.local_msg_id not in existing_ids:
                decoded_content = urllib.parse.unquote(msg.content)
                dt_object = datetime.fromtimestamp(msg.timestamp / 1000.0)
                formatted_time = dt_object.strftime("%Y-%m-%d %H:%M:%S")

                new_messages.append(ChatMessageDB(
                    user_id=request.user_id, local_msg_id=msg.local_msg_id, role=msg.role,
                    content=decoded_content, timestamp=msg.timestamp, send_time=formatted_time,
                ))

        if new_messages:
            db.add_all(new_messages)
            db.commit()

        return SyncResponse(success=True, message="同步成功", synced_count=len(new_messages))
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[Sync] 上传消息失败: {str(e)}", exc_info=True)
        db.rollback()
        return SyncResponse(success=False, message=f"同步失败: {str(e)}", synced_count=0)

@app.get("/api/sync/download/{user_id}", response_model=List[ChatMessageItem])
def download_messages(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    try:
        if user_id != verified_user_id:
            raise HTTPException(status_code=403, detail="无权访问该用户数据")

        messages = db.query(ChatMessageDB).filter(ChatMessageDB.user_id == user_id).order_by(ChatMessageDB.timestamp.asc()).all()

        result = []
        for msg in messages:
            safe_content = msg.content
            if safe_content.startswith("http"):
                safe_content = urllib.parse.quote(safe_content, safe=":/_.-?=&")
            result.append(ChatMessageItem(local_msg_id=msg.local_msg_id, role=msg.role, content=safe_content, timestamp=msg.timestamp))
        return result
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[Sync] 下载消息失败: {str(e)}", exc_info=True)
        return []

@app.delete("/api/sync/chat", response_model=SyncResponse)
def delete_cloud_chat(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(ChatMessageDB).filter(ChatMessageDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncResponse(success=True, message="云端记录已彻底清空", synced_count=deleted_count)

@app.post("/api/sync/moments/upload", response_model=SyncResponse)
def upload_moments(
    request: SyncMomentsRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if request.user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="身份不匹配")

    record = db.query(UserCloudDataDB).filter(UserCloudDataDB.user_id == request.user_id).first()
    if record:
        record.moments_data = request.moments_data
    else:
        new_record = UserCloudDataDB(user_id=request.user_id, moments_data=request.moments_data)
        db.add(new_record)

    db.commit()
    return SyncResponse(success=True, message="朋友圈上传成功", synced_count=1)

@app.get("/api/sync/moments/download/{user_id}", response_model=SyncMomentsResponse)
def download_moments(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="无权访问")

    record = db.query(UserCloudDataDB).filter(UserCloudDataDB.user_id == user_id).first()
    if record and record.moments_data:
        return SyncMomentsResponse(success=True, message="拉取成功", moments_data=record.moments_data)

    return SyncMomentsResponse(success=True, message="云端暂无朋友圈数据", moments_data="[]")

# ----------------- 积分、签到、充值 -----------------
@app.get("/api/user/{username}/points", response_model=PointsInfoResponse)
def get_user_points(username: str, db: Session = Depends(get_db)):
    u = username.strip()
    p = db.query(UserPoints).filter(UserPoints.username == u).first()
    if not p:
        return PointsInfoResponse()
    return PointsInfoResponse(
        total_points=p.total_points,
        checkin_points=p.checkin_points,
        recharge_points=p.recharge_points,
        level=p.level,
        exp=p.exp,
        last_mode=p.last_mode
    )

@app.post("/api/user/update_mode")
def update_user_mode(request: UpdateModeRequest, db: Session = Depends(get_db)):
    p = db.query(UserPoints).filter(UserPoints.username == request.username.strip()).first()
    if not p:
        p = UserPoints(username=request.username.strip(), total_points=0)
        db.add(p)
    p.last_mode = request.mode
    db.commit()
    return {"success": True, "message": "模式偏好已同步"}

@app.post("/api/sync/character")
def sync_character_data(request: CharacterSyncRequest, db: Session = Depends(get_db)):
    record = db.query(CharacterSync).filter(
        CharacterSync.user_id == request.user_id,
        CharacterSync.character_id == request.character_id
    ).first()

    if record:
        record.affinity = request.affinity
        record.settings_json = request.settings_json
    else:
        new_record = CharacterSync(
            user_id=request.user_id,
            character_id=request.character_id,
            affinity=request.affinity,
            settings_json=request.settings_json
        )
        db.add(new_record)

    db.commit()
    return {"success": True, "message": "伴侣数据同步成功"}

# --- Daily Task System ---
DAILY_TASKS = [
    {"id": "morning_greet", "title": "晨间打招呼", "points": 10},
    {"id": "like_moment", "title": "点赞朋友圈", "points": 5},
    {"id": "voice_call_5m", "title": "5分钟语音通话", "points": 30},
    {"id": "send_gift_1", "title": "赠送任意礼物", "points": 15},
]

@app.get("/api/tasks/{username}", response_model=List[TaskStatusResponse])
def get_daily_tasks(username: str, db: Session = Depends(get_db)):
    today = today_str_sh()

    # 获取或初始化今日任务
    status_list = []
    for t_def in DAILY_TASKS:
        record = db.query(UserTask).filter(
            UserTask.username == username,
            UserTask.task_id == t_def["id"],
            UserTask.date == today
        ).first()

        if not record:
            record = UserTask(username=username, task_id=t_def["id"], date=today, is_completed=0, is_claimed=0)
            db.add(record)
            db.commit()
            db.refresh(record)

        status_list.append(TaskStatusResponse(
            task_id=t_def["id"],
            title=t_def["title"],
            points=t_def["points"],
            is_completed=(record.is_completed == 1),
            is_claimed=(record.is_claimed == 1)
        ))
    return status_list

@app.post("/api/tasks/complete")
def complete_task(request: TaskCompleteRequest, db: Session = Depends(get_db)):
    today = today_str_sh()
    record = db.query(UserTask).filter(
        UserTask.username == request.username,
        UserTask.task_id == request.task_id,
        UserTask.date == today
    ).first()

    if not record:
        raise HTTPException(status_code=404, detail="任务不存在")

    if record.is_completed == 1:
        return {"success": True, "message": "任务早已完成"}

    record.is_completed = 1
    db.commit()
    return {"success": True, "message": "任务达成！"}

@app.post("/api/tasks/claim")
def claim_task_points(request: TaskCompleteRequest, db: Session = Depends(get_db)):
    today = today_str_sh()
    record = db.query(UserTask).filter(
        UserTask.username == request.username,
        UserTask.task_id == request.task_id,
        UserTask.date == today
    ).first()

    if not record or record.is_completed == 0:
        raise HTTPException(status_code=400, detail="任务未完成")
    if record.is_claimed == 1:
        raise HTTPException(status_code=400, detail="奖励已领取")

    # 获取任务奖励点数
    t_def = next((t for t in DAILY_TASKS if t["id"] == request.task_id), None)
    if not t_def:
        raise HTTPException(status_code=404, detail="配置不存在")

    # 给积分
    p = db.query(UserPoints).filter(UserPoints.username == request.username).first()
    if not p:
        p = UserPoints(username=request.username, total_points=0)
        db.add(p)

    p.total_points += t_def["points"]
    p.checkin_points += t_def["points"]
    record.is_claimed = 1
    db.commit()

    return {"success": True, "message": f"成功领取 {t_def['points']} 积分", "new_total": p.total_points}

# --- Memory Gallery ---
@app.get("/api/memories/{username}", response_model=List[MemoryResponse])
def get_user_memories(username: str, db: Session = Depends(get_db)):
    memories = db.query(UserMemory).filter(UserMemory.username == username).order_by(UserMemory.timestamp.desc()).all()
    return memories

# --- Achievement System ---
@app.get("/api/achievements/{username}", response_model=List[AchievementResponse])
def get_user_achievements(username: str, db: Session = Depends(get_db)):
    results = db.query(UserAchievement).filter(UserAchievement.username == username).all()
    return [AchievementResponse(achievement_id=r.achievement_id, unlocked_at=r.unlocked_at.strftime("%Y-%m-%d")) for r in results]

@app.post("/api/achievements/unlock")
def unlock_achievement(request: UnlockAchievementRequest, db: Session = Depends(get_db)):
    existing = db.query(UserAchievement).filter(
        UserAchievement.username == request.username,
        UserAchievement.achievement_id == request.achievement_id
    ).first()

    if existing:
        return {"success": True, "message": "已解锁"}

    new_achievement = UserAchievement(username=request.username, achievement_id=request.achievement_id)
    db.add(new_achievement)
    db.commit()
    return {"success": True, "message": "恭喜获得成就！"}

@app.post("/api/user/consume_points")
def consume_points(request: ConsumePointsRequest, db: Session = Depends(get_db)):
    p = db.query(UserPoints).filter(UserPoints.username == request.username.strip()).first()
    if not p or p.total_points < request.amount:
        raise HTTPException(status_code=400, detail="积分不足")

    p.total_points -= request.amount
    db.commit()
    return {"success": True, "message": "积分扣除成功", "remaining_points": p.total_points}

@app.post("/api/user/add_exp")
def add_user_exp(request: AddExpRequest, db: Session = Depends(get_db)):
    p = db.query(UserPoints).filter(UserPoints.username == request.username.strip()).first()
    if not p:
        p = UserPoints(username=request.username.strip(), total_points=0)
        db.add(p)

    p.exp += request.amount

    # 后端升级逻辑 (与 App 端同步)
    while True:
        needed = int(500 * math.pow(1.2, (p.level - 1)))
        if p.exp >= needed:
            p.exp -= needed
            p.level += 1
        else:
            break

    db.commit()
    return {"success": True, "message": "经验增加成功", "level": p.level, "exp": p.exp}

@app.post("/api/checkin", response_model=CheckinResponse)
def checkin(request: CheckinRequest, db: Session = Depends(get_db)):
    username = request.username.strip()
    today = today_str_sh()
    row = db.query(UserCheckin).filter(UserCheckin.username == username).first()
    if not row:
        row = UserCheckin(username=username, last_checkin_date=None, streak=0)
        db.add(row)
        db.flush()

    if row.last_checkin_date == today:
        p = db.query(UserPoints).filter(UserPoints.username == username).first()
        return CheckinResponse(success=True, message="今日已签到", streak=row.streak, checked_today=True, points_total=p.total_points if p else 0)

    row.streak = (row.streak + 1) if row.last_checkin_date == yesterday_str_sh() else 1
    points_added = CHECKIN_POINTS_BASE + max(0, row.streak - 1) * CHECKIN_POINTS_STREAK_STEP
    row.last_checkin_date = today

    p = db.query(UserPoints).filter(UserPoints.username == username).first()
    if not p:
        p = UserPoints(username=username, total_points=0, checkin_points=0, recharge_points=0)
        db.add(p)
        db.flush()

    p.total_points += points_added
    p.checkin_points += points_added
    db.commit()

    return CheckinResponse(success=True, message=f"签到成功，获得 {points_added} 积分", streak=row.streak, checked_today=True, points_added=points_added, points_total=p.total_points)

@app.get("/api/checkin/status/{username}", response_model=CheckinStatusResponse)
def checkin_status(username: str, db: Session = Depends(get_db)):
    row = db.query(UserCheckin).filter(UserCheckin.username == username.strip()).first()
    if not row:
        return CheckinStatusResponse(success=True, checked_today=False, streak=0, message="ok")
    return CheckinStatusResponse(success=True, checked_today=(row.last_checkin_date == today_str_sh()), streak=row.streak, message="ok")

@app.get("/api/recharge/url", response_model=RechargeUrlResponse)
def recharge_url(username: str = Query(...)):
    url = f"{RECHARGE_PAGE_BASE}?username={urllib.parse.quote(username)}&callback_path=/api/recharge/callback&callback_token={urllib.parse.quote(RECHARGE_CALLBACK_TOKEN)}"
    return RechargeUrlResponse(url=url, message="ok")

# ================= 5. 服务商、TTS服务商、角色同步 API =================

@app.post("/api/sync/providers/upload", response_model=SyncProviderResponse)
def upload_providers(
    request: SyncProviderRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    logger.info(f"[Provider Sync] 用户 {request.user_id} 开始上传 {len(request.providers)} 个服务商")
    try:
        if request.user_id != verified_user_id:
            logger.warning(f"[Provider Sync] 身份不匹配: {request.user_id} != {verified_user_id}")
            raise HTTPException(status_code=403, detail="身份不匹配")
        if not request.providers:
            logger.info(f"[Provider Sync] 用户 {request.user_id} 无须备份")
            return SyncProviderResponse(success=True, message="无须备份", synced_count=0)

        existing_query = db.query(SyncProviderDB).filter(SyncProviderDB.user_id == request.user_id).all()
        existing_map = {(p.user_id, p.provider_id): p for p in existing_query}

        synced_count = 0
        for provider in request.providers:
            key = (request.user_id, provider.providerId)
            if key in existing_map:
                existing_map[key].name = provider.name
                existing_map[key].base_url = provider.baseUrl
                existing_map[key].api_key = provider.apiKey
                existing_map[key].is_active = 1 if provider.isActive else 0
                existing_map[key].auto_sync = 1 if provider.autoSync else 0
                existing_map[key].selected_model_id = provider.selectedModelId
            else:
                new_provider = SyncProviderDB(
                    user_id=request.user_id,
                    provider_id=provider.providerId,
                    name=provider.name,
                    base_url=provider.baseUrl,
                    api_key=provider.apiKey,
                    is_active=1 if provider.isActive else 0,
                    auto_sync=1 if provider.autoSync else 0,
                    selected_model_id=provider.selectedModelId
                )
                db.add(new_provider)
            synced_count += 1

        db.commit()
        logger.info(f"[Provider Sync] 用户 {request.user_id} 成功同步 {synced_count} 个服务商")
        return SyncProviderResponse(success=True, message="服务商同步成功", synced_count=synced_count)
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[Provider Sync] 用户 {request.user_id} 同步失败: {str(e)}", exc_info=True)
        db.rollback()
        return SyncProviderResponse(success=False, message=f"同步失败: {str(e)}", synced_count=0)

@app.get("/api/sync/providers/download/{user_id}", response_model=DownloadProviderResponse)
def download_providers(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    logger.info(f"[Provider Sync] 用户 {user_id} 开始下载服务商")
    try:
        if user_id != verified_user_id:
            logger.warning(f"[Provider Sync] 下载权限验证失败: {user_id} != {verified_user_id}")
            raise HTTPException(status_code=403, detail="无权访问该用户数据")

        providers = db.query(SyncProviderDB).filter(SyncProviderDB.user_id == user_id).all()
        provider_list = [
            SyncProviderItem(
                providerId=p.provider_id,
                name=p.name,
                baseUrl=p.base_url,
                apiKey=p.api_key,
                isActive=bool(p.is_active),
                autoSync=bool(p.auto_sync),
                selectedModelId=p.selected_model_id
            ) for p in providers
        ]
        logger.info(f"[Provider Sync] 用户 {user_id} 成功下载 {len(provider_list)} 个服务商")
        return DownloadProviderResponse(success=True, providers=provider_list, message="拉取成功")
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[Provider Sync] 用户 {user_id} 下载失败: {str(e)}", exc_info=True)
        return DownloadProviderResponse(success=False, providers=[], message=f"下载失败: {str(e)}")

@app.post("/api/sync/tts_providers/upload", response_model=SyncTtsProviderResponse)
def upload_tts_providers(
    request: SyncTtsProviderRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    logger.info(f"[TTS Provider Sync] 用户 {request.user_id} 开始上传 {len(request.ttsProviders)} 个TTS服务商")
    try:
        if request.user_id != verified_user_id:
            logger.warning(f"[TTS Provider Sync] 身份不匹配")
            raise HTTPException(status_code=403, detail="身份不匹配")
        if not request.ttsProviders:
            return SyncTtsProviderResponse(success=True, message="无须备份", synced_count=0)

        existing_query = db.query(SyncTtsProviderDB).filter(SyncTtsProviderDB.user_id == request.user_id).all()
        existing_map = {(p.user_id, p.provider_id): p for p in existing_query}

        synced_count = 0
        for provider in request.ttsProviders:
            key = (request.user_id, provider.providerId)
            if key in existing_map:
                existing_map[key].name = provider.name
                existing_map[key].base_url = provider.baseUrl
                existing_map[key].api_key = provider.apiKey
                existing_map[key].model_id = provider.modelId
                existing_map[key].voice_id = provider.voiceId
                existing_map[key].speed = int(provider.speed * 100)
                existing_map[key].volume = int(provider.volume * 100)
                existing_map[key].provider_type = provider.providerType
                existing_map[key].is_active = 1 if provider.isActive else 0
                existing_map[key].available_voices = provider.availableVoices
                existing_map[key].available_models = provider.availableModels
                existing_map[key].preset = provider.preset
                existing_map[key].language = provider.language
                existing_map[key].vivid = 1 if provider.vivid else 0
                existing_map[key].prompt_id = provider.promptId
            else:
                new_provider = SyncTtsProviderDB(
                    user_id=request.user_id,
                    provider_id=provider.providerId,
                    name=provider.name,
                    base_url=provider.baseUrl,
                    api_key=provider.apiKey,
                    model_id=provider.modelId,
                    voice_id=provider.voiceId,
                    speed=int(provider.speed * 100),
                    volume=int(provider.volume * 100),
                    provider_type=provider.providerType,
                    is_active=1 if provider.isActive else 0,
                    available_voices=provider.availableVoices,
                    available_models=provider.availableModels,
                    preset=provider.preset,
                    language=provider.language,
                    vivid=1 if provider.vivid else 0,
                    prompt_id=provider.promptId
                )
                db.add(new_provider)
            synced_count += 1

        db.commit()
        logger.info(f"[TTS Provider Sync] 用户 {request.user_id} 成功同步 {synced_count} 个TTS服务商")
        return SyncTtsProviderResponse(success=True, message="TTS服务商同步成功", synced_count=synced_count)
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[TTS Provider Sync] 用户 {request.user_id} 同步失败: {str(e)}", exc_info=True)
        db.rollback()
        return SyncTtsProviderResponse(success=False, message=f"同步失败: {str(e)}", synced_count=0)

@app.get("/api/sync/tts_providers/download/{user_id}", response_model=DownloadTtsProviderResponse)
def download_tts_providers(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    logger.info(f"[TTS Provider Sync] 用户 {user_id} 开始下载TTS服务商")
    try:
        if user_id != verified_user_id:
            raise HTTPException(status_code=403, detail="无权访问该用户数据")

        providers = db.query(SyncTtsProviderDB).filter(SyncTtsProviderDB.user_id == user_id).all()
        provider_list = [
            SyncTtsProviderItem(
                providerId=p.provider_id,
                name=p.name,
                baseUrl=p.base_url,
                apiKey=p.api_key,
                modelId=p.model_id,
                voiceId=p.voice_id,
                speed=p.speed / 100.0,
                volume=p.volume / 100.0,
                providerType=p.provider_type,
                isActive=bool(p.is_active),
                availableVoices=p.available_voices or "",
                availableModels=p.available_models or "",
                preset=p.preset or "balance",
                language=p.language or "auto",
                vivid=bool(p.vivid),
                promptId=p.prompt_id or ""
            ) for p in providers
        ]
        logger.info(f"[TTS Provider Sync] 用户 {user_id} 成功下载 {len(provider_list)} 个TTS服务商")
        return DownloadTtsProviderResponse(success=True, ttsProviders=provider_list, message="拉取成功")
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[TTS Provider Sync] 用户 {user_id} 下载失败: {str(e)}", exc_info=True)
        return DownloadTtsProviderResponse(success=False, ttsProviders=[], message=f"下载失败: {str(e)}")

@app.post("/api/sync/roles/upload", response_model=SyncRoleResponse)
def upload_roles(
    request: SyncRoleRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    logger.info(f"[Role Sync] 用户 {request.user_id} 开始上传 {len(request.roles)} 个角色配置")
    try:
        if request.user_id != verified_user_id:
            raise HTTPException(status_code=403, detail="身份不匹配")
        if not request.roles:
            return SyncRoleResponse(success=True, message="无须备份", synced_count=0)

        existing_query = db.query(SyncRoleDB).filter(SyncRoleDB.user_id == request.user_id).all()
        existing_map = {(p.user_id, p.role_id): p for p in existing_query}

        synced_count = 0
        for role in request.roles:
            key = (request.user_id, role.roleId)
            if key in existing_map:
                existing_map[key].role_name = role.roleName
                existing_map[key].permissions = role.permissions
                existing_map[key].priority = role.priority
                existing_map[key].description = role.description
            else:
                new_role = SyncRoleDB(
                    user_id=request.user_id,
                    role_id=role.roleId,
                    role_name=role.roleName,
                    permissions=role.permissions,
                    priority=role.priority,
                    description=role.description
                )
                db.add(new_role)
            synced_count += 1

        db.commit()
        logger.info(f"[Role Sync] 用户 {request.user_id} 成功同步 {synced_count} 个角色配置")
        return SyncRoleResponse(success=True, message="角色配置同步成功", synced_count=synced_count)
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[Role Sync] 用户 {request.user_id} 同步失败: {str(e)}", exc_info=True)
        db.rollback()
        return SyncRoleResponse(success=False, message=f"同步失败: {str(e)}", synced_count=0)

@app.get("/api/sync/roles/download/{user_id}", response_model=DownloadRoleResponse)
def download_roles(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    logger.info(f"[Role Sync] 用户 {user_id} 开始下载角色配置")
    try:
        if user_id != verified_user_id:
            raise HTTPException(status_code=403, detail="无权访问该用户数据")

        roles = db.query(SyncRoleDB).filter(SyncRoleDB.user_id == user_id).all()
        role_list = [
            SyncRoleItem(
                roleId=r.role_id,
                roleName=r.role_name,
                permissions=r.permissions or "[]",
                priority=r.priority,
                description=r.description or ""
            ) for r in roles
        ]
        logger.info(f"[Role Sync] 用户 {user_id} 成功下载 {len(role_list)} 个角色配置")
        return DownloadRoleResponse(success=True, roles=role_list, message="拉取成功")
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[Role Sync] 用户 {user_id} 下载失败: {str(e)}", exc_info=True)
        return DownloadRoleResponse(success=False, roles=[], message=f"下载失败: {str(e)}")

@app.post("/api/sync/full/upload", response_model=FullCloudSyncResponse)
def upload_full_cloud_data(
    request: FullCloudSyncRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    total_items = (
        len(request.providers) + len(request.ttsProviders) + len(request.roles) +
        len(request.characters) + len(request.relationshipEvents) + len(request.loveTokens) +
        len(request.anniversaries) + len(request.characterDiaries) + len(request.scores)
    )
    logger.info(f"[Full Sync] 用户 {request.user_id} 开始全量上传，共 {total_items} 项数据")
    try:
        if request.user_id != verified_user_id:
            logger.warning(f"[Full Sync] 身份不匹配")
            raise HTTPException(status_code=403, detail="身份不匹配")

        providers_synced = 0
        if request.providers:
            existing_query = db.query(SyncProviderDB).filter(SyncProviderDB.user_id == request.user_id).all()
            existing_map = {(p.user_id, p.provider_id): p for p in existing_query}

            for provider in request.providers:
                key = (request.user_id, provider.providerId)
                if key in existing_map:
                    existing_map[key].name = provider.name
                    existing_map[key].base_url = provider.baseUrl
                    existing_map[key].api_key = provider.apiKey
                    existing_map[key].is_active = 1 if provider.isActive else 0
                    existing_map[key].auto_sync = 1 if provider.autoSync else 0
                    existing_map[key].selected_model_id = provider.selectedModelId
                else:
                    new_provider = SyncProviderDB(
                        user_id=request.user_id,
                        provider_id=provider.providerId,
                        name=provider.name,
                        base_url=provider.baseUrl,
                        api_key=provider.apiKey,
                        is_active=1 if provider.isActive else 0,
                        auto_sync=1 if provider.autoSync else 0,
                        selected_model_id=provider.selectedModelId
                    )
                    db.add(new_provider)
                providers_synced += 1

        tts_providers_synced = 0
        if request.ttsProviders:
            existing_query = db.query(SyncTtsProviderDB).filter(SyncTtsProviderDB.user_id == request.user_id).all()
            existing_map = {(p.user_id, p.provider_id): p for p in existing_query}

            for provider in request.ttsProviders:
                key = (request.user_id, provider.providerId)
                if key in existing_map:
                    existing_map[key].name = provider.name
                    existing_map[key].base_url = provider.baseUrl
                    existing_map[key].api_key = provider.apiKey
                    existing_map[key].model_id = provider.modelId
                    existing_map[key].voice_id = provider.voiceId
                    existing_map[key].speed = int(provider.speed * 100)
                    existing_map[key].volume = int(provider.volume * 100)
                    existing_map[key].provider_type = provider.providerType
                    existing_map[key].is_active = 1 if provider.isActive else 0
                    existing_map[key].available_voices = provider.availableVoices
                    existing_map[key].available_models = provider.availableModels
                    existing_map[key].preset = provider.preset
                    existing_map[key].language = provider.language
                    existing_map[key].vivid = 1 if provider.vivid else 0
                    existing_map[key].prompt_id = provider.promptId
                else:
                    new_provider = SyncTtsProviderDB(
                        user_id=request.user_id,
                        provider_id=provider.providerId,
                        name=provider.name,
                        base_url=provider.baseUrl,
                        api_key=provider.apiKey,
                        model_id=provider.modelId,
                        voice_id=provider.voiceId,
                        speed=int(provider.speed * 100),
                        volume=int(provider.volume * 100),
                        provider_type=provider.providerType,
                        is_active=1 if provider.isActive else 0,
                        available_voices=provider.availableVoices,
                        available_models=provider.availableModels,
                        preset=provider.preset,
                        language=provider.language,
                        vivid=1 if provider.vivid else 0,
                        prompt_id=provider.promptId
                    )
                    db.add(new_provider)
                tts_providers_synced += 1

        roles_synced = 0
        if request.roles:
            existing_query = db.query(SyncRoleDB).filter(SyncRoleDB.user_id == request.user_id).all()
            existing_map = {(p.user_id, p.role_id): p for p in existing_query}

            for role in request.roles:
                key = (request.user_id, role.roleId)
                if key in existing_map:
                    existing_map[key].role_name = role.roleName
                    existing_map[key].permissions = role.permissions
                    existing_map[key].priority = role.priority
                    existing_map[key].description = role.description
                else:
                    new_role = SyncRoleDB(
                        user_id=request.user_id,
                        role_id=role.roleId,
                        role_name=role.roleName,
                        permissions=role.permissions,
                        priority=role.priority,
                        description=role.description
                    )
                    db.add(new_role)
                roles_synced += 1

        characters_synced = 0
        if request.characters:
            for char in request.characters:
                record = db.query(CharacterSync).filter(
                    CharacterSync.user_id == request.user_id,
                    CharacterSync.character_id == char.character_id
                ).first()
                if record:
                    record.affinity = char.affinity
                    record.settings_json = char.settings_json
                else:
                    new_record = CharacterSync(
                        user_id=request.user_id,
                        character_id=char.character_id,
                        affinity=char.affinity,
                        settings_json=char.settings_json
                    )
                    db.add(new_record)
                characters_synced += 1

        relationship_events_synced = 0
        if request.relationshipEvents:
            existing_query = db.query(SyncRelationshipEventDB).filter(SyncRelationshipEventDB.user_id == request.user_id).all()
            existing_map = {(p.user_id, p.event_id): p for p in existing_query}

            for event in request.relationshipEvents:
                key = (request.user_id, event.event_id)
                if key in existing_map:
                    existing_map[key].character_id = event.character_id
                    existing_map[key].type = event.type
                    existing_map[key].title = event.title
                    existing_map[key].description = event.description
                    existing_map[key].timestamp = event.timestamp
                else:
                    new_event = SyncRelationshipEventDB(
                        user_id=request.user_id,
                        event_id=event.event_id,
                        character_id=event.character_id,
                        type=event.type,
                        title=event.title,
                        description=event.description,
                        timestamp=event.timestamp
                    )
                    db.add(new_event)
                relationship_events_synced += 1

        love_tokens_synced = 0
        if request.loveTokens:
            existing_query = db.query(SyncLoveTokenDB).filter(SyncLoveTokenDB.user_id == request.user_id).all()
            existing_map = {(p.user_id, p.token_id): p for p in existing_query}

            for token in request.loveTokens:
                key = (request.user_id, token.token_id)
                if key in existing_map:
                    existing_map[key].character_id = token.character_id
                    existing_map[key].name = token.name
                    existing_map[key].icon = token.icon
                    existing_map[key].description = token.description
                    existing_map[key].obtain_method = token.obtain_method
                    existing_map[key].rarity = token.rarity
                    existing_map[key].obtained_at = token.obtained_at
                else:
                    new_token = SyncLoveTokenDB(
                        user_id=request.user_id,
                        token_id=token.token_id,
                        character_id=token.character_id,
                        name=token.name,
                        icon=token.icon,
                        description=token.description,
                        obtain_method=token.obtain_method,
                        rarity=token.rarity,
                        obtained_at=token.obtained_at
                    )
                    db.add(new_token)
                love_tokens_synced += 1

        anniversaries_synced = 0
        if request.anniversaries:
            existing_query = db.query(SyncAnniversaryDB).filter(SyncAnniversaryDB.user_id == request.user_id).all()
            existing_map = {(p.user_id, p.anniversary_id): p for p in existing_query}

            for anniversary in request.anniversaries:
                key = (request.user_id, anniversary.anniversary_id)
                if key in existing_map:
                    existing_map[key].character_id = anniversary.character_id
                    existing_map[key].title = anniversary.title
                    existing_map[key].date = anniversary.date
                    existing_map[key].type = anniversary.type
                    existing_map[key].description = anniversary.description
                    existing_map[key].icon = anniversary.icon
                    existing_map[key].is_recurring = 1 if anniversary.is_recurring else 0
                    existing_map[key].reminder_days = anniversary.reminder_days
                    existing_map[key].timestamp = anniversary.timestamp
                else:
                    new_anniversary = SyncAnniversaryDB(
                        user_id=request.user_id,
                        anniversary_id=anniversary.anniversary_id,
                        character_id=anniversary.character_id,
                        title=anniversary.title,
                        date=anniversary.date,
                        type=anniversary.type,
                        description=anniversary.description,
                        icon=anniversary.icon,
                        is_recurring=1 if anniversary.is_recurring else 0,
                        reminder_days=anniversary.reminder_days,
                        timestamp=anniversary.timestamp
                    )
                    db.add(new_anniversary)
                anniversaries_synced += 1

        character_diaries_synced = 0
        if request.characterDiaries:
            existing_query = db.query(SyncCharacterDiaryDB).filter(SyncCharacterDiaryDB.user_id == request.user_id).all()
            existing_map = {(p.user_id, p.diary_id): p for p in existing_query}

            for diary in request.characterDiaries:
                key = (request.user_id, diary.diary_id)
                if key in existing_map:
                    existing_map[key].character_id = diary.character_id
                    existing_map[key].title = diary.title
                    existing_map[key].content = diary.content
                    existing_map[key].mood = diary.mood
                    existing_map[key].weather = diary.weather
                    existing_map[key].is_shared = 1 if diary.is_shared else 0
                    existing_map[key].timestamp = diary.timestamp
                else:
                    new_diary = SyncCharacterDiaryDB(
                        user_id=request.user_id,
                        diary_id=diary.diary_id,
                        character_id=diary.character_id,
                        title=diary.title,
                        content=diary.content,
                        mood=diary.mood,
                        weather=diary.weather,
                        is_shared=1 if diary.is_shared else 0,
                        timestamp=diary.timestamp
                    )
                    db.add(new_diary)
                character_diaries_synced += 1

        scores_synced = 0
        if request.scores:
            existing_query = db.query(SyncMiniGameScoreDB).filter(SyncMiniGameScoreDB.user_id == request.user_id).all()
            existing_map = {(p.user_id, p.score_id): p for p in existing_query}

            for s in request.scores:
                key = (request.user_id, s.score_id)
                if key in existing_map:
                    existing_map[key].character_id = s.character_id
                    existing_map[key].game_type = s.game_type
                    existing_map[key].score = s.score
                    existing_map[key].result = s.result
                    existing_map[key].details = s.details
                    existing_map[key].timestamp = s.timestamp
                else:
                    new_score = SyncMiniGameScoreDB(
                        user_id=request.user_id,
                        score_id=s.score_id,
                        character_id=s.character_id,
                        game_type=s.game_type,
                        score=s.score,
                        result=s.result,
                        details=s.details,
                        timestamp=s.timestamp
                    )
                    db.add(new_score)
                scores_synced += 1

        db.commit()
        logger.info(f"[Full Sync] 用户 {request.user_id} 全量同步成功")
        return FullCloudSyncResponse(
            success=True,
            message="全量数据同步成功",
            providers_synced=providers_synced,
            tts_providers_synced=tts_providers_synced,
            roles_synced=roles_synced,
            characters_synced=characters_synced,
            relationship_events_synced=relationship_events_synced,
            love_tokens_synced=love_tokens_synced,
            anniversaries_synced=anniversaries_synced,
            character_diaries_synced=character_diaries_synced,
            scores_synced=scores_synced
        )
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[Full Sync] 用户 {request.user_id} 全量同步失败: {str(e)}", exc_info=True)
        db.rollback()
        return FullCloudSyncResponse(
            success=False,
            message=f"全量同步失败: {str(e)}",
            providers_synced=0,
            tts_providers_synced=0,
            roles_synced=0,
            characters_synced=0,
            relationship_events_synced=0,
            love_tokens_synced=0,
            anniversaries_synced=0,
            character_diaries_synced=0,
            scores_synced=0
        )

@app.get("/api/sync/full/download/{user_id}", response_model=DownloadCloudDataResponse)
def download_full_cloud_data(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    logger.info(f"[Full Sync] 用户 {user_id} 开始全量下载")
    try:
        if user_id != verified_user_id:
            logger.warning(f"[Full Sync] 下载权限验证失败")
            raise HTTPException(status_code=403, detail="无权访问该用户数据")

        providers = db.query(SyncProviderDB).filter(SyncProviderDB.user_id == user_id).all()
        provider_list = [
            SyncProviderItem(
                providerId=p.provider_id,
                name=p.name,
                baseUrl=p.base_url,
                apiKey=p.api_key,
                isActive=bool(p.is_active),
                autoSync=bool(p.auto_sync),
                selectedModelId=p.selected_model_id
            ) for p in providers
        ]

        tts_providers = db.query(SyncTtsProviderDB).filter(SyncTtsProviderDB.user_id == user_id).all()
        tts_provider_list = [
            SyncTtsProviderItem(
                providerId=p.provider_id,
                name=p.name,
                baseUrl=p.base_url,
                apiKey=p.api_key,
                modelId=p.model_id,
                voiceId=p.voice_id,
                speed=p.speed / 100.0,
                volume=p.volume / 100.0,
                providerType=p.provider_type,
                isActive=bool(p.is_active),
                availableVoices=p.available_voices or "",
                availableModels=p.available_models or "",
                preset=p.preset or "balance",
                language=p.language or "auto",
                vivid=bool(p.vivid),
                promptId=p.prompt_id or ""
            ) for p in tts_providers
        ]

        roles = db.query(SyncRoleDB).filter(SyncRoleDB.user_id == user_id).all()
        role_list = [
            SyncRoleItem(
                roleId=r.role_id,
                roleName=r.role_name,
                permissions=r.permissions or "[]",
                priority=r.priority,
                description=r.description or ""
            ) for r in roles
        ]

        characters = db.query(CharacterSync).filter(CharacterSync.user_id == user_id).all()
        character_list = [
            CharacterSyncItem(
                character_id=c.character_id,
                name="",
                affinity=c.affinity,
                settings_json=c.settings_json or "{}"
            ) for c in characters
        ]

        relationship_events = db.query(SyncRelationshipEventDB).filter(SyncRelationshipEventDB.user_id == user_id).all()
        relationship_event_list = [
            RelationshipEventSyncItem(
                event_id=r.event_id,
                character_id=r.character_id,
                type=r.type,
                title=r.title,
                description=r.description or "",
                timestamp=r.timestamp
            ) for r in relationship_events
        ]

        love_tokens = db.query(SyncLoveTokenDB).filter(SyncLoveTokenDB.user_id == user_id).all()
        love_token_list = [
            LoveTokenSyncItem(
                token_id=l.token_id,
                character_id=l.character_id,
                name=l.name,
                icon=l.icon,
                description=l.description,
                obtain_method=l.obtain_method,
                rarity=l.rarity,
                obtained_at=l.obtained_at
            ) for l in love_tokens
        ]

        anniversaries = db.query(SyncAnniversaryDB).filter(SyncAnniversaryDB.user_id == user_id).all()
        anniversary_list = [
            AnniversarySyncItem(
                anniversary_id=a.anniversary_id,
                character_id=a.character_id,
                title=a.title,
                date=a.date,
                type=a.type,
                description=a.description or "",
                icon=a.icon or "💕",
                is_recurring=bool(a.is_recurring),
                reminder_days=a.reminder_days,
                timestamp=a.timestamp
            ) for a in anniversaries
        ]

        character_diaries = db.query(SyncCharacterDiaryDB).filter(SyncCharacterDiaryDB.user_id == user_id).all()
        character_diary_list = [
            CharacterDiarySyncItem(
                diary_id=d.diary_id,
                character_id=d.character_id,
                title=d.title,
                content=d.content,
                mood=d.mood,
                weather=d.weather,
                is_shared=bool(d.is_shared),
                timestamp=d.timestamp
            ) for d in character_diaries
        ]

        scores = db.query(SyncMiniGameScoreDB).filter(SyncMiniGameScoreDB.user_id == user_id).all()
        score_list = [
            MiniGameScoreSyncItem(
                score_id=s.score_id,
                character_id=s.character_id,
                game_type=s.game_type,
                score=s.score,
                result=s.result,
                details=s.details or "",
                timestamp=s.timestamp
            ) for s in scores
        ]

        logger.info(f"[Full Sync] 用户 {user_id} 全量下载成功")
        return DownloadCloudDataResponse(
            success=True,
            providers=provider_list,
            ttsProviders=tts_provider_list,
            roles=role_list,
            characters=character_list,
            relationshipEvents=relationship_event_list,
            loveTokens=love_token_list,
            anniversaries=anniversary_list,
            characterDiaries=character_diary_list,
            scores=score_list,
            message="全量数据拉取成功"
        )
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[Full Sync] 用户 {user_id} 全量下载失败: {str(e)}", exc_info=True)
        return DownloadCloudDataResponse(
            success=False,
            providers=[],
            ttsProviders=[],
            roles=[],
            characters=[],
            relationshipEvents=[],
            loveTokens=[],
            anniversaries=[],
            characterDiaries=[],
            message=f"下载失败: {str(e)}"
        )

@app.delete("/api/sync/providers", response_model=SyncProviderResponse)
def delete_cloud_providers(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(SyncProviderDB).filter(SyncProviderDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncProviderResponse(success=True, message="云端服务商配置已清空", synced_count=deleted_count)

@app.delete("/api/sync/tts_providers", response_model=SyncTtsProviderResponse)
def delete_cloud_tts_providers(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(SyncTtsProviderDB).filter(SyncTtsProviderDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncTtsProviderResponse(success=True, message="云端TTS服务商配置已清空", synced_count=deleted_count)

@app.delete("/api/sync/roles", response_model=SyncRoleResponse)
def delete_cloud_roles(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(SyncRoleDB).filter(SyncRoleDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncRoleResponse(success=True, message="云端角色配置已清空", synced_count=deleted_count)

# --- Relationship Events Sync API ---
@app.post("/api/sync/relationship_events/upload", response_model=SyncRelationshipEventsResponse)
def upload_relationship_events(
    request: SyncRelationshipEventsRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if request.user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="身份不匹配")
    if not request.events:
        return SyncRelationshipEventsResponse(success=True, message="无须备份", synced_count=0)

    existing_query = db.query(SyncRelationshipEventDB).filter(SyncRelationshipEventDB.user_id == request.user_id).all()
    existing_map = {(p.user_id, p.event_id): p for p in existing_query}

    synced_count = 0
    for event in request.events:
        key = (request.user_id, event.event_id)
        if key in existing_map:
            existing_map[key].character_id = event.character_id
            existing_map[key].type = event.type
            existing_map[key].title = event.title
            existing_map[key].description = event.description
            existing_map[key].timestamp = event.timestamp
        else:
            new_event = SyncRelationshipEventDB(
                user_id=request.user_id,
                event_id=event.event_id,
                character_id=event.character_id,
                type=event.type,
                title=event.title,
                description=event.description,
                timestamp=event.timestamp
            )
            db.add(new_event)
        synced_count += 1

    db.commit()
    return SyncRelationshipEventsResponse(success=True, message="关系事件同步成功", synced_count=synced_count)

@app.get("/api/sync/relationship_events/download/{user_id}", response_model=SyncRelationshipEventsResponse)
def download_relationship_events(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="无权访问该用户数据")

    events = db.query(SyncRelationshipEventDB).filter(SyncRelationshipEventDB.user_id == user_id).all()
    return SyncRelationshipEventsResponse(
        success=True,
        message="拉取成功",
        synced_count=len(events)
    )

@app.delete("/api/sync/relationship_events", response_model=SyncRelationshipEventsResponse)
def delete_cloud_relationship_events(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(SyncRelationshipEventDB).filter(SyncRelationshipEventDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncRelationshipEventsResponse(success=True, message="云端关系事件已清空", synced_count=deleted_count)

# --- Love Tokens Sync API ---
@app.post("/api/sync/love_tokens/upload", response_model=SyncLoveTokensResponse)
def upload_love_tokens(
    request: SyncLoveTokensRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if request.user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="身份不匹配")
    if not request.tokens:
        return SyncLoveTokensResponse(success=True, message="无须备份", synced_count=0)

    existing_query = db.query(SyncLoveTokenDB).filter(SyncLoveTokenDB.user_id == request.user_id).all()
    existing_map = {(p.user_id, p.token_id): p for p in existing_query}

    synced_count = 0
    for token in request.tokens:
        key = (request.user_id, token.token_id)
        if key in existing_map:
            existing_map[key].character_id = token.character_id
            existing_map[key].name = token.name
            existing_map[key].icon = token.icon
            existing_map[key].description = token.description
            existing_map[key].obtain_method = token.obtain_method
            existing_map[key].rarity = token.rarity
            existing_map[key].obtained_at = token.obtained_at
        else:
            new_token = SyncLoveTokenDB(
                user_id=request.user_id,
                token_id=token.token_id,
                character_id=token.character_id,
                name=token.name,
                icon=token.icon,
                description=token.description,
                obtain_method=token.obtain_method,
                rarity=token.rarity,
                obtained_at=token.obtained_at
            )
            db.add(new_token)
        synced_count += 1

    db.commit()
    return SyncLoveTokensResponse(success=True, message="爱情信物同步成功", synced_count=synced_count)

@app.get("/api/sync/love_tokens/download/{user_id}", response_model=SyncLoveTokensResponse)
def download_love_tokens(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="无权访问该用户数据")

    tokens = db.query(SyncLoveTokenDB).filter(SyncLoveTokenDB.user_id == user_id).all()
    return SyncLoveTokensResponse(
        success=True,
        message="拉取成功",
        synced_count=len(tokens)
    )

@app.delete("/api/sync/love_tokens", response_model=SyncLoveTokensResponse)
def delete_cloud_love_tokens(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(SyncLoveTokenDB).filter(SyncLoveTokenDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncLoveTokensResponse(success=True, message="云端爱情信物已清空", synced_count=deleted_count)

# --- Anniversaries Sync API ---
@app.post("/api/sync/anniversaries/upload", response_model=SyncAnniversariesResponse)
def upload_anniversaries(
    request: SyncAnniversariesRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if request.user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="身份不匹配")
    if not request.anniversaries:
        return SyncAnniversariesResponse(success=True, message="无须备份", synced_count=0)

    existing_query = db.query(SyncAnniversaryDB).filter(SyncAnniversaryDB.user_id == request.user_id).all()
    existing_map = {(p.user_id, p.anniversary_id): p for p in existing_query}

    synced_count = 0
    for anniversary in request.anniversaries:
        key = (request.user_id, anniversary.anniversary_id)
        if key in existing_map:
            existing_map[key].character_id = anniversary.character_id
            existing_map[key].title = anniversary.title
            existing_map[key].date = anniversary.date
            existing_map[key].type = anniversary.type
            existing_map[key].description = anniversary.description
            existing_map[key].icon = anniversary.icon
            existing_map[key].is_recurring = 1 if anniversary.is_recurring else 0
            existing_map[key].reminder_days = anniversary.reminder_days
            existing_map[key].timestamp = anniversary.timestamp
        else:
            new_anniversary = SyncAnniversaryDB(
                user_id=request.user_id,
                anniversary_id=anniversary.anniversary_id,
                character_id=anniversary.character_id,
                title=anniversary.title,
                date=anniversary.date,
                type=anniversary.type,
                description=anniversary.description,
                icon=anniversary.icon,
                is_recurring=1 if anniversary.is_recurring else 0,
                reminder_days=anniversary.reminder_days,
                timestamp=anniversary.timestamp
            )
            db.add(new_anniversary)
        synced_count += 1

    db.commit()
    return SyncAnniversariesResponse(success=True, message="纪念日同步成功", synced_count=synced_count)

@app.get("/api/sync/anniversaries/download/{user_id}", response_model=SyncAnniversariesResponse)
def download_anniversaries(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="无权访问该用户数据")

    anniversaries = db.query(SyncAnniversaryDB).filter(SyncAnniversaryDB.user_id == user_id).all()
    return SyncAnniversariesResponse(
        success=True,
        message="拉取成功",
        synced_count=len(anniversaries)
    )

@app.delete("/api/sync/anniversaries", response_model=SyncAnniversariesResponse)
def delete_cloud_anniversaries(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(SyncAnniversaryDB).filter(SyncAnniversaryDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncAnniversariesResponse(success=True, message="云端纪念日已清空", synced_count=deleted_count)

# --- Character Diaries Sync API ---
@app.post("/api/sync/character_diaries/upload", response_model=SyncCharacterDiariesResponse)
def upload_character_diaries(
    request: SyncCharacterDiariesRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if request.user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="身份不匹配")
    if not request.diaries:
        return SyncCharacterDiariesResponse(success=True, message="无须备份", synced_count=0)

    existing_query = db.query(SyncCharacterDiaryDB).filter(SyncCharacterDiaryDB.user_id == request.user_id).all()
    existing_map = {(p.user_id, p.diary_id): p for p in existing_query}

    synced_count = 0
    for diary in request.diaries:
        key = (request.user_id, diary.diary_id)
        if key in existing_map:
            existing_map[key].character_id = diary.character_id
            existing_map[key].title = diary.title
            existing_map[key].content = diary.content
            existing_map[key].mood = diary.mood
            existing_map[key].weather = diary.weather
            existing_map[key].is_shared = 1 if diary.is_shared else 0
            existing_map[key].timestamp = diary.timestamp
        else:
            new_diary = SyncCharacterDiaryDB(
                user_id=request.user_id,
                diary_id=diary.diary_id,
                character_id=diary.character_id,
                title=diary.title,
                content=diary.content,
                mood=diary.mood,
                weather=diary.weather,
                is_shared=1 if diary.is_shared else 0,
                timestamp=diary.timestamp
            )
            db.add(new_diary)
        synced_count += 1

    db.commit()
    return SyncCharacterDiariesResponse(success=True, message="角色日记同步成功", synced_count=synced_count)

@app.get("/api/sync/character_diaries/download/{user_id}", response_model=SyncCharacterDiariesResponse)
def download_character_diaries(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    if user_id != verified_user_id:
        raise HTTPException(status_code=403, detail="无权访问该用户数据")

    diaries = db.query(SyncCharacterDiaryDB).filter(SyncCharacterDiaryDB.user_id == user_id).all()
    return SyncCharacterDiariesResponse(
        success=True,
        message="拉取成功",
        synced_count=len(diaries)
    )

@app.delete("/api/sync/character_diaries", response_model=SyncCharacterDiariesResponse)
def delete_cloud_character_diaries(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(SyncCharacterDiaryDB).filter(SyncCharacterDiaryDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncCharacterDiariesResponse(success=True, message="云端角色日记已清空", synced_count=deleted_count)

# --- Mini Game Scores Sync ---

@app.post("/api/sync/mini_game_scores/upload", response_model=SyncMiniGameScoresResponse)
def upload_mini_game_scores(
    request: SyncMiniGameScoresRequest, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    logger.info(f"[MiniGameScore Sync] 用户 {request.user_id} 开始上传积分")
    try:
        if request.user_id != verified_user_id:
            raise HTTPException(status_code=403, detail="身份不匹配")

        synced = 0
        existing_query = db.query(SyncMiniGameScoreDB).filter(SyncMiniGameScoreDB.user_id == request.user_id).all()
        existing_map = {(p.user_id, p.score_id): p for p in existing_query}

        for s in request.scores:
            key = (request.user_id, s.score_id)
            if key in existing_map:
                existing_map[key].character_id = s.character_id
                existing_map[key].game_type = s.game_type
                existing_map[key].score = s.score
                existing_map[key].result = s.result
                existing_map[key].details = s.details
                existing_map[key].timestamp = s.timestamp
            else:
                db.add(SyncMiniGameScoreDB(
                    user_id=request.user_id,
                    score_id=s.score_id,
                    character_id=s.character_id,
                    game_type=s.game_type,
                    score=s.score,
                    result=s.result,
                    details=s.details,
                    timestamp=s.timestamp
                ))
            synced += 1

        db.commit()
        logger.info(f"[MiniGameScore Sync] 用户 {request.user_id} 上传成功，共 {synced} 条")
        return SyncMiniGameScoresResponse(success=True, message="积分同步成功", synced_count=synced)
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[MiniGameScore Sync] 上传失败: {str(e)}", exc_info=True)
        db.rollback()
        return SyncMiniGameScoresResponse(success=False, message=f"上传失败: {str(e)}")

@app.get("/api/sync/mini_game_scores/download/{user_id}", response_model=SyncMiniGameScoresResponse)
def download_mini_game_scores(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    try:
        if user_id != verified_user_id:
            raise HTTPException(status_code=403, detail="无权访问该用户数据")

        scores = db.query(SyncMiniGameScoreDB).filter(SyncMiniGameScoreDB.user_id == user_id).all()
        return SyncMiniGameScoresResponse(success=True, message="拉取成功", synced_count=len(scores))
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"[MiniGameScore Sync] 下载失败: {str(e)}", exc_info=True)
        return SyncMiniGameScoresResponse(success=False, message=f"下载失败: {str(e)}")

@app.delete("/api/sync/mini_game_scores", response_model=SyncMiniGameScoresResponse)
def delete_cloud_mini_game_scores(
    db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    deleted_count = db.query(SyncMiniGameScoreDB).filter(SyncMiniGameScoreDB.user_id == verified_user_id).delete()
    db.commit()
    return SyncMiniGameScoresResponse(success=True, message="云端积分数据已清空", synced_count=deleted_count)

# --- Cloud Data Download Alias ---

@app.get("/api/sync/cloud_data/{user_id}", response_model=DownloadCloudDataResponse)
def download_cloud_data(
    user_id: str, db: Session = Depends(get_db), verified_user_id: str = Depends(verify_api_signature)
):
    return download_full_cloud_data(user_id=user_id, db=db, verified_user_id=verified_user_id)

# ================= 5. 启动入口 =================
if __name__ == "__main__":
    migrate_db()
    uvicorn.run(app, host=os.environ.get("HOST", "127.0.0.1"), port=int(os.environ.get("PORT", "8001")))
