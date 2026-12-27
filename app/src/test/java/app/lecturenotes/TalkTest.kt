package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Test

class TalkTest {
    @Test fun 行の途中の印を行の頭に出す() {
        assertEquals("Ａ：そうだよね。\nＢ：うん。", Talk.tidy("Ａ：そうだよね。Ｂ：うん。"))
        assertEquals("では、お願いします。\n山本兄弟：はい。", Talk.tidy("では、お願いします。山本兄弟：はい。"))
        assertEquals("どうでしょうか。\n注解：愛です。", Talk.tidy("どうでしょうか。注解：愛です。"))
    }

    @Test fun 同じ人の印が続いたら1つにする() =
        assertEquals("Ａ：進歩だよね。とても大切だよ。\nＢ：ありがとう。", Talk.tidy("Ａ：進歩だよね。Ａ：とても大切だよ。Ｂ：ありがとう。"))

    @Test fun 付けた名前も見分ける() =
        assertEquals("はな：はい。\nけん：うん。", Talk.tidy("はな：はい。けん：うん。", listOf("はな", "けん")))

    @Test fun ふつうの文は変えない() {
        for (t in listOf("聖書はこう言っています。例：愛は決して絶えません。", "プランＡ：とプランＢ：", "ヨハネ3:16を読みます。", "一行目\n\n二行目"))
            assertEquals(t, Talk.tidy(t))
    }

    @Test fun 二回かけても同じ() {
        val once = Talk.tidy("Ａ：あ。Ｂ：い。Ｂ：う。Ａ：え。")
        assertEquals(once, Talk.tidy(once))
    }
}
