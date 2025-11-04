package com.app.chat

import io.ktor.http.ContentType
import io.ktor.server.application.*
import io.ktor.server.response.*
// no extra writer imports needed; respondTextWriter provides a Writer
import kotlinx.coroutines.delay
import io.ktor.http.HttpStatusCode
import org.slf4j.LoggerFactory
import com.app.moderation.ModerationPipeline
import com.app.moderation.ModerationResult
import java.time.Duration
import java.time.Instant

/**
 * ChatService - 处理聊天/补全相关的业务逻辑
 *
 * 责任范围：
 * - 对用户提供的 prompt 执行必要的安全检查（通过 ModerationPipeline）。
 * - 使用注入的 [ModelClient] 获取模型生成文本（支持为 null 的降级行为）。
 * - 将生成内容按 SSE（text/event-stream）协议流式推送给 HTTP 客户端。
 *
 * 设计契约：
 * - 构造参数：
 *   - modelClient: 可选的模型客户端；若为 null，服务将返回示例/Mock 响应，便于测试或在模型不可用时降级。
 *   - moderation: 可选的审核管道；若为 null，将跳过审核步骤（生产环境应确保注入非空审核实现）。
 *
 * 注意事项：
 * - 本服务的 streamCompletions 方法为 suspend 并在底层使用 IO 与协程进行阻塞/挂起操作，调用方应在 Ktor 路由中以协程方式调用。
 * - 若需处理大规模并发或改进延迟/吞吐，可考虑把模型调用与审核拆分为异步流水线或引入队列以解耦。
 *
 * 作者：注释标准化（A 模式）
 */
class ChatService(private val modelClient: ModelClient?, private val moderation: ModerationPipeline?) {
    private val logger = LoggerFactory.getLogger("ChatService")

    /**
     * 基于给定的 prompt 进行审核并以 SSE 流式发送模型生成的多条 message 事件。
     *
     * 行为细节：
     * 1. 在发送之前使用 [moderation.check] 对 prompt 进行审查；若返回不允许（allowed=false），以 403 拒绝并返回包含 reason 的 JSON。
     * 2. 使用 [modelClient.queryModel] 获取模型响应；若 modelClient 为 null，则使用一个本地 Mock 响应进行降级。
     * 3. 将响应按逻辑分片（示例中分为 3 段），按 SSE 协议发送多条 event: message 数据，最后发送 event: done。
     *
     * @param call 当前的 ApplicationCall（用于写入响应头与流式输出）
     * @param prompt 要发送给模型的文本提示
     *
     * 错误模式：
     * - 若审核判定 blocked，会立即返回 403 并记录日志。
     * - 若模型调用发生异常（网络或解析错误），该异常会向上抛出或在调用方捕获；当前实现未对模型异常做复杂重试策略。
     */
    suspend fun streamCompletions(call: ApplicationCall, prompt: String) {
        val start = Instant.now()
        // 审核：在流式推送前检查 prompt（如需也可检查生成内容）
        val check = moderation?.check(prompt)
        if (check != null && !check.allowed) {
            logger.info("Moderation blocked prompt='${prompt.take(60)}' reason=${check.reason}")
            call.respond(HttpStatusCode.Forbidden, mapOf("allowed" to false, "reason" to check.reason))
            return
        }

        call.respondTextWriter(contentType = ContentType.parse("text/event-stream")) {
            try {
                // 先生成或请求模型文本
                val modelResp = modelClient?.queryModel(prompt) ?: "Mock reply for: $prompt"
                // 将响应拆分成三段（示例），每段作为一条 SSE message
                val parts = splitIntoParts(modelResp, 3)
                for (p in parts) {
                    write("event: message\n")
                    write("data: ${p.replace("\n", "\\n")}\n\n")
                    flush()
                    delay(300) // 模拟延迟
                }
                // 发送完成事件
                write("event: done\n")
                write("data: {}\n\n")
                flush()
            } finally {
                val elapsed = Duration.between(start, Instant.now()).toMillis()
                logger.info("Streamed completions for prompt='${prompt.take(40)}' in ${elapsed}ms")
            }
        }
    }

    /**
     * 将给定文本平均拆分为指定数量的片段（用于演示性的 SSE 分片发送）。
     *
     * @param text 要拆分的文本
     * @param parts 目标片段数量（小于等于1 时返回原字符串作为单片）
     * @return 包含 parts 个或更少片段的 List<String>
     */
    private fun splitIntoParts(text: String, parts: Int): List<String> {
        if (text.isEmpty() || parts <= 1) return listOf(text)
        val chunkSize = (text.length + parts - 1) / parts
        return (0 until parts).map { i ->
            val start = i * chunkSize
            val end = kotlin.math.min(text.length, (i + 1) * chunkSize)
            text.substring(start, end)
        }
    }
}
