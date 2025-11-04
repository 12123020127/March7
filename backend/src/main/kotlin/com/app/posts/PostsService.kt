package com.app.posts

/**
 * 模块：帖子服务（PostsService.kt）
 *
 * 说明：
 * - 提供帖子创建、点赞、取消点赞等业务接口，遵循 `suspend` + `Result<T>` 的返回约定。
 * - 所有数据库操作应通过 `DatabaseFactory.dbQuery {}` 执行以保证统一的事务边界。
 *
 * 接口契约（示例）：
 * - suspend fun createPost(req: CreatePostRequest): Result<Long>
 * - suspend fun likePost(userId: Long, postId: Long): Result<Long>
 * - suspend fun unlikePost(userId: Long, postId: Long): Result<Boolean>
 *
 * 错误处理：
 * - 参数校验或资源不存在请抛出明确异常（如 IllegalArgumentException），上层路由负责将其映射为对应 HTTP 状态码。
 *
 * 并发/幂等性注意：
 * - like 操作在服务层实现幂等性检查；若需要强一致性，请在 DB 层增加唯一索引并处理唯一性冲突。
 *
 * 作者：注释标准化（如需保留原作者，请替换此行）
 */

import com.app.database.DatabaseFactory
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.insertAndGetId
import java.time.LocalDateTime
import org.jetbrains.exposed.dao.id.EntityID
class PostsService {
    private val logger = LoggerFactory.getLogger(PostsService::class.java)

    /**
     * Create a new post and return its id.
     *
     * 说明：suspend + Result<Long> 约定，异常会被包装到 Result.failure。
     */
    suspend fun createPost(req: CreatePostRequest): Result<Long> {
        return runCatching {
            DatabaseFactory.dbQuery {
                val id = Posts.insertAndGetId { row ->
                    row[Posts.authorId] = req.authorId
                    row[Posts.title] = req.title
                    row[Posts.content] = req.content
                    row[Posts.createdAt] = LocalDateTime.now()
                }
                id.value
            }
        }
    }

    /**
     * Like a post. Returns like id (existing或新插入的 id) 作为 Result<Long>。
     *
     * 幂等性：若已点赞则返回已存在的 like id；当 post 不存在时抛出 IllegalArgumentException（会被包装为 Result.failure）。
     */
    suspend fun likePost(userId: Long, postId: Long): Result<Long> {
        return runCatching {
            DatabaseFactory.dbQuery {
                // verify post exists
                val postEntityId = EntityID(postId, Posts)
                val existsPost = Posts.select { Posts.id inList listOf(postEntityId) }.limit(1).any()
                if (!existsPost) throw IllegalArgumentException("post_not_found")

                // check existing like
                val already = Likes.select { (Likes.userId eq userId) and (Likes.postId eq postId) }.limit(1).any()
                if (already) {
                    // find and return existing like id
                    val existing = Likes.select { (Likes.userId eq userId) and (Likes.postId eq postId) }.first()
                    existing[Likes.id].value
                } else {
                    val lid = Likes.insertAndGetId { r ->
                        r[Likes.userId] = userId
                        r[Likes.postId] = postId
                        r[Likes.createdAt] = LocalDateTime.now()
                    }
                    lid.value
                }
            }
        }
    }

    /**
     * Unlike a post (remove like).
     *
     * 返回：Result.success(true) 表示成功删除；false 表示未找到记录。
     */
    suspend fun unlikePost(userId: Long, postId: Long): Result<Boolean> {
        return runCatching {
            DatabaseFactory.dbQuery {
                val deleted = Likes.deleteWhere { (Likes.userId eq userId) and (Likes.postId eq postId) }
                deleted > 0
            }
        }
    }
    private fun ResultRow.toPostResponse(): PostResponse {
        val id = this[Posts.id].value
        val author = this[Posts.authorId]
        val title = this[Posts.title]
        val content = this[Posts.content]
        val created = this[Posts.createdAt].toString()
        return PostResponse(id, author, title, content, created)
    }
}
