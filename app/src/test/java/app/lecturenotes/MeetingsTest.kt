package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MeetingsTest {
    private val zone = ZoneId.of("Asia/Tokyo")
    private val day = LocalDate.of(2026, 12, 31).atStartOfDay(zone).toInstant().toEpochMilli()
    private fun at(min: Int, id: String, recorded: Boolean = false) = TestData.session(null, *(if (recorded) arrayOf("あ") else emptyArray())).copy(id = id, startedAt = day + min * 60_000L)

    @Test fun 週日の集会の枠() {
        val s = Meetings.midweek(day, 19 * 60)
        assertEquals(day + (19 * 60 + 6) * 60_000L, s.first().startedAt)
        assertEquals(listOf("集会", "討議"), s.first { it.title == "宝石" }.labels)
        assertEquals(3, s.count { "会話" in it.labels })
        assertEquals(s.map { it.startedAt }.sorted(), s.map { it.startedAt })
    }

    @Test fun 次の枠は同じ日のまだ録音していない最初のもの() {
        val cur = at(1146, "a", true)
        val all = listOf(at(1200, "late"), cur, at(1157, "done", true), at(1171, "next"), at(1140, "before"), at(1146 + 1440, "tomorrow"))
        assertEquals("next", Meetings.next(all, cur, zone)?.id)
        assertNull(Meetings.next(listOf(cur, at(1146 + 1440, "tomorrow")), cur, zone))
    }

    @Test fun 引き継ぐラベル() = assertEquals(listOf("集会"), Meetings.carriedLabels(listOf("集会", "会話", "討議")))
}
