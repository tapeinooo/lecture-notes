package app.lecturenotes

/** 記録の文の中を探す。区間（約15秒）の境目をまたぐ言葉も見つかるよう、段落の文で探す */
object Search {
    /** 見つかった所：何番目の段落の、何文字目か */
    data class Hit(val row: Int, val pos: Int)

    fun hits(rows: List<String>, query: String): List<Hit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<Hit>()
        rows.forEachIndexed { i, t ->
            var from = 0
            while (true) {
                val k = t.indexOf(q, from, ignoreCase = true)
                if (k < 0) break
                out.add(Hit(i, k))
                from = k + q.length
            }
        }
        return out
    }

    /** 一覧に出す、前後の文 */
    data class Snippet(val before: String, val word: String, val after: String)

    fun snippet(text: String, pos: Int, length: Int, head: Int = 12, tail: Int = 36): Snippet {
        val end = (pos + length).coerceAtMost(text.length)
        // 改行（話し手の切れ目）はまたがない
        val from = maxOf(pos - head, text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (pos == 0) 0 else it + 1 })
        val to = minOf(end + tail, text.indexOf('\n', end).let { if (it < 0) text.length else it })
        return Snippet(
            (if (from > 0 && text[from - 1] != '\n') "…" else "") + text.substring(from, pos).trimStart(),
            text.substring(pos, end),
            text.substring(end, to).trimEnd() + if (to < text.length && text[to] != '\n') "…" else "",
        )
    }

    /** 1つの記録で見つかったもの。題・話し手・ラベルだけに合ったときは count = 0 */
    data class Found(val count: Int, val snippets: List<Snippet>)

    data class Result(val query: String, val bySession: Map<String, Found>)

    /** 段落に直した文。変わっていない記録は、もう一度作らない */
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Pair<Session, List<String>>>()

    private fun textOf(s: Session): List<String> =
        cache[s.id]?.takeIf { it.first === s }?.second
            ?: Transcript.paragraphs(s).map { it.text }.also { cache[s.id] = s to it }

    fun find(s: Session, query: String, show: Int = 3): Found? {
        val q = query.trim()
        if (q.isEmpty()) return null
        val rows = textOf(s)
        val hits = hits(rows, q)
        if (hits.isEmpty()) {
            val named = s.title.contains(q, true) || s.speaker.contains(q, true) || s.labels.any { it.contains(q, true) }
            return if (named) Found(0, emptyList()) else null
        }
        return Found(hits.size, hits.take(show).map { snippet(rows[it.row], it.pos, q.length) })
    }

    /** 全部の記録から探す（時間がかかるので裏で呼ぶ） */
    fun all(sessions: List<Session>, query: String): Result {
        cache.keys.retainAll(sessions.map { it.id }.toSet())
        return Result(query, sessions.mapNotNull { s -> find(s, query)?.let { s.id to it } }.toMap())
    }
}
