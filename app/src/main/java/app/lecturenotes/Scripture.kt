package app.lecturenotes


/**
 * 聖句の参照（例「ヨハネ 3:16」「コリント人への第一の手紙9章10節」「十章の五節」）を見つけて、
 * JW Library で開くリンクにし、「コリント第一9:10」の形にそろえる。
 * 本文は取りに行かない（jw.org の利用規約で、サイトから自動でデータを取り出すことは禁じられているため）。
 *
 * * 書名の見つけ方（書き直すときは wol.jw.org の言い方。聞き取りは前の言い方なども広く読む）：
 *  1. 「◯章◯節」「◯:◯」の直前の語を書名とみなす（いろいろな言い方を登録してある）
 *  2. 登録にない言い方でも、聞き間違いで少し違う程度なら近い書名に当てはめる（ひらがなも読む）
 *  3. 用語集の「誤→正」で、正しい側が書名のものは、書名の言い換えとして覚える
 *  4. 書名がなく「◯章◯節」だけのときは、同じ文の中で前に出てきた書名を使う（文には書名を書き足さない）
 */
object Scripture {
    /** 新世界訳の書名（wol.jw.org「聖書の各書の一覧」の言い方。並び＝書の番号） */
    val books = listOf(
        "創世記", "出エジプト記", "レビ記", "民数記", "申命記", "ヨシュア", "裁き人", "ルツ",
        "サムエル第一", "サムエル第二", "列王第一", "列王第二", "歴代第一", "歴代第二",
        "エズラ", "ネヘミヤ", "エステル", "ヨブ", "詩編", "格言", "伝道の書", "ソロモンの歌",
        "イザヤ", "エレミヤ", "哀歌", "エゼキエル", "ダニエル", "ホセア", "ヨエル", "アモス",
        "オバデヤ", "ヨナ", "ミカ", "ナホム", "ハバクク", "ゼパニヤ", "ハガイ", "ゼカリヤ", "マラキ",
        "マタイ", "マルコ", "ルカ", "ヨハネ", "使徒", "ローマ", "コリント第一", "コリント第二", "ガラテア",
        "エフェソス", "フィリピ", "コロサイ", "テサロニケ第一", "テサロニケ第二", "テモテ第一", "テモテ第二",
        "テトス", "フィレモン", "ヘブライ", "ヤコブ", "ペテロ第一", "ペテロ第二", "ヨハネ第一", "ヨハネ第二",
        "ヨハネ第三", "ユダ", "啓示",
    )

    /** 書き直すときの書名は wol.jw.org の言い方（books）。聞き取りは、前の言い方やほかの言い方も広く読む */
    private val builtIn: Map<String, Int> = buildMap {
        books.forEachIndexed { i, b -> put(b, i + 1) }
        // 前の言い方（「記」「書」の付く書名）
        val older = listOf(
            "ヨシュア記" to 6, "ルツ記" to 8, "サムエル記第一" to 9, "サムエル記第二" to 10, "列王記第一" to 11, "列王記第二" to 12,
            "歴代誌第一" to 13, "歴代誌第二" to 14, "エズラ記" to 15, "ネヘミヤ記" to 16, "エステル記" to 17, "ヨブ記" to 18,
            "イザヤ書" to 23, "エレミヤ書" to 24, "エゼキエル書" to 26, "ダニエル書" to 27, "ホセア書" to 28, "ヨエル書" to 29,
            "アモス書" to 30, "オバデヤ書" to 31, "ヨナ書" to 32, "ミカ書" to 33, "ナホム書" to 34, "ハバクク書" to 35,
            "ゼパニヤ書" to 36, "ハガイ書" to 37, "ゼカリヤ書" to 38, "マラキ書" to 39,
            "創世" to 1, "出エジプト" to 2, "レビ" to 3, "民数" to 4, "申命" to 5,
        )
        older.forEach { (n, b) -> put(n, b) }
        // 「第一」「第二」の聞き違い（「コリントナイチ9章」「ペテロ大地5:7」）。ふつうの言葉にはならないので、そのまま書名の言い方に入れる
        listOf("サムエル" to 9, "列王" to 11, "歴代" to 13, "コリント" to 46, "テサロニケ" to 52, "テモテ" to 54, "ペテロ" to 60, "ヨハネ" to 62).forEach { (n, b) ->
            listOf("ナイチ", "ダイイチ", "ダイチ", "大一", "大地", "代一", "台一", "題一", "第位置").forEach { put(n + it, b) }
            listOf("ダイニ", "大二", "代二", "台二", "題二", "第に").forEach { put(n + it, b + 1) }
        }
        // 第一・第二…の付く書（「コリント人への第一の手紙」「第1コリント」「コリント1」など）
        val ordinal = listOf(
            "サムエル" to 9, "サムエル記" to 9, "列王" to 11, "列王記" to 11, "歴代" to 13, "歴代誌" to 13,
            "コリント" to 46, "テサロニケ" to 52, "テモテ" to 54, "ペテロ" to 60, "ヨハネ" to 62,
        )
        for ((n, first) in ordinal) {
            val count = if (n == "ヨハネ") 3 else 2
            for (k in 0 until count) {
                val b = first + k
                for (o in listOf(listOf("一", "二", "三")[k], (k + 1).toString())) {
                    put("${n}第$o", b); put("第$o$n", b); put("$n$o", b)
                    put("${n}の第$o", b); put("${n}第${o}の手紙", b); put("${n}の第${o}の手紙", b)
                    put("${n}人への第${o}の手紙", b); put("${n}人への第$o", b); put("${n}人への手紙第$o", b)
                    put("${n}への第${o}の手紙", b); put("第$o${n}人への手紙", b)
                }
            }
        }
        // 手紙
        listOf(
            "ローマ" to 45, "ガラテア" to 48, "エフェソス" to 49, "エペソ" to 49, "フィリピ" to 50, "ピリピ" to 50,
            "コロサイ" to 51, "ヘブライ" to 58, "ヘブル" to 58,
        ).forEach { (n, b) -> put(n, b); put("${n}人への手紙", b); put("${n}人への", b); put("${n}の手紙", b) }
        listOf("テトス" to 56, "フィレモン" to 57).forEach { (n, b) -> put("${n}への手紙", b); put("${n}の手紙", b) }
        listOf("ヤコブ" to 59, "ユダ" to 65).forEach { (n, b) -> put("${n}の手紙", b); put("${n}書", b) }
        // 福音書
        listOf("マタイ" to 40, "マルコ" to 41, "ルカ" to 42, "ヨハネ" to 43).forEach { (n, b) ->
            put("${n}による福音書", b); put("${n}の福音書", b); put("${n}福音書", b); put("${n}による", b)
        }
        // そのほか
        put("裁き人の書", 7); put("士師記", 7); put("士師", 7)
        put("詩篇", 19); put("格言の書", 20); put("箴言", 20); put("伝道者の書", 21); put("伝道", 21); put("雅歌", 22)
        put("使徒行伝", 44); put("使徒の活動", 44); put("使徒たちの活動", 44)
        put("黙示録", 66); put("ヨハネの黙示録", 66); put("ヨハネへの啓示", 66); put("啓示の書", 66)
    }

    /**
     * 書名と音が同じ・似ている、ふつうの言葉（「刑事14:6」＝啓示、「革命4:25」＝格言）。
     * ふつうの文にも出る言葉なので、「◯章◯節」「◯:◯」のすぐ前にあり、その章・節が実在するときだけ書名とみなす。
     */
    private val homophones: List<Pair<String, Int>> = listOf(
        20 to "革命 確言 各言 核言 隔言 角言 カクゲン 確元", 66 to "刑事 掲示 啓次 計時 継時 形示 ケイジ 啓二 刑示",
        19 to "紙片 詩片 師編 私編 子編 詩変 シヘン", 44 to "使途 司徒 至徒 シト", 38 to "デカリア デカリヤ セカリヤ セカリア",
        21 to "伝導の書 電動の書 伝導書", 4 to "民衆記 民数機 民数期", 5 to "新明記 神明記 人命記 真命記 申命期", 1 to "創生記 創成期 創世期 創成記",
        7 to "裁きびと 捌き人 裁人",
    ).flatMap { (b, names) -> names.split(' ').map { toKatakana(it) to b } }.sortedByDescending { it.first.length }

    /** 用語集から覚えた言い方 → 書の番号 */
    @Volatile private var user: Map<String, Int> = emptyMap()

    private val aliases: Map<String, Int> get() = builtIn + user

    /** 長い言い方から順に（「ヨハネ第一」を「ヨハネ」より先に見る） */
    @Volatile private var sortedNames: List<Pair<String, Int>> = emptyList()

    /** sortedNames をカタカナにしたもの */
    @Volatile private var sortedKana: List<Pair<String, Int>> = emptyList()

    private fun rebuild() {
        sortedNames = aliases.entries.map { it.key to it.value }.sortedByDescending { it.first.length }
        sortedKana = sortedNames.map { toKatakana(it.first) to it.second }
    }

    /** 用語集の「誤→正」のうち、正しい側が書名のものを、書名の言い換えとして覚える */
    fun setUserAliases(glossary: String) {
        val m = HashMap<String, Int>()
        glossary.lines().map { it.trim() }.filter { !it.startsWith("#") }.forEach { line ->
            val i = line.indexOfAny(charArrayOf('→', '＞'))
            if (i <= 0) return@forEach
            val wrong = line.substring(0, i).trim()
            val right = line.substring(i + 1).trim().replace(" ", "")
            val b = builtIn[right] ?: return@forEach
            if (wrong.isNotEmpty() && wrong.length <= 20) m[wrong] = b
        }
        user = m
        rebuild()
    }

    init {
        rebuild()
    }

    // ---- 章・節の形（書名は別に探す）
    private const val END = "(?:\\s*(?:[-‐－–〜~～]|から)\\s*(\\d{1,3})(?:\\s*節)?|\\s*[,，、]\\s*(\\d{1,3})(?!\\d|\\s*[人年月日時分歳回個つ件冊])(?:\\s*節)?)?"
    private val cv = Regex("(\\d{1,3})\\s*(?:[章編篇]\\s*(?:の)?\\s*(\\d{1,3})\\s*(節)?|[:：]\\s*(\\d{1,3}))$END")

    /**
     * endVerse は「1-5」「9,10」の後ろの数（なければ null）。list = 「9,10」の形。
     * valid = 実在する章・節か。bookless = 文の中に書名がなく、前に出てきた書名を使ったもの
     */
    data class Ref(
        val start: Int, val end: Int, val book: Int, val chapter: Int, val verse: Int,
        val endVerse: Int? = null, val valid: Boolean = true, val list: Boolean = false, val bookless: Boolean = false,
    )

    // ---- 章ごとの節の数（assets/verse_counts.txt。実在しない「10:90」などを見分ける）
    @Volatile private var counts: List<IntArray>? = null

    /** 章ごとの節の数の表を読む（1行1書） */
    fun loadCounts(lines: List<String>) {
        counts = lines.filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line -> line.split(',').map { it.trim().toInt() }.toIntArray() }
    }

    fun init(context: android.content.Context) {
        runCatching { loadCounts(context.assets.open("verse_counts.txt").bufferedReader().readLines()) }
        runCatching { setUserAliases(Glossary.load(context)) }
    }

    /** 実在する章・節か（表がなければ true）。訳による節の数の違いを考えて 1 節まで余裕を見る */
    fun exists(book: Int, chapter: Int, verse: Int): Boolean {
        val c = counts ?: return true
        val chapters = c.getOrNull(book - 1) ?: return false
        val max = chapters.getOrNull(chapter - 1) ?: return false
        return verse in 1..(max + 1)
    }

    // ---- 漢数字・全角数字を半角数字に（元の位置との対応を残す）
    private const val KANJI_DIGITS = "〇一二三四五六七八九"

    private class Normalized(val text: String, val start: IntArray, val end: IntArray)

    private fun kanjiValue(seq: String): Int? {
        var total = 0
        var cur = 0
        for (ch in seq) {
            val d = KANJI_DIGITS.indexOf(ch)
            when {
                d >= 0 -> cur = cur * 10 + d
                ch == '十' -> { total += (if (cur == 0) 1 else cur) * 10; cur = 0 }
                ch == '百' -> { total += (if (cur == 0) 1 else cur) * 100; cur = 0 }
                else -> return null
            }
        }
        return total + cur
    }

    private fun normalize(s: String): Normalized {
        val sb = StringBuilder()
        val st = ArrayList<Int>()
        val en = ArrayList<Int>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (KANJI_DIGITS.indexOf(c) >= 0 || c == '十' || c == '百') {
                var j = i
                while (j < s.length && (KANJI_DIGITS.indexOf(s[j]) >= 0 || s[j] == '十' || s[j] == '百')) j++
                val v = kanjiValue(s.substring(i, j))
                // 「章」「節」の前の漢数字だけ変える（「コリント第一」などの書名はそのまま）
                var k2 = j
                while (k2 < s.length && (s[k2] == ' ' || s[k2] == '　')) k2++
                val beforeUnit = k2 < s.length && (s[k2] == '章' || s[k2] == '節' || s[k2] == '編' || s[k2] == '篇')
                if (v != null && v in 1..999 && beforeUnit) {
                    v.toString().forEach { d -> sb.append(d); st.add(i); en.add(j) }
                } else {
                    for (k in i until j) { sb.append(s[k]); st.add(k); en.add(k + 1) }
                }
                i = j
                continue
            }
            sb.append(if (c in '０'..'９') ('0' + (c - '０')) else c)
            st.add(i)
            en.add(i + 1)
            i++
        }
        return Normalized(sb.toString(), st.toIntArray(), en.toIntArray())
    }

    // ---- 書名を探す
    /** 比べるための形：ひらがな→カタカナ、「第1」→「第一」 */
    private fun toKatakana(s: String) = buildString { s.forEach { c -> append(if (c in 'ぁ'..'ゖ') c + 0x60 else c) } }
        .replace("第1", "第一").replace("第2", "第二").replace("第3", "第三")

    private fun isNameChar(c: Char) =
        c in 'ァ'..'ヶ' || c == 'ー' || c in 'ぁ'..'ゖ' || c in '一'..'龥' || c == '々' || c.isDigit() || c == '第'

    private fun distance(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val tmp = dp[j]
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return dp[b.length]
    }

    private val HEN = Regex("^\\d{1,3}\\s*[編篇]")

    /** 書名と章の間に入っていても飛ばす文字（空白・「の」・句読点・改行など） */
    private val SEP = charArrayOf(' ', '　', 'の', 'ノ', '、', '。', '，', '．', ',', '.', '・', '\n', '\t', '「', '」', '『', '』', '（', '）', '(', ')')

    /** 登録してある言い方にぴったり合う書名（ひらがなはカタカナにして比べる） */
    private fun exactBookBefore(prefix: String): Pair<Int, Int>? {
        val pk = toKatakana(prefix)
        for ((name, b) in sortedKana) {
            if (pk.endsWith(name)) return name.length to b
        }
        return null
    }

    /** 文の終わり（章・節の直前）にある書名。見つかれば（書名の長さ, 書の番号） */
    private fun bookBefore(prefix: String): Pair<Int, Int>? {
        // 1) 登録してある言い方
        exactBookBefore(prefix)?.let { return it }
        // 2) 聞き間違い：直前の語（書名に使う文字の続き）の終わりの部分を、近い書名に当てはめる
        var r = prefix.length
        while (r > 0 && isNameChar(prefix[r - 1]) && prefix.length - r < 14) r--
        val run = toKatakana(prefix.substring(r))
        var best: Triple<Int, Int, Int>? = null // (長さ, 書, 距離)
        for (len in minOf(run.length, 14) downTo 3) {
            val s = run.takeLast(len)
            for ((n, b) in sortedKana) {
                if (n.length < 3) continue
                val allow = if (n.length >= 5) 2 else 1
                if (kotlin.math.abs(n.length - s.length) > allow) continue
                val d = distance(s, n)
                if (d <= allow && (best == null || d < best.third || (d == best.third && len > best.first))) best = Triple(len, b, d)
            }
        }
        return best?.let { it.first to it.second }
    }

    /** 実在するものも、しないものも含めて全部 */
    fun findAll(text: String): List<Ref> {
        if (text.isEmpty()) return emptyList()
        val n = normalize(text)
        val t = n.text
        fun orig(a: Int, b: Int) = n.start[a] to n.end[b - 1]
        val out = ArrayList<Ref>()
        var lastBook: Int? = null
        var lastBookPos = -1
        var lastEnd = -1 // 前の参照の終わり（正規化した文の位置）
        val taken = ArrayList<IntRange>() // 参照にした範囲（正規化した文の位置）
        val anchors = ArrayList<Triple<Int, Int, Int>>() // （終わりの位置, 書, 章）：あとの「3節」だけの言い方に使う
        for (m in cv.findAll(t)) {
            val ch = m.groupValues[1].toInt()
            val viaChapter = m.groupValues[2].isNotEmpty()
            val v = (m.groupValues[2].ifEmpty { m.groupValues[4] }).toIntOrNull() ?: continue
            val hasSetsu = m.groupValues[3].isNotEmpty()
            val ev = (m.groupValues[5].toIntOrNull() ?: m.groupValues[6].toIntOrNull())?.takeIf { it > v }
            val list = m.groupValues[6].isNotEmpty() && ev != null
            // 直前の書名（間の空白・「の」は飛ばす）
            val prefixRaw = t.substring(maxOf(0, m.range.first - 30), m.range.first)
            var prefix = prefixRaw.trimEnd(' ', '　', 'の', 'ノ')
            var found = bookBefore(prefix)
            if (found == null) {
                // 整形で書名と章の間に句読点が入ったもの（「コリント第一、9:10」「ヨハネ。3章16節」）。
                // 聞き間違いの当てはめはせず、登録してある書名にぴったり合うときだけ
                val p2 = prefixRaw.trimEnd(*SEP)
                if (p2.length < prefix.length) {
                    exactBookBefore(p2)?.let { found = it; prefix = p2 }
                }
            }
            // 書名と音が同じ、ふつうの言葉（「刑事14:6」）：その章・節が実在するときだけ
            if (found == null) homophoneBefore(prefix)?.takeIf { exists(it.second, ch, v) }?.let { found = it }
            val gap = prefixRaw.length - prefix.length
            val fb = found
            // 詩編は「23編1節」と言う
            val viaHen = HEN.containsMatchIn(m.value)
            val (start, book, bookless) = when {
                fb != null -> Triple(m.range.first - gap - fb.first, fb.second, false)
                // 書名のない「◯編◯節」は詩編
                viaHen && hasSetsu -> Triple(m.range.first, 19, false)
                // 書名がない「◯章◯節」は、前に出てきた書名を使う（時刻と区別するため「章」「節」が必要）
                viaChapter && hasSetsu -> {
                    val b = mentionedBefore(t, m.range.first, lastBook, lastBookPos) ?: continue
                    Triple(m.range.first, b, true)
                }
                else -> continue
            }
            if (start < lastEnd) continue
            val (a, bEnd) = orig(start.coerceAtLeast(0), m.range.last + 1)
            out.add(Ref(a, bEnd, book, ch, v, ev, exists(book, ch, v) && (ev == null || exists(book, ch, ev)), list, bookless))
            taken.add(start.coerceAtLeast(0)..m.range.last)
            anchors.add(Triple(m.range.last, book, ch))
            lastBook = book
            lastBookPos = m.range.last
            lastEnd = m.range.last + 1
        }
        fun free(r: IntRange) = taken.none { it.first <= r.last && r.first <= it.last }
        // 章だけ（「啓示の17章」）：書名がはっきりあるときだけ。章へのリンク（verse = 0）
        for (m in CH_ONLY.findAll(t)) {
            if (!free(m.range)) continue
            val (start, book) = exactBookAt(t, m.range.first) ?: continue
            val ch = m.groupValues[1].toInt()
            val (a, bEnd) = orig(start, m.range.last + 1)
            out.add(Ref(a, bEnd, book, ch, 0, valid = chapterExists(book, ch)))
            taken.add(start..m.range.last)
            anchors.add(Triple(m.range.last, book, ch))
        }
        // 節だけ（「3節」「3節から5節」）：少し前（400字以内）に章の言い方があれば、その章の節にする
        anchors.sortBy { it.first }
        for (m in VS_ONLY.findAll(t)) {
            if (!free(m.range)) continue
            // 討議で記事の節（段落）の朗読を頼むとき（「5節をお願いします」）は、聖句の節ではない
            if (ASK_READING.matchesAt(t, m.range.last + 1)) continue
            val anc = anchors.lastOrNull { it.first < m.range.first && m.range.first - it.first <= 400 } ?: continue
            // 「43、44節」は前の数から（pre）
            val last = m.groupValues[2].toInt()
            val pre = m.groupValues[1].toIntOrNull()?.takeIf { it < last && m.groupValues[3].isEmpty() && m.groupValues[4].isEmpty() }
            if (pre == null && m.groupValues[1].isNotEmpty()) continue
            val v = pre ?: last
            val ev = if (pre != null) last else (m.groupValues[3].toIntOrNull() ?: m.groupValues[4].toIntOrNull())?.takeIf { it > v }
            val list = pre != null || (m.groupValues[4].isNotEmpty() && ev != null)
            val (a, bEnd) = orig(m.range.first, m.range.last + 1)
            out.add(Ref(a, bEnd, anc.second, anc.third, v, ev, exists(anc.second, anc.third, v) && (ev == null || exists(anc.second, anc.third, ev)), list))
            taken.add(m.range)
        }
        return out.sortedBy { it.start }
    }

    private val ASK_READING = Regex("\\s*(?:の?朗読)?\\s*を?、?お願い")

    private fun homophoneBefore(prefix: String): Pair<Int, Int>? {
        val pk = toKatakana(prefix)
        return homophones.firstOrNull { pk.endsWith(it.first) }?.let { it.first.length to it.second }
    }

    /** 「◯:◯」の前に来ても、書名の聞き違いではない言葉 */
    private val NOT_BOOK = Regex("(?:聖句|朗読|主題|資料|範囲|午前|午後|時刻|時間|前半|後半|最後|最初|次|第|章|節|編|今日|本日|同|等|中|前|後|上|下|間)$")

    /** 章・節の直前にある、書名のようで書名ではない言葉（書名の聞き違いの疑い。「オリンタ第19:19」など） */
    fun unknownBooks(text: String): List<String> {
        val t = normalize(text).text
        val known = findAll(text)
        val out = ArrayList<String>()
        for (m in cv.findAll(t)) {
            val prefix = t.substring(maxOf(0, m.range.first - 14), m.range.first).trimEnd(' ', '　')
            // カタカナ・漢字の続きだけを見る（ひらがなの助詞のあとの「◯:◯」は、書名を言わなかっただけ）
            val run = prefix.takeLastWhile { it in 'ァ'..'ヶ' || it == 'ー' || it in '一'..'龥' || it == '々' }
            if (run.length < 2 || (NOT_BOOK.containsMatchIn(run) && !run.any { it in 'ァ'..'ヶ' })) continue
            if (bookBefore(prefix) != null || homophoneBefore(prefix) != null) continue
            out.add(run)
        }
        return if (known.isEmpty() && out.isEmpty()) emptyList() else out
    }

    // 章だけ・節だけの言い方
    private val CH_ONLY = Regex("(\\d{1,3})\\s*[章編篇](?!\\s*の?\\s*\\d)")
    private val VS_ONLY = Regex("(?<![\\d:：])(?:(\\d{1,3})\\s*[,，、]\\s*)?(\\d{1,3})\\s*節$END")

    /** pos の直前の、登録してある書名にぴったり合う書名（始まりの位置, 書）。聞き間違いの当てはめはしない */
    private fun exactBookAt(t: String, pos: Int): Pair<Int, Int>? {
        val prefixRaw = t.substring(maxOf(0, pos - 30), pos)
        for (p in listOf(prefixRaw.trimEnd(' ', '　', 'の', 'ノ'), prefixRaw.trimEnd(*SEP))) {
            val f = exactBookBefore(p) ?: continue
            return (pos - (prefixRaw.length - p.length) - f.first) to f.second
        }
        return null
    }

    fun chapterExists(book: Int, chapter: Int): Boolean {
        val c = counts ?: return true
        return (c.getOrNull(book - 1)?.getOrNull(chapter - 1) ?: 0) > 0
    }

    private fun lastVerse(book: Int, chapter: Int): Int = counts?.getOrNull(book - 1)?.getOrNull(chapter - 1) ?: 1

    /** pos より前に出てきた書名（参照の書名か、文の中の書名） */
    private fun mentionedBefore(t: String, pos: Int, lastBook: Int?, lastBookPos: Int): Int? {
        val before = toKatakana(t.substring(0, pos))
        var best: Pair<Int, Int>? = null // (位置, 書)
        for ((name, b) in sortedKana) {
            val k = before.lastIndexOf(name)
            if (k >= 0 && (best == null || k > best.first)) best = k to b
        }
        return when {
            best != null && best.first > lastBookPos -> best.second
            lastBook != null -> lastBook
            else -> best?.second
        }
    }

    /** リンクにする参照（実在するものだけ） */
    fun find(text: String): List<Ref> = findAll(text).filter { it.valid }

    /** 実在しない参照（「10:90」など。整形の誤りを見つけるのに使う） */
    fun findInvalid(text: String): List<Ref> = findAll(text).filter { !it.valid }

    /** 「コリント第一9:10」の形（書名がなかったものは「9:10」） */
    fun canonical(r: Ref): String {
        val tail = when {
            r.endVerse == null -> ""
            r.list -> ",${r.endVerse}"
            else -> "-${r.endVerse}"
        }
        val head = if (r.bookless) "" else books[r.book - 1]
        // 章だけのとき「啓示17章」
        if (r.verse == 0) return "$head${r.chapter}${if (r.book == 19) "編" else "章"}"
        return "$head${r.chapter}:${r.verse}$tail"
    }

    /** 文の中の聖句を「コリント第一9:10」の形に書き直す */
    fun normalizeRefs(text: String): String {
        // 「黙示録」は新世界訳の書名「啓示」にする（AI が言い換えてしまうことがある）
        val text = text.replace(Regex("ヨハネへの啓示の書|ヨハネの黙示録|ヨハネ黙示録|黙示録"), "啓示")
        val refs = find(text)
        val sb = StringBuilder(text)
        for (r in refs.sortedByDescending { it.start }) sb.replace(r.start, r.end, canonical(r))
        // 書名が分からない・表にないものも、「◯章◯節」「◯編◯節」の形は文に残さず「12:1」の形にする
        val cv = LEFT_CV.replace(sb.toString()) { m ->
            val c = num(m.groupValues[1]) ?: return@replace m.value
            val v = num(m.groupValues[2]) ?: return@replace m.value
            val to = m.groupValues[3].ifEmpty { null }?.let(::num)
            val and = m.groupValues[4].ifEmpty { null }?.let(::num)
            "$c:$v" + when {
                to != null -> "-$to"
                and != null -> ",$and"
                else -> ""
            }
        }
        // 章・節だけのとき（「一章」「三節」）も漢数字・全角の数字は使わない（「1章」「3節」）
        return ONE_UNIT.replace(cv) { m -> num(m.groupValues[1])?.let { "$it${m.groupValues[2]}${m.groupValues[3]}" } ?: m.value }
    }

    private val ONE_UNIT = Regex("([〇一二三四五六七八九十百]{1,6}|[０-９]{1,3})(\\s*)([章節編篇])")

    private const val NUM = "([0-9０-９〇一二三四五六七八九十百]{1,6})"
    private val LEFT_CV = Regex(
        "$NUM\\s*[章編篇]\\s*の?\\s*$NUM\\s*節(?:\\s*(?:から|[-‐－–〜~～])\\s*$NUM\\s*節?|\\s*[、,，]\\s*$NUM\\s*節)?",
    )

    /** 「23」「２３」「二十三」を数に */
    private fun num(s: String): Int? {
        val d = s.map { c -> if (c in '０'..'９') '0' + (c - '０') else c }.joinToString("")
        return (d.toIntOrNull() ?: kanjiValue(d))?.takeIf { it in 1..999 }
    }

    /** JW Library の聖句の番号（書・章・節を 2・3・3 桁で。例 ヨハネ 3:16 → 43003016）。範囲は「-」でつなぐ */
    private fun bibleParam(r: Ref): String {
        fun code(v: Int) = "%02d%03d%03d".format(r.book, r.chapter, v)
        // 章だけのときは、その章の全部の節
        if (r.verse == 0) return "${code(1)}-${code(lastVerse(r.book, r.chapter))}"
        return if (r.endVerse != null) "${code(r.verse)}-${code(r.endVerse)}" else code(r.verse)
    }

    /** JW Library アプリで開く（日本語・新世界訳） */
    fun jwLibraryUri(r: Ref) = "jwlibrary:///finder?wtlocale=J&pub=nwtsty&bible=${bibleParam(r)}"

    /** JW Library がないとき・書き出しの文章用（jw.org の「探す」リンク。JW Library があればそちらで開く端末もある） */
    fun webUrl(r: Ref) = "https://www.jw.org/finder?wtlocale=J&prefer=lang&pub=nwtsty&bible=${bibleParam(r)}"

    /** 章のページ（前からの形。残しておく） */
    fun url(book: Int, chapter: Int) = "https://wol.jw.org/ja/wol/b/r7/lp-j/nwtsty/$book/$chapter"

    /** 聖句を開く：JW Library → だめなら jw.org */
    fun open(context: android.content.Context, r: Ref) {
        val app = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(jwLibraryUri(r)))
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(app)
        } catch (e: android.content.ActivityNotFoundException) {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(webUrl(r)))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
