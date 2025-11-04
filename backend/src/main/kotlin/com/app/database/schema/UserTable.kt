package com.app.database.schema

import org.jetbrains.exposed.dao.id.IntIdTable
import org.jetbrains.exposed.sql.javatime.datetime

/**
 * 模块：users 表定义（UserTable.kt）
 *
 * 说明：
 * - 定义用户表的列及索引，用于认证与用户信息管理。
 * - 本文件仅声明表结构，业务逻辑位于 `AuthService` 等服务组件。
 *
 * 字段说明：
 * - username: 登录名/显示名，设置唯一索引以避免重复。长度上限 100。
 * - email: 邮箱地址，设置唯一索引并作为找回密码/通知的主联系方式。
 * - passwordHash: 存储密码哈希（请勿存明文），建议使用 Argon2 等安全哈希算法。
 * - createdAt: 记录用户注册时间。
 * - roleId: 可选的角色 id，关联 `Roles` 表；可用于权限判断。
 *
 * 重要安全提示：
 * - 切勿在版本库中保存明文密码；在插入/更新时请使用安全哈希并采用适当的盐/参数。
 * - 对 email/username 的唯一约束，若要变更字段长度或索引，请同步更新迁移脚本并在低峰期执行。
 */
object Users : IntIdTable("users") {
    /** 登录名/用户名（唯一） */
    val username = varchar("username", 100).uniqueIndex()

    /** 邮箱（唯一） */
    val email = varchar("email", 255).uniqueIndex()

    /** 密码哈希（不要存明文） */
    val passwordHash = varchar("password_hash", 255)

    /** 用户创建时间 */
    val createdAt = datetime("created_at")

    /** 角色 ID（可为空） */
    val roleId = integer("role_id").nullable()
}
