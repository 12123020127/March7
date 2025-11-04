##
# Dockerfile - 后端镜像（backend/Dockerfile）
#
# 说明：构建后端运行镜像的 Dockerfile。用于在容器中构建并运行 Kotlin/Gradle 应用。
# 构建示例（在仓库根或 backend 目录）：
#   docker build -t sillytavern-backend:local -f backend/Dockerfile .
#
# 注意：此镜像在构建阶段会尝试执行 Gradle 构建命令；为节省 CI 资源，可在 CI/CD 管道中使用缓存或分阶段构建。
##

FROM eclipse-temurin:21-jre
WORKDIR /app

# copy only necessary files
COPY . /app

# run the application using Gradle wrapper
WORKDIR /app/backend
RUN ./gradlew -v || true
RUN ./gradlew clean build -x test --no-daemon || true

EXPOSE 8080
CMD ["./gradlew", "run"]
