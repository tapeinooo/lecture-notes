package app.lecturenotes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.flow.MutableStateFlow

/** 直している最中の状態。before：直す前に見えていた文、prevEdited：前に自分で直してあった文（なければ null） */
class EditState(val segIndex: Int, val before: String, cursor: Int, val prevEdited: String? = null) {
    var field by mutableStateOf(TextFieldValue(before, TextRange(cursor.coerceIn(0, before.length))))

    /** 閉じる前に、念のため保存した文（null = まだ） */
    var stored: String? = null
}

/** 直した文の保存。✓ を押さずにほかの所を押したり戻ったりしても、消えないようにする */
object Edits {
    /** ✓ を押さずに閉じたので、代わりに保存した直し（「元に戻す」のため） */
    data class Kept(val sessionId: String, val segIndex: Int, val previous: String?, val saved: String?)

    val kept = MutableStateFlow<Kept?>(null)

    /** いま入力欄にある文を保存する。直す前と違っていれば true */
    fun store(id: String, e: EditState): Boolean {
        val text = e.field.text
        if (text != (e.stored ?: e.before)) {
            e.stored = text
            Repo.updateSegment(id, e.segIndex) { it.copy(edited = if (text == e.before) e.prevEdited else Scripture.normalizeRefs(text)) }
        }
        return text != e.before
    }

    /** ✓ を押さずに閉じるとき：保存して、「元に戻す」を出せるようにする。保存したら true */
    fun keep(id: String, e: EditState): Boolean {
        if (Repo.get(id) == null || !store(id, e)) return false
        kept.value = Kept(id, e.segIndex, e.prevEdited, Repo.get(id)?.segments?.firstOrNull { it.index == e.segIndex }?.edited)
        Processor.wake()
        return true
    }

    /** ✕ を押したとき：直す前に戻す（途中で保存していても） */
    fun cancel(id: String, e: EditState) {
        if (e.stored != null && e.stored != e.before) Repo.updateSegment(id, e.segIndex) { it.copy(edited = e.prevEdited) }
    }

    /** 「元に戻す」：そのあとまた直していたら、何もしない */
    fun undo() {
        val k = kept.value ?: return
        kept.value = null
        Repo.updateSegment(k.sessionId, k.segIndex) { if (it.edited == k.saved) it.copy(edited = k.previous) else it }
        Processor.wake()
    }
}
