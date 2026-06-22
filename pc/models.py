from dataclasses import dataclass, field
from typing import Optional
from datetime import datetime


@dataclass
class ChatMessage:
    """聊天消息模型"""
    role: str = "user"  # user, assistant, system
    content: str = ""
    timestamp: Optional[datetime] = None
    local_msg_id: Optional[str] = None
    
    def __post_init__(self):
        if self.timestamp is None:
            self.timestamp = datetime.now()


@dataclass
class Provider:
    """AI Provider模型"""
    id: Optional[str] = None
    name: str = ""
    base_url: str = ""
    api_key: str = ""
    model: str = ""
    is_default: bool = False


@dataclass
class Character:
    """角色模型"""
    id: Optional[str] = None
    name: str = ""
    avatar_url: Optional[str] = None
    persona: Optional[str] = None  # 角色人设描述
    is_active: bool = False


@dataclass
class MomentItem:
    """动态/朋友圈项目模型"""
    id: Optional[str] = None
    content: str = ""
    image_url: Optional[str] = None
    likes: int = 0
    timestamp: Optional[datetime] = None
    author_name: str = ""
    
    def __post_init__(self):
        if self.timestamp is None:
            self.timestamp = datetime.now()


@dataclass
class VipStatus:
    """VIP状态模型"""
    vip_level: int = 0
    vip_name: str = ""
    expire_time: Optional[datetime] = None


@dataclass
class UserPoints:
    """用户积分模型"""
    total_points: int = 0
    checkin_points: int = 0
    recharge_points: int = 0
    level: int = 0
    exp: int = 0


@dataclass
class TaskItem:
    """任务项目模型"""
    task_id: str = ""
    title: str = ""
    points: int = 0
    is_completed: bool = False
    is_claimed: bool = False


@dataclass
class TodoItem:
    """待办事项模型"""
    id: Optional[str] = None
    title: str = ""
    description: str = ""
    is_done: bool = False
    created_at: Optional[datetime] = None
    
    def __post_init__(self):
        if self.created_at is None:
            self.created_at = datetime.now()