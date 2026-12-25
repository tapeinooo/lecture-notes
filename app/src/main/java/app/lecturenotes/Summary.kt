package app.lecturenotes

/** 話の要約（完了した話を、仕上げが済んだあとに頭の良い AI でまとめる） */
object Summary {
    enum class Style(val key: String, val label: String, val help: String, val format: String) {
        POINTS(
            "points", "A 要点", "主題と、要点の箇条書き",
            """
【主題】1行
【要点】
・3〜5個、話の順に
""".trim(),
        ),
        TALK(
            "talk", "B 講演ノート", "主題・要点・実践できること（聖句は括弧で添える）",
            """
【主題】1行
【要点】
・3〜5個
【実践できること】
・1〜3個
""".trim(),
        ),
        FLOW(
            "flow", "C 話の流れ", "時刻付きの見出しで、話の流れをたどる",
            """
【主題】1行
【流れ】
・◯分　見出し：内容（入力の［◯分］を使い、話の区切りごとに3〜5個）
""".trim(),
        ),
        SHORT(
            "short", "D ひと言で", "ひと言・覚えておきたいこと・自分への当てはめ",
            """
【ひと言で】1文
【覚えておきたいこと】
・3個まで
【自分に当てはめる】1文
""".trim(),
        ),
        QA(
            "qa", "E 問いと答え", "話の中の問いかけごとに、答えの要点",
            """
【主題】1行
話の中の主な問いかけごとに（5個まで）：
【問い】問いかけ
・答えの要点を1〜2個
""".trim(),
        );

        companion object {
            fun of(key: String) = entries.firstOrNull { it.key == key } ?: POINTS
        }
    }

    /** これより長い話は、5項目では足りないので、話題ごとに分ける */
    private const val LONG_MS = 40 * 60_000L
    private val LONG_FORMAT = """
【主題】1行（話題の名前を並べない）
そのあと、話題ごとに（話の順に、4〜6つ）：
【話題の名前（◯分〜）】（入力の［◯分］を使う）
・要点を1〜3個
""".trim()

    private fun formatFor(style: Style, durationMs: Long) =
        if (durationMs >= LONG_MS && style in listOf(Style.POINTS, Style.TALK)) LONG_FORMAT + if (style == Style.TALK) "\n【実践できること】\n・1〜3個" else ""
        else style.format

    /** 要約から題を取り出す（【主題】の行。会話の要約なら最初の話題）。なければ null */
    fun titleFrom(summary: String): String? {
        val lines = summary.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val i = lines.indexOfFirst { it.startsWith("【主題】") || it.startsWith("【話題】") }
        if (i < 0) return null
        val t = lines[i].substringAfter("】").ifBlank { lines.getOrNull(i + 1) ?: "" }
        if (t.startsWith("【")) return null
        return t.trim().trimStart('・').replace(Regex("（[^（）]*\\d+:\\d+[^（）]*）"), "").trim().trimEnd('。', '、').take(40).ifBlank { null }
    }

    fun system(style: Style, durationMs: Long = 0) = """
あなたは日本語の講演の要約を作る編集者です。講演はエホバの証人の集会・大会のものです。
規則：
1. 話された内容だけをもとに要約してください。話されていないことを足さないでください。
2. できるだけ短く。1項目は30字くらいまで、体言止めでかまいません。前置き・まとめ・説明の文は書かないでください。
3. 1つの見出しの下の項目は、多くても5個までにしてください。
4. 聖句は、関係する項目の終わりに（コリント第一9:10）のように括弧で添えるだけにしてください。「〜にあるように」「〜で述べられているとおり」などの言い回しで聖句を説明しないでください。
5. 用語・書名・言い回しは wol.jw.org（新世界訳聖書 2019年改訂版、ものみの塔出版物）の表記に合わせてください。
6. 次の形で出力してください（項目の行は「・」で始める）：
${formatFor(style, durationMs)}
""".trim()

    /** 会話の要約（ラベル「会話」の記録） */
    fun systemTalk() = """
あなたは日本語の会話の要約を作る編集者です。会話はエホバの証人の仲間どうしの話し合いなどです。
規則：
1. 話された内容だけをもとに要約してください。話されていないことを足さないでください。
2. できるだけ短く。1項目は30字くらいまで、体言止めでかまいません。前置き・説明の文は書かないでください。
3. 1つの見出しの下の項目は、多くても5個までにしてください。当てはまる内容がない見出しは「・なし」としてください。
4. 「やること」は、分かれば「誰が：何を」の形にしてください（話し手の名前か Ａ・Ｂ）。
5. 聖句は、関係する項目の終わりに（コリント第一9:10）のように括弧で添えるだけにしてください。
6. 用語・書名・言い回しは wol.jw.org の表記に合わせてください。
7. 次の形で出力してください（項目の行は「・」で始める）：
【話題】
・
【決まったこと】
・
【やること】
・
【次に話すこと・気になったこと】
・
""".trim()

    /** 要約に渡す本文（段落ごとに［◯分］を付ける） */
    fun input(s: Session): String = buildString {
        // 自動で付けた仮の題（文の出だし）は、そのまま主題にされてしまうので渡さない
        if (s.title.isNotBlank() && !s.titleAuto) append("題：${s.title}\n")
        if (s.speaker.isNotBlank()) append("話し手：${s.speaker}\n")
        append("\n本文：\n")
        for (p in Transcript.paragraphs(s)) {
            val t = p.text.trim()
            if (t.isEmpty()) continue
            append("［${p.startMs / 60000}分］").append(t).append("\n")
        }
    }.take(60_000)
}
