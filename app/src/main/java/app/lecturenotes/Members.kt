package app.lecturenotes

import android.content.Context
import java.io.File

/**
 * 成員の名前（討議の注解をする人）。スマホの中だけに置く（リポジトリには入れない）。
 * 野外奉仕グループ成員表などから表ごとコピーして貼れば、名前だけを取り出す。
 * 討議の文字起こし・整形で、名前の聞き間違いを直し、注解の行の頭に「田中兄弟：」を付けるのに使う。
 */
object Members {
    const val LABEL = "討議"

    private fun file(ctx: Context) = File(ctx.filesDir, "members.txt")

    fun load(ctx: Context): List<String> =
        file(ctx).takeIf { it.exists() }?.readLines()?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    fun save(ctx: Context, names: List<String>) {
        file(ctx).writeText(names.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n"))
    }

    /** 表の見出しなど、名前ではない言葉 */
    private val NOT_NAME = Regex("^(監督|補佐|合計|司会|グループ|.*会衆.*|.*グループ.*|.*～.*|\\d+.*)$")

    /**
     * 貼り付けた文（表をコピーしたもの・1行1人・読点区切りなど）から、名前らしいものを取り出す。
     * 数字・見出し（監督・補佐・合計・〜会衆〜グループ）は外す。グループの名前（地名）は外せないので、画面で消してもらう
     */
    fun parse(pasted: String): List<String> =
        pasted.split(Regex("[\\t\\n\\r,，、]+")).map { it.trim().replace(Regex("\\s+"), "") }
            .filter { it.length in 2..10 && it.none { c -> c.isDigit() } && !NOT_NAME.matches(it) }
            .distinct()

    /** 姓（日本の名前は、最初の2文字を姓とみなす目安。3文字以上の姓もあるので、AI には氏名も渡す） */
    private fun surname(n: String) = if (n.length >= 4) n.take(2) else n.take(n.length - 1).ifEmpty { n }

    /** AI に渡す形（氏名を並べる） */
    fun forPrompt(names: List<String>): String = names.joinToString("、")

    /** Whisper に渡す短い形（よく呼ばれる「姓＋兄弟・姉妹」の姓を並べる） */
    fun surnames(names: List<String>, max: Int = 120): String {
        val sb = StringBuilder()
        for (s in names.map(::surname).distinct()) {
            if (sb.length + s.length + 1 > max) break
            if (sb.isNotEmpty()) sb.append('、')
            sb.append(s)
        }
        return sb.toString()
    }
}
