package com.app.comments

import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import io.ktor.server.routing.post
import io.ktor.server.routing.get
import io.ktor.server.routing.delete
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.http.HttpStatusCode

/**
 * 模块：Comments 路由
 *
 * 说明：定义评论相关 REST 接口，供前端或其他服务调用。
 *
 * 已包含端点：
 *  - POST /api/posts/{id}/comments    -> 创建评论（请求体：CreateCommentRequest）
 *  - GET  /api/posts/{id}/comments    -> 查询帖子的评论列表
 *  - DELETE /api/comments/{id}        -> 删除评论（请求体示例：{"userId": 123}）
 *
 * 认证：建议将 userId 获取从请求体迁移为 JWT Principal，以提高安全性。
 */
fun Route.commentsRoutes(service: CommentsService) {
     route("/api/posts") {
        post("/{id}/comments") {
            val idParam = call.parameters["id"] ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "missing_post_id"))
                return@post
            }
            val postId = idParam.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "invalid_post_id"))
                return@post
            }
            val req = call.receive<CreateCommentRequest>()
            val r = service.createComment(postId, req)
            if (r.isSuccess) {
                call.respond(mapOf("commentId" to r.getOrNull()))
            } else {
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to r.exceptionOrNull()?.message))
            }
        }

        get("/{id}/comments") {
            val idParam = call.parameters["id"] ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "missing_post_id"))
                return@get
            }
            val postId = idParam.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "invalid_post_id"))
                return@get
            }
            val r = service.listCommentsByPost(postId)
            if (r.isSuccess) {
                call.respond(r.getOrNull() ?: emptyList<CommentResponse>())
            } else {
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to r.exceptionOrNull()?.message))
            }
        }
    }

    delete("/api/comments/{id}") {
        val idParam = call.parameters["id"] ?: run {
            call.respond(HttpStatusCode.BadRequest, mapOf("error" to "missing_comment_id"))
            return@delete
        }
        val commentId = idParam.toLongOrNull() ?: run {
            call.respond(HttpStatusCode.BadRequest, mapOf("error" to "invalid_comment_id"))
            return@delete
        }
        val body = call.receive<DeleteCommentRequest>()
        val r = service.deleteComment(body.userId, commentId)
        if (r.isSuccess) {
            call.respond(mapOf("deleted" to r.getOrNull()))
        } else {
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to r.exceptionOrNull()?.message))
        }
    }
}

@kotlinx.serialization.Serializable
data class DeleteCommentRequest(val userId: Long)
