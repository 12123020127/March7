"""
modelproxy 服务（Mock 模型代理）

用途：演示一个最小的模型代理接口 /completions，用于本地测试前端或上游组件如何调用模型服务。
请求体格式：{ "prompt": "..." }
响应示例：{ "message": "Mock: Hello <prompt>" }

注意：该实现为占位示例，真实环境应替换为实际模型推理、远程 API 调用或内部推理服务，并加入鉴权、限流与审计。

运行示例（本地运行后）：
curl -X POST http://127.0.0.1:8000/completions -H "Content-Type: application/json" -d '{"prompt":"hello"}'
"""

from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI()

class CompletionRequest(BaseModel):
    prompt: str

@app.post("/completions")
async def completions(req: CompletionRequest):
    """
    Mock model proxy endpoint.

    用途：接收 {"prompt": "..."} 并返回 JSON {"message": "Mock: Hello + prompt"}。
    这个服务是一个占位模型代理，真实部署时应接入真实模型推理或第三方 API。
    """
    return {"message": f"Mock: Hello {req.prompt}"}
