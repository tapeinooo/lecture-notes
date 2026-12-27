package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 名前と文はすべて作り物 */
class PraiseTest {
    private val members = listOf("田中一郎", "田中花子", "鈴木春子", "高橋夏男")

    private fun talk(vararg t: String) = TestData.session(Members.LABEL, *t)

    @Test fun 名簿と照らす() {
        assertEquals("鈴木春子" to "姉妹", Praise.resolve("鈴木姉妹", members))
        // 同じ姓の人が2人いれば、決めつけない
        assertEquals("田中姉妹" to "", Praise.resolve("田中姉妹", members))
        assertEquals(listOf("田中一郎", "田中花子"), Praise.candidates("田中姉妹", members))
        // 旧字体と新字体のちがい
        assertEquals("髙橋夏男", Praise.resolve("高橋兄弟", listOf("髙橋夏男")).first)
    }

    @Test fun 話し手の欄() {
        assertEquals(listOf("田中兄弟"), Praise.people("田中B 東会衆", each = false))
        assertEquals(listOf("鈴木春子", "田中"), Praise.people("鈴木春子　田中", each = true))
        assertEquals("鈴木春子 高橋夏男", Praise.renameSpeaker("鈴木春子 高橋B", "高橋兄弟", "高橋夏男"))
    }

    @Test fun 注解を取り出して司会者の言葉を落とす() {
        val s = talk(
            "では次の質問です。\n\n鈴木姉妹：はい。毎日少しずつ読むと、続けやすいことが分かりました。大切ですね。高橋兄弟、お願いします。\n\n",
            "高橋兄弟：畑に種をまいてから実がなるまで、待つことが必要だと思いました。\n\n注解：短い祈りでも聞いてくださることが分かります。\n\n",
        )
        val p = Praise.parts(s, members)
        assertEquals(listOf("鈴木春子姉妹", "高橋夏男兄弟", ""), p.map { it.name })
        assertEquals("はい。毎日少しずつ読むと、続けやすいことが分かりました。", p[0].text)
        assertEquals(listOf("c:1#1", "c:2#1", "c:2#2"), p.map { it.key })
    }

    @Test fun 自分の言葉のそうですねは残す() {
        assertTrue(Praise.trimHost("そうですね。私は朝に読むようにしています。").endsWith("しています。"))
    }

    @Test fun 実演は名前ごとに1つ() {
        val s = TestData.session(Talk.LABEL, "Ａ：こんにちは。今日は寒いですね。\nＢ：本当に寒いですね。\n").copy(speaker = "鈴木春子　田中")
        assertEquals(listOf("鈴木春子", "田中"), Praise.parts(s, members).map { it.called })
        assertEquals(listOf("Ａ", "Ｂ"), Praise.openLetters(s))
        val named = s.copy(
            speakerMap = mapOf("Ａ" to "鈴木春子"),
            segments = s.segments.map { it.copy(formatted = it.formatted!!.replace("Ａ：", "鈴木春子：")) },
        )
        val p = Praise.parts(named, members)
        assertEquals("こんにちは。今日は寒いですね。", p.first { it.called == "鈴木春子" }.text)
        assertEquals(2, p.size)
    }

    @Test fun 直した後もハートが付いてくる() {
        val old = talk("鈴木姉妹：毎日少しずつ読むと続けやすいと分かりました。\n\n")
        val note = Praise.Note(Praise.parts(old, members)[0], 1L, "うれしかった")
        // 前に注解が1つ増えて、番号がずれた
        val new = talk("高橋兄弟：祈ってから読むようにしています。\n\n鈴木姉妹：毎日少しずつ読むと続けやすいと分かりました！\n\n").copy(praises = listOf(note))
        val items = Praise.items(new, members)
        assertEquals(listOf(null, "うれしかった"), items.map { it.note?.memo })
        // もう見つからないものも、消さずに残す
        val gone = talk("高橋兄弟：祈ってから読むようにしています。\n\n").copy(praises = listOf(note))
        assertEquals("うれしかった", Praise.items(gone, members).last().note?.memo)
        assertNull(Praise.items(gone, members).first().note)
    }

    @Test fun 名前のない注解はその1つだけ名前を変える() {
        val t = "注解：短い祈りでも聞いてくださいます。\n\n注解：毎日少しずつ読むと続けやすいです。"
        assertEquals(
            "注解：短い祈りでも聞いてくださいます。\n\n鈴木姉妹：毎日少しずつ読むと続けやすいです。",
            Praise.renameLine(t, "注解", "毎日少しずつ読むと続けやすいです。", "鈴木姉妹"),
        )
        assertNull(Praise.renameLine(t, "注解", "ない文です", "鈴木姉妹"))
    }

    @Test fun 文の中の印から見つける() {
        val p = Praise.items(talk("鈴木姉妹：毎日少しずつ読むと続けやすいと分かりました。\n\n"), members)
        assertEquals("c:1#1", Praise.at(p, "鈴木姉妹", " 毎日少しずつ読むと続けやすいと分かりました。")?.part?.key)
        assertNull(Praise.at(p, "鈴木姉妹", "別の注解です。"))
    }
}
