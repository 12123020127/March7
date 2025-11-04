package com.app.auth

import com.app.auth.model.AuthResponse
import com.app.auth.model.LoginRequest
import com.app.auth.model.RegisterRequest
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import io.ktor.server.routing.post

/**
 * 模块：认证路由（AuthRoutes.kt）
 *
 * 说明：
 * - 暴露 /auth 下的认证相关 HTTP 接口，包括注册、登录与刷新令牌。
 * - 路由层负责最小的参数校验与输入转换，实际业务由 `AuthService` 提供。
 *
 * 端点示例：
 * - POST /auth/register  { username, email, password } -> { userId }
 * - POST /auth/login     { username, password } -> { accessToken, userId }
 * - POST /auth/refresh   { token } -> { accessToken }
 *
 * 注意：
 * - 目前 refresh 接口示例简化了校验流程，生产环境应严格验证签名、过期与重放攻击防护。
 */
fun Route.authRoutes(authService: AuthService) {
    route("/auth") {
        post("/register") {
            val req = call.receive<RegisterRequest>()
            val userId = authService.register(req.username, req.email, req.password)
            if (userId != null) {
                call.respond(mapOf("userId" to userId))
            } else {
                call.respond(mapOf("error" to "registration_failed"))
            }
        }

        post("/login") {
            val req = call.receive<LoginRequest>()
            val uid = authService.verifyCredentials(req.username, req.password)
            if (uid != null) {
                val token = authService.login(uid)
                call.respond(AuthResponse(token, null, uid))
            } else {
                call.respond(mapOf("error" to "invalid_credentials"))
            }
        }

        post("/refresh") {
            // 简化实现：客户端应提供旧 token，服务解析并发放新 token
            // 注意：生产环境必须验证签名与过期时间，这里仅做演示
            val body = call.receive<Map<String, String>>()
            val old = body["token"]
            if (old == null) {
                call.respond(mapOf("error" to "missing_token"))
                return@post
            }
            try {
                val decoded = com.auth0.jwt.JWT.decode(old)
                val uid = decoded.getClaim("userId").asInt()
                val newToken = authService.login(uid)
                call.respond(mapOf("accessToken" to newToken))
            } catch (e: Exception) {
                call.respond(mapOf("error" to "invalid_token"))
            }
        }
    }
}
