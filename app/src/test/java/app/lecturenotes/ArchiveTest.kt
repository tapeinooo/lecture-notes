package app.lecturenotes

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun put(root: File, path: String, bytes: ByteArray) = File(root, path).apply { parentFile!!.mkdirs() }.writeBytes(bytes)

    @Test fun 書き出して戻すと同じ中身になる() {
        val files = tmp.newFolder("files")
        val audio = ByteArray(200_000) { (it * 31).toByte() }
        put(files, "sessions/20260101-100000/session.json", "{\"id\":\"20260101-100000\"}".toByteArray())
        put(files, "sessions/20260101-100000/audio/chunk_00001.m4a", audio)
        put(files, "sessions/20260101-100000/photos/p_000000100_1.jpg", byteArrayOf(1, 2, 3))
        put(files, "sessions/20260101-100000/session.json.tmp", byteArrayOf(9))
        put(files, "sessions/こわれた/audio/x.m4a", byteArrayOf(9)) // session.json がない
        put(files, "trash/20250101-100000/session.json", byteArrayOf(9))
        put(files, "glossary.txt", "聖霊→聖なる力".toByteArray())
        put(files, "members.txt", "山本太郎\n".toByteArray())
        val out = ByteArrayOutputStream()
        var last = 0f
        assertEquals(1, Archive.write(files, listOf("集会", "討議"), listOf("山本B"), 5L, out) { last = it })
        assertEquals(1f, last, 0.001f)

        val dir = tmp.newFolder("staging")
        val f = Archive.read(out.toByteArray().inputStream(), dir)
        assertEquals(listOf("20260101-100000"), f.sessionDirs.map { it.name })
        assertArrayEquals(audio, File(f.sessionDirs[0], "audio/chunk_00001.m4a").readBytes())
        assertArrayEquals(byteArrayOf(1, 2, 3), File(f.sessionDirs[0], "photos/p_000000100_1.jpg").readBytes())
        assertFalse(File(f.sessionDirs[0], "session.json.tmp").exists())
        assertFalse(File(dir, "trash").exists())
        assertEquals("聖霊→聖なる力", f.glossary)
        assertEquals(listOf("山本太郎"), f.members)
        assertEquals(listOf("集会", "討議"), f.labels)
        assertEquals(listOf("山本B"), f.speakers)
    }

    private fun zip(vararg e: Pair<String, String>) = ByteArrayOutputStream().also { o ->
        ZipOutputStream(o).use { z -> e.forEach { (n, t) -> z.putNextEntry(ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() } }
    }.toByteArray().inputStream()

    @Test fun ほかの_zip_は受け付けない() {
        val dir = tmp.newFolder("a")
        assertThrows(IllegalArgumentException::class.java) { Archive.read(zip("sessions/x/session.json" to "{}"), dir) }
        assertEquals(0, dir.listFiles()!!.size)
    }

    @Test fun 置き場所の外には書かない() {
        val dir = tmp.newFolder("b")
        assertThrows(IllegalArgumentException::class.java) {
            Archive.read(zip("tapeinote.json" to "{\"version\":1}", "sessions/../../evil.txt" to "x"), dir)
        }
        assertFalse(File(dir.parentFile, "evil.txt").exists())
    }
}
