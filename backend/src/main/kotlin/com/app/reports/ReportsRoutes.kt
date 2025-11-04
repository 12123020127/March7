package com.app.reports

import io.ktor.server.routing.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import com.app.moderation.ModerationPipeline

/**
 * 注册举报相关路由
 *
 * 路由说明：
 * - POST /api/report
 *   - 用途：提交针对帖子或评论的举报。
 *   - 请求体：JSON 序列化的 [ReportRequest]
 *   - 响应：成功时返回 [ReportResponse]；失败时返回包含 "error" 的 JSON 对象。
 *
 * 安全与扩展：
 * - 生产环境应在路由层做身份验证（例如 JWT），并将认证后的 userId 注入到 [ReportRequest.reporterId]。
 * - 当前实现为了模块独立性允许请求体中包含可选的 reporterId，但调用方应避免信任客户端传入的用户 ID。
 *
 * 示例：
 * Request:
 * {
 *   "targetType": "POST",
 *   "targetId": 123,
 *   "reason": "包含不当内容",
 *   "reporterId": 42
 * }
 *
 * 错误处理：本路由将直接把 service 层的错误映射为简单的 JSON 错误信息；若需更丰富的 HTTP 状态码或错误结构，可在此扩展。
 *
 * 作者：注释标准化（保留原始实现描述）
 */
fun Route.reportsRoutes(pipeline: ModerationPipeline) {
    val service = ReportsService(pipeline)

    post("/api/report") {
        val req = call.receive<ReportRequest>()
        when (val res = service.submitReport(req)) {
            is ReportsService.OperationResult.Ok -> call.respond(res.report)
            is ReportsService.OperationResult.Err -> call.respond(mapOf("error" to res.message))
        }
    }
}
