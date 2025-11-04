# COPILOT_PROMPT.md

目的：为工程内使用的自动补全/AI 助手（如 Copilot）提供简洁的上下文与约束说明。

重要提醒（必须遵守）：
- 不要在任何文件中写入明文密钥、凭证或密码。所有敏感配置须通过环境变量或安全存储注入（例如：Ktor 配置、Kubernetes secret）。
- 所有 I/O 与网络调用应使用协程（suspend）并在服务端避免阻塞主线程。
- 按项目约定使用 Exposed 进行数据库访问，并在事务中执行 DB 操作（使用 DatabaseFactory.dbQuery helper）。

简短风格指南：
- 文件顶部保留模块注释（功能、作者、依赖）。
- 对公开函数编写 KDoc，说明输入/输出/异常情形。
- 返回值优先使用 data class 或 Result<T>；尽量避免裸 null。

关于 moderation.yml：
- 见 `src/main/resources/moderation.yml` 示例。若配置包含 `llm`，请通过运行时开关 `moderation.llm.enabled` 或环境变量 `MODERATION_USE_LLM` 控制是否真正实例化 LLM 引擎，避免部署时因模型/凭证不可用导致启动失败。

如果需要把更详细的 Copilot 使用策略或自动化范式写入此文件，请在此基础上增补，但请勿包含任何敏感信息。
