package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryTest {
    @Test fun 要約の主題を題にする() {
        assertEquals("信仰を強める", Summary.titleFrom("【主題】信仰を強める  \n【要点】\n・祈る"))
        assertEquals("良い道を選ぶ", Summary.titleFrom("【主題】  \n良い道を選ぶ。  \n【要点】\n・祈る"))
        assertEquals("再訪問の準備", Summary.titleFrom("【話題】  \n・再訪問の準備（フィリピ2:3、使徒10:9）  \n・朗読"))
        assertNull(Summary.titleFrom("（要約するほどの文がありません）"))
    }

    @Test fun 長い話だけ話題ごとに分ける() {
        assertTrue(Summary.system(Summary.Style.POINTS, 78 * 60_000L).contains("話題の名前"))
        assertFalse(Summary.system(Summary.Style.POINTS, 30 * 60_000L).contains("話題の名前"))
        // 形を選んで決めているものは変えない
        assertFalse(Summary.system(Summary.Style.SHORT, 78 * 60_000L).contains("話題の名前"))
    }

    @Test fun 仮の題は要約の_AI_に見せない() {
        val s = TestData.session(null, "本文です。").copy(title = "ありがとうございました")
        assertTrue(Summary.input(s).contains("題："))
        assertFalse(Summary.input(s.copy(titleAuto = true)).contains("題："))
    }
}
