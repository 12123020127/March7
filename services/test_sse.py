"""
简单的 SSE/流式测试客户端脚本（用于本地 smoke 测试）

用途：向本地运行的聊天/模型接口发送一个样例 POST 请求并打印返回的流式响应（逐行输出），便于手动验证服务的 SSE/流式行为。

用法示例：
1. 启动服务（例如本地服务器监听 8080）。
2. 运行：python services/test_sse.py

注意：该脚本使用内置 http.client 进行演示，适合快速手工测试，生产或自动化测试请使用 requests 或 aiohttp 等更健壮的库并加入超时与重试策略。
"""

import http.client
import json
import sys

conn = http.client.HTTPConnection('127.0.0.1', 8080, timeout=30)
body = json.dumps({"prompt":"hello from test"})
conn.putrequest("POST", "/chat/completions")
conn.putheader("Content-Type","application/json")
conn.putheader("Content-Length", str(len(body)))
conn.endheaders()
conn.send(body.encode('utf-8'))
resp = conn.getresponse()
print('Status:', resp.status, resp.reason)
if resp.status != 200:
    print(resp.read().decode())
    sys.exit(1)
# read lines as they come
while True:
    line = resp.readline()
    if not line:
        break
    print(line.decode().rstrip())

print('Done')
