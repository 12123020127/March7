package com.app.comments

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.javatime.datetime

/**
 * 模块：Comments（评论）
 *
 * 说明：定义 `Comments` 表与评论相关的 DTO。业务逻辑位于 `CommentsService`。
 *
 * 结构要点：
 *  - authorId: 评论作者（可为空或用户 id）
 *  - postId: 所属帖子 id
 *  - parentId: 可选的父评论 id（用于回复树形结构）
 *  - content: 评论文本
 *  - createdAt: 创建时间
 *
 * 使用示例：
 *  val req = CreateCommentRequest(authorId = 1, parentId = null, content = "你好")
 *
 * 注意事项：
 *  - DTO 使用 kotlinx.serialization 注解，适配 Ktor 的序列化插件。
 */

object Comments : LongIdTable("comments") {
    val authorId = long("author_id").nullable()
    val postId = long("post_id")
    val parentId = long("parent_id").nullable()
    val content = text("content")
    val createdAt = datetime("created_at")
}

@Serializable
data class CreateCommentRequest(val authorId: Long? = null, val content: String, val parentId: Long? = null)

@Serializable
data class CommentResponse(
    val id: Long,
    val authorId: Long? = null,
    val postId: Long,
    val parentId: Long? = null,
    val content: String,
    val createdAt: String
)
