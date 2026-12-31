package app.lecturenotes

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** はじめての人の案内を、出す人・出さない人（キーは作り物） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SetupTest {
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val st get() = Settings(app)

    @Before fun before() { app.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE).edit().clear().commit() }

    @Test fun 初めての人には出す() {
        Setup.init(app)
        assertFalse(st.setupDone)
        assertFalse(st.hintSeen)
        assertEquals("", st.notesRepo)
    }

    @Test fun 前から使っている人には出さない() {
        st.groqKey = "作り物のキー"
        Setup.init(app)
        assertTrue(st.setupDone)
        assertTrue(st.hintSeen)
    }

    @Test fun 初めての人がキーを入れたあとに開き直しても案内は続く() {
        Setup.init(app)
        st.groqKey = "作り物のキー"
        Setup.init(app)
        assertFalse(st.setupDone)
    }

    @Test fun 控えを使っている人のリポジトリの名前は変わらない() {
        st.geminiKey = "作り物のキー"
        st.notesToken = "作り物のトークン"
        Setup.init(app)
        assertEquals("tapeinooo/tapei-notes", st.notesRepo)
        // 自分で入れた名前はそのまま
        st.setupInit = false
        st.notesRepo = "someone/notes"
        Setup.init(app)
        assertEquals("someone/notes", st.notesRepo)
    }

    @Test fun 失敗の理由を次にすることで伝える() {
        assertTrue(Setup.explain(HttpError(401, "Invalid API Key")).contains("もう一度コピー"))
        assertTrue(Setup.explain(java.net.UnknownHostException("api.groq.com")).contains("ネット"))
    }
}
