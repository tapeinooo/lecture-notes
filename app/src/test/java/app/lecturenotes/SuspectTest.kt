package app.lecturenotes

import app.lecturenotes.Suspect.Reason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SuspectTest {
    @Before fun setUp() = TestData.loadCounts()

    @Test fun ふつうの文はあやしくない() {
        for (t in listOf(
            "皆さんのご清聴に感謝します。", "では、次の動画をご覧ください。", "格言3:5,6にはこうあります。", "はい、はい、そうです。", "",
        )) assertEquals(t, emptySet<Reason>(), Suspect.reasons(t))
    }

    @Test fun あやしい所を見つける() {
        assertTrue(Reason.PHRASE in Suspect.reasons("髪が伸び始めました。ご視聴ありがとうございました。"))
        assertTrue(Reason.REPEAT in Suspect.reasons("音楽。音楽。音楽。音楽。音楽。"))
        assertTrue(Reason.BOOK in Suspect.reasons("オリンタ第19:19です。"))
        assertTrue(Reason.VERSE in Suspect.reasons("コリント第一10:90です。"))
        assertTrue(Reason.UNHEARD in Suspect.reasons("お金とか物に…愛を持って"))
        assertTrue(Reason.SCRIPT in Suspect.reasons("そうです。감사합니다"))
    }

    @Test fun 決まり文句の文だけを消す() {
        assertEquals("髪が伸び始めました。それはしるしでした。", Suspect.clean("髪が伸び始めました。ご視聴ありがとうございました。それはしるしでした。"))
        assertEquals("", Suspect.clean("ご視聴ありがとうございました。"))
        assertEquals("", Suspect.clean("音楽。音楽。音楽。"))
        // 句点のない長い聞き取りは、中身まで消さない
        val long = "あ".repeat(80) + "ご視聴ありがとうございました"
        assertEquals(long, Suspect.clean(long))
    }

    @Test fun くり返しをまとめる() {
        assertEquals("名前は何ですか？はい。", Suspect.clean("名前は何ですか？名前は何ですか？名前は何ですか？名前は何ですか？はい。"))
        assertEquals("もう無理無理無理無理無理です。", Suspect.clean("もう無理無理無理無理無理です。"))
    }

    @Test fun 良くなったときだけ聞き直しを採る() {
        val old = "オリンタ第19:19です。私は自由ですが、すべての人の奴隷になりました。"
        assertTrue(Suspect.better(old, "コリント第一9:19です。私は自由ですが、すべての人の奴隷になりました。"))
        assertFalse("同じくらいあやしい", Suspect.better(old, "オリンナ札19:19です。私は自由ですが、すべての人の奴隷になりました。"))
        assertFalse("途中で切れている", Suspect.better(old, "コリント第一9:19です。"))
        assertFalse("空", Suspect.better(old, ""))
    }

    @Test fun 聞き直す候補から自分で直した所を除く() {
        val s = TestData.session(null, "そうです。", "お金とか物に…愛を", "聞こえ…ない")
        val t = s.copy(segments = s.segments.map { if (it.index == 3) it.copy(edited = "聞こえない") else it })
        assertEquals(listOf(2), Suspect.targets(t).map { it.index })
    }
}
