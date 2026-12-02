package app.lecturenotes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

/** 使う候補（サービス＋モデル） */
data class Cand(val provider: String, val model: String) {
    val key get() = "$provider:$model"
    override fun toString() = key

    companion object {
        fun parse(line: String): Cand? {
            val t = line.trim()
            if (t.isEmpty() || t.startsWith("#")) return null
            val i = t.indexOf(':')
            if (i <= 0) return null
            val p = t.substring(0, i).trim().lowercase()
            val m = t.substring(i + 1).trim()
            if (m.isEmpty() || p !in listOf("groq", "gemini", "cloudflare", "openrouter", "deepgram", "assemblyai")) return null
            return Cand(p, m)
        }
    }
}

enum class Role(val label: String) {
    STT("聞き取り（文字起こし）"),
    FAST("すぐの整形"),
    POLISH("仕上げ"),
}

/**
 * 使えるモデルの一覧を取ってきて、役割ごとに順番を付ける。
 *  - 聞き取り：音声を聞けて、速く、1日の回数が多いもの（Groq の Whisper → Gemini の Flash 系）。
 *  - すぐの整形：速いもの（考える時間を切った Gemini Flash-Lite・Flash、Groq）。数秒で返す。
 *  - 仕上げ：頭の良いもの（Gemini Pro・新しい Flash）。裏でゆっくり直し直す。
 * 上から使い、制限にかかったら次へ。制限が戻ればまた上を使う。
 */
object Catalog {
    private const val PREF = "catalog"

    private val DEFAULT_GEMINI = listOf(
        "gemini-2.5-pro", "gemini-2.5-flash", "gemini-2.5-flash-lite",
        "gemini-2.0-flash", "gemini-2.0-flash-lite", "gemma-3-27b-it", "gemma-3-12b-it",
    )
    private val DEFAULT_GROQ = listOf(
        "whisper-large-v3", "whisper-large-v3-turbo",
        "moonshotai/kimi-k2-instruct", "openai/gpt-oss-120b", "llama-3.3-70b-versatile",
    )

    val DEFAULT_MANUAL_STT = """
groq:whisper-large-v3
groq:whisper-large-v3-turbo
gemini:gemini-2.5-flash
gemini:gemini-2.5-flash-lite
""".trim()

    val DEFAULT_MANUAL_FAST = """
gemini:gemini-2.5-flash-lite
groq:moonshotai/kimi-k2-instruct
groq:openai/gpt-oss-120b
gemini:gemini-2.5-flash
gemini:gemma-3-27b-it
""".trim()

    val DEFAULT_MANUAL_POLISH = """
gemini:gemini-2.5-pro
gemini:gemini-2.5-flash
""".trim()

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun fetchedAt(ctx: Context) = prefs(ctx).getLong("at", 0)

    private fun list(ctx: Context, key: String, def: List<String>): List<String> {
        val s = prefs(ctx).getString(key, null) ?: return def
        return runCatching { JSONArray(s).let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrDefault(def)
            .ifEmpty { def }
    }

    fun geminiModels(ctx: Context) = list(ctx, "gemini", DEFAULT_GEMINI)
    fun groqModels(ctx: Context) = list(ctx, "groq", DEFAULT_GROQ)
    fun openRouterModels(ctx: Context) = list(ctx, "openrouter", emptyList())

    /** OpenRouter の :free で、仕上げに向く大きなモデルを先に */
    private val OR_PREF = listOf("deepseek", "qwen3-235b", "kimi", "gpt-oss-120b", "llama-3.3-70b", "llama-4", "gemma-3-27b", "mistral")

    private fun keysHash(st: Settings) = (st.geminiKey + "|" + st.groqKey + "|" + st.openRouterKey).hashCode()

    /** 半日たったか、キーが変わったら取り直す */
    fun needsRefresh(ctx: Context, st: Settings): Boolean {
        if (st.geminiKey.isBlank() && st.groqKey.isBlank() && st.openRouterKey.isBlank()) return false
        val p = prefs(ctx)
        return System.currentTimeMillis() - p.getLong("at", 0) > 12 * 3600_000L || p.getInt("keys", 0) != keysHash(st)
    }

    /** 一覧を取り直す（通信する）。戻り値は画面に出す文 */
    fun refresh(ctx: Context, st: Settings): String {
        val msgs = ArrayList<String>()
        val e = prefs(ctx).edit()
        if (st.geminiKey.isNotBlank()) {
            try {
                val g = Gemini.listModels(st.geminiKey)
                e.putString("gemini", JSONArray(g).toString())
                msgs.add("Gemini：${g.size}個")
            } catch (ex: Exception) {
                msgs.add("Gemini：取れません ${ex.message?.take(100)}")
            }
        }
        if (st.openRouterKey.isNotBlank()) {
            try {
                val g = OpenRouter.listFreeModels(st.openRouterKey)
                e.putString("openrouter", JSONArray(g).toString())
                msgs.add("OpenRouter：無料のモデル ${g.size}個")
            } catch (ex: Exception) {
                msgs.add("OpenRouter：取れません ${ex.message?.take(100)}")
            }
        }
        if (st.groqKey.isNotBlank()) {
            try {
                val g = Groq.listModels(st.groqKey)
                e.putString("groq", JSONArray(g).toString())
                msgs.add("Groq：${g.size}個")
            } catch (ex: Exception) {
                msgs.add("Groq：取れません ${ex.message?.take(100)}")
            }
        }
        e.putLong("at", System.currentTimeMillis()).putInt("keys", keysHash(st)).apply()
        return msgs.joinToString("\n")
    }

    // ---------- 順番の付け方 ----------

    private val EXCLUDE = listOf(
        "embedding", "tts", "image", "live", "native-audio", "computer-use", "robotics",
        "aqa", "veo", "imagen", "learnlm", "-latest", "nano",
    )

    private enum class Tier { PRO, FLASH, LITE, GEMMA }

    private data class GInfo(val name: String, val version: Double, val tier: Tier, val unstable: Boolean, val sizeB: Int)

    private fun gInfo(name: String): GInfo? {
        val n = name.lowercase()
        if (EXCLUDE.any { n.contains(it) }) return null
        val version = Regex("^(?:gemini|gemma)-(\\d+(?:\\.\\d+)?)").find(n)?.groupValues?.get(1)?.toDoubleOrNull() ?: return null
        val tier = when {
            n.startsWith("gemma") -> Tier.GEMMA
            n.contains("flash-lite") -> Tier.LITE
            n.contains("flash") -> Tier.FLASH
            n.contains("pro") -> Tier.PRO
            else -> return null
        }
        val size = Regex("(\\d+)b").find(n.substringAfter("gemma-"))?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val unstable = n.contains("preview") || n.contains("exp")
        return GInfo(name, version, tier, unstable, size)
    }

    // 聞き取りの予備（Groq が使えないとき）：1日の回数が多い Flash-Lite を先に。
    // Flash は無料枠の1日の回数がとても少ない（数回〜20回ほど）ので、仕上げに残す
    private fun sttScore(g: GInfo): Double = when (g.tier) {
        Tier.GEMMA -> -1.0 // 音声を聞けない
        Tier.LITE -> 100 + g.version
        Tier.FLASH -> 50 + g.version
        Tier.PRO -> g.version
    } - if (g.unstable) 0.5 else 0.0

    /**
     * すぐの整形：速さ優先。Flash-Lite（速さのためのモデル）を先に、Flash は後に。Pro は使わない。
     * 新しい Flash は頭は良いが、考える時間を短くできなかったり（3.8 Flash は minimal 不可）、混んで遅いことがあるため。
     */
    private fun fastScore(g: GInfo): Double = when (g.tier) {
        Tier.GEMMA -> 10.0 + g.sizeB / 4.0
        Tier.PRO -> -1.0
        Tier.LITE -> 200 + g.version
        Tier.FLASH -> 100 + g.version
    } - if (g.unstable) 0.5 else 0.0

    /** 仕上げ：頭の良さ優先 */
    private fun polishScore(g: GInfo): Double = when (g.tier) {
        Tier.LITE -> -1.0
        // Gemma：1日に使える回数がとても多い。大きいもの（20B 以上）だけ、Flash のあとに
        Tier.GEMMA -> if (g.sizeB >= 20) 5.0 + g.version + g.sizeB / 100.0 else -1.0
        Tier.PRO -> g.version * 10 + 6
        Tier.FLASH -> g.version * 10 + 3
    } - if (g.unstable) 0.5 else 0.0

    private val GROQ_CHAT_PREF = listOf("kimi-k2", "gpt-oss-120b", "llama-4-maverick", "qwen3", "llama-3.3-70b", "gpt-oss-20b")
    private val GROQ_EXCLUDE = listOf("whisper", "guard", "tts", "playai", "compound", "allam", "orpheus", "distil")

    fun ranked(ctx: Context, role: Role): List<Cand> {
        val gem = geminiModels(ctx).mapNotNull { gInfo(it) }
        val groq = groqModels(ctx)
        return when (role) {
            Role.STT -> {
                val g = groq.filter { it.contains("whisper") && !it.contains("distil") }
                    .sortedBy { if (it == "whisper-large-v3") 0 else if (it.startsWith("whisper-large-v3")) 1 else 2 }
                    .map { Cand("groq", it) }
                // Gemini は Flash-Lite だけ（Flash は1日の回数がとても少ないので、仕上げに残す。Lite がなければ Flash も）
                val gs = gem.filter { sttScore(it) > 0 }.sortedByDescending { sttScore(it) }
                val m = gs.filter { it.tier == Tier.LITE }.ifEmpty { gs }.take(4)
                    .map { Cand("gemini", it.name) }
                // 並びは同じ残りの割合のときの順番。実際は Quota で、残りの割合が大きいものから使う
                g + Deepgram.MODELS.map { Cand("deepgram", it) } + Cand("assemblyai", AssemblyAI.MODEL) +
                    Cand("cloudflare", Cloudflare.WHISPER) + m
            }
            Role.FAST -> {
                val gm = gem.filter { it.tier != Tier.GEMMA && fastScore(it) > 0 }.sortedByDescending { fastScore(it) }
                    .map { Cand("gemini", it.name) }
                val gq = groq.filter { id -> GROQ_EXCLUDE.none { id.contains(it) } }
                    .sortedBy { id -> GROQ_CHAT_PREF.indexOfFirst { id.contains(it) }.let { if (it < 0) 99 else it } }
                    .take(3).map { Cand("groq", it) }
                val gemma = gem.filter { it.tier == Tier.GEMMA }.sortedByDescending { fastScore(it) }.take(2)
                    .map { Cand("gemini", it.name) }
                // Flash-Lite（最大2つ）→ Groq（とても速い）→ Gemma。
                // Flash（Lite でないもの）は1日の回数がとても少ないので、すぐの整形には使わず仕上げに残す
                val lite = gm.filter { c -> gem.first { it.name == c.model }.tier == Tier.LITE }.take(2)
                lite + gq + gemma
            }
            // 仕上げ：頭の良い Gemini から。Gemini が今日の上限に達しても止まらないよう、Groq の大きなモデルを後ろに
            // 仕上げ：Gemini Flash → Gemma → OpenRouter（:free の大きなモデル、1日50回）→ Groq
            Role.POLISH -> gem.filter { polishScore(it) > 0 }.sortedByDescending { polishScore(it) }.take(7)
                .map { Cand("gemini", it.name) } +
                openRouterModels(ctx)
                    .sortedBy { id -> OR_PREF.indexOfFirst { id.contains(it) }.let { if (it < 0) 99 else it } }
                    .take(3).map { Cand("openrouter", it) } +
                groq.filter { id -> GROQ_EXCLUDE.none { id.contains(it) } }
                    .filter { id -> listOf("kimi-k2", "gpt-oss-120b").any { id.contains(it) } }
                    .sortedBy { id -> GROQ_CHAT_PREF.indexOfFirst { id.contains(it) }.let { if (it < 0) 99 else it } }
                    .take(2).map { Cand("groq", it) }
        }
    }

    /** 実際に使う順番（設定の「自動で選ぶ」・文字起こしの方法・キーの有無を反映） */
    fun candidates(ctx: Context, st: Settings, role: Role): List<Cand> {
        val base = if (st.autoModels) ranked(ctx, role) else {
            when (role) {
                Role.STT -> st.manualStt
                Role.FAST -> st.manualFormat
                Role.POLISH -> st.manualPolish
            }.lines().mapNotNull { Cand.parse(it) }
        }
        return base.filter { c ->
            when (c.provider) {
                "groq" -> st.groqKey.isNotBlank()
                "gemini" -> st.geminiKey.isNotBlank()
                "cloudflare" -> st.cfAccountId.isNotBlank() && st.cfToken.isNotBlank()
                "openrouter" -> st.openRouterKey.isNotBlank()
                "deepgram" -> st.deepgramKey.isNotBlank()
                "assemblyai" -> st.assemblyKey.isNotBlank()
                else -> false
            }
        }.filter { c ->
            true
        }.filter { c ->
            if (role != Role.STT) true else when (st.mode) {
                Mode.AUTO -> true
                Mode.GROQ -> c.provider == "groq"
                Mode.GEMINI -> c.provider == "gemini"
                Mode.LOCAL -> false
            }
        }.let { list ->
            // 自動のときは、無料枠を均等に使う：今日の残りの割合が大きいものから（同じなら元の順）。
            // 遅かったモデルは後ろへ
            if (st.autoModels) list.sortedWith(
                compareBy<Cand>(
                    { if (Latency.slow(ctx, role, it)) 1 else 0 },
                    // 1時間ごとの枠が、今の時間のうちに使わないと余るもの（使わないと損）を先に
                    { if (Quota.useThisHour(it, role)) 0 else 1 },
                    // 残りの割合 × 枠の小ささ（枠の小さいものは質の良いものが多い。毎日戻るので使い切る方が得）
                    { -Quota.score(it, role) },
                ),
            )
            else list.sortedBy { if (Latency.slow(ctx, role, it)) 1 else 0 }
        }
    }
}

/**
 * モデルごと・役割ごとの、実際にかかった時間（移動平均）。遅いモデルは自動で後回しにする。
 * 6時間たったら測り直す（混雑が直っていれば、また前に戻る）。
 */
object Latency {
    private const val PREF = "latency"
    private const val FORGET_MS = 6 * 3600_000L

    fun limitMs(role: Role) = when (role) {
        Role.STT -> 12_000L
        Role.FAST -> 10_000L
        Role.POLISH -> 90_000L
    }

    /** 1回の呼び出しの打ち切り時間 */
    fun timeoutMs(role: Role) = when (role) {
        Role.STT -> 40_000
        Role.FAST -> 25_000
        Role.POLISH -> 150_000
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    private fun k(role: Role, c: Cand) = "${role.name}|${c.key}"

    @Synchronized
    fun record(ctx: Context, role: Role, c: Cand, ms: Long) {
        val p = prefs(ctx)
        val key = k(role, c)
        val fresh = System.currentTimeMillis() - p.getLong("$key@t", 0) < FORGET_MS
        val old = if (fresh) p.getFloat(key, -1f) else -1f
        val avg = if (old < 0) ms.toFloat() else old * 0.6f + ms * 0.4f
        p.edit().putFloat(key, avg).putLong("$key@t", System.currentTimeMillis()).apply()
    }

    fun avgMs(ctx: Context, role: Role, c: Cand): Long? {
        val p = prefs(ctx)
        val key = k(role, c)
        if (System.currentTimeMillis() - p.getLong("$key@t", 0) > FORGET_MS) return null
        val v = p.getFloat(key, -1f)
        return if (v < 0) null else v.toLong()
    }

    fun slow(ctx: Context, role: Role, c: Cand) = (avgMs(ctx, role, c) ?: 0L) > limitMs(role)
}

/** 今日モデルごとに何回使ったか（画面に出す。アプリを閉じると消える） */
/**
 * 今日モデルごとに使った量（回数・送った音声の秒数）。日をまたぐと 0 に戻る。アプリを閉じても残す。
 * 無料枠の残りの目安を出すのに使う。
 */
/**
 * 無料枠の目安と、今日の残りの割合。自動のモデル選びは、残りの割合が大きいものから使う
 * （使い切ってから次へ、ではなく、どれも同じくらいの割合で減っていくように分けて使う）。
 * 登録でもらえる無料分（Deepgram・AssemblyAI）は使い切ると戻らないので、1日に使う分の目安を決めて、その中で分ける
 * （目安を超えても、ほかが全部休みのときは使う）。
 */
object Quota {
    /** 登録でもらえる無料分を、1日に使う目安（秒） */
    const val CREDIT_DAILY_SEC = 1_800.0

    /** 1日の回数の目安（null = 回数では数えない）。上限に当たったときの回数を覚えていれば、それを使う */
    fun dailyRequests(c: Cand): Int? {
        Usage.dailyCap(c.key)?.takeIf { it > 0 }?.let { return it }
        val m = c.model.lowercase()
        return when (c.provider) {
            "groq" -> 100
            "gemini" -> when {
                m.startsWith("gemma") -> 14_000
                m.contains("flash-lite") -> 500
                else -> 20
            }
            // OpenRouter の :free は、全部のモデルを合わせて1日50回
            "openrouter" -> 50
            else -> null
        }
    }

    /** 1日の音声の長さの目安（秒）。null = 長さでは数えない */
    fun dailyAudioSec(c: Cand): Double? = when (c.provider) {
        "groq" -> Usage.GROQ_WHISPER_DAILY_SEC
        "cloudflare" -> Cloudflare.DAILY_SEC
        "deepgram", "assemblyai" -> CREDIT_DAILY_SEC
        else -> null
    }

    /** 1時間ごとの音声の長さの目安（秒）。Groq の Whisper は1時間に30分まで */
    fun hourlyAudioSec(c: Cand): Double? = if (c.provider == "groq" && c.model.contains("whisper")) 1_800.0 else null

    /**
     * 1時間ごとの枠が先に効くもの：今の1時間の残りが、今日の残りより少ない（＝この1時間で使わないと、その分は消える）。
     * そうなら、ほかより先に使う
     */
    fun useThisHour(c: Cand, role: Role): Boolean {
        if (role != Role.STT) return false
        val hour = hourlyAudioSec(c) ?: return false
        val hourLeft = hour - Usage.audioLastHour(c.key)
        if (hourLeft <= 0) return false
        val dayLeftSec = minOf(
            (dailyAudioSec(c) ?: Double.MAX_VALUE) - Usage.audioSeconds(c.key),
            dailyRequests(c)?.let { (it - Usage.get(c.key)) * SEC_PER_REQUEST } ?: Double.MAX_VALUE,
        )
        return dayLeftSec > hourLeft
    }

    private const val SEC_PER_REQUEST = 15.0

    /**
     * 枠の小ささの重み。1日の枠が小さいものほど大きい（Flash 20回 ≒ 3、OpenRouter 50回 ≒ 2.5、Groq 100回 ≒ 2.2、
     * Flash-Lite 500回 ≒ 1.3、Gemma ≒ 0.5）。登録でもらえる無料分は毎日戻らないので、急いで使う理由はない（1）
     */
    fun weight(c: Cand): Double {
        if (c.provider == "deepgram" || c.provider == "assemblyai") return 1.0
        val q = dailyRequests(c)?.toDouble() ?: dailyAudioSec(c)?.let { it / SEC_PER_REQUEST } ?: return 1.0
        return (1 + 0.5 * kotlin.math.ln(1000.0 / q)).coerceIn(0.5, 3.0)
    }

    /** 並べる強さ：今日の残りの割合 × 枠の小ささの重み。使い切ったものは 0 */
    fun score(c: Cand, role: Role): Double = left(c, role) * weight(c)

    /** 今日の残りの割合（0〜1） */
    fun left(c: Cand, role: Role): Double {
        var f = 1.0
        dailyRequests(c)?.let { cap ->
            val used = if (c.provider == "openrouter") Usage.sumPrefix("openrouter:") else Usage.get(c.key)
            f = minOf(f, (cap - used).toDouble() / cap)
            // サービスが「あと何回」を教えてくれていれば、それも見る
            Usage.remainingRequests[c.key]?.let { r -> f = minOf(f, r.toDouble() / cap) }
        }
        if (role == Role.STT || c.provider in listOf("cloudflare", "deepgram", "assemblyai")) {
            dailyAudioSec(c)?.let { cap -> f = minOf(f, (cap - Usage.audioSeconds(c.key)) / cap) }
        }
        return f.coerceIn(0.0, 1.0)
    }
}

object Usage {
    private const val PREF = "usage"
    private var app: Context? = null
    private var day = ""
    private val counts = ConcurrentHashMap<String, Int>()
    private val audioSec = ConcurrentHashMap<String, Double>()

    /** サービスが教えてくれた「今日あと何回」（Groq） */
    val remainingRequests = ConcurrentHashMap<String, Int>()

    private fun today() = LocalDate.now(ZoneId.systemDefault()).toString()

    @Synchronized
    fun init(ctx: Context) {
        app = ctx.applicationContext
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        day = p.getString("day", "") ?: ""
        if (day == today()) {
            runCatching {
                val j = org.json.JSONObject(p.getString("data", "{}") ?: "{}")
                j.optJSONObject("counts")?.let { o -> o.keys().forEach { k -> counts[k] = o.getInt(k) } }
                j.optJSONObject("audio")?.let { o -> o.keys().forEach { k -> audioSec[k] = o.getDouble(k) } }
            }
        }
    }

    @Synchronized
    private fun rollDay() {
        val t = today()
        if (t != day) {
            counts.clear()
            audioSec.clear()
            remainingRequests.clear()
            day = t
        }
    }

    @Synchronized
    fun add(key: String, audioSeconds: Double = 0.0) {
        rollDay()
        counts[key] = (counts[key] ?: 0) + 1
        if (audioSeconds > 0) {
            audioSec[key] = (audioSec[key] ?: 0.0) + audioSeconds
            recentAudio.getOrPut(key) { java.util.concurrent.ConcurrentLinkedDeque() }.addLast(System.currentTimeMillis() to audioSeconds)
        }
        save()
    }

    private fun save() {
        val c = app ?: return
        val j = org.json.JSONObject()
            .put("counts", org.json.JSONObject(counts as Map<*, *>))
            .put("audio", org.json.JSONObject(audioSec as Map<*, *>))
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("day", day).putString("data", j.toString()).apply()
    }

    fun get(key: String): Int {
        rollDay()
        return counts[key] ?: 0
    }

    /** 直近1時間の音声の長さ（秒。アプリを開き直すと数え直し） */
    private val recentAudio = ConcurrentHashMap<String, java.util.concurrent.ConcurrentLinkedDeque<Pair<Long, Double>>>()

    fun audioLastHour(key: String): Double {
        val q = recentAudio[key] ?: return 0.0
        val since = System.currentTimeMillis() - 3_600_000L
        while (true) { val h = q.peekFirst() ?: break; if (h.first < since) q.pollFirst() else break }
        return q.sumOf { it.second }
    }

    /** 名前が prefix で始まるものの、今日の回数の合計（OpenRouter のように全部のモデルで1つの枠のとき） */
    fun sumPrefix(prefix: String): Int {
        rollDay()
        return counts.filterKeys { it.startsWith(prefix) }.values.sum()
    }

    fun audioSeconds(key: String): Double {
        rollDay()
        return audioSec[key] ?: 0.0
    }

    /** モデルが1日の上限に達したときの回数（＝1日の上限の目安）。日をまたいでも覚えておく */
    @Synchronized
    fun noteDailyCap(key: String) {
        val c = app ?: return
        val n = get(key)
        c.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("cap:$key", n).apply()
    }

    fun dailyCap(key: String): Int? {
        val c = app ?: return null
        val p = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return if (p.contains("cap:$key")) p.getInt("cap:$key", 0) else null
    }

    /**
     * Groq の Whisper の無料枠（2026/12/14 から、モデルごと）：1日に音声2時間・100回まで。
     * 1回は約15秒なので、実際は回数の方が先に尽きる（1日約25分）
     */
    const val GROQ_WHISPER_DAILY_SEC = 7_200.0
    const val GROQ_DAILY_REQUESTS = 100
    private const val SEC_PER_CHUNK = 15.0

    /** 今日あと何時間ぶん、Groq で文字起こしできそうか（モデルごとの合計） */
    fun cloudflareHoursLeft(): Double =
        (Cloudflare.DAILY_SEC - audioSeconds("cloudflare:${Cloudflare.WHISPER}")).coerceAtLeast(0.0) / 3600.0

    fun groqHoursLeft(models: List<String>): Double =
        models.sumOf { m ->
            val byAudio = GROQ_WHISPER_DAILY_SEC - audioSeconds("groq:$m")
            val byCount = (GROQ_DAILY_REQUESTS - get("groq:$m")) * SEC_PER_CHUNK
            minOf(byAudio, byCount).coerceAtLeast(0.0)
        } / 3600.0
}
