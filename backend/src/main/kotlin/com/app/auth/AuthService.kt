package com.app.auth

import de.mkammerer.argon2.Argon2Factory
import com.app.database.DatabaseFactory
import com.app.database.schema.Users
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory

/**
 * 模块：认证服务（AuthService.kt）
 *
 * 说明：
 * - 封装用户注册、凭证验证与令牌签发等认证相关的业务逻辑。
 * - 采用 Argon2 进行密码哈希，所有数据库操作通过 `DatabaseFactory.dbQuery` 或 Exposed 执行。
 *
 * 主要接口契约：
 * - fun register(username, email, password): Int?    -> 成功返回新用户 ID，失败返回 null。
 * - fun verifyCredentials(username, password): Int?   -> 验证成功返回 userId，否则返回 null。
 * - fun login(userId): String                         -> 使用注入的 JwtProvider 生成访问 token。
 *
 * 错误策略：
 * - 该服务对外暴露易用的 null/非 null 返回约定；上层路由负责将失败情况映射为 HTTP 错误码与消息。
 *
 * 安全注意：
 * - 请确保在生产环境中安全保管 JWT 秘钥与 Argon2 配置参数（迭代/内存/并行度）。
 */
class AuthService(private val jwtProvider: JwtProvider) {
    private val logger = LoggerFactory.getLogger("AuthService")
    private val argon2 = Argon2Factory.create()

    /**
     * register - 创建新用户并返回数据库中分配的 userId
     * 失败时返回 null（例如 DB 错误或约束冲突）
     * 使用示例： val id = authService.register("bob", "b@x.com", "s3cr3t")
     */
    fun register(username: String, email: String, password: String): Int? {
        return try {
            DatabaseFactory.dbQuery {
                val hash = argon2.hash(2, 65536, 1, password.toCharArray())
                val id = Users.insert {
                    it[Users.username] = username
                    it[Users.email] = email
                    it[Users.passwordHash] = hash
                    it[Users.createdAt] = java.time.LocalDateTime.now()
                } get Users.id
                id.value
            }
        } catch (t: Throwable) {
            logger.warn("Failed to register user: ${'$'}{t.message}")
            null
        }
    }

    /**
     * verifyCredentials - 验证用户名/密码并返回 userId
     */
    fun verifyCredentials(username: String, password: String): Int? {
        return try {
            DatabaseFactory.dbQuery {
                val row = Users.select { Users.username eq username }.limit(1).firstOrNull()
                if (row != null) {
                    val hash = row[Users.passwordHash]
                    val ok = argon2.verify(hash, password.toCharArray())
                    if (ok) row[Users.id].value else null
                } else null
            }
        } catch (t: Throwable) {
            logger.warn("Failed to verify credentials: ${'$'}{t.message}")
            null
        }
    }

    /**
     * login - 生成访问 token
     */
    fun login(userId: Int): String {
        return jwtProvider.generateToken(userId)
    }
}
