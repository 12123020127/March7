package com.app.comments

/**
 * 模块：CommentsService（评论服务层）
 *
 * 说明：提供评论的创建、查询与删除接口。方法采用 `suspend` + `Result<T>` 约定，
 * 数据库访问均通过 `DatabaseFactory.dbQuery {}` 执行以避免阻塞主线程。
 *
 * 主要接口：
 *  - suspend fun createComment(postId: Long, req: CreateCommentRequest): Result<Long>
 *  - suspend fun listCommentsByPost(postId: Long): Result<List<CommentResponse>>
 *  - suspend fun deleteComment(userId: Long, commentId: Long): Result<Boolean>
 *
 * 错误处理：方法通过 runCatching 将异常包装为 Result.failure，调用方应在路由层转换为合适的 HTTP 响应。
 */

import com.app.database.DatabaseFactory
import com.app.posts.Posts
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.dao.id.EntityID
import org.slf4j.LoggerFactory
import org.jetbrains.exposed.sql.ResultRow
import java.time.LocalDateTime
class CommentsService {
    private val logger = LoggerFactory.getLogger(CommentsService::class.java)

    /**
     * Create a comment for a given postId.
     *
     * 说明：该方法为 suspend，内部在 `DatabaseFactory.dbQuery {}` 中执行数据库操作。
     * 返回：Result.success(commentId) / Result.failure(exception)。
     */
    suspend fun createComment(postId: Long, req: CreateCommentRequest): Result<Long> {
        return runCatching {
            DatabaseFactory.dbQuery {
                // verify post exists
                val postEntityId = EntityID(postId, Posts)
                val exists = Posts.select { Posts.id inList listOf(postEntityId) }.limit(1).any()
                if (!exists) throw IllegalArgumentException("post_not_found")

                val cid = Comments.insertAndGetId { r ->
                    r[Comments.authorId] = req.authorId
                    r[Comments.postId] = postId
                    r[Comments.parentId] = req.parentId
                    r[Comments.content] = req.content
                    r[Comments.createdAt] = LocalDateTime.now()
                }
                cid.value
            }
        }
    }

    /**
     * List comments for a post.
     *
     * 返回：Result.success(评论列表) 或 Result.failure。
     */
    suspend fun listCommentsByPost(postId: Long): Result<List<CommentResponse>> {
        return runCatching {
            DatabaseFactory.dbQuery {
                Comments.select { Comments.postId eq postId }
                    .map { it.toCommentResponse() }
            }
        }
    }

    /**
     * Delete a comment if owned by the given userId.
     *
     * 返回：Result.success(true) 表示删除成功；false 表示未找到或非作者。
     */
    suspend fun deleteComment(userId: Long, commentId: Long): Result<Boolean> {
        return runCatching {
            DatabaseFactory.dbQuery {
                val deleted = Comments.deleteWhere { (Comments.id eq commentId) and (Comments.authorId eq userId) }
                deleted > 0
            }
        }
    }

    private fun ResultRow.toCommentResponse(): CommentResponse {
        val id = this[Comments.id].value
        val author = this[Comments.authorId]
        val post = this[Comments.postId]
        val parent = this[Comments.parentId]
        val content = this[Comments.content]
        val created = this[Comments.createdAt].toString()
        return CommentResponse(id, author, post, parent, content, created)
    }
}
