package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptTest {
    private fun text(label: String?, vararg t: String) = Transcript.paragraphs(TestData.session(label, *t)).joinToString("\n\n") { it.text }

    @Test fun 会話は話し手ごとに行を分ける() =
        assertEquals("Ａ：こんにちは。\nＢ：どうも。", text("会話", "Ａ：こんにちは。", "Ｂ：どうも。"))

    @Test fun 会話で同じ人が続くときは印をくり返さない() {
        assertEquals("Ａ：最近は、とても元気です。", text("会話", "Ａ：最近は、", "Ａ：とても元気です。"))
        // 印のない行は前の人の続き
        assertEquals("Ａ：最近は、とても元気です。", text("会話", "Ａ：最近は、", "とても元気です。"))
    }

    @Test fun 討議は注解を新しい行にする() =
        assertEquals(
            "どうしてですか。山本兄弟。\n山本兄弟：愛があるからです。\nそうですね。\n山本兄弟：はい。",
            text("討議", "どうしてですか。山本兄弟。", "山本兄弟：愛があるからです。\nそうですね。", "山本兄弟：はい。"),
        )

    @Test fun 講演はこれまでどおりつなぐ() {
        assertEquals("一つ目です。二つ目です。", text("講演", "一つ目です。", "二つ目です。"))
        assertEquals("一つ目です。\n\n二つ目です。", text(null, "一つ目です。\n\n", "二つ目です。").replace("\n\n\n", "\n\n"))
    }

    @Test fun 押した所の文を区間の中で見つけられる() {
        // 画面は、段落の部品の文が区間の文の中にあることを頼りに、カーソルの位置を決める
        val s = TestData.session("会話", "Ａ：最近は、", "Ａ：とても元気です。", "Ｂ：よかった。")
        for (p in Transcript.paragraphs(s).flatMap { it.pieces }) {
            val g = p.seg ?: continue
            assertEquals(true, displayText(g)!!.contains(p.text))
        }
    }
}
