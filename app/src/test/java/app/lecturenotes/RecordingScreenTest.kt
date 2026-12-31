package app.lecturenotes

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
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

/**
 * 録音中の画面を本当に組み立てて、キーボードが出て狭くなったときに落ちないかを確かめる。
 * （録音中に題を入れようとすると落ちた。文と名前はすべて作り物）
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecordingScreenTest {
    @get:Rule(order = 0)
    val declare = object : TestWatcher() {
        override fun starting(d: Description) {
            val app = ApplicationProvider.getApplicationContext<android.app.Application>()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun stop() { Live.state.value = Live.State() }

    private var h by mutableStateOf(840)

    private fun typeTitle(marked: Boolean, label: String?) {
        repeat(8) { Meta.addSpeaker("話し手その$it") }
        val s = Repo.create("")
        Repo.update(s.id) { x ->
            x.copy(
                labels = listOfNotNull(label),
                segments = (1..30).map { i ->
                    val g = TestData.seg(i, "田中兄弟：これは${i}番目の文です。毎日少しずつ続けると、だんだん楽になります。\n\n")
                    if (marked && i % 5 == 0) g.copy(highlights = listOf("g|毎日少しずつ")) else g
                },
            )
        }
        val now = System.currentTimeMillis()
        Live.state.value = Live.State(sessionId = s.id, startedAt = now, chunkStartedAt = now, liveText = "いま話している所", engine = "テスト")
        rule.mainClock.autoAdvance = false
        rule.setContent { MaterialTheme { Box(Modifier.width(400.dp).height(h.dp)) { DetailScreen(s.id, true, "", {}, {}) } } }
        show()
        // キーボードが出て、だんだん狭くなる
        for (x in listOf(840, 600, 520, 460, 400, 340, 280, 200, 120)) {
            h = x
            show()
            rule.onNode(hasSetTextAction() and hasText("タイトル")).performTextInput("あ")
            show()
        }
        assertTrue(Repo.get(s.id)!!.title.startsWith("あ"))
    }

    /** 何コマか進めて、画面を本当に描く（描くときに落ちるものも見つける） */
    private fun show() {
        repeat(4) { rule.mainClock.advanceTimeByFrame(); rule.waitForIdle() }
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            v.draw(Canvas(Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)))
        }
    }

    @Test fun 録音中に題を入れる() = typeTitle(marked = false, label = null)

    @Test fun マーカーを付けた記録で録音中に題を入れる() = typeTitle(marked = true, label = null)

    @Test fun 討議の録音中に題を入れる() = typeTitle(marked = false, label = Members.LABEL)

    /** 長い段落いっぱいのマーカー（区間ごとに分けて保存されている）を、1回で消せるか */
    @Test fun 長いマーカーを一度に消す() {
        val s = Repo.create("")
        Repo.update(s.id) { x ->
            x.copy(
                recording = false,
                segments = (1..12).map { i ->
                    val t = "これは${i}番目の文です。毎日少しずつ続けると、だんだん楽になりますし、ほかの人にも教えてあげられます。"
                    TestData.seg(i, t).copy(highlights = listOf("g|$t"))
                },
            )
        }
        rule.mainClock.autoAdvance = false
        rule.setContent { MaterialTheme { Box(Modifier.width(400.dp).height(600.dp)) { DetailScreen(s.id, false, "", {}, {}) } } }
        show()
        rule.onNode(hasText("これは1番目の文です", substring = true)).performTouchInput { click(Offset(60f, 60f)) }
        show()
        // 段落の終わりは画面の外でも、ゴミ箱は見えている
        rule.onNodeWithContentDescription("マーカーを消す").assertIsDisplayed().performClick()
        show()
        assertEquals(0, Repo.get(s.id)!!.segments.sumOf { it.highlights.size })
    }
}
