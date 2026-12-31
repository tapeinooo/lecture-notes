package app.lecturenotes

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Claude に読ませるための控え：自分だけの非公開の GitHub リポジトリに、話ごとの文章（Markdown）を送る。
 *  - 置き場所：<年-月>/<記録の id>.md（id は録音を始めた日時。タイトルが変わってもファイルは同じ）
 *  - いちばん上の README.md に一覧（日時・タイトル・話し手・ラベル）
 *  - 送らないラベルを選べる（会話など）。削除した記録・送らないことにした記録は、リポジトリからも消す
 * トークンは「そのリポジトリの Contents の読み書きだけ」に絞ったもの（fine-grained）を使う。
 */
object NotesSync {
    private const val PREF = "notes_sync"
    private const val API = "https://api.github.com"
    /** 録音中は、この間隔より短くは送らない */
    private const val TEXT_INTERVAL_MS = 10 * 60_000L

    val status = MutableStateFlow("")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun enabled(st: Settings) = st.notesEnabled && st.notesRepo.contains('/') && st.notesToken.isNotBlank()

    /** 置き場所：録音した年月のフォルダ（予定から作った枠の id は「plan-…」なので、id ではなく日時で決める） */
    fun path(s: Session): String =
        java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date(s.startedAt)) + "/${s.id}.md"


    /** 送る対象か（送らないラベルが付いていない） */
    fun included(st: Settings, s: Session) = s.labels.none { it in st.notesExclude }

    /** 目に見えない文字（wol.jw.org からコピーした文に入っている、幅のない空白など）を消す */
    private fun clean(t: String) = t.replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "")

    private fun content(s: Session): String = clean(contentRaw(s))

    private fun contentRaw(s: Session): String = buildString {
        // 読む側（Claude）が扱いやすいよう、先頭に情報をまとめる
        append("---\n")
        append("id: ${s.id}\n")
        append("title: ${s.shownTitle}\n")
        append("recorded: ${fmtDate(s.startedAt)}\n")
        append("duration: ${fmtClock(s.durationMs)}\n")
        if (s.speaker.isNotBlank()) append("speaker: ${s.speaker}\n")
        if (s.labels.isNotEmpty()) append("labels: [${s.labels.joinToString(", ")}]\n")
        append("completed: ${s.completed}\n")
        append("---\n\n")
        append(Export.markdown(s))
    }

    private fun index(st: Settings): String = clean(indexRaw(st))

    private fun indexRaw(st: Settings): String = buildString {
        append("# たぺいノートの記録\n\n")
        append("たぺいノート（自分用の録音・文字起こしアプリ）が自動で送っている、話ごとの文章。新しい順。\n\n")
        append("| 日時 | タイトル | 長さ | 話し手 | ラベル |\n|---|---|---|---|---|\n")
        for (s in Repo.sessions.value.filter { included(st, it) }.sortedByDescending { it.startedAt }) {
            val t = s.shownTitle.replace("|", "／")
            append("| ${fmtDate(s.startedAt)} | [$t](${path(s)}) | ${fmtClock(s.durationMs)} | ${s.speaker.replace("|", "／")} | ${s.labels.joinToString("、")} |\n")
        }
    }

    private class Resp(val code: Int, val body: String)

    private fun call(st: Settings, method: String, path: String, body: JSONObject? = null): Resp {
        val c = URL("$API/repos/${st.notesRepo.trim()}$path").openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 20_000
        c.readTimeout = 60_000
        c.setRequestProperty("Authorization", "Bearer ${st.notesToken.trim()}")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "tapei-note")
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toString().toByteArray()) }
        }
        return try {
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
            Resp(code, text)
        } finally {
            c.disconnect()
        }
    }

    private fun enc(p: String) = p.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }

    /** ファイルの今の sha（なければ null） */
    private fun sha(st: Settings, path: String): String? {
        val r = call(st, "GET", "/contents/${enc(path)}")
        return if (r.code == 200) JSONObject(r.body).optString("sha").ifEmpty { null } else null
    }

    /** 送る人の名前。リポジトリの持ち主にする（メールアドレスは出さない） */
    private fun committer(st: Settings): JSONObject {
        val owner = st.notesRepo.trim().substringBefore('/')
        return JSONObject().put("name", owner).put("email", "$owner@users.noreply.github.com")
    }

    private fun put(ctx: Context, st: Settings, path: String, text: String, message: String) {
        val p = prefs(ctx)
        fun body(sha: String?) = JSONObject()
            .put("message", message)
            .put("content", Base64.encodeToString(text.toByteArray(), Base64.NO_WRAP))
            .put("committer", committer(st))
            .apply { if (sha != null) put("sha", sha) }
        var r = call(st, "PUT", "/contents/${enc(path)}", body(p.getString("sha:$path", null)))
        // 覚えていた sha が古い（ほかで変わった・消えた）ときは、取り直してもう一度
        if (r.code == 409 || r.code == 422) r = call(st, "PUT", "/contents/${enc(path)}", body(sha(st, path)))
        if (r.code !in 200..299) throw HttpError(r.code, r.body.take(200))
        val newSha = JSONObject(r.body).optJSONObject("content")?.optString("sha")
        p.edit().putString("sha:$path", newSha).apply()
    }

    private fun delete(ctx: Context, st: Settings, path: String) {
        val p = prefs(ctx)
        val s = p.getString("sha:$path", null) ?: sha(st, path)
        if (s != null) {
            val r = call(st, "DELETE", "/contents/${enc(path)}", JSONObject().put("message", "消す：$path").put("sha", s)
                .put("committer", committer(st)))
            if (r.code !in 200..299 && r.code != 404) throw HttpError(r.code, r.body.take(200))
        }
        p.edit().remove("sha:$path").remove("hash:$path").apply()
    }

    /** つながるか・非公開か・書き込めるかを確かめる（画面のボタンから。通信するので IO で呼ぶ） */
    fun test(ctx: Context): String {
        val st = Settings(ctx)
        if (!st.notesRepo.contains('/')) return "リポジトリを「持ち主/名前」の形で入れてください"
        if (st.notesToken.isBlank()) return "トークンを入れてください"
        return try {
            val r = call(st, "GET", "")
            when (r.code) {
                200 -> {
                    val j = JSONObject(r.body)
                    val push = j.optJSONObject("permissions")?.optBoolean("push") ?: false
                    when {
                        !j.optBoolean("private") -> "⚠ このリポジトリは公開になっています。記録が誰でも見られるので、非公開にしてください"
                        !push -> "読めますが、書き込めません。トークンの「Contents」を「Read and write」にしてください"
                        else -> "OK：非公開で、書き込めます"
                    }
                }
                401 -> "トークンが正しくないか、期限が切れています"
                404 -> "リポジトリが見つかりません（名前か、トークンで選んだリポジトリを確かめてください）"
                else -> "つながりません（${r.code}）"
            }
        } catch (e: Exception) {
            "つながりません：${e.message?.take(100)}"
        }
    }

    /** この記録は送り終わっているか（一覧の印に使う） */
    fun upToDate(ctx: Context, s: Session): Boolean {
        val st = Settings(ctx)
        if (!enabled(st) || !included(st, s)) return false
        return prefs(ctx).getInt("hash:${path(s)}", 0) == content(s).hashCode()
    }

    /** 1回分の仕事（Processor が暇なときに呼ぶ）。送ったら true。失敗したら10分休む */
    fun step(ctx: Context): Boolean {
        val st = Settings(ctx)
        if (!enabled(st) || !Net.online(ctx) || !Cooldown.ok("notes")) return false
        val p = prefs(ctx)
        val now = System.currentTimeMillis()
        try {
            val sessions = Repo.sessions.value
            // 文章（変わったものだけ）
            for (s in sessions.sortedByDescending { it.startedAt }) {
                if (!included(st, s) || s.segments.isEmpty()) continue
                val path = path(s)
                val text = content(s)
                if (p.getInt("hash:$path", 0) == text.hashCode()) continue
                if (s.recording && now - p.getLong("at:$path", 0) < TEXT_INTERVAL_MS) continue
                Processor.activity.value = "Claude 用の控えを送信中"
                put(ctx, st, path, text, "${fmtDate(s.startedAt)} ${s.shownTitle}")
                p.edit().putInt("hash:$path", text.hashCode()).putLong("at:$path", now).apply()
                status.value = "「${s.shownTitle}」を送りました（${fmtDate(now)}）"
                return true
            }
            // 削除した記録・送らないことにした記録は、リポジトリからも消す
            val keep = sessions.filter { included(st, it) }.map { path(it) }.toSet()
            val sent = p.all.keys.filter { it.startsWith("hash:") }.map { it.removePrefix("hash:") }
                .filter { it != "README.md" }
            for (path in sent) {
                if (path in keep) continue
                Processor.activity.value = "Claude 用の控えを整理中"
                delete(ctx, st, path)
                status.value = "送らない記録を消しました（${fmtDate(now)}）"
                return true
            }
            // 一覧
            val idx = index(st)
            if (p.getInt("hash:README.md", 0) != idx.hashCode()) {
                put(ctx, st, "README.md", idx, "一覧を更新")
                p.edit().putInt("hash:README.md", idx.hashCode()).apply()
                return true
            }
        } catch (e: Exception) {
            Cooldown.set("notes", 10 * 60_000L, "Claude 用の控え: ${e.message?.take(100)}")
            status.value = "送れませんでした（10分後にもう一度）：${e.message?.take(120)}"
        }
        return false
    }

    /** 全部を送り直す（設定を変えたとき） */
    fun resendAll(ctx: Context) {
        val p = prefs(ctx)
        val e = p.edit()
        p.all.keys.filter { it.startsWith("hash:") }.forEach { e.putInt(it, 0) }
        e.apply()
        Processor.wake()
    }
}
