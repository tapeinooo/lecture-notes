package app.lecturenotes

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * まるごとの控え（1つの zip）を作る・読む。機種変更や、スマホをなくしたときのため。
 *  - 入れるもの：全部の記録（文章・音声・写真）、用語集、成員の名前、ラベル・話し手の一覧
 *  - 入れないもの：API キー・トークン（控えのファイルを人に見られても困らないように）、ゴミ箱
 */
object Archive {
    private const val INFO = "tapeinote.json"
    private const val VERSION = 1
    private val EXTRA = listOf("glossary.txt", "members.txt", "meta.json")

    class Found(val sessionDirs: List<File>, val glossary: String?, val members: List<String>, val labels: List<String>, val speakers: List<String>)

    /** files = アプリのデータの置き場所。progress = 0〜1。戻り値は入れた記録の数 */
    fun write(files: File, labels: List<String>, speakers: List<String>, now: Long, out: OutputStream, progress: (Float) -> Unit): Int {
        val dirs = File(files, "sessions").listFiles { d -> File(d, "session.json").exists() }?.sortedBy { it.name } ?: emptyList()
        val all = dirs.flatMap { d -> d.walkTopDown().filter { it.isFile && !it.name.endsWith(".tmp") }.map { it to "sessions/${d.name}/${it.relativeTo(d).invariantSeparatorsPath}" } }
        val total = all.sumOf { it.first.length() }.coerceAtLeast(1)
        ZipOutputStream(out.buffered()).use { z ->
            z.setLevel(Deflater.BEST_SPEED) // 音声はもう小さくなっているので、速さを優先
            fun put(name: String, bytes: ByteArray) { z.putNextEntry(ZipEntry(name)); z.write(bytes); z.closeEntry() }
            put(INFO, JSONObject().put("version", VERSION).put("createdAt", now).put("sessions", dirs.size).toString().toByteArray())
            put("meta.json", JSONObject().put("labels", JSONArray(labels)).put("speakers", JSONArray(speakers)).toString().toByteArray())
            for (n in listOf("glossary.txt", "members.txt")) File(files, n).takeIf { it.exists() }?.let { put(n, it.readBytes()) }
            var done = 0L
            for ((f, name) in all) {
                z.putNextEntry(ZipEntry(name))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
                done += f.length()
                progress(done.toFloat() / total)
            }
        }
        return dirs.size
    }

    /** 控えを staging（空のフォルダ）に広げて、中身を返す。たぺいノートの控えでなければ例外 */
    fun read(input: InputStream, staging: File, onFile: (Int) -> Unit = {}): Found {
        val base = staging.canonicalFile
        var known = false
        var n = 0
        ZipInputStream(input.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.isDirectory) continue
                if (e.name == INFO) {
                    val v = JSONObject(z.readBytes().toString(Charsets.UTF_8)).optInt("version")
                    require(v in 1..VERSION) { "新しい版で作った控えです。先にアプリを更新してください" }
                    known = true
                    continue
                }
                // 先頭の印がないものは、ほかの zip。広げる前にやめる
                require(known) { "たぺいノートの控えではありません" }
                if (e.name !in EXTRA && !e.name.startsWith("sessions/")) continue
                val to = File(base, e.name).canonicalFile
                // 置き場所の外に書こうとするものは受け付けない
                require(to.path.startsWith(base.path + File.separator)) { "控えの中身がおかしいです" }
                to.parentFile?.mkdirs()
                to.outputStream().use { z.copyTo(it) }
                onFile(++n)
            }
        }
        require(known) { "たぺいノートの控えではありません" }
        val meta = File(base, "meta.json").takeIf { it.exists() }?.let { JSONObject(it.readText()) }
        fun list(k: String) = meta?.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
        return Found(
            File(base, "sessions").listFiles { d -> File(d, "session.json").exists() }?.sortedBy { it.name } ?: emptyList(),
            File(base, "glossary.txt").takeIf { it.exists() }?.readText(),
            File(base, "members.txt").takeIf { it.exists() }?.readLines()?.filter { it.isNotBlank() } ?: emptyList(),
            list("labels"), list("speakers"),
        )
    }
}
