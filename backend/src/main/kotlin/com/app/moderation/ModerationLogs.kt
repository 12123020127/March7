package com.app.moderation

import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.javatime.datetime

/**
 * Exposed 表定义：moderation_logs
 * 字段：id, user_id (nullable), text, engine, allowed, reason, confidence, created_at
 *
 * 说明与建议：
 * - 该表记录每次引擎执行的审计结果，用于事后分析、人工复查与统计。
 * - 生产环境可能需要对该表设置保留策略（例如定期归档/删除旧数据）以避免不断增长。
 * - confidence 字段语义为“安全度”，越接近 1.0 表示越安全（与 ModerationResult 的定义一致）。
 *
 * 作者：注释标准化（保留原始实现描述）
 */
object ModerationLogs : LongIdTable("moderation_logs") {
    // id 由 LongIdTable 提供（列名为 id）
    val userId = long("user_id").nullable()
    val text = text("text")
    val engine = varchar("engine", length = 128)
    val allowed = bool("allowed")
    val reason = varchar("reason", length = 512).nullable()
    val confidence = double("confidence").default(1.0)
    val createdAt = datetime("created_at")
}
