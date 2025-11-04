package com.app

/**
 * 测试文件：ReportsServiceTests.kt
 *
 * 说明：集成测试 ReportsService 的提交报告流程，并验证会触发 moderation pipeline 写入审核日志。
 * 运行方式：
 *   .\gradlew.bat test --tests com.app.ReportsServiceTests
 *
 * 备注：测试中会创建临时关键字文件与 H2 内存数据库以完成隔离测试。
 */

import com.app.moderation.KeywordModerationEngine
import com.app.moderation.ModerationLogs
import com.app.moderation.ModerationPipeline
import com.app.reports.ReportRequest
import com.app.reports.Reports
import com.app.reports.ReportsService
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.io.File

class ReportsServiceTests : StringSpec({
    "submit report persists and triggers moderation log" {
        // connect to H2 in-memory DB
        Database.connect("jdbc:h2:mem:test_reports;DB_CLOSE_DELAY=-1;MODE=MySQL", driver = "org.h2.Driver")

        transaction {
            SchemaUtils.create(Reports)
            SchemaUtils.create(ModerationLogs)
        }

        val kwFile = File.createTempFile("kwf", ".txt")
        kwFile.writeText("badword\n")
        val kwEngine = KeywordModerationEngine(kwFile)
        val pipeline = ModerationPipeline(listOf(kwEngine))

        val svc = ReportsService(pipeline)
        val req = ReportRequest(targetType = "POST", targetId = 1L, reason = "this contains badword", reporterId = 7L)
        val res = svc.submitReport(req)
        when (res) {
            is ReportsService.OperationResult.Ok -> {
                // assert report row exists
                val count = transaction { Reports.selectAll().count() }
                count shouldBe 1L
                // moderation log created
                val mcount = transaction { ModerationLogs.selectAll().count() }
                mcount shouldBe 1L
            }
            is ReportsService.OperationResult.Err -> error("expected success but got ${res.message}")
        }
    }
})
