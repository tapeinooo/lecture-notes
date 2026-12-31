package app.lecturenotes

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Segment(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val audio: String,
    /** 文字起こしの結果（null = まだ） */
    val raw: String? = null,
    /** groq / gemini / local / error */
    val rawEngine: String? = null,
    /** 整形後（null = まだ） */
    val formatted: String? = null,
    /** 文字起こし・整形に使ったモデル */
    val rawModel: String? = null,
    val formatModel: String? = null,
    /** 頭の良いモデルで仕上げ直したか */
    val polished: Boolean = false,
    /** 利用者が直した文（あれば AI は上書きしない） */
    val edited: String? = null,
    /** マーカーを引いた語句。"*" はこの区間全体 */
    val highlights: List<String> = emptyList(),
    val silent: Boolean = false,
    val error: String? = null,
    /** 会話：音声を聞いて話し手を付け直したか */
    val speakerChecked: Boolean = false,
    /** あやしい所があるので、別の AI で聞き直すのを待っている（今の文は、良い結果が出るまで残す） */
    val recheck: Boolean = false,
    /** 文字起こしからやり直すのを待っている（今の文は、新しい文が届くまで残す）。Redo を参照 */
    val redo: Boolean = false,
)

data class Mark(val timeMs: Long, val note: String)

data class Session(
    val id: String,
    val title: String,
    val startedAt: Long,
    val recording: Boolean,
    val segments: List<Segment>,
    val marks: List<Mark>,
    /** この記録で利用者が直した「誤→正」（文字起こし・整形の参考にする） */
    val corrections: List<String> = emptyList(),
    /** 話し手 */
    val speaker: String = "",
    /** ラベル（集会・講演・大会・その他 など） */
    val labels: List<String> = emptyList(),
    /** タイトルを文字起こしの出だしから自動で付けるか（自分で入れたら false） */
    val titleAuto: Boolean = false,
    /** 完了（この話にもう録音を足さない）。完了して仕上げが済んだら要約を作る */
    val completed: Boolean = false,
    /** 要約（頭の良い AI が作る）と、作ったモデル・形 */
    val summary: String? = null,
    val summaryModel: String? = null,
    /** 要約を作ったときの録音の長さ（そのあと録音が増えたかを見るため） */
    val summaryDurationMs: Long = 0,
    /** 声が変わったらしい時刻（記録の中のミリ秒）。段落を区切る参考 */
    val voiceChanges: List<Long> = emptyList(),
    /** 会話：話し手の印（Ａ など）→ 付けた名前 */
    val speakerMap: Map<String, String> = emptyMap(),
    /** ♥ を付けた、ほめたい人とその言葉 */
    val praises: List<Praise.Note> = emptyList(),
    /** AI が考えた良かった点（Praise.Part の key → 文）。null = まだ */
    val praiseHints: Map<String, String>? = null,
) {
    val durationMs: Long get() = segments.lastOrNull()?.endMs ?: 0L

    /** ラベル「会話」が付いていれば会話モード */
    val isTalk: Boolean get() = Talk.LABEL in labels

    /** ラベル「討議」：司会者の質問と、成員の注解（行の頭に名前） */
    val isDiscussion: Boolean get() = Members.LABEL in labels && !isTalk

    /** 画面に出すタイトル（まだなければ録音日時） */
    val shownTitle: String get() = title.ifBlank { fmtDate(startedAt) }
}

/** 文字起こしの出だし（最初の一文、長ければ 20 字まで。一覧で1行に収まる長さ）。端末内の仮の文字は使わない */
fun autoTitle(s: Session): String? {
    val text = s.segments.asSequence()
        .filter { !it.silent && it.rawEngine != "local" && it.rawEngine != "error" }
        .mapNotNull { displayText(it)?.let { t -> if (s.isTalk || s.isDiscussion) Talk.SPEAKER.replace(t, "") else t }?.trim() }
        .filter { it.isNotEmpty() }
        .take(3).joinToString("")
        .replace(Regex("\\s+"), " ").trim()
    if (text.length < 4) return null
    val end = text.indexOfFirst { it == '。' || it == '？' || it == '！' || it == '?' || it == '!' }
    val first = if (end in 4..19) text.substring(0, end + 1) else text.take(20)
    return first.trim().trimEnd('、', ',')
}

/** 記録の保存場所。files/sessions/<id>/session.json と audio/ */
object Repo {
    private lateinit var root: File
    private val _sessions = MutableStateFlow<List<Session>>(emptyList())
    val sessions: StateFlow<List<Session>> = _sessions

    /** ゴミ箱（files/trash/<id>/）。消した日時と一緒に。30日たったら本当に消す */
    data class Trashed(val session: Session, val deletedAt: Long) {
        val daysLeft: Int get() = (TRASH_DAYS - (System.currentTimeMillis() - deletedAt) / 86_400_000L).toInt().coerceAtLeast(0)
    }
    const val TRASH_DAYS = 30
    private lateinit var trashRoot: File
    private val _trash = MutableStateFlow<List<Trashed>>(emptyList())
    val trash: StateFlow<List<Trashed>> = _trash

    private fun loadTrash() {
        val now = System.currentTimeMillis()
        _trash.value = trashRoot.listFiles()?.mapNotNull { d ->
            val at = runCatching { File(d, "deleted_at").readText().trim().toLong() }.getOrElse { d.lastModified() }
            // 30日たったものは本当に消す
            if (now - at > TRASH_DAYS * 86_400_000L) { d.deleteRecursively(); return@mapNotNull null }
            val f = File(d, "session.json")
            if (!f.exists()) null else runCatching { Trashed(fromJson(JSONObject(f.readText())), at) }.getOrNull()
        }?.sortedByDescending { it.deletedAt } ?: emptyList()
    }

    /** ゴミ箱から戻す */
    @Synchronized
    fun restore(id: String) {
        val from = File(trashRoot, id)
        val to = dir(id)
        if (!from.exists() || to.exists()) return
        if (!from.renameTo(to)) return
        File(to, "deleted_at").delete()
        val s = runCatching { fromJson(JSONObject(File(to, "session.json").readText())) }.getOrNull()
        if (s != null) _sessions.value = (_sessions.value + s.copy(recording = false)).sortedByDescending { it.startedAt }
        _trash.value = _trash.value.filter { it.session.id != id }
    }

    /** ゴミ箱から本当に消す（null ならゴミ箱を空にする） */
    @Synchronized
    fun purge(id: String?) {
        if (id == null) {
            trashRoot.listFiles()?.forEach { it.deleteRecursively() }
            _trash.value = emptyList()
        } else {
            File(trashRoot, id).deleteRecursively()
            _trash.value = _trash.value.filter { it.session.id != id }
        }
    }

    fun init(context: Context) {
        root = File(context.filesDir, "sessions").apply { mkdirs() }
        trashRoot = File(context.filesDir, "trash").apply { mkdirs() }
        loadTrash()
        val list = root.listFiles()?.mapNotNull { dir ->
            val f = File(dir, "session.json")
            if (!f.exists()) null else runCatching { fromJson(JSONObject(f.readText())) }.getOrNull()
        } ?: emptyList()
        // 録音中のままアプリが終わっていたものを直す。「\n」の文字で保存された改行も直す
        val fixed = list.map(::repaired)
        _sessions.value = fixed.sortedByDescending { it.startedAt }
    }

    /** 保存してある記録を、今の形に直す（前の版の名残・途中で終わった録音）。変わったら保存する */
    private fun repaired(s0: Session): Session {
        var s = s0
        if (s.segments.any { g -> (g.formatted?.contains("\\n") == true) || (g.edited?.contains("\\n") == true) }) {
            s = s.copy(segments = s.segments.map { g -> g.copy(formatted = g.formatted?.let(::fixNewlines), edited = g.edited?.let(::fixNewlines)) })
        }
        // 聖句を「コリント第一9:10」の形にそろえる（自分で直した文も。「◯章◯節」は残さない）
        val refFixed = s.segments.map { g ->
            g.copy(
                raw = g.raw?.let(Scripture::normalizeRefs),
                formatted = g.formatted?.let(Scripture::normalizeRefs),
                edited = g.edited?.let(Scripture::normalizeRefs),
            )
        }
        if (refFixed != s.segments) s = s.copy(segments = refFixed)
        // 会話・討議：行の途中に入っていた話し手の印を、行の頭に出す
        if (s.isTalk || s.isDiscussion) {
            val names = s.speakerMap.values
            val tidied = s.segments.map { g -> g.copy(formatted = g.formatted?.let { Talk.tidy(it, names) }, edited = g.edited?.let { Talk.tidy(it, names) }) }
            if (tidied != s.segments) s = s.copy(segments = tidied)
        }
        if (s.recording) s = s.copy(recording = false)
        // タイトル・話し手に入った目に見えない文字（wol.jw.org からのコピーの幅のない空白）を消す
        val zw = Regex("[\u200B-\u200D\uFEFF]")
        if (zw.containsMatchIn(s.title) || zw.containsMatchIn(s.speaker)) s = s.copy(title = s.title.replace(zw, ""), speaker = s.speaker.replace(zw, ""))
        if (s !== s0) save(s)
        return s
    }

    /** 控えから広げた記録を足す。同じ id の記録がもうあれば、今あるものを残す。戻り値は（足した数, 飛ばした数） */
    @Synchronized
    fun importSessions(dirs: List<File>): Pair<Int, Int> {
        var added = 0
        var skipped = 0
        for (d in dirs) {
            val s = runCatching { fromJson(JSONObject(File(d, "session.json").readText())) }.getOrNull()
            if (s == null || s.id != d.name || dir(s.id).exists()) { skipped++; continue }
            if (!d.renameTo(dir(s.id))) { skipped++; continue }
            _sessions.value = (_sessions.value + repaired(s)).sortedByDescending { it.startedAt }
            added++
        }
        return added to skipped
    }

    fun dir(id: String) = File(root, id)
    fun audioDir(id: String) = File(dir(id), "audio").apply { mkdirs() }
    fun audioFile(id: String, seg: Segment) = File(audioDir(id), seg.audio)

    fun get(id: String): Session? = _sessions.value.firstOrNull { it.id == id }

    @Synchronized
    fun create(title: String, labels: List<String> = emptyList()): Session {
        val now = System.currentTimeMillis()
        val id = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
        val s = Session(id, title, now, false, emptyList(), emptyList(), labels = labels, titleAuto = title.isBlank())
        dir(id).mkdirs()
        save(s)
        _sessions.value = (listOf(s) + _sessions.value).sortedByDescending { it.startedAt }
        return s
    }

    /** 予定の枠（タイトルだけの空の記録）を作る。startedAt は予定の日時 */
    @Synchronized
    fun createPlanned(title: String, startedAt: Long, labels: List<String>, titleAuto: Boolean = false): Session {
        var id = "plan-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(startedAt))
        var n = 1
        while (get(id) != null || dir(id).exists()) id = "plan-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(startedAt)) + "-" + (++n)
        val s = Session(id, title, startedAt, false, emptyList(), emptyList(), labels = labels, titleAuto = titleAuto)
        dir(id).mkdirs()
        save(s)
        _sessions.value = (listOf(s) + _sessions.value).sortedByDescending { it.startedAt }
        return s
    }

    @Synchronized
    fun update(id: String, f: (Session) -> Session): Session? {
        val old = get(id) ?: return null
        val new = f(old)
        save(new)
        _sessions.value = _sessions.value.map { if (it.id == id) new else it }
        return new
    }

    @Synchronized
    fun updateSegment(id: String, index: Int, f: (Segment) -> Segment) {
        update(id) { s -> s.copy(segments = s.segments.map { if (it.index == index) f(it) else it }) }
    }

    /** 削除：ゴミ箱へ移す（30日間は戻せる） */
    @Synchronized
    fun delete(id: String) {
        if (Player.state.value.sessionId == id) Player.stop()
        val s = get(id)
        val to = File(trashRoot, id)
        to.deleteRecursively()
        val moved = dir(id).renameTo(to)
        if (!moved) dir(id).deleteRecursively()
        val now = System.currentTimeMillis()
        if (moved) runCatching { File(to, "deleted_at").writeText(now.toString()) }
        _sessions.value = _sessions.value.filter { it.id != id }
        if (moved && s != null) _trash.value = (listOf(Trashed(s, now)) + _trash.value.filter { it.session.id != id })
    }

    /**
     * 区間をまとめて消す（from〜to の区間の番号。to が null なら最後まで）。
     * 消した部分（文章・音声・写真）は「（消した部分）…」としてゴミ箱に入れるので、30日間は戻せる（別の記録として）。
     * 後ろに残る区間・★・写真の時刻は、消した長さだけ前に詰める。消した区間の数を返す。
     */
    fun cut(id: String, from: Int, to: Int?): Int {
        if (Player.state.value.sessionId == id) Player.stop()
        val s0 = get(id) ?: return 0
        if (s0.recording) return 0
        val gone = s0.segments.filter { it.index >= from && (to == null || it.index <= to) }
        if (gone.isEmpty()) return 0
        // 消した部分だけをゴミ箱へ控える（音声は写さずに移すので、容量は増えない）
        val now = System.currentTimeMillis()
        val bakId = id + "-cut" + SimpleDateFormat("MMddHHmmss", Locale.US).format(Date(now))
        val bak = File(trashRoot, bakId)
        bak.deleteRecursively()
        val bakAudio = File(bak, "audio").apply { mkdirs() }
        val gStart = gone.first().startMs
        val gEnd = gone.last().endMs
        val bakSession = s0.copy(
            id = bakId, title = "（消した部分）" + s0.shownTitle, titleAuto = false, recording = false,
            // 時刻は消した部分の頭からにする
            segments = gone.map { it.copy(startMs = it.startMs - gStart, endMs = it.endMs - gStart) },
            marks = s0.marks.filter { it.timeMs in gStart until gEnd }.map { it.copy(timeMs = it.timeMs - gStart) },
            voiceChanges = s0.voiceChanges.filter { it in gStart until gEnd }.map { it - gStart },
            praises = s0.praises.filter { n -> gone.any { it.index == n.part.segIndex } },
            summary = null, summaryModel = null, summaryDurationMs = 0, completed = false,
        )
        runCatching {
            File(bak, "session.json").writeText(toJson(bakSession).toString())
            File(bak, "deleted_at").writeText(now.toString())
        }.onFailure { bak.deleteRecursively(); return 0 }

        val cutStart = gone.first().startMs
        val cutEnd = gone.last().endMs
        val goneIdx = gone.map { it.index }.toSet()
        val after = s0.segments.firstOrNull { it.index !in goneIdx && it.startMs >= cutEnd }
        // 後ろが残るときは、そこまでの長さを詰める
        val shift = if (after != null) after.startMs - cutStart else 0L
        fun moved(t: Long): Long? = when {
            t < cutStart -> t
            after == null || t < after.startMs -> null
            else -> t - shift
        }
        update(id) { s ->
            s.copy(
                segments = s.segments.filter { it.index !in goneIdx }.map { g ->
                    if (g.startMs >= cutEnd && shift > 0) g.copy(startMs = g.startMs - shift, endMs = g.endMs - shift) else g
                },
                marks = s.marks.mapNotNull { m -> moved(m.timeMs)?.let { m.copy(timeMs = it) } },
                voiceChanges = s.voiceChanges.mapNotNull { moved(it) },
                praises = s.praises.filter { it.part.segIndex !in goneIdx },
                // 中身が変わったので、要約は作り直す
                summary = null, summaryModel = null, summaryDurationMs = 0,
            )
        }
        // 消した区間の音声は、控えへ移す（記録からはなくなる）
        gone.forEach { g ->
            val f = File(audioDir(id), g.audio)
            if (f.exists() && !f.renameTo(File(bakAudio, g.audio))) f.delete()
        }
        // 写真：消した所のものは控えへ移し、後ろのものは時刻を詰める
        Photos.list(id).forEach { f ->
            val t = Photos.timeOf(f) ?: return@forEach
            val m = moved(t)
            if (m == null) {
                val to = File(File(bak, "photos").apply { mkdirs() }, f.name)
                if (!f.renameTo(to)) f.delete() else Photos.retime(to, t - gStart)
            } else if (m != t) Photos.retime(f, m)
        }
        synchronized(this) {
            _trash.value = listOf(Trashed(bakSession, now)) + _trash.value.filter { it.session.id != bakId }
        }
        return gone.size
    }

    private fun save(s: Session) {
        val d = dir(s.id).apply { mkdirs() }
        val tmp = File(d, "session.json.tmp")
        tmp.writeText(toJson(s).toString())
        tmp.renameTo(File(d, "session.json"))
    }

    private fun toJson(s: Session) = JSONObject().apply {
        put("id", s.id)
        put("title", s.title)
        // 録音日時・録音時間・話し手・ラベルは、文字とは別の情報として保存する
        put("startedAt", s.startedAt)
        put("recordedAt", fmtDate(s.startedAt))
        put("durationMs", s.durationMs)
        put("speaker", s.speaker)
        put("titleAuto", s.titleAuto)
        put("completed", s.completed)
        s.summary?.let { put("summary", it) }
        s.summaryModel?.let { put("summaryModel", it) }
        put("summaryDurationMs", s.summaryDurationMs)
        put("labels", JSONArray(s.labels))
        put("voiceChanges", JSONArray(s.voiceChanges))
        put("speakerMap", JSONObject().apply { s.speakerMap.forEach { (k, v) -> put(k, v) } })
        s.praiseHints?.let { h -> put("praiseHints", JSONObject().apply { h.forEach { (k, v) -> put(k, v) } }) }
        put("praises", JSONArray().apply {
            s.praises.forEach { n ->
                val p = n.part
                put(JSONObject().put("key", p.key).put("who", p.who).put("title", p.title).put("called", p.called).put("kind", p.kind.name)
                    .put("text", p.text).apply { p.segIndex?.let { put("seg", it) } }
                    .put("at", n.at).put("memo", n.memo).put("toldAt", n.toldAt))
            }
        })
        put("recording", s.recording)
        put("segments", JSONArray().apply {
            s.segments.forEach { g ->
                put(JSONObject().apply {
                    put("index", g.index)
                    put("startMs", g.startMs)
                    put("endMs", g.endMs)
                    put("audio", g.audio)
                    g.raw?.let { put("raw", it) }
                    g.rawEngine?.let { put("rawEngine", it) }
                    g.formatted?.let { put("formatted", it) }
                    g.rawModel?.let { put("rawModel", it) }
                    g.formatModel?.let { put("formatModel", it) }
                    put("polished", g.polished)
                    put("speakerChecked", g.speakerChecked)
                    put("recheck", g.recheck)
                    if (g.redo) put("redo", true)
                    g.edited?.let { put("edited", it) }
                    if (g.highlights.isNotEmpty()) put("highlights", JSONArray(g.highlights))
                    put("silent", g.silent)
                    g.error?.let { put("error", it) }
                })
            }
        })
        put("corrections", JSONArray(s.corrections))
        put("marks", JSONArray().apply {
            s.marks.forEach { m -> put(JSONObject().put("timeMs", m.timeMs).put("note", m.note)) }
        })
    }

    private fun JSONObject.optStr(key: String): String? = if (has(key) && !isNull(key)) getString(key) else null

    private fun fromJson(j: JSONObject): Session {
        val segs = j.optJSONArray("segments") ?: JSONArray()
        val marks = j.optJSONArray("marks") ?: JSONArray()
        return Session(
            id = j.getString("id"),
            title = j.optString("title"),
            startedAt = j.optLong("startedAt"),
            recording = j.optBoolean("recording"),
            segments = (0 until segs.length()).map { i ->
                val g = segs.getJSONObject(i)
                Segment(
                    index = g.getInt("index"),
                    startMs = g.getLong("startMs"),
                    endMs = g.getLong("endMs"),
                    audio = g.getString("audio"),
                    raw = g.optStr("raw"),
                    rawEngine = g.optStr("rawEngine"),
                    formatted = g.optStr("formatted"),
                    rawModel = g.optStr("rawModel"),
                    formatModel = g.optStr("formatModel"),
                    polished = g.optBoolean("polished"),
                    speakerChecked = g.optBoolean("speakerChecked"),
                    recheck = g.optBoolean("recheck"),
                    redo = g.optBoolean("redo"),
                    edited = g.optStr("edited"),
                    highlights = g.optJSONArray("highlights")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(),
                    silent = g.optBoolean("silent"),
                    error = g.optStr("error"),
                )
            },
            marks = (0 until marks.length()).map { i ->
                val m = marks.getJSONObject(i)
                Mark(m.getLong("timeMs"), m.optString("note"))
            },
            corrections = j.optJSONArray("corrections")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(),
            speaker = j.optString("speaker"),
            titleAuto = j.optBoolean("titleAuto"),
            completed = j.optBoolean("completed"),
            summary = if (j.has("summary")) j.getString("summary") else null,
            summaryModel = if (j.has("summaryModel")) j.getString("summaryModel") else null,
            summaryDurationMs = j.optLong("summaryDurationMs"),
            labels = j.optJSONArray("labels")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(),
            voiceChanges = j.optJSONArray("voiceChanges")?.let { a -> (0 until a.length()).map { a.getLong(it) } } ?: emptyList(),
            speakerMap = j.optJSONObject("speakerMap")?.let { o -> o.keys().asSequence().associateWith { k -> o.getString(k) } } ?: emptyMap(),
            praiseHints = j.optJSONObject("praiseHints")?.let { o -> o.keys().asSequence().associateWith { k -> o.getString(k) } },
            praises = j.optJSONArray("praises")?.let { a ->
                (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
                    Praise.Note(
                        Praise.Part(
                            o.getString("key"), o.optString("who"), o.optString("title"), o.optString("called"),
                            runCatching { Praise.Kind.valueOf(o.getString("kind")) }.getOrDefault(Praise.Kind.COMMENT),
                            o.optString("text"), if (o.has("seg")) o.getInt("seg") else null,
                        ),
                        o.optLong("at"), o.optString("memo"), o.optLong("toldAt"),
                    )
                }
            } ?: emptyList(),
        )
    }
}

/** 録音中の画面表示用 */
object Live {
    data class State(
        val sessionId: String? = null,
        /** 録音を始めた時刻（端末の時計） */
        val startedAt: Long = 0,
        /** 記録の中での、録音を始めた位置（続きから録るとき 0 より大きい） */
        val baseMs: Long = 0,
        /** 端末内の文字起こしの途中結果 */
        val partial: String = "",
        /** いまの区間で確定した文字（端末内） */
        val liveText: String = "",
        /** いまの区間を始めた時刻（端末の時計） */
        val chunkStartedAt: Long = 0,
        /** いま使っている方法 */
        val engine: String = "",
        val error: String? = null,
        /** 通話中などでマイクが使えず、無音になっているとき */
        val warning: String? = null,
    ) {
        fun elapsedMs(now: Long = System.currentTimeMillis()) = if (sessionId == null) 0 else baseMs + (now - startedAt)
    }

    val state = MutableStateFlow(State())

    /** 音の大きさ（0〜1）。0.1 秒ごとに変わるので、画面全体を描き直さないよう別にしている */
    val level = MutableStateFlow(0f)

    /** 最後に声がした時刻（端末の時計）。長めの間を整形のきっかけにする */
    @Volatile var lastVoiceAt: Long = 0L
}
