package app.lecturenotes

/**
 * 「文字起こしからやり直す」。先に文を消さず、新しい文が届いた区間から1つずつ入れ替える
 * （無料枠が足りなくても、前の文が残るように）。自分で直した文は変えない。
 */
object Redo {
    fun waiting(g: Segment): Boolean = g.redo && g.edited == null && !g.silent

    fun count(s: Session): Int = s.segments.count(::waiting)

    /** やり直す区間（無音の所と、自分で直した所は除く） */
    fun targets(s: Session): List<Segment> = s.segments.filter { !it.silent && it.edited == null }

    fun mark(g: Segment): Segment = when {
        g.silent || g.edited != null -> g
        // まだ文字になっていない・端末内の仮の文字：ふだんの清書がこれから来る
        g.raw == null || g.rawEngine == "local" -> g
        g.rawEngine == "error" -> g.copy(raw = null, rawEngine = null, formatted = null, polished = false, error = null)
        else -> g.copy(redo = true)
    }

    fun cancel(g: Segment): Segment = if (g.redo) g.copy(redo = false) else g

    /** 新しく聞き取った文に入れ替える */
    fun apply(g: Segment, text: String, provider: String, model: String): Segment = when {
        text == g.raw -> g.copy(redo = false)
        // 今度は何も聞き取れなかった：前の文があやしくなければ残す
        text.isBlank() && !g.raw.isNullOrBlank() && Suspect.reasons(g.raw).isEmpty() -> g.copy(redo = false)
        // 文が変わったので、整形からやり直す
        else -> g.copy(
            raw = text, rawEngine = provider, rawModel = model,
            formatted = null, formatModel = null, polished = false, error = null, redo = false,
        )
    }
}
