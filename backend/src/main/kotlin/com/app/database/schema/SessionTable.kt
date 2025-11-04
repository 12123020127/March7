package com.app.database.schema

import org.jetbrains.exposed.dao.id.IntIdTable
import org.jetbrains.exposed.sql.javatime.datetime

/**
 * 模块：sessions 表定义（SessionTable.kt）
 *
 * 说明：
 * - 记录用户会话信息的表，主要用于实现短期 token/session 管理或单点登录场景的会话回收。
 * - 使用场景包括：显式登出使 token 失效、会话审计、设备/会话管理等。
 *
 * 字段说明：
 * - userId: 关联 Users 表的用户 ID（整型）。
 * - token: 会话 token（建议存储非明文敏感信息的哈希或长度受限的标识）；该列设置为唯一索引以防重复。
 * - createdAt: 会话创建时间（javatime datetime）。
 * - expiresAt: 可选的过期时间；为 null 表示长期有效（谨慎使用）。
 *
 * 安全与迁移注意：
 * - 若 token 存储敏感信息，建议在写入前做安全处理（如 HMAC/哈希），并限制可视化展示。
 * - 在更改 expiresAt 语义或类型时，更新相应的业务逻辑与迁移脚本。
 */
object Sessions : IntIdTable("sessions") {
    /** 关联的用户 ID */
    val userId = integer("user_id")

    /** 会话 token（建议存储哈希或短标识并加上唯一约束） */
    val token = varchar("token", 255).uniqueIndex()

    /** 创建时间 */
    val createdAt = datetime("created_at")

    /** 可选的过期时间；若为 null 则表示不自动过期 */
    val expiresAt = datetime("expires_at").nullable()
}
