package com.app.chat

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

/**
 * chatRoutes - 聊天/补全相关的 HTTP 路由
 *
 * 路由说明：
 * - POST /chat/completions
 *   - 请求体: [CompletionRequest]
 *   - 响应: 以 SSE（text/event-stream）格式流式返回多条 message 事件，最后发送 done 事件。
 *
 * 安全与扩展：
 * - 在生产环境中建议对该路由进行认证与速率限制，并在审核（Moderation）阶段注入当前用户信息以便更准确地审查。
 * - SSE 实现使用 Ktor 的 respondTextWriter，本实现对连接保持与心跳未做复杂处理，生产可根据需要增强。
 *
 * 作者：注释标准化（A 模式）
 */
data class CompletionRequest(val prompt: String)

fun Route.chatRoutes(chatService: ChatService) {
    route("/chat") {
        post("/completions") {
            val req = call.receive<CompletionRequest>()
            // 以 SSE 形式流式返回三条虚拟数据
            call.response.headers.append("Cache-Control", "no-cache")
            call.response.headers.append("Connection", "keep-alive")
            chatService.streamCompletions(call, req.prompt)
        }
    }
}
