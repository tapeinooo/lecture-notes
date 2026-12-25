package app.lecturenotes

/**
 * ほめたい人：集会の話・実演・注解をした人と、その人が言ったことを取り出す。
 *  - 討議：行の頭の名前（「田中姉妹：…」）ごとに1つの注解
 *  - 会話：実演をした人（付けた名前か、話し手の欄の名前）
 *  - そのほか：話し手（話・司会）
 * ♥ を付けたものは、記録（Session.praises）に、言ったことと一緒に残す。
 */
object Praise {
    enum class Kind(val label: String) { TALK("話"), HOST("司会"), DEMO("実演"), COMMENT("注解") }

    /**
     * 記録から取り出した1つ。key は記録の中で変わらない名前（区間の番号は、前を消しても変わらない）。
     * who = 名簿と照らした名前、title = 兄弟・姉妹など、called = 文の中の呼び方
     */
    data class Part(
        val key: String, val who: String, val title: String, val called: String, val kind: Kind,
        val text: String, val segIndex: Int?,
    ) {
        val name get() = who + title
    }

    /** 画面に出す1つ。note = ♥ を付けてあれば、その中身。hint = AI が考えた良かった点 */
    data class Item(val part: Part, val note: Note?, val hint: String?)

    /** ♥ を付けたもの。memo = 自分のひと言、toldAt = 伝えた日時（0 = まだ） */
    data class Note(val part: Part, val at: Long, val memo: String = "", val toldAt: Long = 0)

    const val UNKNOWN = "注解"
    private val LETTER = Regex("^[Ａ-ＺA-Z]$")
    private val TITLE = Regex("(兄弟|姉妹|さん|くん|ちゃん)$")
    /** 話し手の欄の書き方：「田中B」＝兄弟、「田中S」＝姉妹 */
    private val INITIAL = Regex("^(.+?)([BＢSＳ])$")

    // ---- 名前を名簿と照らす

    private const val OLD = "栁澤﨑髙邊邉齋齊齎濵濱嶋嶌渕廣德惠眞"
    private const val NEW = "柳沢崎高辺辺斎斎斎浜浜島島淵広徳恵真"
    private fun plain(s: String) = buildString { s.forEach { c -> val i = OLD.indexOf(c); append(if (i >= 0) NEW[i] else c) } }

    fun splitTitle(called: String): Pair<String, String> {
        val m = TITLE.find(called) ?: return called to ""
        val base = called.substring(0, m.range.first)
        return if (base.isEmpty()) called to "" else base to m.value
    }

    /** 呼び方に合う成員（氏名そのもの → 姓で始まる → 名だけ） */
    fun candidates(called: String, members: List<String>): List<String> {
        val b = plain(splitTitle(called).first)
        if (b.isEmpty() || called == UNKNOWN) return emptyList()
        members.filter { plain(it) == b }.ifEmpty { null }?.let { return it }
        members.filter { plain(it).startsWith(b) }.ifEmpty { null }?.let { return it }
        return if (b.length >= 2) members.filter { plain(it).endsWith(b) } else emptyList()
    }

    /** 呼び方 →（名前, 敬称）。成員が1人に決まれば氏名に、決まらなければ呼び方のまま（「田中姉妹」など） */
    fun resolve(called: String, members: List<String>): Pair<String, String> {
        val (base, title) = splitTitle(called)
        val c = candidates(called, members)
        return when {
            c.size == 1 -> c[0] to title
            // 決まらないときは、敬称まで含めて1つの名前とみなす（同じ姓の兄弟と姉妹を混ぜない）
            title.isNotEmpty() -> (base + title) to ""
            else -> base to ""
        }
    }

    /** 話し手の欄（「田中B」「鈴木花子　高橋」「田中B 会衆の名前」）から人を取り出す */
    fun people(speaker: String, each: Boolean): List<String> {
        val t = speaker.split(Regex("[\\s　、,・／/]+")).filter { it.isNotBlank() }
        if (t.isEmpty()) return emptyList()
        fun called(x: String) = INITIAL.find(x)?.let { m -> m.groupValues[1] + if (m.groupValues[2] in "BＢ") "兄弟" else "姉妹" } ?: x
        // 会話のほかは1人。名前のあとは会衆の名前など
        return if (each) t.map(::called).distinct() else listOf(called(t.firstOrNull { INITIAL.matches(it) } ?: t[0]))
    }

    // ---- 注解の終わり（司会者の言葉が同じ行に続いていることがある）

    private val HOST = Regex(
        "^(?:はい、?|うん、?|本当に、?|まさに、?)*(?:" +
            "(?:どうも)?ありがとうございま(?:す|した)|(?:そう|その通り|本当に?そう|大事な点|いい(?:点|注解|コメント))(?:です|でした)(?:ね|よね)?[。、]?$|" +
            "(?:とても|本当に|非常に)?(?:大事|大切|深い|素晴らしい|すてき|素敵)(?:な(?:こと|点|お話|言葉))?です(?:ね|よね)[。、]?$|" +
            "考えさせられます|よく分かりました|時間になりました|(?:では|それでは|続いて|次に)、?(?:次|今度|\\d+節|質問|\\S{1,8}(?:兄弟|姉妹))|" +
            "(?:Zoom|ズーム)(?:の|から)|(?:\\S{1,10}(?:兄弟|姉妹|さん)[、。]?\\s*)+(?:お願い(?:し|いた)ます)?[。、]?$)",
        RegexOption.IGNORE_CASE,
    )

    /** 注解のあとに続く司会者の言葉を落とす。注解の始めの「そうですね」は本人の言葉なので、20字を過ぎてから見る */
    fun trimHost(text: String): String {
        val out = StringBuilder()
        for (s in text.split(Regex("(?<=[。？！?!])"))) {
            if (out.length >= 20 && HOST.containsMatchIn(s.trim())) break
            out.append(s)
        }
        return out.toString().trim()
    }

    // ---- 取り出す

    fun parts(s: Session, members: List<String>): List<Part> {
        val out = ArrayList<Part>()
        fun add(key: String, called: String, kind: Kind, text: String, seg: Int?) {
            val (who, title) = if (called == UNKNOWN || LETTER.matches(called)) "" to "" else resolve(called, members)
            out.add(Part(key, who, title, called, kind, text, seg))
        }
        if (!s.isTalk) people(s.speaker, each = false).forEach {
            add("t", it, if (s.isDiscussion) Kind.HOST else Kind.TALK, points(s), null)
        }
        if (s.isTalk) demo(s).forEach { (called, text, seg) -> add("d:$called", called, Kind.DEMO, text, seg) }
        if (s.isDiscussion) {
            val nth = HashMap<Int, Int>()
            for (l in lines(s)) {
                if (!isPerson(l.called, s, members)) continue
                val n = nth.merge(l.segIndex, 1, Int::plus)!!
                val text = trimHost(l.text)
                if (text.length >= 8) add("c:${l.segIndex}#$n", l.called, Kind.COMMENT, text, l.segIndex)
            }
        }
        return out
    }

    private fun isPerson(called: String, s: Session, members: List<String>) =
        called == UNKNOWN || TITLE.containsMatchIn(called) || called in s.speakerMap.values || candidates(called, members).isNotEmpty()

    private class Line(val called: String, val text: String, val segIndex: Int)

    /** 行の頭に話し手の印がある行と、その行が始まる区間 */
    private fun lines(s: Session): List<Line> = Transcript.paragraphs(s).flatMap { p ->
        val content = p.pieces.filter { it.kind != Transcript.Kind.MARK && it.kind != Transcript.Kind.TIME }
        val body = p.text
        Talk.SPEAKER.findAll(body).mapNotNull { m ->
            val end = body.indexOf('\n', m.range.last).let { if (it < 0) body.length else it }
            var pos = 0
            var seg: Int? = null
            for (pc in content) {
                if (pc.seg != null && m.range.last < pos + pc.text.length) { seg = pc.seg.index; break }
                pos += pc.text.length
            }
            seg?.let { Line(m.groupValues[1], body.substring(m.range.last + 1, end).trim(), it) }
        }.toList()
    }

    /** 実演をした人。印に名前が付いていればその人の言葉も。付いていなければ（Ａ・Ｂ）話し手の欄の名前だけ */
    private fun demo(s: Session): List<Triple<String, String, Int?>> {
        val by = LinkedHashMap<String, ArrayList<Line>>()
        lines(s).forEach { by.getOrPut(it.called) { ArrayList() }.add(it) }
        val named = by.filterKeys { !LETTER.matches(it) && (it in s.speakerMap.values || TITLE.containsMatchIn(it)) }
        val fromLabels = named.map { (k, v) -> Triple(k, v.joinToString(" ") { it.text }.take(400), v.first().segIndex as Int?) }
        val rest = people(s.speaker, each = true).filter { p -> named.keys.none { splitTitle(it).first.let { b -> p.contains(b) || b.contains(splitTitle(p).first) } } }
        if (fromLabels.isEmpty() && rest.isEmpty()) {
            return by.filterKeys { LETTER.matches(it) }.map { (k, v) -> Triple(k, v.joinToString(" ") { it.text }.take(400), v.first().segIndex as Int?) }
        }
        return fromLabels + rest.map { Triple(it, "", null as Int?) }
    }

    /** 話・司会の人に添える、要約の要点（3つまで） */
    private fun points(s: Session): String {
        val ls = s.summary?.lines()?.map { it.trim() } ?: return ""
        val from = ls.indexOfFirst { it.startsWith("【要点】") }.let { if (it < 0) 0 else it }
        return ls.drop(from).filter { it.startsWith("・") }.take(3).joinToString("\n")
    }

    // ---- 良かった点（AI）

    const val SYSTEM = """あなたは、キリスト教の集会で割り当てを果たした人や、注解（コメント）をした人を、あとで本人にほめるための手がかりを書く人です。
番号ごとに、その人の言葉を読んで、良かった点を1つ書いてください。
規則：
1. 1つにつき25〜50字。具体的に、本人の言葉・たとえ・経験・聖句の使い方のどれかに触れてください。「良い注解でした」のような、だれにでも言えることは書かないでください。
2. 書いてあることだけをもとにしてください。声・表情・態度は文からは分からないので書かないでください。大げさにほめたり、ほかの人と比べたりしないでください。
3. 本人への呼びかけや手紙の文にせず、メモの形で書いてください（例：畑仕事の経験と結び付けて、待つことの大切さを分かりやすくした）。
4. 文字起こしなので、聞き違いや途中で切れた文があります。そこには触れないでください。
5. 短すぎる・意味が取れないものは、空文字にしてください。
6. 出力は JSON だけ：{"segments":["…","…"]}（入力と同じ数・同じ順）"""

    /** 良かった点を考えてもらうもの（言葉が短すぎるものは除く） */
    fun toAsk(parts: List<Part>): List<Part> = parts.filter { (it.kind == Kind.COMMENT || it.kind == Kind.DEMO) && it.text.length >= 25 }

    fun ask(s: Session, ps: List<Part>): String = buildString {
        append("題：${s.shownTitle}\n種類：${if (s.isTalk) "会話の実演" else "討議の注解"}\n\n")
        ps.forEachIndexed { i, p -> append("${i + 1}. ${p.text.replace('\n', ' ').take(400)}\n") }
    }

    // ---- ♥ と名前

    private fun head(t: String) = t.take(12)

    /** ♥ を付けたものは、今の文のどれか。付けたあとに文が直されて番号がずれていても探す。もうなければ null */
    private fun find(o: Part, parts: List<Part>): Part? {
        val k = parts.firstOrNull { it.key == o.key }
        if (k != null && (o.kind != Kind.COMMENT || k.called == o.called || head(k.text) == head(o.text))) return k
        return if (o.kind == Kind.COMMENT) parts.firstOrNull { it.kind == o.kind && head(it.text) == head(o.text) } else null
    }

    /** 記録の中の人を、♥ と良かった点を添えて並べる。もう見つからない ♥ も、付けたときのまま後ろに残す */
    fun items(s: Session, members: List<String>): List<Item> {
        val ps = parts(s, members)
        val at = s.praises.associateWith { find(it.part, ps)?.key }
        fun hint(p: Part) = s.praiseHints?.get(p.key)?.ifBlank { null }
        return ps.map { p -> Item(p, at.entries.firstOrNull { it.value == p.key }?.key, hint(p)) } +
            at.filterValues { it == null }.keys.map { Item(it.part, it, null) }
    }

    /** 文の中の話し手の印を押した所の1つ。言葉が短すぎて拾っていなければ null */
    fun at(items: List<Item>, called: String, line: String): Item? {
        val t = line.trim()
        return items.firstOrNull { (p) -> p.called == called && (p.kind == Kind.DEMO || (p.kind == Kind.COMMENT && t.startsWith(head(p.text)))) }
    }

    /** ♥ を付ける・外す（♥ は、付けた時刻で見分ける） */
    fun toggle(id: String, i: Item, now: Long = System.currentTimeMillis()) {
        Repo.update(id) { s -> s.copy(praises = if (i.note != null) s.praises.filter { it.at != i.note.at } else s.praises + Note(i.part, now)) }
    }

    fun change(id: String, n: Note, f: (Note) -> Note) {
        Repo.update(id) { s -> s.copy(praises = s.praises.map { if (it.at == n.at) f(it) else it }) }
    }

    /** 話し手の印の名前を変えたときに、実演の人の ♥ と良かった点も新しい名前へ移す */
    fun renamed(s: Session, from: String, to: String): Session {
        val a = "d:$from"
        val b = "d:$to"
        return s.copy(
            praises = s.praises.map { if (it.part.key == a) it.copy(part = it.part.copy(key = b, called = to)) else it },
            praiseHints = s.praiseHints?.mapKeys { if (it.key == a) b else it.key },
        )
    }

    /** 区間の文の中で、この1つの注解の印だけを名前に変えた文。見つからなければ null */
    fun renameLine(text: String, called: String, line: String, name: String): String? {
        val m = Regex("(?m)^([ 　]*)" + Regex.escape(called) + "([：:][ 　]*)(?=" + Regex.escape(head(line.trim())) + ")").find(text) ?: return null
        return text.replaceRange(m.range, m.groupValues[1] + name + m.groupValues[2])
    }

    /** その1行の印だけを名前にする。自分で直した文として残す（AI の仕上げで名前が消えないように） */
    fun nameLine(id: String, called: String, line: String, name: String, segIndex: Int? = null) {
        val to = name.trim()
        if (to.isEmpty() || line.isBlank()) return
        Repo.update(id) { s ->
            var done = false
            s.copy(segments = s.segments.map { g ->
                val t = (g.edited ?: g.formatted)?.takeIf { !done && (segIndex == null || g.index == segIndex) }
                val new = t?.let { renameLine(it, called, line, to) }
                if (new == null) g else { done = true; g.copy(edited = new) }
            })
        }
        if (to != UNKNOWN) Meta.addSpeaker(to)
    }

    /** 名前を付ける。注解はその1つだけ、実演の人はその記録の中すべて、話し手の欄の人は欄の文字を変える */
    fun setName(id: String, p: Part, name: String) {
        val to = name.trim()
        if (to.isEmpty() || to == p.called) return
        when {
            p.kind == Kind.COMMENT -> return nameLine(id, p.called, p.text, to, p.segIndex)
            p.kind == Kind.DEMO && p.segIndex != null -> Talk.rename(id, p.called, to)
            else -> Repo.update(id) { s -> renamed(s, p.called, to).copy(speaker = renameSpeaker(s.speaker, p.called, to)) }
        }
        if (to != UNKNOWN) Meta.addSpeaker(to)
    }

    fun renameSpeaker(speaker: String, called: String, to: String): String =
        Regex("[^\\s　、,・／/]+").replace(speaker) { m -> if (people(m.value, each = true).singleOrNull() == called) to else m.value }

    /** 実演：話し手の欄に名前があって、文の中の印がまだ Ａ・Ｂ のとき、その印（だれの声かを選んでもらう） */
    fun openLetters(s: Session): List<String> =
        if (!s.isTalk) emptyList() else lines(s).map { it.called }.filter { LETTER.matches(it) }.distinct().sorted()

    /** この人の声は letter。ほかに残っているのが1人と1つだけなら、そちらも決まる */
    fun assign(s: Session, p: Part, letter: String) {
        val rest = openLetters(s) - letter
        val others = parts(s, emptyList()).filter { it.kind == Kind.DEMO && it.segIndex == null && it.called != p.called }
        Talk.rename(s.id, letter, p.called)
        if (rest.size == 1 && others.size == 1) Talk.rename(s.id, rest[0], others[0].called)
        // だれの言葉かが分かったので、良かった点を考え直してもらう
        Repo.update(s.id) { it.copy(praiseHints = null) }
        Processor.wake()
    }

    // ---- まとめる

    /** 名前ごとに集める。新しい記録の人が先、名前がまだの人は最後 */
    fun byPerson(items: List<Pair<Session, Item>>): List<Pair<String, List<Pair<Session, Item>>>> =
        items.sortedByDescending { it.first.startedAt }.groupBy { it.second.part.who }.toList().sortedBy { it.first.isEmpty() }
}
