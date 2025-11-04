# 部署与运行指南（SillyTavernchat Break Rebuild）

## 目录
- 本地开发（Kotlin 后端 + Python 服务）
- 使用 Docker Compose 快速部署
- 生产环境要点
- 环境变量 / 配置说明
- 验证与常见故障排查
- 可选改进建议

---

## 1. 本地开发

**前提：**
- Java 21
- Python 3.10+
- Git、PowerShell

**步骤：**

1. 克隆仓库
```powershell
git clone <repo-url>
cd "SillyTavernchat Break Rebuild"
```

2. 启动 Python 服务（modelproxy & moderation）
```powershell
# modelproxy
cd .\services\modelproxy
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8000

# moderation（如需）
cd ..\moderation
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8001
```

3. 启动 Kotlin 后端
```powershell
cd .\backend
.\gradlew.bat clean build
.\gradlew.bat run
```

4. 验证健康检查
```powershell
curl http://127.0.0.1:8080/health
```

5. 测试聊天流（SSE）
```powershell
python .\services\test_sse.py
```

---

## 2. Docker Compose 快速部署

1. 安装 Docker & Docker Compose
2. 在项目根目录执行：
```powershell
cd "SillyTavernchat Break Rebuild"
docker compose up --build -d
```
3. 查看日志 / 状态：
```powershell
docker compose ps
docker compose logs -f backend
```
4. 停止与清理：
```powershell
docker compose down
docker compose rm -f
```

---

## 3. 生产部署建议
- 使用托管数据库，配置 `db.jdbcUrl`、`db.user`、`db.password`
- 反向代理（Nginx）处理 TLS/负载均衡
- Python 服务建议加鉴权
- 使用 systemd/k8s 进行进程管理
- 数据库迁移建议引入 Flyway/Liquibase
- 日志与监控建议集成 Prometheus/Grafana

---

## 4. 环境变量 / 配置

后端：
- `db.jdbcUrl`、`db.user`、`db.password`
- `jwt.secret`、`jwt.issuer`、`jwt.expirySec`
- `MODERATION_USE_LLM`（true|false）
- `MODELPROXY_URL`

Python 服务：
- `MODEL_BACKEND_API_KEY`（如需鉴权）
- `PORT`

示例 `.env`：
```
DB_JDBC_URL=jdbc:mysql://db:3306/sillytavern?useSSL=false&serverTimezone=UTC
DB_USER=root
DB_PASSWORD=changeme
JWT_SECRET=supersecret
MODERATION_USE_LLM=true
MODELPROXY_URL=http://modelproxy:8000
```

---

## 5. 验证与排错

- 后端健康检查：
```powershell
curl http://127.0.0.1:8080/health
```
- modelproxy 检查：
```powershell
curl http://127.0.0.1:8000/completions -X POST -H "Content-Type: application/json" -d '{"prompt":"hello"}'
```
- SSE 测试：
```powershell
python .\services\test_sse.py
```

常见问题：
- DB 连接失败：检查配置与网络
- 模型调用超时：确认 Python 服务已启动
- SSE 不返回流：检查代理配置与客户端支持
- JWT 问题：确认 secret 一致

---

## 6. 可选改进建议
- secrets 建议用 Docker secrets/Vault
- modelproxy/审核服务建议加鉴权
- 数据库迁移用 Flyway/Liquibase
- 容器运行建议限制 JVM 堆内存
- 定期运行 detekt/ktlint 静态分析

---

如需更详细的接口文档、开发规范或贡献指南，请参见 README.md 与各模块注释。
7. CI / 自动化建议（可选）
在 CI 中运行：
./gradlew clean build（后端单元与集成测试）
Python 服务的 lint & 单元测试
在 PR 检查中加入：
detekt / ktlint 报告（逐步开启为必需）
单元测试覆盖度阈值
自动化部署：
在合并到 main 时触发构建镜像并推送到私有/公有 registry；使用 Terraform / Helm / GitHub Actions 部署到 k8s。
8. 最佳实践与安全提示（简短清单）
不把 secrets 写入版本库；使用 secrets 管理（Vault、GitHub Secrets、Docker secrets）。
modelproxy 和 moderation 服务在生产中应加鉴权与限流。
使用成熟的 DB 迁移工具（Flyway/Liquibase），不要依赖 runtime 的 SchemaUtils.create 作为长期迁移方案。
在容器中运行时，限制 JVM 堆内存（—-Xmx）与 CPU 以保证稳定性。
定期运行静态分析（detekt/ktlint）并把重要规则设置为阻断 CI 的失败条件。