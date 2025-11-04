package com.app.chat

/**
 * ModelClient - 抽象模型客户端接口（契约）
 *
 * 说明：
 * - 该接口定义与外部模型或模型代理交互的最小契约。实现者负责将自然语言 prompt 发送给模型并返回模型的文本响应。
 * - 为保持灵活性，返回值是纯文本字符串；上层调用者可自行解析 JSON 或其他结构化输出。
 *
 * 设计要点：
 * - 实现应是线程安全的（或在构造时约定并文档化非线程安全行为）。
 * - 实现者应在内部处理网络错误/超时，并尽量返回有意义的错误文本或抛出明确的异常。生产环境通常需要重试、熔断与限流策略。
 *
 * 示例用法：
 * val client: ModelClient = HttpModelClient("http://127.0.0.1:8000")
 * val resp = client.queryModel("Hello")
 */
interface ModelClient {
    /**
     * 向模型发送 prompt 并获取文本响应。
     *
     * 要求：
     * - 方法为 suspend，可在协程中被挂起以执行 IO 操作。
     * - 如果发生不可恢复的网络或协议错误，建议抛出具体异常以便调用方处理。
     *
     * @param prompt 要发送到模型的文本提示
     * @return 模型返回的文本（通常为自然语言），不保证为 JSON
     */
    suspend fun queryModel(prompt: String): String
}
