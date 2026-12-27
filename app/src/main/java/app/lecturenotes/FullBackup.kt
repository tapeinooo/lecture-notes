package app.lecturenotes

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** まるごとの控え（1つのファイル）を書き出す・戻す。画面を閉じても続くよう、画面とは別に動かす */
object FullBackup {
    /** 動いている間の表示（null = 動いていない）と、終わったときの知らせ */
    val busy = MutableStateFlow<String?>(null)
    val message = MutableStateFlow("")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun fileName(): String = "たぺいノートの控え_" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".zip"

    fun export(context: Context, to: Uri) {
        val app = context.applicationContext
        if (busy.value != null) return
        if (Live.state.value.sessionId != null) { message.value = "録音中は書き出せません。録音を止めてからもう一度"; return }
        busy.value = "書き出しています…"
        message.value = ""
        scope.launch {
            try {
                val out = app.contentResolver.openOutputStream(to, "wt") ?: error("保存先を開けません")
                val n = Archive.write(app.filesDir, Meta.labels.value, Meta.speakers.value, System.currentTimeMillis(), out) { p ->
                    busy.value = "書き出しています… ${(p * 100).toInt()}%"
                }
                Settings(app).fullBackupAt = System.currentTimeMillis()
                message.value = "${n}件の記録を書き出しました"
            } catch (e: Exception) {
                // 途中までのファイルを、できあがった控えと間違えないように消す
                runCatching { android.provider.DocumentsContract.deleteDocument(app.contentResolver, to) }
                message.value = "書き出せませんでした：${e.message?.take(120)}"
            }
            busy.value = null
        }
    }

    /** 今ある記録はそのまま、ないものだけを足す。用語集・成員・ラベル・話し手は、ないものだけ足す */
    fun restore(context: Context, from: Uri) {
        val app = context.applicationContext
        if (busy.value != null) return
        busy.value = "読み込んでいます…"
        message.value = ""
        scope.launch {
            val staging = File(app.filesDir, "import_tmp")
            try {
                staging.deleteRecursively()
                staging.mkdirs()
                val input = app.contentResolver.openInputStream(from) ?: error("ファイルを開けません")
                val found = Archive.read(input, staging) { n -> if (n % 50 == 0) busy.value = "読み込んでいます…（$n ファイル）" }
                val (added, skipped) = Repo.importSessions(found.sessionDirs)
                found.glossary?.let { g ->
                    val merged = Glossary.tidy(Glossary.load(app).trimEnd() + "\n\n" + g)
                    Glossary.save(app, merged)
                }
                if (found.members.isNotEmpty()) Members.save(app, Members.load(app) + found.members)
                found.labels.forEach { Meta.addLabel(it) }
                // 使った順（新しいものが先）を保つため、後ろから足す
                found.speakers.asReversed().filter { it !in Meta.speakers.value }.forEach { Meta.addSpeaker(it) }
                message.value = "${added}件の記録を戻しました" + if (skipped > 0) "（もうある${skipped}件はそのまま）" else ""
                Processor.wake()
            } catch (e: Exception) {
                message.value = "戻せませんでした：${e.message?.take(120)}"
            } finally {
                staging.deleteRecursively()
                busy.value = null
            }
        }
    }
}
