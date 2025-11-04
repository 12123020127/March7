// 概述：Gradle Kotlin DSL 构建脚本，配置 Kotlin/JVM、Ktor、Logback。
// 依赖：Kotlin 2.0.x（插件 2.0.20），Ktor (server-core, server-netty), Logback

import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    // 使用 Kotlin 2.x 插件以支持 JVM 21 目标
    kotlin("jvm") version "2.0.20"
    // 为 kotlinx.serialization 启用编译插件
    kotlin("plugin.serialization") version "2.0.20"
    application
    // 静态检查：Detekt + ktlint (Stage 1)
    id("io.gitlab.arturbosch.detekt") version "1.23.6"
    id("org.jlleitschuh.gradle.ktlint") version "12.1.1"
}

group = "com.app"
version = "0.1.0"

val ktorVersion = "2.3.4"
val logbackVersion = "1.4.11"

repositories {
    mavenCentral()
}

dependencies {
    implementation("io.ktor:ktor-server-core-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-netty-jvm:$ktorVersion")
    // Serialization & monitoring
    implementation("io.ktor:ktor-server-content-negotiation-jvm:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-call-logging-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-status-pages-jvm:$ktorVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")
    // Database/ORM
    implementation("com.zaxxer:HikariCP:5.0.1")
    implementation("org.jetbrains.exposed:exposed-core:0.41.1")
    implementation("org.jetbrains.exposed:exposed-dao:0.41.1")
    implementation("org.jetbrains.exposed:exposed- jdbc:0.41.1")
    implementation("org.jetbrains.exposed:exposed-java-time:0.41.1")
    // Auth/JWT & password hashing
    implementation("io.ktor:ktor-server-auth-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-auth-jwt-jvm:$ktorVersion")
    implementation("com.auth0:java-jwt:4.4.0")
    implementation("de.mkammerer:argon2-jvm:2.11")
    implementation("mysql:mysql-connector-java:8.0.33")
    // Optional: Testcontainers for integration tests with MySQL
    testImplementation("org.testcontainers:mysql:1.19.0")
    implementation("ch.qos.logback:logback-classic:$logbackVersion")
    testImplementation(kotlin("test"))
    // Kotest for unit testing (Stage 2)
    testImplementation("io.kotest:kotest-runner-junit5:5.6.2")
    testImplementation("io.kotest:kotest-assertions-core:5.6.2")
    // Ktor testing utilities (optional for more advanced tests)
    testImplementation("io.ktor:ktor-server-test-host:$ktorVersion")
    // YAML loader for moderation pipeline configuration
    implementation("org.yaml:snakeyaml:2.2")
    // In-memory DB for tests
    testImplementation("com.h2database:h2:2.2.224")
}

application {
    // 主类为 Kotlin 顶层 main 函数产生的 AppKt
    mainClass.set("com.app.AppKt")
    applicationDefaultJvmArgs = listOf("-Dio.ktor.development=true")
}

kotlin {
    // 明确指定 JVM toolchain 为 Java 21，并允许任意供应商。该配置与仓库中提供的 jdk-21.0.8 一致。
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<KotlinCompile> {
    // 设置 Kotlin 输出字节码为 21（与工具链一致）
    kotlinOptions.jvmTarget = "21"
}

// 确保 Java 编译器也使用相同的目标字节码版本
tasks.withType<org.gradle.api.tasks.compile.JavaCompile> {
    sourceCompatibility = "21"
    targetCompatibility = "21"
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

// Detekt 配置
detekt {
    // 使用仓库中的配置文件（若不存在则回退为默认规则）
    config.setFrom("$projectDir/config/detekt/detekt.yml")
    buildUponDefaultConfig = true
}

// ktlint: 如果需要可在此处配置插件扩展
// ktlint {} // 使用默认配置即可
ktlint {
    // 该仓库处于迁移阶段，先收集报告但不让样式失败阻断构建；后续会逐步修复
    ignoreFailures.set(true)
}
