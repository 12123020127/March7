package com.app.posts

/**
 * 模块：帖子数据与 DTO（Posts.kt）
 *
 * 说明：
 * - 本文件声明与帖子（Posts）和点赞（Likes）相关的 Exposed 表结构及用于 HTTP API 的序列化 DTO。
 * - 仅包含数据声明，不包含业务逻辑；业务逻辑应位于 `PostsService`。
 *
 * 设计要点：
 * - 在数据库迁移中为 (user_id, post_id) 添加唯一索引以保证 likes 的幂等性。
 * - 时间字段建议使用 Exposed 的 javatime 扩展并序列化为 ISO-8601 字符串。
 *
 * 注意：
 * - 修改表结构时请同时更新相应的迁移脚本与测试用例。不要在此处执行网络或阻塞 I/O 操作。
 *
 * 作者：注释标准化（如需保留原作者，请替换此行）
 */

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.javatime.datetime

/**
 * Posts table - stores basic post metadata and content.
 * Fields:
 *  - id (auto increment)
 *  - author_id (nullable long)
 *  - title (varchar)
 *  - content (text)
 *  - created_at (datetime)
 */
object Posts : LongIdTable("posts") {
    val authorId = long("author_id").nullable()
    val title = varchar("title", length = 255)
    val content = text("content")
    val createdAt = datetime("created_at")
}

/**
 * Likes table - records user likes for posts.
 * Note: uniqueness of (user_id, post_id) should be enforced at DB level via unique index/migration.
 */
object Likes : LongIdTable("likes") {
    val userId = long("user_id")
    val postId = long("post_id")
    val createdAt = datetime("created_at")
}

@Serializable
data class CreatePostRequest(val authorId: Long? = null, val title: String, val content: String)

@Serializable
data class PostResponse(val id: Long, val authorId: Long? = null, val title: String, val content: String, val createdAt: String)

@Serializable
data class LikeRequest(val userId: Long)

@Serializable
data class LikeResponse(val postId: Long, val userId: Long, val liked: Boolean)
