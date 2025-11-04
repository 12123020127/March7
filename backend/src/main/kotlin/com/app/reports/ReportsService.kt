package com.app.reports

import com.app.database.DatabaseFactory
import com.app.moderation.ModerationPipeline
import org.jetbrains.exposed.sql.insert
import java.time.LocalDateTime
import org.slf4j.LoggerFactory

/**
 * ReportsService - 负责处理举报写入与触发审核
 *
 * 设计契约：
 * - 输入：ReportRequest
 * - 输出：OperationResult 包装的 ReportResponse 或错误信息
 * - 行为：持久化 reports 表（同步），随后调用 ModerationPipeline.check 对 reason 做审核并将结果写入 moderation_logs（由 pipeline 负责）。
 *
 * 作者：注释标准化（保留原始实现描述）
 */
/**
 * ReportsService - 举报处理服务
 *
 * 职责：
 * - 验证并持久化来自客户端的举报请求（写入 `reports` 表）。
 * - 触发 ModerationPipeline 进行举报文本（reason）的审核。
 * - 返回最小化的响应或错误信息，调用方负责将结果转换为 HTTP 响应。
 *
 * 设计契约：
 * - 输入：一个已反序列化且基本校验（如非空）通过的 [ReportRequest]。
 * - 输出：封装在 [OperationResult] 中的 [ReportResponse]（成功）或错误信息（失败）。
 * - 幂等性：本方法非幂等（每次调用会插入一条新记录）。
 * - 错误处理：DB 写入失败会返回 Err；审核触发为 best-effort（不会影响主流程成功返回）。
 *
 * 并发与事务：使用 DatabaseFactory.dbQuery 封装事务与线程切换；审计日志由 pipeline 在独立事务中写入 moderation_logs。
 *
 * 注意事项：
 * - 为避免阻塞主线程，若举报量较大可将审核触发改为异步队列（如 Kafka/Redis Stream），目前采用 best-effort 同步触发以保证简单性。
 * - 业务上建议在路由层从认证信息中提取 reporterId 并注入 request，而不是完全信任客户端传入值。
 *
 * 作者：注释标准化（保留原始实现描述）
 */
class ReportsService(private val pipeline: ModerationPipeline) {
    private val logger = LoggerFactory.getLogger(ReportsService::class.java)

    /**
     * OperationResult - 表示 submitReport 的可能返回结果
     */
    sealed interface OperationResult {
        /** 成功：包含持久化后的简化报告响应 */
        data class Ok(val report: ReportResponse) : OperationResult

        /** 失败：包含错误消息（对调用者友好的短文本） */
        data class Err(val message: String) : OperationResult
    }

    /**
     * 提交举报并触发审核。
     *
     * 行为细节：
     * 1. 基本校验：检查 reason 与 targetType 非空。
     * 2. 将举报记录写入数据库（同步），初始 status 设置为 "pending"。
     * 3. best-effort 触发 [ModerationPipeline.check] 对 reason 进行审核；若审核出错仅记录日志，不影响主流程返回。
     *
     * @param req 要提交的举报请求，必须包含 targetType/targetId/reason
     * @return [OperationResult.Ok] 包含 [ReportResponse]（id 与初始 status），或 [OperationResult.Err] 包含错误说明
     *
     * 错误模式：
     * - 若 req.reason 或 req.targetType 为空，立即返回 Err（不触发 DB 写入或审核）。
     * - 若 DB 写入失败，返回 Err 并在日志中记录详情。
     */
    fun submitReport(req: ReportRequest): OperationResult {
        if (req.reason.isBlank()) return OperationResult.Err("reason empty")
        if (req.targetType.isBlank()) return OperationResult.Err("targetType required")

        return try {
            val id = DatabaseFactory.dbQuery {
                Reports.insert { row ->
                    row[Reports.reporterId] = req.reporterId
                    row[Reports.targetType] = req.targetType
                    row[Reports.targetId] = req.targetId
                    row[Reports.reason] = req.reason
                    row[Reports.status] = "pending"
                    row[Reports.createdAt] = LocalDateTime.now()
                } get Reports.id
            }

            // 触发审核（best-effort）；管道内部会把审核日志写入 moderation_logs
            try {
                pipeline.check(req.reason, req.reporterId)
            } catch (t: Throwable) {
                logger.warn("Moderation pipeline failed while handling report id=$id: ${t.message}")
            }

            OperationResult.Ok(ReportResponse(id.value, "pending"))
        } catch (t: Throwable) {
            logger.warn("Failed to persist report: ${t.message}")
            OperationResult.Err("db error: ${t.message}")
        }
    }
}
