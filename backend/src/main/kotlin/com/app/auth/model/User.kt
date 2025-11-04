package com.app.auth.model

import kotlinx.serialization.Serializable

/*
 * 概述：Auth 模块的用户 DTO（用于注册/登录请求与响应）
 */

@Serializable
data class RegisterRequest(val username: String, val email: String, val password: String)

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class AuthResponse(val accessToken: String, val refreshToken: String?, val userId: Int)
