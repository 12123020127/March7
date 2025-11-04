package com.app.moderation

import java.io.File
import org.slf4j.LoggerFactory

/**
 * KeywordModerationEngine - 基于关键词的简易审核器（文件驱动）
 *
 * 行为说明：
 * - 构造时从给定的文件读取关键词列表（每行一个），空行或注释行将被忽略。
 * - 调用 moderate(text) 时会按关键词列表顺序查找首个匹配项，并返回阻断结果（allowed=false）与 reason（包含匹配到的关键词）。
 * - 该引擎非常高效且可预测，但对词形变体、上下文或洗白词不敏感。适合用于明确的黑名单匹配场景或作为最底层快速过滤器。
 *
 * 文件和运维注意事项：
 * - 推荐把关键词文件放在配置目录（例如 backend/config/keywords.txt），并通过部署/配置流程定期更新。
 * - 文件读取在初始化阶段同步完成；若关键词会频繁变更，可考虑实现热重载或使用外部存储/数据库。
 *
 * 使用示例：
 *  val engine = KeywordModerationEngine(File("config/keywords.txt"))
 *  val res = engine.moderate("包含敏感词的文本")
 *
 * 作者：注释标准化（保留原始实现描述）
 */
class KeywordModerationEngine(private val keywordsFile: File) : ModerationEngine {
    private val logger = LoggerFactory.getLogger(KeywordModerationEngine::class.java)
    private val keywords: List<String>

    init {
        keywords = try {
            if (keywordsFile.exists()) {
                keywordsFile.readLines().map { it.trim() }.filter { it.isNotEmpty() }
            } else {
                logger.warn("Keywords file ${keywordsFile.absolutePath} not found; using empty list")
                emptyList()
            }
        } catch (t: Throwable) {
            logger.warn("Failed to read keywords file: ${t.message}")
            emptyList()
        }
    }

    override fun moderate(text: String): ModerationResult {
        val lower = text.lowercase()
        for (kw in keywords) {
            if (kw.isEmpty()) continue
            if (lower.contains(kw.lowercase())) {
                logger.info("Keyword moderation hit: '$kw' for text='${text.take(80)}'")
                return ModerationResult(false, "keyword block: $kw", 0.99)
            }
        }
        return ModerationResult(true, null, 1.0)
    }
}
