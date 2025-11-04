package com.app

/**
 * 测试文件：PostsServiceTests.kt
 *
 * 说明：验证对帖子点赞的持久化与幂等性逻辑。
 * 运行方式：
 *   .\gradlew.bat test --tests com.app.PostsServiceTests
 *
 * 备注：测试使用 H2 内存数据库并直接通过 Exposed 插入测试帖子数据。
 */

import com.app.posts.Posts
import com.app.posts.Likes
import com.app.posts.PostsService
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.insert

class PostsServiceTests : StringSpec({
    "like post persists and is idempotent" {
        Database.connect("jdbc:h2:mem:test_posts;DB_CLOSE_DELAY=-1;MODE=MySQL", driver = "org.h2.Driver")

        transaction {
            SchemaUtils.create(Posts)
            SchemaUtils.create(Likes)
        }

    val svc = PostsService()

        // create a post directly
        val postId = transaction {
            Posts.insert { r ->
                r[Posts.authorId] = 1L
                r[Posts.title] = "hello"
                r[Posts.content] = "world"
                r[Posts.createdAt] = java.time.LocalDateTime.now()
            } get Posts.id
        }.value

    val res1 = svc.likePost(2L, postId)
    res1.isSuccess shouldBe true

        val count1 = transaction { Likes.selectAll().count() }
        count1 shouldBe 1L

        // calling like again should not create duplicate
    val res2 = svc.likePost(2L, postId)
    res2.isSuccess shouldBe true

        val count2 = transaction { Likes.selectAll().count() }
        count2 shouldBe 1L
    }
})
