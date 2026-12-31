package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedoTest {
    private val g = TestData.seg(1, "前の文です。")

    @Test fun やり直しを頼んでも今の文は残る() {
        val r = Redo.mark(g)
        assertTrue(Redo.waiting(r))
        assertEquals("前の文です。", displayText(r))
    }

    @Test fun 自分で直した所と無音の所は変えない() {
        for (x in listOf(g.copy(edited = "直した文です。"), g.copy(silent = true))) {
            assertEquals(x, Redo.mark(x))
            assertFalse(Redo.waiting(Redo.mark(x)))
        }
    }

    @Test fun 新しい文が届いたら入れ替えて整形からやり直す() {
        val r = Redo.apply(Redo.mark(g), "新しい文です。", "gemini", "m")
        assertEquals("新しい文です。", displayText(r))
        assertEquals(null, r.formatted)
        assertFalse(r.polished)
        assertFalse(r.redo)
    }

    @Test fun 何も聞き取れなかったら前の文を残す() {
        val r = Redo.apply(Redo.mark(g), "", "groq", "m")
        assertEquals("前の文です。", displayText(r))
        assertFalse(r.redo)
        // AI が作り出した決まり文句だったなら、消えてよい
        val bad = Redo.mark(TestData.seg(1, "ご視聴ありがとうございました。"))
        assertEquals("", Redo.apply(bad, "", "groq", "m").raw)
    }

    @Test fun 失敗していた所はふつうの清書に回す() {
        val r = Redo.mark(g.copy(raw = "", rawEngine = "error", formatted = null))
        assertEquals(null, r.raw)
        assertFalse(r.redo)
    }

    @Test fun やめたら元のまま() = assertEquals(g, Redo.cancel(Redo.mark(g)))
}
