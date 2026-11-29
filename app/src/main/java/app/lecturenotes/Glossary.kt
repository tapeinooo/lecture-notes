package app.lecturenotes

import android.content.Context
import java.io.File

/**
 * 用語集。1行に1語。「誤→正」と書くと直し方の例になる。# で始まる行は説明。
 */
object Glossary {
    private fun file(context: Context) = File(context.filesDir, "glossary.txt")

    fun default(context: Context): String =
        context.assets.open("glossary_default.txt").bufferedReader().use { it.readText() }

    fun load(context: Context): String {
        val f = file(context)
        if (!f.exists()) f.writeText(default(context))
        val text = f.readText()
        // 前の形（長い説明・同じ見出しのくり返し）なら、まとめ直して保存する
        val tidy = tidy(text)
        if (tidy != text) f.writeText(tidy)
        return tidy
    }

    /** いちばん上の説明（1行） */
    const val HEADER = "# 1行に1語。「誤→正」は直し方（例：聖霊→聖なる力）。# の行は見出し"

    /** 前の版の長い説明の行 */
    private fun isOldHeader(line: String) =
        line.startsWith("# 用語集（") || line.startsWith("# ・") || line == HEADER

    /**
     * まとめ直す：
     *  - いちばん上の長い説明を1行にする
     *  - 同じ見出し（# 直したところから など）が何度も出てくるものを1つにまとめ、同じ語の重なりを消す
     *  - 見出しの並びは、最初に出てきた順のまま
     */
    fun tidy(text: String): String {
        val order = ArrayList<String?>() // null = 見出しの前
        val items = LinkedHashMap<String?, LinkedHashSet<String>>()
        var cur: String? = null
        items[null] = LinkedHashSet()
        order.add(null)
        for (raw in text.lines()) {
            val line = raw.trim()
            if (line.isEmpty() || isOldHeader(line)) continue
            if (line.startsWith("#")) {
                cur = line.removePrefix("#").trim()
                if (cur !in items) { items[cur] = LinkedHashSet(); order.add(cur) }
                continue
            }
            items.getValue(cur).add(line)
        }
        val sb = StringBuilder(HEADER).append('\n')
        for (h in order) {
            val list = items.getValue(h)
            if (h == null) {
                if (list.isNotEmpty()) sb.append('\n').append(list.joinToString("\n")).append('\n')
                continue
            }
            if (list.isEmpty()) continue
            sb.append("\n# ").append(h).append('\n').append(list.joinToString("\n")).append('\n')
        }
        return sb.toString()
    }

    fun save(context: Context, text: String) {
        file(context).writeText(text)
        // 「誤→正」で正しい側が書名のものは、聖句の書名の言い換えとして覚える
        Scripture.setUserAliases(text)
    }

    fun reset(context: Context) = save(context, default(context))

    private fun entries(text: String) =
        text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }

    /** 正しい表記だけの一覧 */
    fun terms(text: String): List<String> = entries(text).map { line ->
        val i = line.indexOfAny(charArrayOf('→', '＞'))
        if (i >= 0) line.substring(i + 1).trim() else line
    }.filter { it.isNotEmpty() }.distinct()

    /** AI に渡す形 */
    fun forPrompt(text: String): String = entries(text).joinToString("\n")

    /** 短くした形（すぐの整形用）：「誤→正」を全部と、用語を決まった長さまで */
    fun forPromptCompact(text: String, maxChars: Int = 1200): String {
        val e = entries(text)
        val fixes = e.filter { it.contains('→') || it.contains('＞') }
        val terms = e.filter { !it.contains('→') && !it.contains('＞') }
        val sb = StringBuilder(fixes.joinToString("\n"))
        for (t in terms) {
            if (sb.length + t.length + 1 > maxChars) break
            if (sb.isNotEmpty()) sb.append('\n')
            sb.append(t)
        }
        return sb.toString()
    }

    /** Whisper の prompt（語彙のヒント。長すぎると効かないので短く） */
    fun whisperPrompt(text: String, maxChars: Int = 180): String {
        val sb = StringBuilder()
        for (t in terms(text)) {
            if (sb.length + t.length + 1 > maxChars) break
            if (sb.isNotEmpty()) sb.append('、')
            sb.append(t)
        }
        if (sb.isNotEmpty()) sb.append('。')
        return sb.toString()
    }

    /**
     * wol.jw.org の「用語集」などから貼り付けた文から、見出し語を取り出す。
     * 「見出し語＋説明」が1行のものと、見出し語の行の次に説明の行が来るものの両方に対応する。
     * 取り出した結果は、画面で確かめて直してから足す。
     */
    fun extractHeadwords(pasted: String): List<String> {
        val lines = pasted.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val stops = charArrayOf(' ', '　', '「', '（', '(', '：', ':', '，', ',', '、', '。', '—', '－', '\t')
        val out = LinkedHashSet<String>()
        fun add(w: String) {
            val t = w.trim().trimStart('・', '•', '*', '■', '◆', '●').trim().trimEnd('：', ':', '—', '－')
            if (t.length in 1..20 && t.any { !it.isDigit() } && !t.contains('。')) out.add(t)
        }
        lines.forEachIndexed { i, line ->
            val next = lines.getOrNull(i + 1)
            if (line.length <= 20 && !line.contains('。') && next != null && next.length > 20) {
                add(line)
            } else if (line.length > 20) {
                val cut = line.indexOfAny(stops)
                if (cut in 1..20) add(line.substring(0, cut))
            }
        }
        return out.toList()
    }

    /** 用語集にない語だけを、その見出しの欄に足す（見出しがなければ末尾に作る。見出しはくり返さない） */
    fun append(context: Context, words: List<String>, heading: String): Int {
        val cur = load(context)
        val have = terms(cur).toSet() + entries(cur).toSet()
        val add = words.map { it.trim() }.filter { it.isNotEmpty() && it !in have }.distinct()
        if (add.isEmpty()) return 0
        // 見出しの欄の終わりに足してから、まとめ直す（同じ見出しが2つになっても1つにまとまる）
        save(context, tidy(cur.trimEnd() + "\n\n# $heading\n" + add.joinToString("\n") + "\n"))
        return add.size
    }
}
