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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 直した文・録音・文字起こしを、うっかり失わないかを画面で確かめる（文はすべて作り物） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NoLossScreenTest {
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @get:Rule(order = 0)
    val declare = object : TestWatcher() {
        override fun starting(d: Description) {
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun stop() {
        Live.state.value = Live.State()
        Edits.kept.value = null
    }

    private fun session(): String {
        val s = Repo.create("")
        Repo.update(s.id) { x ->
            x.copy(title = "作り物の話", titleAuto = false, segments = listOf(TestData.seg(1, "一つ目の文です。\n\n"), TestData.seg(2, "二つ目の文です。")))
        }
        return s.id
    }

    private fun screen(content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { MaterialTheme { Box(Modifier.width(400.dp).height(840.dp)) { content() } } }
        step()
    }

    private fun step() = repeat(12) { rule.mainClock.advanceTimeByFrame(); rule.waitForIdle() }

    private fun seg(id: String, i: Int) = Repo.get(id)!!.segments.first { it.index == i }

    private fun edit(old: String, new: String) {
        rule.onNodeWithText(old, substring = true).performTouchInput { click(Offset(40f, 40f)) }
        step()
        rule.onNode(hasSetTextAction() and hasText(old, substring = true)).performTextReplacement(new)
        step()
    }

    @Test fun ほかの文を押しても直した文が残り元に戻せる() {
        val id = session()
        screen { DetailScreen(id, false, "", {}, {}) }
        edit("一つ目の文です", "一つ目を直しました。")
        rule.onNodeWithText("二つ目の文です", substring = true).performTouchInput { click(Offset(40f, 40f)) }
        step()
        assertEquals("一つ目を直しました。", seg(id, 1).edited)
        // 画面にも、直した文が出ている（二つ目の入力欄を開いていても）
        rule.onNodeWithText("一つ目を直しました", substring = true).assertExists()
        rule.onNode(hasSetTextAction() and hasText("二つ目の文です", substring = true)).assertExists()
        rule.onNodeWithText("元に戻す").performClick()
        step()
        assertNull(seg(id, 1).edited)
        rule.onNodeWithText("一つ目の文です", substring = true).assertExists()
    }

    @Test fun 画面を離れても直した文が残る() {
        val id = session()
        var open by mutableStateOf(true)
        screen { if (open) DetailScreen(id, false, "", {}, {}) }
        edit("一つ目の文です", "一つ目を直しました。")
        open = false
        step()
        assertEquals("一つ目を直しました。", seg(id, 1).edited)
        assertNotNull(Edits.kept.value)
    }

    @Test fun 戻るを押すと保存して入力欄だけ閉じる() {
        val id = session()
        screen { DetailScreen(id, false, "", {}, {}) }
        edit("一つ目の文です", "一つ目を直しました。")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        step()
        assertEquals("一つ目を直しました。", seg(id, 1).edited)
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
        rule.onNodeWithText("一つ目を直しました", substring = true).assertExists()
    }

    @Test fun やめるを押したときは直す前のまま() {
        val id = session()
        screen { DetailScreen(id, false, "", {}, {}) }
        edit("一つ目の文です", "一つ目を直しました。")
        // アプリが裏に回って、念のため保存されたあとでも
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        assertEquals("一つ目を直しました。", seg(id, 1).edited)
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        step()
        // 裏から戻したあとは、テストの指の操作が画面に届かないので、ボタンの働きを直接呼ぶ
        rule.onNodeWithContentDescription("やめる").performSemanticsAction(SemanticsActions.OnClick)
        step()
        assertNull(seg(id, 1).edited)
        assertNull(Edits.kept.value)
    }

    @Test fun 録音中の一覧からは新しい録音を始めない() {
        val id = session()
        Live.state.value = Live.State(sessionId = id, startedAt = System.currentTimeMillis())
        var opened: String? = null
        screen { HomeScreen({ x, _, _ -> opened = x }, {}, {}, {}) }
        rule.onAllNodesWithText("新しく録音する").assertCountEquals(0)
        rule.onNodeWithText("録音中の画面へ戻る").performClick()
        step()
        assertEquals(id, opened)
        assertNull(shadowOf(app).nextStartedService)
    }

    @Test fun ほかの記録を録音中は2回押すまで始めない() {
        val id = session()
        Live.state.value = Live.State(sessionId = "ほかの記録", startedAt = System.currentTimeMillis())
        screen { DetailScreen(id, false, "", {}, {}) }
        rule.onNodeWithText("続きを録音する").performClick()
        step()
        assertNull(shadowOf(app).nextStartedService)
        rule.onNodeWithText("もう一度").performClick()
        step()
        assertNotNull(shadowOf(app).nextStartedService)
    }

    @Test fun 文字起こしからやり直すときは確かめてから今の文を残す() {
        val id = session()
        Repo.updateSegment(id, 2) { it.copy(edited = "自分で直した文です。") }
        screen { DetailScreen(id, false, "", {}, {}) }
        rule.onNodeWithContentDescription("その他").performClick()
        step()
        rule.onNodeWithText("文字起こしから…").performSemanticsAction(SemanticsActions.OnClick)
        step()
        assertEquals(0, Redo.count(Repo.get(id)!!)) // まだ始めない
        rule.onNodeWithText("やり直す").performClick()
        step()
        // 音声のない作り物なので、すぐ「やり直せない」で終わることもある。どちらでも文は残る
        assertEquals("一つ目の文です。\n\n", displayText(seg(id, 1)))
        assertEquals("自分で直した文です。", displayText(seg(id, 2)))
        rule.onNodeWithText("一つ目の文です", substring = true).assertExists()
    }
}
