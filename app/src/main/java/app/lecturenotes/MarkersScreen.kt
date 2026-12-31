package app.lecturenotes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 一覧から記録を見て戻ったときのために、絞り込みと見ていた所を覚えておく */
private var markColor by mutableStateOf<Char?>(null)
private var markIndex = 0
private var markOffset = 0

/** 全部の記録のマーカー。押すと、その記録のその文へ飛ぶ（onOpen：記録の id と、その記録の何番目のマーカーか） */
@Composable
fun MarkersScreen(onBack: () -> Unit, onOpen: (String, Int) -> Unit) {
    val sessions by Repo.sessions.collectAsState()
    val all by produceState<List<Pair<Session, List<MarkList.Item>>>?>(null, sessions) {
        value = withContext(Dispatchers.Default) { sessions.filter(MarkList::has).map { it to MarkList.of(it) }.filter { it.second.isNotEmpty() } }
    }
    Column(Modifier.fillMaxSize()) {
        Header("マーカー", onBack)
        // 色で絞り込む
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 16.dp)) {
            FilterChip(selected = markColor == null, onClick = { markColor = null }, label = { Text("すべて") })
            Marker.COLORS.forEach { c -> ColorDot(c, selected = markColor == c) { markColor = if (markColor == c) null else c } }
        }
        val list = all
        if (list == null) {
            Text("集めています…", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(16.dp))
            return
        }
        val shown = list.map { (s, items) -> s to items.withIndex().filter { markColor == null || it.value.color == markColor } }.filter { it.second.isNotEmpty() }
        if (shown.isEmpty()) {
            Text(
                if (markColor == null) "まだマーカーがありません。\n記録の文を横になぞると、マーカーを引けます。" else "この色のマーカーはありません",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(16.dp),
            )
            return
        }
        val state = rememberLazyListState(markIndex, markOffset)
        DisposableEffect(Unit) {
            onDispose { markIndex = state.firstVisibleItemIndex; markOffset = state.firstVisibleItemScrollOffset }
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), state = state) {
            shown.forEach { (s, items) ->
                item(key = "s:${s.id}") {
                    Column(Modifier.fillMaxWidth().clickable { onOpen(s.id, -1) }.padding(top = 14.dp, bottom = 4.dp)) {
                        Text(s.shownTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(fmtDay(s.startedAt), s.speaker.ifBlank { null }).joinToString("・"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
                itemsIndexed(items, key = { _, it -> "m:${s.id}/${it.index}" }) { _, it -> MarkRow(it.value) { onOpen(s.id, it.index) } }
            }
            item(key = "end") { Spacer(Modifier.height(40.dp)) }
        }
    }
}

/** 記録の画面の上に重ねる、この記録だけの一覧。押すとその文へ飛ぶ */
@Composable
fun MarkerPanel(items: List<MarkList.Item>, onClose: () -> Unit, onPick: (MarkList.Item) -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp)) {
                Text("マーカー（${items.size}）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconBtn(Icons.Default.Close, "一覧を閉じる") { onClose() }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                itemsIndexed(items) { _, it -> MarkRow(it) { onPick(it) } }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

/** 1つのマーカー：左に色の帯、引いた文、記録の中の時刻 */
@Composable
private fun MarkRow(m: MarkList.Item, onClick: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).height(IntrinsicSize.Min).clickable(onClick = onClick).padding(vertical = 8.dp)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(markerDot(m.color), RoundedCornerShape(3.dp)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(m.text, style = MaterialTheme.typography.bodyLarge, maxLines = 5, overflow = TextOverflow.Ellipsis)
                Text(
                    fmtClock(m.timeMs) + if (m.lost) "・整形で文が変わった所" else "",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
}
