"""
moderation 服务（Mock 实现）

用途：提供一个简单的 /moderate HTTP POST 接口，用于演示和本地测试审核流程。
请求体格式：{ "text": "..." }
响应格式：{ "allowed": bool, "confidence": float, "reason": str|None, "engine": str }

注意：这是一个占位实现（基于字符串匹配），生产环境应替换为真正的审核引擎或代理到远程审核服务。

运行示例（本地运行后）：
curl -X POST http://127.0.0.1:8000/moderate -H "Content-Type: application/json" -d '{"text":"hello"}'
"""

from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI()

class ModerateRequest(BaseModel):
    text: str

@app.post('/moderate')
async def moderate(req: ModerateRequest):
    """
    Mock moderation endpoint.
    如果文本包含 "offensive" 字样，返回不通过并带置信度；否则允许。
    """
    txt = req.text.lower()
    if 'offensive' in txt:
        return {"allowed": False, "confidence": 0.95, "reason": "offensive word", "engine": "transformer"}
    return {"allowed": True, "confidence": 0.99, "reason": None, "engine": "transformer"}
