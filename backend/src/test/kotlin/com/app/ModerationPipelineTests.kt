package com.app

/**
 * 测试文件：ModerationPipelineTests.kt
 *
 * 说明：验证 moderation pipeline 能将审核结果持久化到数据库并按规则拦截不当内容。
 * 运行方式：
 *   .\gradlew.bat test --tests com.app.ModerationPipelineTests
 *
 * 备注：测试内创建了临时关键字文件及 H2 内存数据库（jdbc:h2:mem:...），适合在 CI 中作为快速回归。
 */

import com.app.moderation.ModerationLogs
import com.app.moderation.ModerationPipeline
import com.app.moderation.KeywordModerationEngine
import com.app.moderation.SimpleMLModerationEngine
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.shouldBe
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.io.File

class ModerationPipelineTests : StringSpec({
    "pipeline should persist moderation logs to DB" {
        // connect to H2 in-memory DB
        Database.connect("jdbc:h2:mem:test;DB_CLOSE_DELAY=-1;MODE=MySQL", driver = "org.h2.Driver")

        transaction {
            SchemaUtils.create(ModerationLogs)
        }

    // create keyword file (prefix must be at least 3 chars for createTempFile)
    val kwFile = File.createTempFile("kwf", ".txt")
        kwFile.writeText("badword\n")

        val kwEngine = KeywordModerationEngine(kwFile)
        val mlEngine = SimpleMLModerationEngine(setOf("sensitive"), threshold = 0.5)

        val pipeline = ModerationPipeline(listOf(kwEngine, mlEngine))

        val res = pipeline.check("this contains badword", userId = 42L)
        res.allowed.shouldBeFalse()

        // assert a log row was written
        val count = transaction { ModerationLogs.selectAll().count() }
        count shouldBe 1L
    }
})
