package com.app

import com.app.plugins.configureMonitoring
import com.app.plugins.configureRouting
import com.app.plugins.configureSerialization
import com.app.plugins.configureSecurity
import com.app.database.DatabaseFactory
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.application.Application
import org.slf4j.LoggerFactory

/**
 * 模块：应用入口（App.kt）
 *
 * 说明：
 * - 负责启动嵌入式 Netty HTTP 服务器并注册应用模块（serialization, monitoring, security, routing）。
 * - 设计目标：保持 module() 作为纯注册点，避免在此处放置业务逻辑，便于单元测试与热重载。
 *
 * 使用示例：
 * - 通过命令行或容器直接运行 main() 即可启动 HTTP 服务。
 *
 * 注意：
 * - 请尽量在插件中实现可复用逻辑，module() 仅用于 wiring。不要在此处执行阻塞或长时间初始化逻辑。
 */

/*
 * main - 应用入口
 * 用途：启动嵌入式 Netty 服务器并调用 module() 注册插件
 */
fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        module()
    }.start(wait = true)
}

/*
 * module - 初始化应用插件顺序
 * 用途：按顺序注册序列化、监控、基础安全与路由插件（保证 StatusPages/Serialization 在前）
 */
fun Application.module() {
    val logger = LoggerFactory.getLogger("App")

    // 1) 序列化：确保后续响应可以直接使用对象返回 JSON
    configureSerialization()

    // 2) 监控与全局异常（依赖序列化以返回 JSON 错误）
    configureMonitoring()

    // 2.5) 初始化数据库（若配置可用），失败将被记录但不会阻止应用启动
    DatabaseFactory.init(this)

    // 3) 基础安全（Header 过滤），健康检查已在路由中绕过
    configureSecurity()

    // 4) 路由注册（包含 /health）
    configureRouting()

    logger.info("Ktor server started on port 8080")
}
