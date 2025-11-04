package com.app.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import java.util.*

/**
 * 模块：JWT 提供器（JwtProvider.kt）
 *
 * 说明：
 * - 使用 HMAC256（HS256）签发包含 `userId` 的访问 token。
 * - 仅负责生成 token；验证与解析应在路由或中间件处使用 java-jwt 的 Verifier 完成。
 *
 * 构造参数：
 * - secret: 对称签名密钥（请在生产环境使用安全存储并定期轮换）。
 * - issuer: token 的发行者标识。
 * - expirySec: token 有效期（秒）。
 *
 * 安全注意：
 * - 切勿把 secret 提交到版本库。将其作为环境变量或密钥管理服务注入。
 */
class JwtProvider(secret: String, private val issuer: String = "sillytavern", private val expirySec: Long = 3600) {
    private val algorithm = Algorithm.HMAC256(secret)

    /**
     * generateToken - 生成包含 userId 的 JWT
     * 返回：签名后的 token 字符串（HS256）
     */
    fun generateToken(userId: Int): String {
        val now = Date()
        val exp = Date(now.time + expirySec * 1000)
        return JWT.create()
            .withIssuer(issuer)
            .withClaim("userId", userId)
            .withExpiresAt(exp)
            .withIssuedAt(now)
            .sign(algorithm)
    }
}
