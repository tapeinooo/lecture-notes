package app.lecturenotes

import java.time.Instant
import java.time.ZoneId

/** 集会の流れに合わせた枠と、「次の話へ」の行き先 */
object Meetings {
    private const val MEETING = "集会"

    data class Slot(val title: String, val startedAt: Long, val labels: List<String>, val titleAuto: Boolean, val on: Boolean = true)

    /** off = 始まりからの分。auto = 題は仮のもので、文字起こしと要約から自動で付ける */
    private class Part(val off: Int, val title: String, val mode: String?, val auto: Boolean, val on: Boolean = true)

    private val MIDWEEK = listOf(
        Part(6, "宝（話）", null, true),
        Part(17, "宝石", Members.LABEL, false),
        Part(27, "聖書朗読", null, false, on = false),
        Part(31, "会話1", Talk.LABEL, true),
        Part(35, "会話2", Talk.LABEL, true),
        Part(40, "会話3", Talk.LABEL, true),
        Part(51, "クリスチャンとして生活する", Members.LABEL, true),
        Part(67, "会衆の聖書研究", Members.LABEL, true),
    )

    /** 週日の集会の枠。dayStart = その日の0時、startMinute = 集会の始まり（0時からの分。19:00 なら 1140） */
    fun midweek(dayStart: Long, startMinute: Int): List<Slot> = MIDWEEK.map { p ->
        Slot(p.title, dayStart + (startMinute + p.off) * 60_000L, listOfNotNull(MEETING, p.mode), p.auto, p.on)
    }

    private fun day(ms: Long, zone: ZoneId) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    /** 「次の話へ」の行き先：同じ日の、いまの話より後ろの、まだ録音していない枠のうち最初のもの。なければ null */
    fun next(sessions: List<Session>, cur: Session, zone: ZoneId = ZoneId.systemDefault()): Session? = sessions
        .filter { it.id != cur.id && it.segments.isEmpty() && !it.completed && !it.recording }
        .filter { it.startedAt > cur.startedAt && day(it.startedAt, zone) == day(cur.startedAt, zone) }
        .minByOrNull { it.startedAt }

    /** 枠がないときに、次の話へ引き継ぐラベル（討議・会話は話ごとに違うので引き継がない） */
    fun carriedLabels(labels: List<String>): List<String> = labels - setOf(Members.LABEL, Talk.LABEL)
}
