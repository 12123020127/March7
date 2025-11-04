package com.app.plugins

import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import kotlinx.serialization.json.Json

/**
 * 模块：序列化配置（Serialization.kt）
 *
 * 说明：
 * - 为 Ktor 应用安装 ContentNegotiation 插件并注册 kotlinx.serialization 的 Json 作为默认 JSON 编解码器。
 * - Json 配置已设置为忽略未知字段并启用默认值序列化，适合向后兼容的 API 设计。
 *
 * 设计准则：
 * - 若需要不同的 Json 策略（例如日期格式、命名策略），请在此处集中配置，以便全局生效。
 *
 * 作者：注释标准化（如需保留原作者，请替换此行）
 */

/*
 * configureSerialization - 配置 JSON 序列化
 * 用途：为应用安装 ContentNegotiation 插件，使用 kotlinx.serialization 的 Json
 */
fun Application.configureSerialization() {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = false
            encodeDefaults = true
            ignoreUnknownKeys = true
        })
    }
}
