package app.lecturenotes

import java.io.File

/** テスト用の記録を作る（文はすべて作り物） */
object TestData {
    fun seg(i: Int, text: String?, engine: String? = "groq", formatted: Boolean = true) = Segment(
        index = i, startMs = (i - 1) * 15_000L, endMs = i * 15_000L, audio = "chunk_%05d.m4a".format(i),
        raw = text, rawEngine = engine, formatted = if (formatted) text else null, polished = formatted,
    )

    fun session(label: String?, vararg texts: String) = Session(
        id = "t", title = "", startedAt = 0L, recording = false,
        segments = texts.mapIndexed { i, t -> seg(i + 1, t) }, marks = emptyList(),
        labels = listOfNotNull(label),
    )

    /** 章ごとの節の数の表を、アプリと同じファイルから読む */
    fun loadCounts() {
        val f = listOf("src/main/assets/verse_counts.txt", "app/src/main/assets/verse_counts.txt").map(::File).first { it.exists() }
        Scripture.loadCounts(f.readLines())
    }
}
