package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkListTest {
    private fun items(vararg segs: Segment) = MarkList.items(Transcript.paragraphs(TestData.session(null).copy(segments = segs.toList())))
    private fun seg(i: Int, t: String, vararg h: String) = TestData.seg(i, t).copy(highlights = h.toList())

    @Test fun 区間をまたぐ長いマーカーは1つにまとめる() {
        val l = items(seg(1, "はじめの文です。", "g|文です。"), seg(2, "真ん中の文です。", "g|真ん中の文です。"), seg(3, "終わりの文です。", "g|終わりの"))
        assertEquals(listOf("文です。真ん中の文です。終わりの"), l.map { it.text })
        assertEquals(0L, l[0].timeMs)
        assertEquals(4, l[0].pos)
    }

    @Test fun 離れたマーカーと違う色は分ける() {
        assertEquals(listOf("赤い", "甘い"), items(seg(1, "赤いりんごは甘いです。", "g|赤い", "g|甘い")).map { it.text })
        assertEquals(listOf('g', 'r'), items(seg(1, "赤いりんご", "g|赤い", "r|りんご")).map { it.color })
    }

    @Test fun 段落が違えば分ける() {
        val l = items(seg(1, "一つ目。\n\n", "g|一つ目。"), seg(2, "二つ目。", "g|二つ目。"))
        assertEquals(listOf(0, 1), l.map { it.row })
    }

    @Test fun 文が書き換わって見つからない語句も残す() {
        val l = items(seg(1, "整えた文です。", "y|前の言い方"))
        assertEquals("前の言い方", l.single().text)
        assertTrue(l.single().lost)
    }

    @Test fun 書き換わった語句は後ろの区間のマーカーより先に並べる() =
        assertEquals(listOf("前の言い方", "後ろの文"), items(seg(1, "整えた文です。", "y|前の言い方"), seg(2, "後ろの文です。", "g|後ろの文")).map { it.text })

    @Test fun 段落の切れ目が入った語句も残す() {
        val l = items(seg(1, "前の半分。\n\n後ろの半分。", "g|半分。後ろの"))
        assertEquals(1, l.size)
    }

    @Test fun 同じ区間の同じ語句は1つだけ() = assertEquals(1, items(seg(1, "愛は大切で、愛は続きます。", "g|愛は")).size)
}
