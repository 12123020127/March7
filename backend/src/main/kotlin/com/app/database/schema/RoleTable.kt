package com.app.database.schema

import org.jetbrains.exposed.dao.id.IntIdTable

/**
 * 模块：roles 表定义（RoleTable.kt）
 *
 * 说明：
 * - 定义系统角色（roles）表的列与索引，用于权限/分组管理。
 * - 仅包含数据结构声明；与业务逻辑（如角色分配）分离在 service 层处理。
 *
 * 字段说明：
 * - name: 角色标识（唯一），建议长度限制 100；用于权限判断（如 "admin", "moderator"）。
 * - description: 可选的角色描述，便于管理后台展示。
 *
 * 迁移与注意事项：
 * - 在添加新的角色或修改字段类型时，同时更新数据库迁移脚本（Flyway/手工 SQL）以保持生产数据一致性。
 * - 在业务代码中不要直接使用硬编码字符串作为角色名，建议用常量或枚举集中管理。
 */
object Roles : IntIdTable("roles") {
    /** 角色唯一名（如 "admin"、"user"） */
    val name = varchar("name", 100).uniqueIndex()

    /** 可选的描述信息，供管理界面显示 */
    val description = varchar("description", 255).nullable()
}
