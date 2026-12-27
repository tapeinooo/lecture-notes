package app.lecturenotes

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * アプリが落ちたときの理由を、スマホの中に1つだけ残す。次に開いたとき、一覧の上に知らせを出す。
 * 自分で「送る」を押したときだけ外に出る（自動では送らない）。
 */
object CrashLog {
    private fun file(c: Context) = File(c.filesDir, "crash.txt")

    fun install(app: Context) {
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                file(app).writeText(
                    "たぺいノート ${BuildConfig.VERSION_NAME}（Android ${Build.VERSION.RELEASE}・${Build.MODEL}）\n" +
                        "${fmtDate(System.currentTimeMillis())}・${if (Live.state.value.sessionId != null) "録音中" else "録音していないとき"}\n\n" +
                        e.stackTraceToString().take(12_000),
                )
            }
            // あとは Android にまかせる（アプリを閉じる）
            before?.uncaughtException(t, e)
        }
    }

    fun read(c: Context): String? = runCatching { file(c).takeIf { it.exists() }?.readText() }.getOrNull()?.ifBlank { null }
    fun clear(c: Context) { file(c).delete() }

    fun send(c: Context, text: String) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        c.startActivity(Intent.createChooser(i, "落ちた理由を送る").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** 前回アプリが落ちていたら、一覧の上に出す知らせ */
@Composable
fun CrashBanner() {
    val context = LocalContext.current
    var text by remember { mutableStateOf(CrashLog.read(context)) }
    val t = text ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp)).padding(start = 10.dp),
    ) {
        Text(
            "前回、アプリが落ちました。\n理由を送ると、直す手がかりになります。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
        )
        TextButton(onClick = { CrashLog.send(context, t) }) { Text("送る") }
        IconBtn(Icons.Default.Close, "閉じる") { CrashLog.clear(context); text = null }
    }
}
