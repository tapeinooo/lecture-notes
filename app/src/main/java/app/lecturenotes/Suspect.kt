package app.lecturenotes

/**
 * 文字起こしの「あやしい所」を見つける。あやしい区間だけ、別の AI でもう一度聞き直す（Processor）。
 *  - 無音や音楽の所で AI が作り出す決まり文句（ご視聴ありがとうございました など）
 *  - 同じ言葉のくり返し
 *  - 章・節の直前の、書名ではない言葉（書名の聞き違い）・実在しない章や節
 *  - 聞き取れなかった所（…）・日本語にない文字
 */
object Suspect {
    enum class Reason(val weight: Int) { PHRASE(3), REPEAT(2), BOOK(3), VERSE(2), UNHEARD(1), SCRIPT(3) }

    private val PHRASE = Regex("ご視聴(?:いただき|くださり)?、?ありがとう|最後までご視聴|チャンネル登録|高評価を?お願い|字幕(?:提供|作成|視聴)")

    /** 区間まるごとがこれだけのとき（短い文）は、文字がなかったことにする */
    private val WHOLE = listOf(
        "ご視聴ありがとうございました", "ご清聴ありがとうございました", "チャンネル登録", "お疲れ様でした",
        "字幕", "最後までご視聴", "おやすみなさい",
    )
    private val NOISE_ONLY = Regex("^(?:[（(♪\\s]*(?:音楽|拍手|BGM|笑い声?)[）)♪。、\\s]*)+$")

    /** 同じ言葉が4回以上続く */
    private val REPEAT = Regex("(.{2,30}?)\\1{3,}")
    private val SENTENCE = Regex("(?<=[。！？!?\\n])")
    private val FOREIGN = Regex("[\\uAC00-\\uD7AF\\u0400-\\u04FF\\u0E00-\\u0E7F\\u0600-\\u06FF]")

    /** あやしい理由（なければ空） */
    fun reasons(text: String): Set<Reason> {
        if (text.isBlank()) return emptySet()
        val out = LinkedHashSet<Reason>()
        if (PHRASE.containsMatchIn(text)) out.add(Reason.PHRASE)
        if (REPEAT.containsMatchIn(text)) out.add(Reason.REPEAT)
        if (Scripture.unknownBooks(text).isNotEmpty()) out.add(Reason.BOOK)
        if (Scripture.findInvalid(text).isNotEmpty()) out.add(Reason.VERSE)
        if (text.contains('…') || text.contains("...")) out.add(Reason.UNHEARD)
        if (FOREIGN.containsMatchIn(text)) out.add(Reason.SCRIPT)
        return out
    }

    fun score(text: String): Int = reasons(text).sumOf { it.weight }

    /** 決まり文句の文と、同じ言葉のくり返しを取り除く */
    fun clean(text: String): String {
        val t = text.trim()
        val stripped = t.trim('。', '、', ' ', '　', '!', '！')
        if (stripped.length <= 25 && WHOLE.any { stripped.contains(it) }) return ""
        if (NOISE_ONLY.matches(t)) return ""
        val kept = if (!PHRASE.containsMatchIn(t)) t else t.split(SENTENCE).joinToString("") { s ->
            // 長い文（句点のない聞き取り）は、文ごと消すと中身まで消えるので残す
            if (s.length <= 60 && PHRASE.containsMatchIn(s)) "" else s
        }.trim()
        // 「無理無理無理」のような短い言葉は、本当にそう話していることがあるので残す
        val once = REPEAT.replace(kept) { m ->
            val unit = m.groupValues[1]
            if (unit.length >= 4 || unit.any { it in "。！？!?" }) unit else m.value
        }
        return if (NOISE_ONLY.matches(once)) "" else once
    }

    /**
     * 聞き直した結果の方が良いか。あやしい所が減っていて、文が大きく減っていないとき（別の AI が途中までしか
     * 聞き取れなかったものは採らない）。
     */
    fun better(old: String, new: String): Boolean {
        val n = clean(new)
        if (n.isBlank() || score(new) >= score(old)) return false
        return n.length >= clean(old).length * 0.6
    }

    /** 記録の中の、聞き直す候補（自分で直した区間・無音・端末内の仮の文字は除く） */
    fun targets(s: Session): List<Segment> = s.segments.filter { g ->
        g.edited == null && !g.silent && g.rawEngine != "local" && g.rawEngine != "error" &&
            !g.raw.isNullOrBlank() && reasons(g.raw).isNotEmpty()
    }
}
