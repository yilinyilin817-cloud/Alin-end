import requests
import json
from typing import List, Dict, Any, Optional, Generator, Union
from dataclasses import asdict


class AlinApiClient:
    """ALin API客户端，用于与后端服务通信"""
    
    def __init__(self, base_url: str = "https://api.cnmv.top/"):
        self.base_url = base_url.rstrip("/")
        self.session = requests.Session()
        self.session.headers.update({
            "Content-Type": "application/json",
            "User-Agent": "ALin-PC-Client"
        })
    
    def _make_request(self, method: str, endpoint: str, **kwargs) -> Dict[str, Any]:
        """发送HTTP请求的通用方法"""
        url = f"{self.base_url}/{endpoint.lstrip('/')}"
        try:
            response = self.session.request(method, url, **kwargs)
            response.raise_for_status()
            return response.json()
        except requests.exceptions.RequestException as e:
            return {"error": True, "message": str(e)}
        except json.JSONDecodeError:
            return {"error": True, "message": "Invalid JSON response"}
    
    # 认证相关
    def register(self, username: str, password: str, email: str) -> Dict[str, Any]:
        data = {"username": username, "password": password, "email": email}
        return self._make_request("POST", "/api/app/register", json=data)

    def login(self, username: str, password: str) -> Dict[str, Any]:
        data = {"username": username, "password": password}
        return self._make_request("POST", "/api/app/login", json=data)

    # VIP相关
    def get_vip_status(self, username: str) -> Dict[str, Any]:
        return self._make_request("GET", f"/api/user/{username}/vip")

    def redeem_code(self, username: str, code: str) -> Dict[str, Any]:
        return self._make_request("POST", "/api/app/redeem", json={"username": username, "code": code})

    # 积分相关
    def get_points(self, username: str) -> Dict[str, Any]:
        return self._make_request("GET", f"/api/user/{username}/points")

    def checkin(self, username: str) -> Dict[str, Any]:
        return self._make_request("POST", "/api/checkin", json={"username": username})

    def consume_points(self, username: str, amount: int, reason: str) -> Dict[str, Any]:
        return self._make_request("POST", "/api/user/consume_points", json={"username": username, "amount": amount, "reason": reason})

    # 任务相关
    def get_tasks(self, username: str) -> Dict[str, Any]:
        return self._make_request("GET", f"/api/tasks/{username}")

    def complete_task(self, username: str, task_id: str) -> Dict[str, Any]:
        return self._make_request("POST", "/api/tasks/complete", json={"username": username, "task_id": task_id})

    def claim_task(self, username: str, task_id: str) -> Dict[str, Any]:
        return self._make_request("POST", "/api/tasks/claim", json={"username": username, "task_id": task_id})
    
    # 聊天相关
    def chat_completion(
        self, 
        api_key: str, 
        base_url: str, 
        model: str, 
        messages: List[Dict[str, str]], 
        stream: bool = False
    ) -> Union[Dict[str, Any], Generator[Dict[str, Any], None, None]]:
        """AI聊天完成
        
        当stream=True时返回生成器，否则返回字典
        """
        url = f"{base_url.rstrip('/')}/v1/chat/completions"
        headers = {
            "Content-Type": "application/json",
            "Authorization": f"Bearer {api_key}"
        }
        data = {
            "model": model,
            "messages": messages,
            "stream": stream
        }
        
        try:
            if stream:
                return self._stream_chat_completion(url, headers, data)
            else:
                response = requests.post(url, headers=headers, json=data, timeout=60)
                response.raise_for_status()
                return response.json()
        except requests.exceptions.RequestException as e:
            return {"error": True, "message": str(e)}
    
    def _stream_chat_completion(
        self, 
        url: str, 
        headers: Dict[str, str], 
        data: Dict[str, Any]
    ) -> Generator[Dict[str, Any], None, None]:
        """流式聊天完成的生成器"""
        try:
            response = requests.post(url, headers=headers, json=data, stream=True, timeout=60)
            response.raise_for_status()
            
            for line in response.iter_lines():
                if line:
                    line = line.decode("utf-8")
                    if line.startswith("data: "):
                        line = line[6:]
                    if line.strip() == "[DONE]":
                        break
                    try:
                        chunk = json.loads(line)
                        yield chunk
                    except json.JSONDecodeError:
                        continue
        except requests.exceptions.RequestException as e:
            yield {"error": True, "message": str(e)}
    
    # 同步相关
    def upload_messages(self, user_id: str, messages: List[Dict[str, Any]], secret_key: str) -> Dict[str, Any]:
        return self._make_request("POST", "/api/sync/upload", json={"user_id": user_id, "messages": messages})

    def download_messages(self, user_id: str, secret_key: str) -> Dict[str, Any]:
        return self._make_request("GET", f"/api/sync/download/{user_id}")

    # 充值相关
    def get_recharge_url(self, username: str) -> Dict[str, Any]:
        return self._make_request("GET", "/api/recharge/url", params={"username": username})

    # 表情包相关
    def get_sticker(self, emotion: str) -> Dict[str, Any]:
        return self._make_request("GET", "/sticker_api.php", params={"emotion": emotion})
    
    def close(self):
        """关闭会话"""
        self.session.close()
    
    def __enter__(self):
        return self
    
    def __exit__(self, exc_type, exc_val, exc_tb):
        self.close()