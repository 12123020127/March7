package com.app

/**
 * 测试文件：LLMModerationEngineTests.kt
 *
 * 说明：模拟 `ModelClient` 的不同返回/异常情况，验证 LLMModerationEngine 对 JSON 响应解析与异常回退的行为。
 * 运行示例：
 *   .\gradlew.bat test --tests com.app.LLMModerationEngineTests
 *
 * 注意：测试使用了本地模拟的 `ModelClient` 实例，不会发起真实网络请求。
 */

import com.app.chat.ModelClient
import com.app.moderation.LLMModerationEngine
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.doubles.shouldBeGreaterThan

class LLMModerationEngineTests : StringSpec({
    "llm engine parses JSON response and blocks when allowed=false" {
        val client = object : ModelClient {
            override suspend fun queryModel(prompt: String): String {
                // return a JSON-like response the engine expects
                return "{\"allowed\": false, \"confidence\": 0.23}"
            }
        }

        val engine = LLMModerationEngine(client, promptTemplate = "Moderate: {text}")
        val res = engine.moderate("some text")
        res.allowed.shouldBeFalse()
        // confidence parsed as 0.23
        res.confidence.shouldBeGreaterThan(0.0)
    }

    "llm engine returns allowed=true with low confidence on exception" {
        val client = object : ModelClient {
            override suspend fun queryModel(prompt: String): String {
                throw RuntimeException("backend error")
            }
        }

        val engine = LLMModerationEngine(client)
        val res = engine.moderate("anything")
        res.allowed.shouldBeTrue()
        // reason should mention LLM error
        require(res.reason?.contains("LLM error") == true)
    }
})
