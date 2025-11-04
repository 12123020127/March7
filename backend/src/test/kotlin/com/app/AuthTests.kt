package com.app

/**
 * 测试文件：AuthTests.kt
 *
 * 说明：本测试包含 JWT 生成/验证与 ChatService 私有方法的行为测试。
 * 运行方式（在项目根目录下）：
 * - 仅运行本文件测试：
 *     .\gradlew.bat test --tests com.app.AuthTests
 * - 运行所有测试：
 *     .\gradlew.bat test
 *
 * 注意：测试使用内存或本地 H2 数据库进行隔离，不会影响生产数据库。
 */

import com.app.auth.JwtProvider
import com.app.chat.ChatService
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import kotlin.reflect.full.declaredFunctions
import kotlin.reflect.jvm.isAccessible

class AuthTests : StringSpec({
    "jwt generate and verify contains userId claim" {
        val secret = "test-secret-123"
        val provider = JwtProvider(secret)
        val token = provider.generateToken(42)

        // verify with java-jwt using same secret
        val verifier = JWT.require(Algorithm.HMAC256(secret)).build()
        val decoded = verifier.verify(token)
        decoded.getClaim("userId").asInt() shouldBe 42
    }

    "chat splitIntoParts splits text into requested parts" {
        // Use reflection to invoke private splitIntoParts
        val cs = ChatService(null, null)
        val kClass = cs::class
        val fn = kClass.declaredFunctions.first { it.name == "splitIntoParts" }
        fn.isAccessible = true
        val result = fn.call(cs, "abcdefghij", 3) as List<*>
        result.size shouldBe 3
        (result[0] as String).length + (result[1] as String).length + (result[2] as String).length shouldBe 10
    }
})
