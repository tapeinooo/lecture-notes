package app.lecturenotes

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** はじめての人の案内：キーを入れる → つながるか確かめる → 15秒試す */
object Setup {
    fun hasKey(st: Settings): Boolean = st.groqKey.isNotBlank() || st.geminiKey.isNotBlank() ||
        st.deepgramKey.isNotBlank() || st.assemblyKey.isNotBlank() || (st.cfAccountId.isNotBlank() && st.cfToken.isNotBlank())

    /**
     * 案内ができる前から使っている人（キーがもう入っている）には、案内もヒントも出さない。
     * 控えのリポジトリの名前は、前は初めから入っていたので、使っている人の分だけ書き残す。
     */
    fun init(context: Context) {
        val st = Settings(context)
        if (st.setupInit) return
        if (hasKey(st)) {
            st.setupDone = true
            st.hintSeen = true
        }
        if (st.notesRepo.isBlank() && (st.notesEnabled || st.notesToken.isNotBlank())) st.notesRepo = "tapeinooo/tapei-notes"
        st.setupInit = true
    }

    data class Checked(val name: String, val ok: Boolean, val message: String)

    /** 入っているキーでつながるか（通信するので IO で呼ぶ） */
    fun check(st: Settings): List<Checked> = listOfNotNull(
        st.groqKey.ifBlank { null }?.let { k -> one("Groq") { Groq.listModels(k) } },
        st.geminiKey.ifBlank { null }?.let { k -> one("Gemini") { Gemini.listModels(k) } },
    )

    private fun one(name: String, call: () -> List<String>): Checked = try {
        call()
        Checked(name, true, "つながりました")
    } catch (e: Exception) {
        Checked(name, false, explain(e))
    }

    /** 失敗の理由を、次に何をすればよいかが分かる言葉にする */
    fun explain(e: Exception): String = when {
        e is HttpError && e.code in listOf(400, 401, 403) -> "キーが違うようです。もう一度コピーして貼り付けてください"
        e is RateLimited -> "混み合っています。少し待って、もう一度押してください"
        e is java.io.IOException -> "つながりません。ネットにつながっているか確かめてください"
        else -> "うまくいきませんでした（${e.message?.take(80)}）"
    }
}

/** 一覧のいちばん上に出す、はじめての人の案内 */
@Composable
fun SetupCard(st: Settings, onOpen: () -> Unit, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp)).padding(12.dp),
    ) {
        Text("はじめに", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("きれいに文字起こしするための、無料の準備です。閉じても、設定からいつでも開けます。", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        StepLine(1, "AI のキーを入れる", Setup.hasKey(st))
        StepLine(2, "つながるか確かめる", st.setupChecked)
        StepLine(3, "15秒だけ試す", false)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.End)) {
            TextButton(onClick = onClose) { Text("閉じる") }
            Button(onClick = onOpen) { Text(if (Setup.hasKey(st)) "続ける" else "はじめる") }
        }
    }
}

@Composable
private fun StepLine(n: Int, label: String, done: Boolean) = Text(
    (if (done) "✓ " else "$n. ") + label,
    style = MaterialTheme.typography.bodyMedium,
    color = if (done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSecondaryContainer,
    modifier = Modifier.padding(vertical = 2.dp),
)

@Composable
fun SetupScreen(onBack: () -> Unit, onTry: () -> Unit, onFinish: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = remember { Settings(context) }
    var groq by remember { mutableStateOf(st.groqKey) }
    var gemini by remember { mutableStateOf(st.geminiKey) }
    var busy by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Setup.Checked>>(emptyList()) }
    var checked by remember { mutableStateOf(st.setupChecked) }
    val outline = MaterialTheme.colorScheme.outline
    /** キーを変えたら、確かめ直してもらう */
    fun changed() { results = emptyList(); checked = false; st.setupChecked = false }
    Column(Modifier.fillMaxSize()) {
        Header("はじめに", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            StepTitle("1. AI のキーを入れる")
            Text(
                "キーは、AI を使うための合い言葉のようなものです。Groq と Gemini のどちらか1つでも動きます。両方入れると、1日に使える量が増えます。",
                style = MaterialTheme.typography.bodyMedium,
            )
            KeyStep(
                "Groq", "https://console.groq.com/keys",
                "ログインして「Create API Key」を押し、名前を付けて「Submit」。出てきたキーをコピーします（一度しか出ません）。",
                groq,
            ) { groq = it; st.groqKey = it; changed() }
            KeyStep(
                "Gemini", "https://aistudio.google.com/apikey",
                "Google でログインします。一覧にキーがあればそれをコピー、なければ「API キーを作成」（Create API key）を押してコピーします。",
                gemini,
            ) { gemini = it; st.geminiKey = it; changed() }
            Text(
                "キーはこのスマホの中だけに置きます。無料で使う間は、送った音声や文章が AI の会社のサービスの改善に使われることがあります。",
                style = MaterialTheme.typography.bodySmall, color = outline, modifier = Modifier.padding(top = 8.dp),
            )

            StepTitle("2. つながるか確かめる")
            OutlinedButton(
                onClick = {
                    busy = true
                    scope.launch {
                        results = withContext(Dispatchers.IO) { Setup.check(st) }
                        checked = results.any { it.ok }
                        st.setupChecked = checked
                        if (checked) {
                            Cooldown.clear()
                            withContext(Dispatchers.IO) { runCatching { Catalog.refresh(context, st) } }
                            Processor.wake()
                        }
                        busy = false
                    }
                },
                enabled = !busy && (groq.isNotBlank() || gemini.isNotBlank()),
            ) { Text(if (busy) "確かめています…" else "確かめる") }
            results.forEach { r ->
                Text(
                    (if (r.ok) "✓ " else "✕ ") + "${r.name}：${r.message}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (r.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
            if (results.isEmpty() && checked) Text("✓ つながりました", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)

            StepTitle("3. 15秒だけ試す")
            Text("だれかの話や動画の声を流しながら試すと、文字になる様子が見られます。", style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onTry, enabled = checked, modifier = Modifier.padding(top = 4.dp)) { Text("🎤 試す") }

            Spacer(Modifier.height(20.dp))
            Button(onClick = { st.setupDone = true; onFinish() }, enabled = checked, modifier = Modifier.fillMaxWidth()) { Text("使い始める") }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StepTitle(text: String) = Text(
    text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeyStep(name: String, url: String, how: String, value: String, onChange: (String) -> Unit) {
    val uri = LocalUriHandler.current
    val clip = LocalClipboardManager.current
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(12.dp),
    ) {
        Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(how, style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { uri.openUri(url) }) { Text("$name を開く ↗") }
            OutlinedButton(onClick = { clip.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let(onChange) }) { Text("📋 貼り付ける") }
        }
        OutlinedTextField(
            value = value, onValueChange = { onChange(it.trim()) }, singleLine = true,
            label = { Text("$name のキー") }, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
