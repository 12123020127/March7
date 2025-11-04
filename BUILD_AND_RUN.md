BUILD & RUN 指南

概述

本文件汇总项目中常见的构建与运行脚本（后端 Gradle、前端/Node 脚本、Docker 与 docker-compose、以及仓库自带的批处理脚本），并提供在本地（Windows PowerShell）与 CI 上运行的示例。

目录

- 后端（backend）——Gradle（Kotlin DSL）
- 测试 —— 如何运行单元/集成测试
- Docker 与 docker-compose —— 容器化部署示例
- 启动与更新脚本（Windows 批处理 / shell）
- 常见问题与注意事项

后端（backend）

位置：
- backend/ 目录包含 Kotlin 后端源码与 Gradle Wrapper（`gradlew.bat` / `gradlew`）
- 构建脚本：`backend/build.gradle.kts`

常用命令（在 PowerShell，下同）：

# 在 backend 目录下构建（包含 ktlint/detekt/test）
PS> cd "backend"
PS> .\gradlew.bat clean build --no-daemon --stacktrace

# 仅运行单元测试
PS> .\gradlew.bat test --no-daemon --stacktrace

# 启动后端（以 JVM 运行）
PS> .\gradlew.bat run

说明：Gradle Kotlin DSL 中启用了 detekt 与 ktlint 插件。仓库当前配置允许收集样式/静态检查的报告（某些规则如 ktlint 在迁移期可能被配置为 ignoreFailures=true 以避免阻断构建）。

测试

- 测试使用 Kotest 与 H2 内存数据库（适合 CI）。
- 单个测试类运行示例：
PS> .\gradlew.bat test --tests com.app.AuthTests

Docker / docker-compose

仓库包含若干 Dockerfile 与 docker-compose 配置（位于根目录与 backend/ 下）。常见任务：

# 在根目录构建并启动（若仓库提供 docker-compose）
PS> docker compose up --build

# 在 backend 目录构建后端镜像
PS> cd backend
PS> docker build -t sillytavern-backend:local .

注意：Dockerfile 中可能使用特定 JDK 版本或构建参数，确保主机已安装相应 Docker Engine 与可用资源。

启动与更新脚本（Windows）

仓库提供如下便捷批处理脚本：
- `Start.bat`：项目启动脚本（Windows）。
- `UpdateAndStart.bat`、`UpdateForkAndStart.bat`：具有拉取更新并重启的组合脚本。

运行示例（PowerShell）：
PS> .\Start.bat

请在运行前检查脚本内容（批处理可能会覆盖本地文件或执行 git 操作）。如果机器为类 Unix 环境，请使用 `start.sh` 或等效的 shell 启动脚本。

前端 / Node 脚本

仓库根与 `src/electron` 下包含 `package.json`，其中定义了前端构建与打包脚本。

示例（在根目录或指定前端目录执行）：
PS> cd src/electron
PS> npm install
PS> npm run build

或者使用 yarn/pnpm（取决于项目偏好）。

其他说明与注意事项

- 在修改数据库 schema 时，请同时更新迁移脚本并在测试环境中验证数据迁移。
- 若要在 CI 中运行完整构建，建议先在本地执行 `./gradlew clean build` 再提交变更以便 CI 快速通过。
- 对于 Windows PowerShell，若遇到执行策略限制，请以管理员权限运行或调整执行策略。

如需我将此文档内容插入到仓库的 README 或在特定脚本顶部添加注释（例如 `docker-compose.yml`、`Dockerfile`、`Start.bat`），请告诉我你偏好的文件集合，我会按需批量注释。