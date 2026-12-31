package app.lecturenotes

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkerTest {
    private fun s(a: Int, b: Int, c: Char = 'g') = Marker.Span(a, b, c)

    @Test fun 続いているマーカーはどこを押しても全部選ぶ() {
        val spans = listOf(s(0, 10), s(10, 25), s(26, 40))
        for (i in spans.indices) assertEquals(listOf(0, 1, 2), Marker.joined(spans, i) { it == 25 })
    }

    @Test fun 間に文があるマーカーは選ばない() =
        assertEquals(listOf(0), Marker.joined(listOf(s(0, 10), s(12, 20)), 0) { false })

    @Test fun 違う色のマーカーは選ばない() =
        assertEquals(listOf(0), Marker.joined(listOf(s(0, 10), s(10, 20, 'r')), 0) { true })

    @Test fun 重ねて引いたマーカーはまとめて選ぶ() =
        assertEquals(listOf(0, 1), Marker.joined(listOf(s(0, 10), s(5, 20)), 1) { false })
}
