package com.app.reports

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.javatime.datetime

/**
 * Reports - Exposed 表定义与请求/响应 DTO
 *
 * 说明：
 * - reports 表用于保存用户针对帖子/评论的举报记录（非 moderation_logs）。
 * - 每条举报在写入后会被送入 ModerationPipeline 进行文本审核，审核结果会写入 moderation_logs 表，
 *   并且可以在 UI/管理端依据 moderation_logs 与 reports 表进行联合判断。
 *
 * 作者：注释标准化（保留原始实现描述）
 */
/**
 * Reports - 举报记录表定义
 *
 * 说明：
 * - 该对象使用 Exposed 的 LongIdTable 定义 `reports` 表的列与约束。
 * - 字段语义：
 *   - reporterId: 可选的举报人用户 ID（在匿名举报或来自外部系统时可为空）。
 *   - targetType: 举报目标类型（例如 "POST" 或 "COMMENT"）。
 *   - targetId: 被举报的目标 ID（与 targetType 联合识别目标）。
 *   - reason: 举报原因文本，供审核引擎与人工核查使用。
 *   - status: 当前处理状态（默认 "pending"，后续可变为 "reviewed"/"rejected"/"actioned" 等）。
 *   - createdAt: 创建时间（数据库的时间戳）。
 *
 * 设计要点：
 * - 插入举报记录是一个同步写入数据库的操作，随后会以 best-effort 方式触发审核管道；审核结果写入独立的 moderation_logs 表。
 * - 表结构与字段应保持向后兼容，新增字段需谨慎处理迁移。
 *
 * 作者：注释标准化（保留原始实现描述）
 */
object Reports : LongIdTable("reports") {
    val reporterId = long("reporter_id").nullable()
    val targetType = varchar("target_type", 32) // e.g., POST or COMMENT
    val targetId = long("target_id")
    val reason = text("reason")
    val status = varchar("status", 32).default("pending")
    val createdAt = datetime("created_at")
}

/**
 * ReportRequest - 提交举报的请求 DTO
 *
 * @property targetType 举报目标类型（不可为空），例如 "POST" 或 "COMMENT"
 * @property targetId 举报目标的数值 ID（不可为空）
 * @property reason 举报原因文本（不可为空，建议长度限制以防止滥用）
 * @property reporterId 可选的举报人 ID（若请求端已做身份认证则提供，一般在路由层从 JWT 中提取并填入）
 *
 * 示例：
 * {
 *   "targetType": "POST",
 *   "targetId": 123,
 *   "reason": "包含不当内容",
 *   "reporterId": 42
 * }
 */
@Serializable
data class ReportRequest(
    val targetType: String,
    val targetId: Long,
    val reason: String,
    val reporterId: Long? = null
)

/**
 * ReportResponse - 提交举报后的响应 DTO（最小化）
 *
 * @property id 报表记录的数据库 ID
 * @property status 初始为 "pending"，表示举报已收到并等待审核
 */
@Serializable
data class ReportResponse(
    val id: Long,
    val status: String
)
