package com.app.moderation

/**
 * 模块：审核引擎接口（ModerationEngine.kt）
 *
 * 说明：
 * - 定义审核引擎的最小接口契约：`moderate(text)`，返回 `ModerationResult`。
 * - 现有实现包括基于关键词的 `KeywordModerationEngine`、简单 ML 规则 `SimpleMLModerationEngine`，以及基于远程 LLM 的 `LLMModerationEngine`。
 *
 * 设计准则：
 * - 接口目前为同步方法以兼容现有调用；长期建议将其演进为 `suspend fun moderate(text: String): ModerationResult` 以支持异步/远程模型调用。
 * - 实现应尽量保证在异常情况下返回一个明确的 `ModerationResult`（优先选择安全回退策略，例如允许但降低置信度），并负责记录内部错误。
 *
 * 作者：注释标准化（保留原始实现描述）
 */
interface ModerationEngine {
    fun moderate(text: String): ModerationResult
}

/**
 * ModerationResult - 审核结果封装
 * - allowed: 是否允许通过（true 表示允许）
 * - reason: 若被拒绝或产生异常，可填入简要原因
 * - confidence: 与安全度语义一致，值域 [0.0, 1.0]，越接近 1.0 表示越安全
 */
data class ModerationResult(val allowed: Boolean, val reason: String? = null, val confidence: Double = 1.0)
