package com.app.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.Application
import org.jetbrains.exposed.sql.Database as ExposedDatabase
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory
import org.jetbrains.exposed.sql.SchemaUtils
import com.app.moderation.ModerationLogs

/**
 * 模块：数据库连接与事务辅助（DatabaseFactory）
 *
 * 说明：
 * - 封装 HikariCP 与 Exposed 的初始化流程，并提供简化的事务执行器 `dbQuery`。
 * - 在应用启动时调用 `DatabaseFactory.init(application)` 完成数据源与表的基础检测/创建（例如 moderation_logs）。
 *
 * 设计准则：
 * - init() 不应在无法连接数据库时抛出异常，避免阻止应用启动（采用 best-effort 策略并记录警告）。
 * - 所有数据库操作应通过 `DatabaseFactory.dbQuery {}` 执行，以保证统一的事务边界。
 *
 * 注意：
 * - 若需要变更连接池参数，请仅在 HikariConfig 中调整并保持回退默认值以保证开发环境可用性。
 */

object DatabaseFactory {
    private val logger = LoggerFactory.getLogger("DatabaseFactory")
    private var hikari: HikariDataSource? = null

    /**
     * init - 初始化数据库连接
     * 用途：根据应用配置创建 HikariDataSource 并连接 Exposed
     * 参数：application - Ktor Application，用于读取配置
     * 行为：若连接失败则记录警告但不抛出异常
     */
    fun init(application: Application) {
        try {
            val cfg = application.environment.config

            // 支持直接提供 jdbcUrl 或者 host/port/database 组合
            val jdbcUrlStr = cfg.propertyOrNull("db.jdbcUrl")?.getString() ?: run {
                val host = cfg.propertyOrNull("db.host")?.getString() ?: "localhost"
                val port = cfg.propertyOrNull("db.port")?.getString() ?: "3306"
                val database = cfg.propertyOrNull("db.database")?.getString() ?: ""
                if (database.isBlank()) {
                    logger.warn("DB database name not configured; skipping DB init")
                    return
                }
                "jdbc:mysql://${host}:${port}/${database}?useSSL=false&serverTimezone=UTC"
            }

            val user = cfg.propertyOrNull("db.user")?.getString() ?: "root"
            val password = cfg.propertyOrNull("db.password")?.getString() ?: ""

            val hikariConfig = HikariConfig().apply {
                jdbcUrl = jdbcUrlStr
                username = user
                this.password = password
                maximumPoolSize = 8
                isAutoCommit = false
                transactionIsolation = "TRANSACTION_REPEATABLE_READ"
                validate()
            }

            hikari = HikariDataSource(hikariConfig)
            ExposedDatabase.connect(hikari!!)

            // 简单测试事务以验证连接可用
            transaction {
                // no-op test query; if fails, exception will be thrown
            }

            // 尝试创建缺失的表（如 moderation_logs）以便应用能在首次运行时持久化审核日志
            try {
                transaction {
                    SchemaUtils.create(ModerationLogs)
                }
                logger.info("Ensured moderation_logs table exists (or created)")
            } catch (t: Throwable) {
                logger.warn("Could not create moderation tables: ${'$'}{t.message}")
            }

            logger.info("Database initialized and connection test succeeded")
        } catch (t: Throwable) {
            logger.warn("Database initialization failed or not available: ${'$'}{t.message}")
            // 不向上抛出，应用继续启动
        }
    }

    /**
     * dbQuery - 简化的事务执行器
     * 用途：在 Exposed transaction 中执行提供的 block 并返回结果
     */
    fun <T> dbQuery(block: Transaction.() -> T): T {
        return transaction { block() }
    }
}
