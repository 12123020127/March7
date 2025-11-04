package com.app.moderation

/**
 * SimpleMLModerationEngine - 轻量规则/阈值模型（用于快速原型或离线规则替代）
 *
 * 行为说明：
 * - 基于构造时提供的关键字集合对输入文本进行简单打分：每匹配到一个关键字会增加固定分值（当前实现为 +0.6），
 *   最终得分会被裁剪到 [0.0, 1.0]。得分越高表示越“危险”。
 * - 决策逻辑：allowed = score <= threshold（即 score 大于阈值时被视为 blocked）。
 * - confidence 的语义：实现中将 confidence 定义为 1.0 - score，表示“安全度”；值越高越安全。
 *
 * 配置与限制：
 * - 该模型非常简单，适用于快速阻断显式关键词，但对上下文/变体不敏感；如需更准确的结果请使用 LLM 或更复杂的 ML 模型。
 *
 * 用法示例：
 *  val engine = SimpleMLModerationEngine(setOf("坏词", "敏感"), threshold = 0.5)
 *  val res = engine.moderate("包含 敏感 文本")
 *
 * 作者：注释标准化（保留原始实现描述）
 *
 * 作者：注释标准化（如需保留原作者，请替换此行）
 */
class SimpleMLModerationEngine(
    private val keywords: Set<String>,
    private val threshold: Double = 0.5
) : ModerationEngine {
    override fun moderate(text: String): ModerationResult {
        if (text.isBlank()) return ModerationResult(true, null, 1.0)

        val lowered = text.lowercase()
        // 简单得分：匹配到关键词 +0.6，每个负面词叠加，最后归一化到 [0,1]
        var score = 0.0
        for (k in keywords) {
            if (k.isNotBlank() && lowered.contains(k.lowercase())) {
                score += 0.6
            }
        }
        // 简单归一化（上限 1.0）
        if (score > 1.0) score = 1.0

        val allowed = score <= threshold
        val reason = if (!allowed) "SimpleML: matched keywords" else null
        // confidence 表示“安全度”：1.0 越高越安全，故取 1.0 - score
        val confidence = (1.0 - score).coerceIn(0.0, 1.0)
        return ModerationResult(allowed, reason, confidence)
    }
}
