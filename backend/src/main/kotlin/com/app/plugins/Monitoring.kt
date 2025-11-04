package com.app.plugins

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.application.*
import io.ktor.server.plugins.callloging.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.time.Instant

/**
 * 模块：监控与异常处理插件（Monitoring.kt）
 *
 * 说明：
 * - 安装 CallLogging 与 StatusPages 插件，实现结构化日志与统一的异常返回（JSON ErrorResponse）。
 * - 此处提供的 ErrorResponse 用于在发生未捕获异常时向客户端返回简洁且可机器解析的错误信息。
 *
 * 设计准则：
 * - 日志记录应保留完整异常堆栈供运维排查；对外响应应尽量不泄露内部实现细节。
 * - 若需要将日志以 JSON 形式输出到文件/外部系统，请在 logback/日志收集层做结构化配置，而非在此处硬编码。
 *
 * 注意：
 * - 本模块依赖 kotlinx.serialization 的 Json 序列化器来序列化错误对象。
 *
 * 作者：注释标准化（如需保留原作者，请替换此行）
 */

@Serializable
data class ErrorResponse(val timestamp: String, val path: String, val message: String, val status: Int)

/**
 * configureMonitoring - 安装日志与全局异常处理
 * 用途：为应用启用 CallLogging 并在发生未捕获异常时返回 JSON 错误信息
 */
fun Application.configureMonitoring() {
    val logger = LoggerFactory.getLogger("Monitoring")

    install(CallLogging)

    install(StatusPages) {
        exception<Throwable> { call, cause ->
            val resp = ErrorResponse(Instant.now().toString(), call.request.path(), cause.message ?: "Internal error", HttpStatusCode.InternalServerError.value)
            // 记录结构化错误（logger 会输出到 logback，若需 JSON 结构化输出可在 logback 配置中调整）
            logger.error("Unhandled error: ${'$'}resp", cause)
            val json = Json.encodeToString(ErrorResponse.serializer(), resp)
            call.respondText(json, ContentType.Application.Json, HttpStatusCode.InternalServerError)
        }
    }
}
