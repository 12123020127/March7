package com.app.plugins

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.util.pipeline.*

/**
 * 模块：基础安全过滤（Security.kt）
 *
 * 说明：
 * - 提供简单的 Header 检查（示例：X-Api-Key），用于开发/测试环境的轻量访问控制。
 * - 默认绕过 /health 健康检查以便监控系统访问。
 *
 * 设计准则：
 * - 此插件仅用于基础过滤，生产环境请使用成熟的身份认证与授权中间件（例如 JWT/ACL）。
 * - 若迁移到 JWT 认证，应在此处移除基于 Header 的检查并改由认证插件负责校验 Principal。
 *
 * 作者：注释标准化（如需保留原作者，请替换此行）
 */

/*
 * configureSecurity - 应用级 Header 过滤
 * 用途：检查请求是否包含必要的头（如 X-Api-Key），若缺失则返回 401
 */
fun Application.configureSecurity() {
    intercept(ApplicationCallPipeline.Features) {
        val path = call.request.path()
        // 允许健康检查无需认证
        if (path != "/health") {
            val apiKey = call.request.headers["X-Api-Key"]
            if (apiKey.isNullOrBlank()) {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Missing X-Api-Key header"))
                finish()
            }
        }
    }
}
