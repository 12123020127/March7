package com.app.chat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * HttpModelClient - 一个轻量的 HTTP 模型客户端实现（用于与本地或代理的模型服务交互）
 *
 * 说明：
 * - 本实现向给定的 baseUrl 的 /completions 端点发送一个简单的 POST 请求，body 为 {"prompt":"..."}。
 * - 返回值为服务端响应中的 message 字段的文本（若无法解析，则返回整个响应体）。
 *
 * 限制与注意事项：
 * - 示例实现，仅用于演示或本地测试，未实现：连接超时/读取超时配置、重试、熔断、并发连接池、TLS 证书校验策略、流式响应或分块传输解析。
 * - 在生产中建议使用成熟的 HTTP 客户端（例如 OkHttp、Ktor 客户端）来替代该直接使用 HttpURLConnection 的实现，以便获得更好的性能与可配置性。
 *
 * 构造参数：
 * @param baseUrl 模型服务或代理的基础 URL（例如 "http://127.0.0.1:8000"）
 *
 * 使用示例：
 * val c = HttpModelClient("http://127.0.0.1:8000")
 * val text = c.queryModel("Tell a joke")
 */
class HttpModelClient(private val baseUrl: String = "http://127.0.0.1:8000") : ModelClient {
    /**
     * 发送 POST 请求到 {baseUrl}/completions 并返回模型响应文本。
     *
     * 行为：
     * - 在 IO 协程上下文中执行网络请求（使用 Dispatchers.IO）。
     * - 将 prompt 做最小的转义后包装为 JSON，并写入请求体。
     * - 若响应包含 JSON 字段 "message"，返回其值，否则返回完整响应体文本。
     *
     * 错误处理：
     * - 本方法在遇到网络或协议异常时会抛出异常，调用方应在上层进行捕获与重试/降级处理。
     */
    override suspend fun queryModel(prompt: String): String = withContext(Dispatchers.IO) {
        val url = URL("$baseUrl/completions")
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            val safePrompt = prompt.replace("\"", "\\\"")
            val body = "{\"prompt\": \"$safePrompt\"}"
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            BufferedReader(InputStreamReader(stream)).use { br ->
                val resp = br.readText()
                // 期望 JSON: {"message": "..."}
                val match = """"message"\s*:\s*"(.*)"""".toRegex()
                val found = match.find(resp)
                return@withContext (found?.groups?.get(1)?.value ?: resp)
            }
        } finally {
            conn.disconnect()
        }
    }
}
