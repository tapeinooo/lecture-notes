package app.lecturenotes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val HEART = Color(0xFFE0567A)

/** 一覧の絞り込み（0 = まだ伝えていない ♥、1 = ♥ 全部、2 = みんな）と、開いている人。記録を見て戻ったときのために覚えておく */
private var praiseView by mutableStateOf(0)
private var openPeople by mutableStateOf(setOf<String>())

/** 記録ごとに取り出した結果。変わっていない記録は、もう一度取り出さない */
private val itemCache = HashMap<String, Triple<Session, List<String>, List<Praise.Item>>>()

private fun itemsOf(s: Session, members: List<String>): List<Praise.Item> = synchronized(itemCache) {
    itemCache[s.id]?.takeIf { it.first === s && it.second == members }?.third
        ?: Praise.items(s, members).also { itemCache[s.id] = Triple(s, members, it) }
}

/** ほめたい人のまとめ：♥ を付けた人と言葉を、人ごとに見る。伝えたら ✓ */
@Composable
fun PraiseScreen(onBack: () -> Unit, onOpen: (String, String) -> Unit) {
    val context = LocalContext.current
    val sessions by Repo.sessions.collectAsState()
    val members = remember { Members.load(context) }
    val all by produceState<List<Pair<Session, Praise.Item>>?>(null, sessions) {
        value = withContext(Dispatchers.Default) { sessions.flatMap { s -> itemsOf(s, members).map { s to it } } }
    }
    val items = all
    val todo = items?.count { (_, i) -> i.note != null && i.note.toldAt == 0L } ?: 0
    Column(Modifier.fillMaxSize()) {
        Header("ほめたい人", onBack)
        Row(Modifier.padding(horizontal = 16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("♥ まだ伝えていない" + if (todo > 0) " $todo" else "", "♥ 全部", "みんな").forEachIndexed { n, label ->
                FilterChip(selected = praiseView == n, onClick = { praiseView = n }, label = { Text(label) })
            }
        }
        if (items == null) {
            Text("集めています…", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(16.dp))
            return
        }
        val people = remember(items, praiseView) {
            Praise.byPerson(items.filter { (_, i) -> praiseView == 2 || (i.note != null && (praiseView == 1 || i.note.toldAt == 0L)) })
        }
        if (people.isEmpty()) {
            Text(
                when (praiseView) {
                    0 -> "まだ伝えていない人はいません。\n「みんな」や、記録の中の「ほめたい人」で ♡ を押すと、ここに集まります。"
                    1 -> "まだ ♥ を付けていません。\n「みんな」や、記録の中の「ほめたい人」で ♡ を押してください。"
                    else -> "会話・討議の記録や、話し手を入れた記録があると、ここに並びます。"
                },
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(16.dp),
            )
            return
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            people.forEach { (who, list) ->
                // ♥ の一覧は初めから開き、「みんな」は人数が多いので名前だけ
                val open = praiseView != 2 || who in openPeople
                item(key = "p:$who") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                            .then(if (praiseView == 2) Modifier.clickable { openPeople = if (open) openPeople - who else openPeople + who } else Modifier)
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            who.ifEmpty { "名前がまだの人" } + (list.firstOrNull { it.second.part.title.isNotEmpty() }?.second?.part?.title ?: ""),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                        )
                        val hearts = list.count { it.second.note != null }
                        if (praiseView == 2 && hearts > 0) Text("♥$hearts　", color = HEART, style = MaterialTheme.typography.labelMedium)
                        if (praiseView == 2) {
                            Text(
                                Praise.Kind.entries.mapNotNull { k -> list.count { it.second.part.kind == k }.takeIf { it > 0 }?.let { "${k.label}$it" } }.joinToString("・") + if (open) " ▾" else " ▸",
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
                if (open) list.forEach { (s, i) ->
                    item(key = "i:${s.id}/${i.part.key}/${i.note?.at}") {
                        PraiseItem(s, i, members, where = fmtDay(s.startedAt) + "　" + s.shownTitle) { onOpen(s.id, if (i.part.segIndex != null) i.part.text.take(14) else "") }
                    }
                }
            }
            item(key = "end") { Spacer(Modifier.height(40.dp)) }
        }
    }
}

/** 記録の画面の、要約の下に出すまとめ。初めはたたんでおく */
@Composable
fun PraiseCard(s: Session, items: List<Praise.Item>, open: Boolean, onToggle: () -> Unit, onJump: (Praise.Part) -> Unit) {
    if (items.isEmpty()) return
    val context = LocalContext.current
    val members = remember { Members.load(context) }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .background(HEART.copy(alpha = 0.08f), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("ほめたい人", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            val hearts = items.count { it.note != null }
            if (hearts > 0) Text("♥$hearts　", color = HEART, style = MaterialTheme.typography.labelMedium)
            Text("${items.size}件" + if (open) " ▾" else " ▸", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
        }
        if (!open) return
        if (s.completed && s.praiseHints == null && Praise.toAsk(items.map { it.part }).isNotEmpty()) {
            Text("良かった点は、要約のあとに AI が考えて足します", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
        items.forEach { i -> PraiseItem(s, i, members, where = null) { onJump(i.part) } }
    }
}

/** 1つ分：♥・名前・良かった点・言葉。♥ を付けると、自分のひと言と「伝えた」が出る */
@Composable
private fun PraiseItem(s: Session, i: Praise.Item, members: List<String>, where: String?, onOpen: () -> Unit) {
    val p = i.part
    val n = i.note
    val cs = MaterialTheme.colorScheme
    var whole by remember(s.id, p.key) { mutableStateOf(false) }
    var memo by remember(s.id, p.key) { mutableStateOf<String?>(null) }
    var naming by remember(s.id, p.key) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        IconBtn(if (n != null) Icons.Default.Favorite else Icons.Default.FavoriteBorder, if (n != null) "♥ を外す" else "♥ を付ける", tint = if (n != null) HEART else cs.outline) {
            Praise.toggle(s.id, i)
        }
        Column(Modifier.weight(1f).padding(top = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (where == null) {
                    Text(
                        p.name.ifEmpty { if (p.called == Praise.UNKNOWN) "名前がまだの人" else p.called },
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f, fill = false).clickable { naming = !naming },
                    )
                    Spacer(Modifier.padding(horizontal = 4.dp))
                }
                Text(p.kind.label, style = MaterialTheme.typography.labelSmall, color = cs.outline)
                if (where != null) {
                    Text(
                        "　$where ›", style = MaterialTheme.typography.labelSmall, color = cs.primary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpen).padding(vertical = 4.dp),
                    )
                } else if (p.segIndex != null) {
                    Text("　文へ ›", style = MaterialTheme.typography.labelSmall, color = cs.primary, modifier = Modifier.clickable(onClick = onOpen).padding(vertical = 4.dp))
                }
            }
            // 名前がまだ、または同じ姓の人が2人以上いるとき：だれかを選ぶ
            val cands = remember(p, members) { Praise.candidates(p.called, members) }
            val unsure = p.who.isEmpty() || cands.size > 1
            if (naming || (unsure && (n != null || cands.size > 1))) {
                NamePicker(p, cands, members, naming, onNaming = { naming = it }) { Praise.setName(s.id, p, it); naming = false }
            }
            // 実演：話し手の欄の名前が、文の中の Ａ・Ｂ のどちらか
            if (p.kind == Praise.Kind.DEMO && p.segIndex == null) {
                val letters = remember(s) { Praise.openLetters(s) }
                if (letters.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("この人の声は？", style = MaterialTheme.typography.labelSmall, color = cs.outline)
                    letters.forEach { l -> AssistChip(onClick = { Praise.assign(s, p, l) }, label = { Text(l) }) }
                }
            }
            i.hint?.let { Text("👍 $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp)) }
            if (p.text.isNotEmpty()) {
                Text(
                    p.text, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                    maxLines = if (whole) Int.MAX_VALUE else if (i.hint != null) 2 else 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().clickable { whole = !whole }.padding(vertical = 2.dp),
                )
            }
            if (n == null) return@Column
            val m = memo
            if (m != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = m, onValueChange = { memo = it }, placeholder = { Text("伝えたいこと・感じたこと") },
                        textStyle = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 4.dp),
                    )
                    IconBtn(Icons.Default.Close, "やめる") { memo = null }
                    OkBtn { Praise.change(s.id, n) { it.copy(memo = m.trim()) }; memo = null }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        n.memo.ifEmpty { "＋ ひと言" }, style = MaterialTheme.typography.bodyMedium,
                        color = if (n.memo.isEmpty()) cs.primary else HEART,
                        modifier = Modifier.weight(1f).clickable { memo = n.memo }.padding(vertical = 8.dp),
                    )
                    FilterChip(
                        selected = n.toldAt > 0,
                        onClick = { Praise.change(s.id, n) { it.copy(toldAt = if (it.toldAt > 0) 0 else System.currentTimeMillis()) } },
                        label = { Text(if (n.toldAt > 0) "✓ 伝えた " + fmtDay(n.toldAt).drop(5) else "伝えた") },
                    )
                }
            }
        }
    }
}

/** 名前の候補：前に使った名前と、打った文字を含む成員 */
fun suggestNames(typed: String, members: List<String>): List<String> =
    (Meta.suggest(typed, 6) + if (typed.isBlank()) emptyList() else members.filter { it.contains(typed.trim()) && it != typed.trim() }.take(8)).distinct()

@Composable
private fun NamePicker(p: Praise.Part, cands: List<String>, members: List<String>, typing: Boolean, onNaming: (Boolean) -> Unit, onPick: (String) -> Unit) {
    var name by remember(p) { mutableStateOf("") }
    val title = Praise.splitTitle(p.called).second
    Column {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("だれ？", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            cands.take(6).forEach { c -> AssistChip(onClick = { onPick(c + title) }, label = { Text(c) }) }
            if (typing) suggestNames(name, members).filter { it !in cands && it != p.called }.forEach { c -> AssistChip(onClick = { onPick(c) }, label = { Text(c) }) }
            else TextButton(onClick = { onNaming(true) }) { Text("名前を入れる") }
        }
        if (typing) Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true, placeholder = { Text("名前") },
                modifier = Modifier.weight(1f).padding(end = 4.dp),
            )
            IconBtn(Icons.Default.Close, "やめる") { onNaming(false) }
            OkBtn(enabled = name.isNotBlank()) { onPick(name) }
        }
    }
}
