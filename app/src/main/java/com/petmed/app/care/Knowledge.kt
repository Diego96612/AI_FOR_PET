package com.petmed.app.care

import android.content.Context

/**
 * 團隊整理的公開衛教資料（assets/動物保健依據(全).txt，出處：ASPCA、VCA、Cornell、AAFP／ISFM 等）。
 * AI 回答前先從這裡挑出最相關的幾段給它讀，AI 只能依這些段落回答。
 */
object Knowledge {

    data class Chunk(val title: String, val text: String)

    @Volatile private var cache: List<Chunk>? = null

    fun chunks(c: Context): List<Chunk> = cache ?: synchronized(this) {
        cache ?: load(c).also { cache = it }
    }

    private fun load(c: Context): List<Chunk> {
        val raw = c.assets.open("動物保健依據(全).txt").bufferedReader().use { it.readText() }
        return split(raw)
    }

    /** 依空白行切段，太短的段落併入下一段；段落第一行當標題（可單元測試）。 */
    fun split(raw: String): List<Chunk> {
        val blocks = raw.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        val out = mutableListOf<Chunk>()
        val sb = StringBuilder()
        blocks.forEach { b ->
            if (sb.isNotEmpty()) sb.append("\n")
            sb.append(b)
            if (sb.length >= 200) { out += toChunk(sb.toString()); sb.clear() }
        }
        if (sb.isNotEmpty()) out += toChunk(sb.toString())
        return out
    }

    private fun toChunk(t: String) = Chunk(t.lineSequence().first().trim().take(40), t.take(1200))

    /**
     * 找出和問題最相關的段落：用問題裡的 2 字詞比對標題與內容，標題命中加重。
     * [species] 傳「貓」或「狗」時，只找該物種。
     */
    fun search(c: Context, question: String, species: String? = null, limit: Int = 3): List<Chunk> =
        rank(chunks(c), question, species, limit)

    fun rank(all: List<Chunk>, question: String, species: String?, limit: Int): List<Chunk> {
        val q = question.filter { !it.isWhitespace() }
        val grams = (0 until (q.length - 1).coerceAtLeast(0)).map { q.substring(it, it + 2) }.toSet()
        if (grams.isEmpty()) return emptyList()
        return all.asSequence()
            .filter { ch -> species == null || ch.text.contains(species) || !(ch.text.contains("貓") || ch.text.contains("狗") || ch.text.contains("犬")) || (species == "狗" && ch.text.contains("犬")) }
            .map { ch -> ch to grams.sumOf { g -> (if (ch.title.contains(g)) 3 else 0) + (if (ch.text.contains(g)) 1 else 0) } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }
}
