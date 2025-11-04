package com.app

/**
 * 测试文件：CommentsServiceTests.kt
 *
 * 说明：集成测试 CommentsService 的创建、查询与删除流程。测试在 H2 内存 DB 中运行。
 * 运行方式：
 *   .\gradlew.bat test --tests com.app.CommentsServiceTests
 *
 * 注意：示例中直接通过 Exposed 插入 Posts 与 Comments 表以准备测试数据；测试为隔离运行。
 */

import com.app.comments.Comments
import com.app.comments.CommentsService
import com.app.posts.Posts
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.insert

class CommentsServiceTests : StringSpec({
    "create and delete comment flow" {
        Database.connect("jdbc:h2:mem:test_comments;DB_CLOSE_DELAY=-1;MODE=MySQL", driver = "org.h2.Driver")

        transaction {
            SchemaUtils.create(Posts)
            SchemaUtils.create(Comments)
        }

        val svc = CommentsService()

        // create a post directly
        val postId = transaction {
            Posts.insert { r ->
                r[Posts.authorId] = 1L
                r[Posts.title] = "hello"
                r[Posts.content] = "world"
                r[Posts.createdAt] = java.time.LocalDateTime.now()
            } get Posts.id
        }.value

        // suspend test body: call suspend functions directly
        val createRes = svc.createComment(postId, com.app.comments.CreateCommentRequest(authorId = 2L, content = "nice"))
        createRes.isSuccess shouldBe true

        val listRes = svc.listCommentsByPost(postId)
        listRes.isSuccess shouldBe true
        listRes.getOrNull()?.size shouldBe 1

        val commentId = createRes.getOrNull()!!
        val del = svc.deleteComment(2L, commentId)
        del.isSuccess shouldBe true

        val listAfter = svc.listCommentsByPost(postId)
        listAfter.getOrNull()?.size shouldBe 0
    }
})
