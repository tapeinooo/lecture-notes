package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchTest {
    @Test fun 区間の境目をまたぐ言葉も見つかる() {
        val f = Search.find(TestData.session("講演", "きょうは王国", "会館に集まりました。"), "王国会館")!!
        assertEquals(1, f.count)
        assertEquals(Search.Snippet("きょうは", "王国会館", "に集まりました。"), f.snippets.single())
    }

    @Test fun 同じ段落の中のものも1つずつ数える() =
        assertEquals(listOf(Search.Hit(0, 0), Search.Hit(0, 4), Search.Hit(1, 2)), Search.hits(listOf("愛です。愛です。", "この愛"), "愛"))

    @Test fun 長い文は前後を切る() {
        val t = "あ".repeat(30) + "言葉" + "い".repeat(60)
        assertEquals(Search.Snippet("…" + "あ".repeat(12), "言葉", "い".repeat(36) + "…"), Search.snippet(t, 30, 2))
    }

    @Test fun 話し手の切れ目はまたがない() =
        assertEquals(Search.Snippet("Ｂ：", "はい", "。"), Search.snippet("Ａ：そうですか。\nＢ：はい。\nＡ：では。", 11, 2))

    @Test fun 題だけに合ったときと何も合わないとき() {
        val s = TestData.session("講演", "作り物の文です。").copy(title = "やさしい題")
        assertEquals(Search.Found(0, emptyList()), Search.find(s, "やさしい"))
        assertNull(Search.find(s, "ありません"))
    }
}
