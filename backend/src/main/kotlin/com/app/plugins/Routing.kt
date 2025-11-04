package com.app.plugins

import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import com.app.auth.*
import com.app.chat.*
import com.app.moderation.*
import java.io.InputStream
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction

/**
 * 模块：Routing 插件（Routing.kt）
 *
 * 说明：
 * - 负责将应用的 HTTP 路由组织起来，包括健康检查、认证、聊天、管理端点等。
 * - 在此处进行必要的依赖注入（如 AuthService、ChatService、ModerationPipeline 的构造），并调用各自模块的路由注册函数（authRoutes/chatRoutes 等）。
 *
 * 设计准则：
 * - 尽量保持路由注册的轻量性；复杂逻辑应封装到 service 层或单独的模块中。
 * - moderation 的 LLM 引擎由运行时开关控制，避免在未配置模型代理时触发网络调用。
 *
 * 注意：
 * - 修改路由签名或认证方式时，需同时更新对应的测试用例与文档。
 *
 * 作者：注释标准化（如需保留原作者，请替换此行）
 */

/*
 * configureRouting - 注册路由
 * 用途：在应用中添加 HTTP 路由（当前包含 /health）
 */
fun Application.configureRouting() {
    // 从配置读取 JWT/认证相关信息，并构建 AuthService
    val jwtSecret = environment.config.propertyOrNull("jwt.secret")?.getString() ?: "changeme"
    val jwtIssuer = environment.config.propertyOrNull("jwt.issuer")?.getString() ?: "sillytavern"
    val jwtExpiry = environment.config.propertyOrNull("jwt.expirySec")?.getString()?.toLongOrNull() ?: 3600L
    val jwtProvider = JwtProvider(jwtSecret, jwtIssuer, jwtExpiry)
    val authService = AuthService(jwtProvider)
    // modelproxy client 和聊天服务
    val modelClient = HttpModelClient("http://modelproxy:8000")
    // moderation: 优先使用 resources/moderation.yml 配置的动态管道（可启用 llm/simpleml/keyword）
    val keywordsFile = java.io.File("config/keywords.txt")
    val keywordEngine = KeywordModerationEngine(keywordsFile)

    // 尝试从 resources/moderation.yml 加载管道；通过配置或环境变量控制是否启用 LLM
    // 配置优先级说明：
    // 1) Ktor 配置项 ``moderation.llm.enabled``（如果在 application.conf 或 resources 中设置）优先；
    // 2) 否则检查环境变量 ``MODERATION_USE_LLM``（"true" 即启用）；
    // 3) 默认不启用（即为 false）。
    // 注意：即使开关为 true，也只有当能够成功构造 ModelClient（modelproxy 地址可达或已配置）时才会实际注入 LLM 引擎；
    // 该判断避免在未配置模型代理时在运行时触发网络错误。
    val enableLlmConfigured = environment.config.propertyOrNull("moderation.llm.enabled")?.getString()?.toBoolean()
    val enableLlmEnv = System.getenv("MODERATION_USE_LLM")?.equals("true", ignoreCase = true)
    val enableLlm = enableLlmConfigured ?: (enableLlmEnv == true)

    val moderationPipeline = try {
        val stream: InputStream? = this::class.java.classLoader.getResourceAsStream("moderation.yml")
        if (stream != null) {
            val llmEngine = if (enableLlm && modelClient != null) {
                log.info("Moderation: enabling LLM engine from runtime configuration")
                try {
                    LLMModerationEngine(modelClient)
                } catch (e: Exception) {
                    log.warn("Failed to instantiate LLMModerationEngine: ${e.message}")
                    null
                }
            } else {
                if (enableLlm) log.warn("Moderation: LLM requested but no ModelClient available; skipping LLM engine")
                null
            }
            PipelineFactory.fromResource(stream, llmEngine)
        } else {
            // 资源不存在，回退到简单关键词引擎
            ModerationPipeline(listOf(keywordEngine))
        }
    } catch (t: Throwable) {
        // 加载或解析失败时回退到关键词引擎
        log.warn("Failed to load moderation pipeline: ${t.message}")
        ModerationPipeline(listOf(keywordEngine))
    }
    val chatService = ChatService(modelClient, moderationPipeline)

    routing {
        get("/health") {
            // 返回 JSON 格式的健康检查结果
            call.respond(mapOf("status" to "ok"))
        }

        // 注册认证路由（/auth/register, /auth/login, /auth/refresh）
        authRoutes(authService)
        // 注册聊天路由（/chat/completions - SSE）
        chatRoutes(chatService)

        // 简单的管理端点：列出最近的 moderation_logs（便于开发/调试）
        get("/admin/moderation/logs") {
            val rows = transaction {
                ModerationLogs.selectAll()
                    .orderBy(ModerationLogs.createdAt, SortOrder.DESC)
                    .limit(50)
                    .map { r: ResultRow ->
                        mapOf(
                            "id" to r[ModerationLogs.id].value,
                            "user_id" to r[ModerationLogs.userId],
                            "text" to r[ModerationLogs.text],
                            "engine" to r[ModerationLogs.engine],
                            "allowed" to r[ModerationLogs.allowed],
                            "reason" to r[ModerationLogs.reason],
                            "confidence" to r[ModerationLogs.confidence],
                            "created_at" to r[ModerationLogs.createdAt].toString()
                        )
                    }
            }
            call.respond(rows)
        }
    }
}
