package com.app.posts

/**
 * 模块：帖子路由（PostsRoutes.kt）
 *
 * 说明：
 * - 导出与帖子相关的 HTTP API（创建、点赞等），以 Route 扩展函数形式实现，便于在应用启动时统一注册。
 * - 路由层的主要职责是：接收请求、进行最小的参数校验、调用 service，并将 service 的 Result 转为 HTTP 响应。
 *
 * 已包含端点示例：
 * - POST /api/posts                 -> 创建帖子（请求体：CreatePostRequest）
 * - POST /api/posts/{id}/like       -> 点赞指定帖子（请求体：LikeRequest）
 *
 * 安全建议：
 * - 当前部分实现仍依赖请求体中传入的 userId（历史遗留），建议迁移为 JWT Principal 并在路由中从 Principal 中读取用户 ID。
 *
 * 作者：注释标准化（如需保留原作者，请替换此行）
 */

import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import io.ktor.server.routing.post
import io.ktor.server.routing.get
import io.ktor.server.routing.delete
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
fun Route.postsRoutes(service: PostsService) {
    route("/api/posts") {
        post {
            val req = call.receive<CreatePostRequest>()
            val r = service.createPost(req)
            if (r.isSuccess) {
                call.respond(mapOf("postId" to r.getOrNull()))
            } else {
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to r.exceptionOrNull()?.message))
            }
        }

        post("/{id}/like") {
            val idParam = call.parameters["id"]
            if (idParam == null) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "missing_post_id"))
                return@post
            }
            val postId = idParam.toLongOrNull()
            if (postId == null) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "invalid_post_id"))
                return@post
            }
            val req = call.receive<LikeRequest>()
            val r = service.likePost(req.userId, postId)
            if (r.isSuccess) {
                call.respond(LikeResponse(postId, req.userId, true))
            } else {
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to r.exceptionOrNull()?.message))
            }
        }
    }
}
