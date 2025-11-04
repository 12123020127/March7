package com.app.moderation

import com.app.chat.ModelClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.slf4j.LoggerFactory

/**
 * 模块：LLM 审核引擎（LLMModerationEngine.kt）
 *
 * 说明：
 * - 通过注入的 `ModelClient` 调用远程大模型（LLM）进行文本审核。期望模型返回可解析的结构（例如包含 `allowed` 与 `confidence` 字段的 JSON）。
 * - 在模型调用失败或返回不可解析结果时，采用安全回退策略（允许但降低置信度），并在日志中记录错误原因。
 *
 * 实现细节与注意：
 * - 本实现为兼容现有同步接口，使用 `runBlocking` 包裹对 suspend 的 `ModelClient` 调用，并在 `Dispatchers.IO` 中运行且受 `withTimeout` 保护以防阻塞。
 * - 长期改进建议：将 ModerationEngine.moderate 改为 suspend，以实现端到端的非阻塞审核流水线。
 *
 * 性能与安全：
 * - 请为 modelClient 的调用设置合理超时与重试策略，并在生产环境评估成本与隐私影响（将用户文本发给外部模型时需合规审查）。
 *
 * 作者：注释标准化（保留原始实现描述）
 */
class LLMModerationEngine(
    private val modelClient: ModelClient,
    private val promptTemplate: String = "Moderate the following text and answer with JSON {\"allowed\": true/false, \"confidence\":0.0}: {text}",
    private val timeoutMs: Long = 3000L
) : ModerationEngine {
    private val logger = LoggerFactory.getLogger(LLMModerationEngine::class.java)

    override fun moderate(text: String): ModerationResult {
        if (text.isBlank()) return ModerationResult(true, null, 1.0)

        val prompt = promptTemplate.replace("{text}", text)

        return try {
            // 在单独的 IO 线程中调用，并设置超时保护，避免长时间阻塞调用线程
            val resp = runBlocking {
                withContext(Dispatchers.IO) {
                    withTimeout(timeoutMs) { modelClient.queryModel(prompt) }
                }
            }

            // 解析模型返回文本，寻找 allowed 与 confidence 字段
            val allowed = "\"allowed\"\\s*:\\s*true".toRegex(RegexOption.IGNORE_CASE).containsMatchIn(resp)
            val confMatch = "\"confidence\"\\s*:\\s*([0-9]*\\.?[0-9]+)".toRegex().find(resp)
            val confidence = confMatch?.groups?.get(1)?.value?.toDoubleOrNull() ?: 0.5
            val reason = if (allowed) null else "LLM: model advised block"
            ModerationResult(allowed, reason, confidence.coerceIn(0.0, 1.0))
        } catch (e: Exception) {
            logger.warn("LLM moderation failed: ${e.message}")
            // 出错或超时时采取保守回退（允许，但置信度较低，并记录原因）
            ModerationResult(true, "LLM error: ${e.message}", 0.4)
        }
    }
}
