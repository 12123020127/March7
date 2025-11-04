package com.app.moderation

/**
 * 模块：审核管道工厂（PipelineFactory.kt）
 *
 * 说明：
 * - 从 resources 中的 `moderation.yml` 构建 `ModerationPipeline`，按配置顺序实例化支持的引擎（keyword/simpleml/llm）。
 * - 对于 llm 类型的引擎，工厂并不负责构造外部模型客户端；若启用 llm，请在调用方通过参数注入已构造的 `LLMModerationEngine` 实例。
 *
 * 容错策略：
 * - 对 YAML 使用宽松解析，解析失败或未知引擎会被安全忽略，保证应用启动稳定性。
 *
 * 作者：注释标准化（保留原始实现描述）
 */

import org.yaml.snakeyaml.Yaml
import java.io.InputStream
object PipelineFactory {
    data class EngineCfg(val name: String = "", val enabled: Boolean = true, val config: Map<String, Any> = emptyMap())
    data class RootCfg(val engines: List<EngineCfg> = emptyList())

    /**
     * fromResource - 从 YAML 构建 Pipeline。若 YAML 中启用了 llm 引擎，则需通过 llmEngine 参数注入实现。
     *
     * @param stream moderation.yml 的输入流
     * @param llmEngine 可选：当 YAML 启用 llm 时，用于注入 LLMModerationEngine 的实例（通常使用 ModelClient 构造）
     */
    fun fromResource(stream: InputStream, llmEngine: ModerationEngine? = null): ModerationPipeline {
        val yaml = Yaml()
        val data = yaml.loadAs(stream, Map::class.java) as? Map<*, *> ?: emptyMap<Any, Any>()
        val enginesCfg = (data["engines"] as? List<*>) ?: emptyList<Any>()

        val engines = enginesCfg.mapNotNull { raw ->
            try {
                val map = raw as? Map<*, *> ?: return@mapNotNull null
                val name = (map["name"] as? String)?.lowercase() ?: return@mapNotNull null
                val enabled = (map["enabled"] as? Boolean) ?: true
                val cfg = (map["config"] as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { it.value as Any } ?: emptyMap()
                if (!enabled) return@mapNotNull null

                when (name) {
                    "keyword" -> {
                        val file = cfg["file"] as? String ?: "config/keywords.txt"
                        KeywordModerationEngine(java.io.File(file))
                    }
                    "simpleml" -> {
                        val rawKeys = (cfg["keywords"] as? List<*>)?.mapNotNull { it?.toString() }?.toSet() ?: emptySet()
                        SimpleMLModerationEngine(rawKeys, (cfg["threshold"] as? Number)?.toDouble() ?: 0.5)
                    }
                    "llm" -> {
                        // 如果调用方注入了 llmEngine，则使用它；否则跳过（需要用户在代码中手动注入）
                        llmEngine
                    }
                    else -> null
                }
            } catch (t: Throwable) {
                null
            }
        }.filterIsInstance<ModerationEngine>()

        return ModerationPipeline(engines)
    }
}
