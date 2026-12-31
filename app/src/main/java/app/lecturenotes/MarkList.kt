package app.lecturenotes

/** マーカーの一覧。画面で1本に見えるもの（区間ごとに分けて保存した長いマーカー）は、1つにまとめる */
object MarkList {
    /**
     * row・pos：何番目の段落の、何文字目から始まるか（押したときにそこへ飛ぶ）。
     * lost：文が書き換わって、画面では区間の最後に 🖍 で残っている語句
     */
    data class Item(val row: Int, val pos: Int, val timeMs: Long, val color: Char, val text: String, val lost: Boolean = false)

    private class Bar(val start: Int, var end: Int, val color: Char, val seg: Segment)

    fun has(s: Session): Boolean = s.segments.any { it.highlights.isNotEmpty() }

    fun items(rows: List<Transcript.Para>): List<Item> {
        // 段落の切れ目が入って、どの部品の中にもそのままでは見つからない語句を見分けるため、先に見つかったものを数える
        val seen = HashSet<Pair<Int, String>>()
        val last = HashMap<Int, Pair<Int, Int>>() // 区間 → 最後に出てくる段落と、その部品の終わり
        val out = ArrayList<Item>()
        val segs = LinkedHashMap<Int, Segment>()
        rows.forEachIndexed { i, p ->
            val bars = ArrayList<Bar>()
            val text = p.text
            var pos = 0
            for (pc in p.pieces) {
                if (pc.kind == Transcript.Kind.MARK || pc.kind == Transcript.Kind.TIME) continue
                val g = pc.seg
                if (g != null) {
                    segs[g.index] = g
                    last[g.index] = i to (pos + pc.text.length)
                    for (e in g.highlights) {
                        val (c, h) = Marker.parse(e)
                        val at = if (h == Marker.WHOLE) listOf(pc.text.indices) else Marker.find(pc.text, h)
                        if (at.isNotEmpty()) seen.add(g.index to e)
                        at.forEach { bars.add(Bar(pos + it.first, pos + it.last + 1, c, g)) }
                    }
                }
                pos += pc.text.length
            }
            // つながって見える同じ色を1本に
            for ((c, list) in bars.groupBy { it.color }) {
                var cur: Bar? = null
                fun close() {
                    val b = cur ?: return
                    val t = text.substring(b.start, b.end).replace('\n', ' ').trim()
                    if (t.isNotEmpty()) out.add(Item(i, b.start, b.seg.startMs, c, t))
                }
                for (b in list.sortedBy { it.start }) {
                    val k = cur
                    if (k != null && (b.start <= k.end || (k.end until b.start).all { text[it].isWhitespace() })) k.end = maxOf(k.end, b.end)
                    else { close(); cur = Bar(b.start, b.end, c, b.seg) }
                }
                close()
            }
        }
        // 文が書き換わって見つからなくなった語句も、一覧から消さない
        for (g in segs.values) for (e in g.highlights) {
            if (g.index to e in seen) continue
            val (c, h) = Marker.parse(e)
            val (row, end) = last[g.index] ?: continue
            out.add(Item(row, end, g.startMs, c, h, lost = true))
        }
        // 同じ区間に同じ語句が何度も出てくるときは、1つだけ
        return out.sortedWith(compareBy({ it.row }, { it.pos }, { !it.lost })).distinctBy { Triple(it.timeMs, it.color, it.text) }
    }

    private val cache = java.util.concurrent.ConcurrentHashMap<String, Pair<Session, List<Item>>>()

    /** 1つの記録のマーカー。変わっていない記録は、もう一度集めない */
    fun of(s: Session): List<Item> = if (!has(s)) emptyList() else
        cache[s.id]?.takeIf { it.first === s }?.second ?: items(Transcript.paragraphs(s)).also { cache[s.id] = s to it }
}
