package app.lecturenotes

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 探す・マーカーの一覧から、その文が見える所へ飛べるか（文はすべて作り物） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FindScreenTest {
    @get:Rule(order = 0)
    val declare = object : TestWatcher() {
        override fun starting(d: Description) {
            val app = ApplicationProvider.getApplicationContext<android.app.Application>()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() = HomeKeep.reset()

    /** 段落の切れ目がなく、1つの段落が画面より長い記録。50番目の区間にだけ「りんご」とマーカー */
    private fun session(): String {
        val s = Repo.create("")
        Repo.update(s.id) { x ->
            x.copy(title = "作り物の話", titleAuto = false, segments = (1..60).map { i ->
                TestData.seg(i, if (i == 50) "ここに赤いりんごがあります。" else "これは${i}番目の文です。毎日少しずつ続けると、だんだん楽になります。")
                    .copy(highlights = if (i == 50) listOf("g|赤いりんご") else emptyList())
            })
        }
        return s.id
    }

    private fun screen(content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { MaterialTheme { Box(Modifier.width(400.dp).height(840.dp)) { content() } } }
        step()
    }

    private fun step(n: Int = 40) = repeat(n) { rule.mainClock.advanceTimeByFrame(); rule.waitForIdle() }

    /** 裏の仕事（探す・集める）が終わるまで、少しずつ進める */
    private fun until(ok: () -> Boolean) {
        repeat(200) { if (ok()) return; Thread.sleep(20); step(2) }
        assertTrue("時間切れ", ok())
    }

    private fun shows(text: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    /** 段落の中の「りんご」の行が、画面の中に見えているか */
    private fun appleIsVisible() {
        val node = rule.onNodeWithText("赤いりんごがあります", substring = true).fetchSemanticsNode()
        val out = ArrayList<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!(out)
        val l = out.single()
        val y = node.positionInRoot.y + l.getLineTop(l.getLineForOffset(l.layoutInput.text.text.indexOf("りんご")))
        assertTrue("りんごの行の高さ $y（画面は 0〜1680）", y in 300f..1500f)
    }

    @Test fun 一覧で探すと前後の文が出て押した所が開く() {
        val id = session()
        var hit: Triple<String, String, Int>? = null
        screen { HomeScreen({ _, _, _ -> }, {}, {}, {}, onHit = { a, b, c -> hit = Triple(a, b, c) }) }
        rule.onNodeWithContentDescription("探す").performClick(); step()
        rule.onNode(hasSetTextAction()).performTextInput("りんご"); step()
        until { shows("赤いりんごがあります") }
        rule.onNodeWithText("赤いりんごがあります", substring = true).performClick(); step()
        assertEquals(Triple(id, "りんご", 0), hit)
    }

    @Test fun 見つからないときはそう伝える() {
        session()
        screen { HomeScreen({ _, _, _ -> }, {}, {}, {}) }
        rule.onNodeWithContentDescription("探す").performClick(); step()
        rule.onNode(hasSetTextAction()).performTextInput("みかん"); step()
        until { shows("「みかん」は見つかりませんでした") }
    }

    @Test fun 記録を見て戻っても探した言葉が残る() {
        session()
        var home by mutableStateOf(true)
        screen { if (home) HomeScreen({ _, _, _ -> home = false }, {}, {}, {}) }
        rule.onNodeWithContentDescription("探す").performClick(); step()
        rule.onNode(hasSetTextAction()).performTextInput("りんご"); step()
        until { shows("赤いりんごがあります") }
        home = false; step()
        home = true; step()
        assertTrue(shows("赤いりんごがあります"))
        assertEquals("りんご", HomeKeep.query)
    }

    @Test fun 探して開くと長い段落の途中でも見えている() {
        val id = session()
        screen { DetailScreen(id, false, "りんご", {}, {}, initialHit = 0) }
        step(120)
        rule.onNodeWithText("1/1").assertIsDisplayed()
        appleIsVisible()
    }

    @Test fun 記録のマーカーの一覧から飛ぶ() {
        val id = session()
        screen { DetailScreen(id, false, "", {}, {}) }
        rule.onNodeWithContentDescription("マーカーの一覧").performClick(); step()
        rule.onNodeWithText("マーカー（1）").assertIsDisplayed()
        rule.onNodeWithText("赤いりんご").performClick(); step(120)
        rule.onNodeWithText("マーカー（1）").assertDoesNotExist()
        appleIsVisible()
    }

    @Test fun 全部のマーカーの一覧から開いて飛ぶ() {
        val id = session()
        var opened: Pair<String, Int>? = null
        screen { val o = opened2; if (o == null) MarkersScreen({}, { a, b -> opened = a to b; opened2 = a to b }) else DetailScreen(o.first, false, "", {}, {}, initialMark = o.second) }
        until { shows("赤いりんご") }
        rule.onNodeWithText("赤いりんご").performClick(); step(120)
        assertEquals(id to 0, opened)
        appleIsVisible()
    }

    private var opened2 by mutableStateOf<Pair<String, Int>?>(null)
}
