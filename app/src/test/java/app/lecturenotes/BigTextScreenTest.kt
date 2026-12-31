package app.lecturenotes

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** スマホの文字を大きくしていても、大事なボタンの文字が折れたり切れたりしないか（幅の狭いスマホで。文は作り物） */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BigTextScreenTest(private val scale: Float) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}倍")
        fun scales() = listOf(1f, 1.15f, 1.3f, 1.5f, 2f)
    }

    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @get:Rule(order = 0)
    val declare = object : TestWatcher() {
        override fun starting(d: Description) {
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun stop() { Live.state.value = Live.State() }

    private fun step() = repeat(12) { rule.mainClock.advanceTimeByFrame(); rule.waitForIdle() }

    private fun screen(content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, scale)) {
                MaterialTheme { Box(Modifier.width(360.dp).height(740.dp)) { content() } }
            }
        }
        step()
    }

    /** 1行に、切れずに入っているか */
    private fun oneLine(text: String) {
        val out = ArrayList<TextLayoutResult>()
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action!!(out)
        val l = out.single()
        assertEquals("「$text」の行数", 1, l.lineCount)
        val need = l.multiParagraph.maxIntrinsicWidth
        assertFalse("「$text」が … で切れている", l.isLineEllipsized(0))
        assertTrue("「$text」の幅が足りない（要る $need・ある ${l.size.width}）", need <= l.size.width + 1f)
        // 外の枠や画面の端で隠れていないか（boundsInRoot は見えている分だけの大きさ）
        assertTrue("「$text」が隠れている（${node.boundsInRoot}）", node.boundsInRoot.width >= need - 1f)
    }

    private fun session(recording: Boolean): String {
        val s = Repo.create("")
        Repo.update(s.id) { x -> x.copy(title = "作り物の話", titleAuto = false, segments = listOf(TestData.seg(1, "作り物の文です。")), recording = recording) }
        val now = System.currentTimeMillis()
        if (recording) Live.state.value = Live.State(sessionId = s.id, startedAt = now - 4_000_000, chunkStartedAt = now)
        return s.id
    }

    @Test fun 録音中のボタン() {
        val id = session(true)
        screen { DetailScreen(id, false, "", {}, {}) }
        oneLine("⏭ 次へ"); oneLine("■ 停止")
        rule.onNodeWithText("⏭ 次へ").performClick(); step()
        oneLine("⏭ もう一度"); oneLine("■ 停止")
        rule.onNodeWithText("■ 停止").performClick(); step()
        oneLine("⏭ 次へ"); oneLine("■ もう一度")
    }

    @Test fun 録音していないときのボタン() {
        val id = session(false)
        screen { DetailScreen(id, false, "", {}, {}) }
        oneLine("続きを録音する"); oneLine("✓ 完了")
    }

    @Test fun 一覧の題とボタン() {
        screen { HomeScreen({ _, _, _ -> }, {}, {}, {}) }
        oneLine("たぺいノート"); oneLine("新しく録音する")
    }

    @Test fun マーカーがあるときのボタン() {
        val id = session(false)
        Repo.updateSegment(id, 1) { it.copy(highlights = listOf("g|作り物")) }
        var open by androidx.compose.runtime.mutableStateOf(false)
        screen { if (open) DetailScreen(id, false, "", {}, {}) else HomeScreen({ _, _, _ -> }, {}, {}, {}) }
        oneLine("📅 予定から枠を作る"); oneLine("🖍 マーカー")
        open = true; step()
        oneLine("🖍 1")
    }

    @Test fun 設定のタブ() {
        screen { SettingsScreen({}, {}) }
        oneLine("よく使う"); oneLine("AI モデル")
        rule.onNodeWithText("録音・整形").performClick(); step()
        oneLine("録音・整形")
        rule.onNodeWithText("最初の設定").performClick(); repeat(4) { step() }
        oneLine("最初の設定")
    }
}
