package com.app.moderation

/**
 * 模块：审核管道（ModerationPipeline.kt）
 *
 * 说明：
 * - 将多个 `ModerationEngine` 串联组成一个审核流程，按顺序执行并在第一个拒绝（allowed==false）时短路返回。
 * - 对每次审核尝试以 best-effort 的方式将结果写入 `moderation_logs` 表；写入失败仅记录警告，不影响主流程返回。
 *
 * 设计要点：
 * - ModerationPipeline 保持同步接口以便与现有代码兼容；长期建议将 ModerationEngine.moderate 迁移为 suspend，以支持非阻塞调用。
 * - 日志持久化采用独立事务，若需强一致性可引入批量事务或外部队列保证最终一致性。
 *
 * 作者：注释标准化（保留原始实现描述）
 */

import com.app.database.DatabaseFactory
import org.jetbrains.exposed.sql.insert
import java.time.LocalDateTime
import org.slf4j.LoggerFactory
class ModerationPipeline(private val engines: List<ModerationEngine>) {
    private val logger = LoggerFactory.getLogger(ModerationPipeline::class.java)

    fun check(text: String, userId: Long? = null): ModerationResult {
        for (e in engines) {
            val res = try {
                e.moderate(text)
            } catch (t: Throwable) {
                logger.warn("Moderation engine ${e::class.simpleName} failed: ${t.message}")
                // 失败时视为允许但降低置信度
                ModerationResult(true, "engine error: ${t.message}", 0.4)
            }

            // 尝试写入日志表（若可用）
            try {
                DatabaseFactory.dbQuery {
                    ModerationLogs.insert { row ->
                        row[ModerationLogs.userId] = userId
                        row[ModerationLogs.text] = text
                        row[ModerationLogs.engine] = e::class.simpleName ?: "unknown"
                        row[ModerationLogs.allowed] = res.allowed
                        row[ModerationLogs.reason] = res.reason
                        row[ModerationLogs.confidence] = res.confidence
                            row[ModerationLogs.createdAt] = LocalDateTime.now()
                    }
                }
            } catch (t: Throwable) {
                // 不要阻塞主流程，记录并继续
                logger.warn("Failed to persist moderation log: ${t.message}")
            }

            if (!res.allowed) return res
        }
        return ModerationResult(true, null, 1.0)
    }
}

