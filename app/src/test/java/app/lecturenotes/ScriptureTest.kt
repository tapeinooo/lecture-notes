package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ScriptureTest {
    @Before fun setUp() = TestData.loadCounts()

    private fun check(from: String, to: String) = assertEquals(to, Scripture.normalizeRefs(from))

    @Test fun 章と節を短い形にそろえる() {
        check("コリント第一9章10節です", "コリント第一9:10です")
        check("ヨハネの三章十六節", "ヨハネ3:16")
        check("テモテ第二、3章1節から5節", "テモテ第二3:1-5")
        check("詩編二十三編一節", "詩編23:1")
        check("使徒の10章9節、10節", "使徒10:9,10")
        check("コリント第一、9:10", "コリント第一9:10")
    }

    @Test fun 黙示録は啓示にする() = check("ヨハネの黙示録21章4節", "啓示21:4")

    @Test fun 章だけと節だけの言い方() {
        check("啓示の17章。", "啓示17章。")
        check("啓示の17章を開きましょう。では3節です。", "啓示17章を開きましょう。では啓示17:3です。")
        check("ヨハネ11:38です。43, 44節を読みましょう。", "ヨハネ11:38です。ヨハネ11:43,44を読みましょう。")
        check("コロサイ3章です。23節から24節。", "コロサイ3章です。コロサイ3:23-24。")
    }

    @Test fun 記事の節の朗読を頼む言い方は聖句にしない() {
        check("詩編97:10を読みました。では、11節をお願いします。", "詩編97:10を読みました。では、11節をお願いします。")
        check("啓示17章です。3節の朗読をお願いします。", "啓示17章です。3節の朗読をお願いします。")
    }

    @Test fun 第一第二の聞き違い() {
        check("コリントナイチ9章19から23節", "コリント第一9:19-23")
        check("ペテロ大地5:7", "ペテロ第一5:7")
        check("テテロ大地5:7", "ペテロ第一5:7")
        check("テモテダイニ3章1節", "テモテ第二3:1")
    }

    @Test fun 書名と音が同じ言葉は章と節の前だけ() {
        check("刑事14:6です", "啓示14:6です")
        check("革命4:25を読みましょう", "格言4:25を読みましょう")
        check("デカリア8:23", "ゼカリヤ8:23")
        // ふつうの文の中の言葉はそのまま
        check("革命が起きた国の刑事さん", "革命が起きた国の刑事さん")
        // その書にない章・節なら変えない
        check("刑事40:6", "刑事40:6")
    }

    @Test fun 書名の聞き違いの疑い() {
        assertEquals(listOf("オリンタ第"), Scripture.unknownBooks("オリンタ第19:19です"))
        assertTrue(Scripture.unknownBooks("コリント第一9:19です").isEmpty())
        assertTrue(Scripture.unknownBooks("同じ章の、さらに2:17を見ましょう").isEmpty())
        assertTrue(Scripture.unknownBooks("主題聖句7:1").isEmpty())
    }

    @Test fun 漢数字の章と節() = check("第一章の三節と、十二節", "第1:3と、12節")
}
