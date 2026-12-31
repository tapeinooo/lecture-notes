@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.lecturenotes

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Tab
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.animateFloat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val save by Power.save.collectAsState()
            val dim by Power.dim.collectAsState()
            // アプリの中だけ画面を暗く
            LaunchedEffect(dim) {
                val lp = window.attributes
                lp.screenBrightness = if (dim) 0.15f else android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
            }
            val scheme = when {
                save -> BLACK_SCHEME
                isSystemInDarkTheme() -> darkColorScheme()
                else -> lightColorScheme()
            }
            MaterialTheme(colorScheme = scheme) {
                Surface(Modifier.fillMaxSize()) { AppRoot() }
            }
        }
    }
}

/** 省電力モードの色：背景を真っ黒に（黒いところは電気を使わない画面が多い）、文字は少し抑えた明るさ */
private val BLACK_SCHEME = darkColorScheme(
    background = androidx.compose.ui.graphics.Color.Black,
    surface = androidx.compose.ui.graphics.Color.Black,
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF161616),
    onSurface = androidx.compose.ui.graphics.Color(0xFFC8C8C8),
    onBackground = androidx.compose.ui.graphics.Color(0xFFC8C8C8),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFA0A0A0),
    outline = androidx.compose.ui.graphics.Color(0xFF7A7A7A),
    outlineVariant = androidx.compose.ui.graphics.Color(0xFF2A2A2A),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF1E1A2A),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF1F1A12),
)

sealed interface Screen {
    data object Home : Screen
    /** openInfo = 情報欄を開いた状態で表示する（新しく録音したとき） */
    data class Detail(val id: String, val openInfo: Boolean = false, val query: String = "", val back: Screen = Home,
        /** 開いたら飛ぶ所：探した言葉の何番目か・マーカーの何番目か（-1 = 飛ばない） */
        val hit: Int = 0, val mark: Int = -1) : Screen
    /** 設定。back は戻る先（録音中の画面から開いたら、そこへ戻る） */
    data class Config(val back: Screen) : Screen
    data class GlossaryEdit(val back: Config) : Screen
    /** 予定から枠を作る */
    data object Plan : Screen
    /** 音のテスト */
    data class SoundTestS(val back: Screen = Home) : Screen
    /** はじめての人の案内 */
    data class SetupS(val back: Screen = Home) : Screen
    /** ゴミ箱 */
    data object Trash : Screen
    /** ほめたい人のまとめ */
    data object PraiseS : Screen
    /** マーカーのまとめ */
    data object MarkersS : Screen
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    var screen by remember { mutableStateOf<Screen>(Live.state.value.sessionId?.let { Screen.Detail(it) } ?: Screen.Home) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    LaunchedEffect(Unit) {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (perms.isNotEmpty()) permLauncher.launch(perms.toTypedArray())
        withContext(Dispatchers.IO) { Updater.check() }
    }

    BackHandler(enabled = screen != Screen.Home) {
        screen = when (val s = screen) {
            is Screen.GlossaryEdit -> s.back
            is Screen.Config -> s.back
            is Screen.Detail -> s.back
            is Screen.SoundTestS -> s.back
            is Screen.SetupS -> s.back
            else -> Screen.Home
        }
    }

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        when (val s = screen) {
            Screen.Home -> HomeScreen(
                onOpen = { id, info, q -> screen = Screen.Detail(id, info, q) },
                onSettings = { screen = Screen.Config(Screen.Home) },
                onPlan = { screen = Screen.Plan },
                onSoundTest = { screen = Screen.SoundTestS() },
                onSetup = { screen = Screen.SetupS() },
                onMarkers = { screen = Screen.MarkersS },
                onHit = { id, q, n -> screen = Screen.Detail(id, query = q, hit = n) },
                onTrash = { screen = Screen.Trash },
                onPraise = { screen = Screen.PraiseS },
            )
            Screen.PraiseS -> PraiseScreen(onBack = { screen = Screen.Home }, onOpen = { id, q -> screen = Screen.Detail(id, query = q, back = Screen.PraiseS) })
            Screen.MarkersS -> MarkersScreen(onBack = { screen = Screen.Home }, onOpen = { id, n -> screen = Screen.Detail(id, back = Screen.MarkersS, mark = n) })
            Screen.Trash -> TrashScreen(onBack = { screen = Screen.Home })
            Screen.Plan -> PlanScreen(onBack = { screen = Screen.Home })
            is Screen.SoundTestS -> SoundTestScreen(onBack = { screen = s.back })
            is Screen.SetupS -> SetupScreen(onBack = { screen = s.back }, onTry = { screen = Screen.SoundTestS(s) }, onFinish = { screen = Screen.Home })
            // 「次の話へ」で別の記録に移ったとき、前の記録の画面の状態を持ち越さない
            is Screen.Detail -> androidx.compose.runtime.key(s.id) {
                DetailScreen(
                    s.id, s.openInfo, s.query,
                    onBack = { screen = s.back },
                    onSettings = { screen = Screen.Config(s.copy(openInfo = false)) },
                    onNext = { next -> screen = Screen.Detail(next, openInfo = true) },
                    initialHit = s.hit, initialMark = s.mark,
                )
            }
            is Screen.Config -> SettingsScreen(onBack = { screen = s.back }, onGlossary = { screen = Screen.GlossaryEdit(s) }, onSetup = { screen = Screen.SetupS(s) })
            is Screen.GlossaryEdit -> GlossaryScreen(onBack = { screen = s.back })
        }
    }
}

/**
 * スマホの文字を大きくしていても、狭い所の文字だけは max 倍までにする（切れたり、ボタンが潰れたりしないように）。
 * 記録の文章には使わない。
 */
@Composable
fun androidx.compose.ui.text.TextStyle.capped(max: Float): androidx.compose.ui.text.TextStyle {
    val k = LocalDensity.current.fontScale
    return if (k <= max) this else copy(fontSize = fontSize * (max / k), lineHeight = lineHeight * (max / k))
}

@Composable
fun Header(
    title: String, onBack: (() -> Unit)?,
    onTitleClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る") }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge.capped(1.3f),
            modifier = Modifier.weight(1f)
                .let { if (onTitleClick != null) it.clickable(onClick = onTitleClick) else it }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        actions()
    }
}

// ---------------- 一覧 ----------------

/** 記録を見て一覧に戻ったときのために、探していた言葉と見ていた所を覚えておく */
object HomeKeep {
    var query by mutableStateOf("")
    var searching by mutableStateOf(false)
    var found: Search.Result? = null
    var index = 0
    var offset = 0

    fun reset() { query = ""; searching = false; found = null; index = 0; offset = 0 }
}

@Composable
fun HomeScreen(onOpen: (String, Boolean, String) -> Unit, onSettings: () -> Unit, onPlan: () -> Unit, onSoundTest: () -> Unit, onTrash: () -> Unit = {}, onPraise: () -> Unit = {}, onSetup: () -> Unit = {},
    onMarkers: () -> Unit = {}, onHit: (String, String, Int) -> Unit = { id, q, _ -> onOpen(id, false, q) }) {
    val trash by Repo.trash.collectAsState()
    val context = LocalContext.current
    val sessions by Repo.sessions.collectAsState()
    val live by Live.state.collectAsState()
    val labels by Meta.labels.collectAsState()
    var filter by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<String?>(null) }
    var confirmPlay by remember { mutableStateOf<String?>(null) }
    val play by Player.state.collectAsState()
    var homeQuery by HomeKeep::query
    // 探す欄はふだん隠し、右上の虫眼鏡で出す
    var homeSearch by HomeKeep::searching
    // 押して開いたときだけキーボードを出す（記録を見て戻ったときは出さない）
    var focusSearch by remember { mutableStateOf(false) }
    // 文の中は長いので、裏で探す。打っている間は、前の結果を出しておく
    val found by androidx.compose.runtime.produceState(HomeKeep.found, sessions, homeQuery) {
        if (homeQuery.isBlank()) value = null
        else {
            if (value?.query != homeQuery) delay(150)
            value = withContext(Dispatchers.Default) { Search.all(sessions, homeQuery) }
        }
        HomeKeep.found = value
    }
    val listState = rememberLazyListState(HomeKeep.index, HomeKeep.offset)
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { HomeKeep.index = listState.firstVisibleItemIndex; HomeKeep.offset = listState.firstVisibleItemScrollOffset }
    }
    val homeScope = rememberCoroutineScope()
    // ラベルの並び替え
    var sorting by remember { mutableStateOf(false) }
    /** 開いている日（最初は今日だけ開く） */
    // 開いている日は覚えておく（初めてのときは今日だけ開く）
    val homeSt = remember { Settings(context) }
    var openDays by remember { mutableStateOf(homeSt.openDays ?: setOf(fmtDay(System.currentTimeMillis()))) }
    val shown = sessions.filter { s ->
        (filter == null || filter in s.labels) && (homeQuery.isBlank() || found?.bySession?.containsKey(s.id) == true)
    }
    // 画面に並んでいる順（続けて再生するときの「次」）
    val ordered = shown.groupBy { fmtDay(it.startedAt) }.values.flatMap { l -> l.sortedBy { it.startedAt } }

    Column(Modifier.fillMaxSize()) {
        Header("たぺいノート", null) {
            IconBtn(Icons.Default.Search, "探す") {
                homeSearch = !homeSearch
                focusSearch = homeSearch
                if (!homeSearch) homeQuery = ""
            }
            IconBtn(Icons.Default.Favorite, "ほめたい人") { onPraise() }
            EmojiBtn("🎤", "音のテスト") { onSoundTest() }
            IconBtn(Icons.Default.SettingsIcon, "設定") { onSettings() }
        }
        NoticeBar()
        KeptEditBar(null)
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text("版 ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall)
            CrashBanner()
            UpdateBanner()
            // はじめての人の案内（キーが入っている人・終えた人・閉じた人には出さない）
            var setupOpen by remember { mutableStateOf(!homeSt.setupDone) }
            if (setupOpen && live.sessionId == null && !homeSearch) SetupCard(homeSt, onOpen = onSetup) { homeSt.setupDone = true; setupOpen = false }
            Spacer(Modifier.height(8.dp))
            // 録音中は、同じ場所を「録音中の画面へ戻る」にする（1回押しただけで、いまの録音が止まらないように）
            val recId = live.sessionId?.takeIf { r -> sessions.any { it.id == r } }
            if (recId != null) Button(
                onClick = { onOpen(recId, false, "") },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                RecDot(blink = true, size = 14.dp)
                Spacer(Modifier.width(8.dp))
                Text("録音中の画面へ戻る", style = MaterialTheme.typography.titleMedium)
            } else Button(
                onClick = {
                    // すぐ録音を始める（名前・話し手・ラベルは録音しながら入れられる）
                    // タイトルは空のまま始め、文字起こしの出だしを自動で入れる
                    val s = Repo.create("")
                    RecorderService.start(context, s.id)
                    onOpen(s.id, true, "")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                RecDot(size = 14.dp)
                Spacer(Modifier.width(8.dp))
                Text("新しく録音する", style = MaterialTheme.typography.titleMedium)
            }
            // 探す（タイトル・話し手・ラベル・文章）。虫眼鏡を押したときだけ出す
            if (homeSearch) {
                val searchFocus = remember { FocusRequester() }
                LaunchedEffect(Unit) { if (focusSearch) runCatching { searchFocus.requestFocus() } }
                OutlinedTextField(
                    value = homeQuery, onValueChange = { homeQuery = it; homeScope.launch { listState.scrollToItem(0) } },
                    placeholder = { Text("探す（タイトル・話し手・文章）") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = { IconBtn(Icons.Default.Close, "閉じる") { homeQuery = ""; homeSearch = false } },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(searchFocus),
                )
            }
            // 探している間は、結果が見えるように出さない
            if (!homeSearch) FlowRow {
                TextButton(onClick = onPlan) { Text("📅 予定から枠を作る") }
                if (remember(sessions) { sessions.any(MarkList::has) }) TextButton(onClick = onMarkers) { Text("🖍 マーカー") }
            }
            // ラベルで絞り込む（1行。「すべて」は固定で、ほかは横にスクロール。右端で並び替え）
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("すべて") })
                Spacer(Modifier.width(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                ) {
                    labels.forEach { l ->
                        FilterChip(selected = filter == l, onClick = { filter = if (filter == l) null else l }, label = { Text(l) })
                    }
                }
                EmojiBtn("⇅", "ラベルの並び替え") { sorting = !sorting }
            }
            if (sorting) {
                // その場で並び替える（上へ・下へ）
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    labels.forEachIndexed { i, l ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(l, modifier = Modifier.weight(1f))
                            IconBtn(Icons.Default.KeyboardArrowUp, "前へ", enabled = i > 0) { Meta.moveLabel(l, -1) }
                            IconBtn(Icons.Default.KeyboardArrowDown, "後ろへ", enabled = i < labels.size - 1) { Meta.moveLabel(l, 1) }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OkBtn(enabled = true, desc = "並び替えを終える") { sorting = false }
                    }
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = listState) {
            val groups = shown.groupBy { fmtDay(it.startedAt) }
            groups.forEach { (day, list) ->
                // 探しているとき・録音中の日は開いておく
                val open = day in openDays || homeQuery.isNotBlank() || list.any { it.id == live.sessionId }
                item(key = "day-$day") {
                    DayHeader(day, list.size, open, recording = list.any { it.id == live.sessionId }) {
                        openDays = if (day in openDays) openDays - day else openDays + day
                        homeSt.openDays = openDays
                    }
                }
                // 日の中は時刻の早い順（日の並びは新しい日が上のまま）
                if (open) list.sortedBy { it.startedAt }.forEach { s ->
                item(key = s.id) {
                val recording = live.sessionId == s.id
                val hit = if (homeQuery.isBlank()) null else found?.bySession?.get(s.id)
                Card(
                    // 題や話し手だけに合ったときは、ふつうに開く
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onOpen(s.id, false, if (hit != null && hit.count > 0) homeQuery.trim() else "") },
                ) {
                    Column(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    s.shownTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                if (recording) {
                                    RecDot(blink = true, size = 10.dp)
                                    Spacer(Modifier.width(4.dp))
                                }
                                // 完了した話（要約ができていれば 📝 も）
                                if (s.completed) {
                                    Text(
                                        "✓ 完了" + if (s.summary != null) " 📝" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    listOfNotNull(
                                        fmtTime(s.startedAt),
                                        fmtClock(s.durationMs),
                                        s.speaker.ifBlank { null },
                                        if (recording) "録音中" else null,
                                        if (play.sessionId == s.id) (if (play.playing) "▶ " else "⏸ ") + fmtClock(play.posMs) else null,
                                        if (Backup.upToDate(context, s)) "☁" else null,
                                    ).joinToString("・"),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                }
                                if (s.labels.isNotEmpty()) {
                                    Text(
                                        s.labels.joinToString("　") { "#$it" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            // 再生（ゴミ箱の左）。再生中の話は一時停止・止めるに変わる
                            if (play.sessionId == s.id) {
                                EmojiBtn(if (play.playing) "⏸" else "▶️", if (play.playing) "一時停止" else "再生") { Player.toggle() }
                                EmojiBtn("⏹", "止める") { Player.stop() }
                            } else if (live.sessionId == null && s.segments.isNotEmpty()) {
                                IconBtn(Icons.Default.PlayArrow, "再生", tint = MaterialTheme.colorScheme.outline) {
                                    confirmPlay = if (confirmPlay == s.id) null else s.id
                                    confirmDelete = null
                                }
                            }
                            if (!recording) {
                                IconBtn(Icons.Default.Delete, "削除", tint = MaterialTheme.colorScheme.outline) {
                                    confirmDelete = if (confirmDelete == s.id) null else s.id
                                    confirmPlay = null
                                }
                            }
                        }
                        // 探しているとき：見つかった所の前後の文（押すとそこへ）
                        hit?.snippets?.forEachIndexed { n, sn -> SnippetRow(sn) { onHit(s.id, homeQuery.trim(), n) } }
                        if (hit != null && hit.count > hit.snippets.size) Text(
                            "ほか ${hit.count - hit.snippets.size} か所",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 2.dp),
                        )
                        // 突然音が出ないよう、再生の前に確かめる
                        if (confirmPlay == s.id) {
                            val rest = ordered.dropWhile { it.id != s.id }.drop(1).filter { it.segments.isNotEmpty() }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "▶ 再生する？（音が出ます）" + if (rest.isNotEmpty()) "\n終わったら次の話（${rest.size} 件）へ続けます" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconBtn(Icons.Default.Close, "やめる") { confirmPlay = null }
                                Spacer(Modifier.width(4.dp))
                                FilledIconButton(
                                    onClick = { confirmPlay = null; Player.play(context, s.id, 0, rest.map { it.id }) },
                                    modifier = Modifier.size(40.dp),
                                ) { Icon(Icons.Default.PlayArrow, contentDescription = "再生する") }
                            }
                        }
                        if (confirmDelete == s.id) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "🗑 ゴミ箱へ移す？（${Repo.TRASH_DAYS}日間は戻せます）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                                IconBtn(Icons.Default.Close, "やめる") { confirmDelete = null }
                                Spacer(Modifier.width(4.dp))
                                FilledIconButton(
                                    onClick = { confirmDelete = null; Repo.delete(s.id) },
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.size(40.dp),
                                ) { Icon(Icons.Default.Delete, contentDescription = "削除する") }
                            }
                        }
                    }
                }
                }
                }
            }
            // いちばん下にゴミ箱（中身があるときだけ）
            if (trash.isNotEmpty()) {
                item(key = "trash") {
                    TextButton(onClick = onTrash, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text("🗑 ゴミ箱（${trash.size}件）", color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        when {
                            homeQuery.isNotBlank() && found == null -> "探しています…"
                            homeQuery.isNotBlank() -> "「${homeQuery.trim()}」は見つかりませんでした" + if (filter != null) "（「$filter」の中）" else ""
                            filter == null -> "まだ記録がありません"
                            else -> "「$filter」の記録はありません"
                        },
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

/** 一覧の日付の見出し。押すと開く・たたむ */
@Composable
private fun DayHeader(day: String, count: Int, open: Boolean, recording: Boolean, onToggle: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            .clickable(onClick = onToggle)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(if (open) "▼" else "▶\uFE0E", color = MaterialTheme.colorScheme.outline, fontSize = 18.sp)
        Spacer(Modifier.width(8.dp))
        Text(day, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        if (recording) {
            RecDot(blink = true, size = 12.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            "${count}件",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** 一覧で、見つかった言葉の前後の文を出す行 */
@Composable
private fun SnippetRow(s: Search.Snippet, onClick: () -> Unit) {
    Text(
        buildAnnotatedString {
            append(s.before)
            withStyle(SpanStyle(background = SEARCH_COLOR, fontWeight = FontWeight.Bold)) { append(s.word) }
            append(s.after)
        },
        style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, end = 8.dp)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

/** その項目の、上から frac の所を、画面の真ん中あたりに出す（長い段落の途中でも、画面の外にならないように） */
private suspend fun androidx.compose.foundation.lazy.LazyListState.center(item: Int, frac: Float) {
    if (layoutInfo.visibleItemsInfo.none { it.index == item }) scrollToItem(item)
    val li = layoutInfo
    val v = li.visibleItemsInfo.firstOrNull { it.index == item } ?: return
    animateScrollBy(v.offset + v.size * frac - (li.viewportStartOffset + li.viewportEndOffset) / 2f)
}

/** 記録の情報（タイトル・話し手・ラベル・録音日時・録音時間）をその場で直す欄 */
@Composable
private fun InfoPanel(s: Session, liveMs: Long?, maxHeight: androidx.compose.ui.unit.Dp, onClose: () -> Unit) {
    val labels by Meta.labels.collectAsState()
    Meta.speakers.collectAsState().value // 候補が増えたら描き直す
    var title by remember(s.id) { mutableStateOf(if (s.titleAuto) "" else s.title) }
    var speaker by remember(s.id) { mutableStateOf(s.speaker) }
    var newLabel by remember { mutableStateOf("") }
    // 画面を離れるときも、話し手を候補に残す
    val latestSpeaker = androidx.compose.runtime.rememberUpdatedState(speaker)
    androidx.compose.runtime.DisposableEffect(s.id) {
        onDispose { Meta.addSpeaker(latestSpeaker.value) }
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            // キーボードが出て狭いときは、この欄の中でスクロールする（録音のボタンと文章の場所を残す）
            .heightIn(max = maxHeight).verticalScroll(rememberScrollState())
            .padding(8.dp),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { v -> title = v; Repo.update(s.id) { it.copy(title = v, titleAuto = v.isBlank()) } },
            placeholder = { Text("空なら文字起こしの出だしが入ります") },
            label = { Text("タイトル") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = speaker,
            onValueChange = { v -> speaker = v; Repo.update(s.id) { it.copy(speaker = v.trim()) } },
            label = { Text("話し手") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        val sug = Meta.suggest(speaker)
        if (sug.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sug.forEach { name ->
                    AssistChip(onClick = { speaker = name; Repo.update(s.id) { it.copy(speaker = name) } }, label = { Text(name) })
                }
            }
        }
        Text("ラベル", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (labels + s.labels.filter { it !in labels }).forEach { l ->
                val on = l in s.labels
                FilterChip(
                    selected = on,
                    onClick = { Repo.update(s.id) { it.copy(labels = if (on) it.labels - l else it.labels + l) } },
                    label = { Text(l) },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newLabel, onValueChange = { newLabel = it },
                placeholder = { Text("新しいラベル") }, singleLine = true, modifier = Modifier.weight(1f),
            )
            IconBtn(Icons.Default.Add, "ラベルを足す", enabled = newLabel.isNotBlank()) {
                val l = newLabel.trim()
                Meta.addLabel(l)
                Repo.update(s.id) { it.copy(labels = (it.labels + l).distinct()) }
                newLabel = ""
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "録音日時 ${fmtDate(s.startedAt)}・録音時間 ${fmtClock(liveMs ?: s.durationMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.weight(1f),
            )
            OkBtn(desc = "閉じる") {
                Meta.addSpeaker(speaker)
                onClose()
            }
        }
    }
}

@Composable
private fun UpdateBanner() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val update by Updater.available.collectAsState()
    var progress by remember { mutableStateOf<Float?>(null) }
    var message by remember { mutableStateOf("") }
    val r = update ?: return
    Card(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("新しい版 ${r.tag} があります", fontWeight = FontWeight.Bold)
            if (r.notes.isNotBlank()) Text(r.notes.take(300), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            val p = progress
            if (p != null) {
                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
            } else {
                Button(onClick = {
                    scope.launch {
                        progress = 0f
                        try {
                            val f = withContext(Dispatchers.IO) { Updater.download(context, r) { progress = it } }
                            if (!Updater.install(context, f)) message = "「この提供元のアプリを許可」をオンにしてから、もう一度押してください"
                        } catch (e: Exception) {
                            message = "失敗しました: ${e.message}"
                        }
                        progress = null
                    }
                }) { Text("更新する") }
            }
            if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------------- 記録 ----------------

@Composable
fun DetailScreen(id: String, openInfo: Boolean, initialQuery: String, onBack: () -> Unit, onSettings: () -> Unit, onNext: (String) -> Unit = {}, initialHit: Int = 0, initialMark: Int = -1) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessions by Repo.sessions.collectAsState()
    val live by Live.state.collectAsState()
    val status by Processor.status.collectAsState()
    val polishStatus by Processor.polishStatus.collectAsState()
    val s = sessions.firstOrNull { it.id == id }
    if (s == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val isRec = live.sessionId == id
    val otherRec = live.sessionId != null && !isRec
    currentSessionId = id

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(isRec) {
        while (isRec) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    var menu by remember { mutableStateOf(false) }
    // 再生（始める前に確かめる）
    var askPlay by remember { mutableStateOf(false) }
    // 話し手の写真（撮影の層を出しているか）
    var camera by remember { mutableStateOf(false) }
    // 撮った写真（記録の中の時刻と）。文章の右の余白に、撮った時刻の所にサムネを出す
    var photoTick by remember { mutableStateOf(0) }
    val photos = remember(id, photoTick, camera) { Photos.list(id).mapNotNull { f -> Photos.timeOf(f)?.let { it to f } } }
    var viewPhoto by remember { mutableStateOf<java.io.File?>(null) }
    val camPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) camera = true else Processor.status.value = "カメラの許可がないので、写真を撮れません"
    }
    // 会話：名前を付けている話し手
    var renaming by remember { mutableStateOf<String?>(null) }
    /** 押した印の行の言葉（どの注解かを見分ける） */
    var renamingLine by remember { mutableStateOf("") }
    // ほめたい人（会話・討議の印と、話し手から）。長い記録では少しかかるので裏で取り出す
    val praiseItems by androidx.compose.runtime.produceState<List<Praise.Item>>(emptyList(), s) {
        value = withContext(Dispatchers.Default) { Praise.items(s, Members.load(context)) }
    }
    var praiseOpen by remember { mutableStateOf(false) }
    val play by Player.state.collectAsState()
    val playingHere = play.sessionId == id
    // 記録の中の検索
    // 一覧の検索から開いたときは、その言葉に印を付けた状態で開く
    var searching by remember { mutableStateOf(initialQuery.isNotBlank()) }
    var query by remember { mutableStateOf(initialQuery) }
    var hitPos by remember { mutableStateOf(initialHit) }

    /** 直している区間と、入力中の文（画面の段落が並び替わっても消えないよう、ここで持つ） */
    var editState by remember { mutableStateOf<EditState?>(null) }
    val editing = editState?.let { it.segIndex to 0 }
    /** 直している欄のカーソルの高さ（画面の中の位置） */
    var editCursorY by remember { mutableStateOf<Float?>(null) }
    var listTop by remember { mutableStateOf(0f) }
    var listHeight by remember { mutableStateOf(0f) }
    var noteFor by remember { mutableStateOf<Long?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    // まとめて消す：選んでいる範囲（区間の番号。to が null なら最後まで）と、いま決めているのが終わりの方か
    var cut by remember(id) { mutableStateOf<CutSel?>(null) }
    var showInfo by remember(id) { mutableStateOf(openInfo) }
    var busy by remember { mutableStateOf<String?>(null) }

    var learned by remember { mutableStateOf<Pair<Int, List<Corrections.Fix>>?>(null) }
    val liveRows = remember(s) { Transcript.paragraphs(s) }
    // 直している間は、文章の表示を止める（AI の整形で上の段落が組み替わって、直している場所がずれないように）
    var frozenRows by remember { mutableStateOf<List<Transcript.Para>?>(null) }
    LaunchedEffect(editState == null) { frozenRows = if (editState != null) liveRows else null }
    val rows = frozenRows ?: liveRows
    /** 直している文を、✓ を押さなくても残す（ほかの所を押した・戻った・画面を離れたとき） */
    fun keepEdit() {
        val e = editState ?: return
        if (Edits.keep(id, e)) {
            val fixes = Corrections.extract(e.before, e.field.text)
            if (fixes.isNotEmpty()) learned = e.segIndex to fixes
        }
    }
    /** 表示を止めている間に文を保存・取り消ししたとき、止めている表示を今の文にする */
    fun refreshFrozen() {
        if (editState != null) Repo.get(id)?.let { frozenRows = Transcript.paragraphs(it) }
    }
    fun openEdit(segIndex: Int, cursor: Int) {
        keepEdit()
        refreshFrozen()
        val g = Repo.get(id)?.segments?.firstOrNull { it.index == segIndex } ?: return
        editCursorY = null
        editState = EditState(segIndex, displayText(g) ?: "", cursor, g.edited)
    }
    // 直している間の「戻る」は、文を保存して入力欄を閉じる（記録の画面には残る）
    BackHandler(enabled = editState != null) { keepEdit(); editState = null }
    // 画面を離れるとき・アプリが裏に回ったときも、直している文を残す
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner, id) {
        val watch = androidx.lifecycle.LifecycleEventObserver { _, ev ->
            if (ev == androidx.lifecycle.Lifecycle.Event.ON_STOP) editState?.let { Edits.store(id, it) }
        }
        owner.lifecycle.addObserver(watch)
        onDispose {
            owner.lifecycle.removeObserver(watch)
            editState?.let { Edits.keep(id, it) }
        }
    }
    // 初めて使う人に、押すと直せる・なぞるとマーカーを1回だけ知らせる（直してみたら、もう出さない）
    val hintSt = remember { Settings(context) }
    var hint by remember { mutableStateOf(!hintSt.hintSeen) }
    LaunchedEffect(editState != null) { if (editState != null && hint) { hint = false; hintSt.hintSeen = true } }
    /** 全部やり直すのを確かめているところ（null = 聞いていない） */
    var askRedo by remember(id) { mutableStateOf<RedoKind?>(null) }
    // 段落ごとの変わらない名前（上の段落が増えても、下の段落の状態がずれないように）
    val rowKeys = remember(rows) {
        val seen = HashMap<Int, Int>()
        rows.map { p ->
            val first = p.pieces.firstOrNull { it.seg != null }?.seg?.index ?: -1
            val n = seen.getOrDefault(first, 0)
            seen[first] = n + 1
            "p$first.$n"
        }
    }

    val listState = rememberLazyListState()
    // この記録のマーカーの一覧
    val marks = remember(rows) { if (MarkList.has(s)) MarkList.items(rows) else emptyList() }
    var marksOpen by remember { mutableStateOf(false) }
    fun openMarks() { keepEdit(); editState = null; marksOpen = true }
    // いちばん下について行くか。自分で上へスクロールしたら止め、いちばん下まで戻ったらまたついて行く
    var following by remember { mutableStateOf(true) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) following = !listState.canScrollForward
    }
    // 中身が変わったら（段落の数が同じでも、文が足されたら）いちばん下へ
    val contentVersion = rows.sumOf { it.text.length } + rows.size * 7 + live.liveText.length + live.partial.length
    LaunchedEffect(contentVersion) {
        if (isRec && following && editing == null && listState.layoutInfo.totalItemsCount > 0) {
            listState.scrollToItem(listState.layoutInfo.totalItemsCount - 1, Int.MAX_VALUE / 4)
        }
    }

    // 情報欄に使ってよい高さ（画面の高さから、見出し・録音のボタン・下の状態の分を引く）
    var screenH by remember { mutableStateOf(0) }
    val infoMax = with(LocalDensity.current) { if (screenH == 0) 500.dp else (screenH.toDp() - 260.dp).coerceAtLeast(130.dp) }
    Column(Modifier.fillMaxSize().onGloballyPositioned { screenH = it.size.height }) {
        Header(s.shownTitle, onBack, onTitleClick = { showInfo = !showInfo }) {
            IconBtn(Icons.Default.Search, "この記録の中を探す") { searching = !searching; if (!searching) query = "" }
            IconBtn(Icons.Default.SettingsIcon, "設定") { onSettings() }
            Box {
                IconBtn(Icons.Default.MoreVert, "その他") { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    MenuHeader("見る")
                    MenuItem("🖍", "マーカーの一覧" + if (marks.isNotEmpty()) "（${marks.size}）" else "", enabled = marks.isNotEmpty()) { menu = false; openMarks() }
                    MenuHeader("再生")
                    MenuItem("▶️", "録音を再生", enabled = live.sessionId == null && s.segments.isNotEmpty()) {
                        menu = false
                        askPlay = true
                    }
                    MenuHeader("写真")
                    MenuItem("📷", if (camera) "話し手の写真を閉じる" else "話し手の写真を撮る") {
                        menu = false
                        when {
                            camera -> camera = false
                            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> camera = true
                            else -> camPerm.launch(Manifest.permission.CAMERA)
                        }
                    }
                    MenuHeader("共有")
                    MenuItem("📤", "文章を送る") {
                        menu = false
                        Export.shareText(context, s)
                    }
                    MenuItem("🎧", "音声を送る") {
                        menu = false
                        scope.launch {
                            busy = "音声をまとめています…"
                            try {
                                val f = withContext(Dispatchers.IO) {
                                    Export.buildAudio(context, s) { p -> busy = "音声をまとめています… ${(p * 100).toInt()}%" }
                                }
                                Export.shareFile(context, f, "audio/mp4")
                            } catch (e: Exception) {
                                busy = null
                                Processor.status.value = "音声を書き出せません: ${e.message}"
                            }
                            busy = null
                        }
                    }
                    MenuHeader("編集")
                    MenuItem("✏️", "タイトル・話し手・ラベル") { menu = false; showInfo = true }
                    MenuItem("✂️", "まとめて消す（録り過ぎた所など）", enabled = !isRec && s.segments.isNotEmpty()) {
                        menu = false
                        keepEdit()
                        editState = null
                        askPlay = false
                        askRedo = null
                        cut = CutSel()
                    }
                    MenuHeader("AI にやり直させる（全部）")
                    // 長い記録では数えるのに少しかかるので、画面を止めないように裏で数える
                    val suspects by androidx.compose.runtime.produceState<List<Segment>?>(null, s.segments) {
                        value = withContext(Dispatchers.Default) { Suspect.targets(s) }
                    }
                    MenuItem("👂", "あやしい所だけ聞き直す" + (suspects?.let { "（${it.size}か所）" } ?: "…"), enabled = !suspects.isNullOrEmpty()) {
                        menu = false
                        val marks = suspects.orEmpty().map { it.index }.toSet()
                        Repo.update(id) { ss -> ss.copy(segments = ss.segments.map { if (it.index in marks) it.copy(recheck = true) else it }) }
                        Processor.status.value = "${marks.size}か所を、別の AI で聞き直します（今の文は、良くなるまで残ります）"
                        Processor.wake()
                    }
                    MenuItem("✨", "整形だけ…", enabled = s.segments.isNotEmpty()) { menu = false; askRedo = RedoKind.FORMAT }
                    MenuItem("📝", "要約を作り直す", enabled = s.completed) {
                        menu = false
                        Repo.update(id) { it.copy(summary = null, summaryModel = null, praiseHints = null) }
                        Processor.wake()
                    }
                    val redoLeft = Redo.count(s)
                    if (redoLeft > 0) MenuItem("✋", "文字起こしのやり直しをやめる（残り${redoLeft}か所）") {
                        menu = false
                        Repo.update(id) { ss -> ss.copy(segments = ss.segments.map(Redo::cancel)) }
                    } else MenuItem("🔁", "文字起こしから…", enabled = Redo.targets(s).isNotEmpty() && Settings(context).mode != Mode.LOCAL) {
                        menu = false
                        askRedo = RedoKind.LISTEN
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    MenuItem("🗑", "削除", danger = true, enabled = !isRec) { menu = false; confirmDelete = true }
                }
            }
        }

        // 見つかった所（同じ段落の中のものも、1つずつ）
        val hits = remember(rows, query) {
            Search.hits(rows.map { it.text }, query)
        }
        if (searching) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                // 印を消して、ふつうの表示に戻す（検索枠の左）
                TextButton(onClick = { searching = false; query = "" }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("✕ 消す")
                }
                OutlinedTextField(
                    value = query, onValueChange = { query = it; hitPos = 0 },
                    placeholder = { Text("探す言葉") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (query.isBlank()) "" else if (hits.isEmpty()) "0" else "${hitPos.coerceIn(0, hits.size - 1) + 1}/${hits.size}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconBtn(Icons.Default.KeyboardArrowUp, "前へ", enabled = hits.isNotEmpty()) {
                    hitPos = (hitPos - 1 + hits.size) % hits.size
                }
                IconBtn(Icons.Default.KeyboardArrowDown, "次へ", enabled = hits.isNotEmpty()) {
                    hitPos = (hitPos + 1) % hits.size
                }
            }
        }
        // 段落より前にある項目（要約の枠と、ほめたい人の枠）の数
        val itemOffset = if (s.completed || s.summary != null) 2 else 0
        LaunchedEffect(hits, hitPos) {
            val h = hits.getOrNull(hitPos.coerceIn(0, (hits.size - 1).coerceAtLeast(0))) ?: return@LaunchedEffect
            listState.center(h.row + itemOffset, h.pos.toFloat() / rows[h.row].text.length.coerceAtLeast(1))
        }
        suspend fun goTo(m: MarkList.Item) = listState.center(m.row + itemOffset, m.pos.toFloat() / (rows.getOrNull(m.row)?.text?.length ?: 1).coerceAtLeast(1))
        // マーカーのまとめから開いたとき：そのマーカーの所へ
        LaunchedEffect(Unit) { marks.getOrNull(initialMark)?.let { goTo(it) } }
        BackHandler(enabled = marksOpen) { marksOpen = false }
        if (showInfo) {
            InfoPanel(s, if (isRec) live.elapsedMs(now) else null, infoMax) { showInfo = false }
        } else {
            // タイトルの下に、話し手・ラベルを小さく。押すと情報欄を開く
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(
                        s.speaker.ifBlank { null },
                        s.labels.joinToString(" ") { "#$it" }.ifBlank { null },
                    ).joinToString("・").ifBlank { "＋ 話し手・ラベルを入れる" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.weight(1f).clickable { showInfo = true }.padding(horizontal = 16.dp, vertical = 2.dp),
                )
                // マーカーがあれば数を出す。押すと一覧
                if (marks.isNotEmpty()) Text(
                    "🖍 ${marks.size}",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1,
                    modifier = Modifier.clickable { if (marksOpen) marksOpen = false else openMarks() }
                        .semantics { contentDescription = "マーカーの一覧" }.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        NoticeBar()
        val nextSlot = remember(sessions, id) { Meetings.next(sessions, s) }
        RecordControls(s, isRec, otherRec, live, now, nextSlot?.shownTitle) {
            // いまの話を完了にして、次の枠（なければ新しい記録）の録音をすぐ始める。前の録音は始めるときに止まる
            Repo.update(id) { it.copy(completed = true) }
            val to = nextSlot ?: Repo.create("", Meetings.carriedLabels(s.labels))
            RecorderService.start(context, to.id)
            onNext(to.id)
        }
        // 再生を始める前の確認（突然音が出ないように）
        if (askPlay && !playingHere) {
            val ask: @Composable (Modifier) -> Unit = { m ->
                Text("▶ 録音を再生する？（音が出ます）", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, modifier = m)
            }
            // 文字が大きいときは、文を上の段に分ける
            val big = LocalDensity.current.fontScale > 1.2f
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                if (big) ask(Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    if (big) Spacer(Modifier.weight(1f)) else ask(Modifier.weight(1f))
                    IconBtn(Icons.Default.Close, "やめる") { askPlay = false }
                    // いま画面のいちばん上に見えている段落から
                    TextButton(onClick = {
                        askPlay = false
                        val i = (listState.firstVisibleItemIndex - itemOffset).coerceIn(0, (rows.size - 1).coerceAtLeast(0))
                        Player.play(context, id, rows.getOrNull(i)?.startMs ?: 0)
                    }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("見ている所から") }
                    FilledIconButton(
                        onClick = { askPlay = false; Player.play(context, id, 0) },
                        modifier = Modifier.size(40.dp),
                    ) { Icon(Icons.Default.PlayArrow, contentDescription = "最初から再生する") }
                }
            }
        }
        // 全部やり直す前の確認
        askRedo?.let { kind ->
            RedoBar(s, kind, onCancel = { askRedo = null }) {
                askRedo = null
                Repo.update(id) { ss ->
                    ss.copy(segments = ss.segments.map { g ->
                        when {
                            kind == RedoKind.LISTEN -> Redo.mark(g)
                            g.edited != null -> g // 自分で直した文は変えない
                            else -> g.copy(formatted = null, polished = false)
                        }
                    })
                }
                Processor.wake()
            }
        }
        cut?.let { c ->
            if (isRec) { cut = null; return@let }
            CutBar(s, c, onChange = { cut = it }, onCancel = { cut = null }) { from, to ->
                cut = null
                scope.launch {
                    busy = "消しています…"
                    val n = withContext(Dispatchers.IO) { Repo.cut(id, from, to) }
                    busy = null
                    photoTick++
                    Processor.status.value = if (n > 0) "${n}区間を消しました。消した部分はゴミ箱に${Repo.TRASH_DAYS}日間あります（すぐ容量を空けるなら、ゴミ箱で完全に消す）"
                    else "消せませんでした"
                    Processor.wake()
                }
            }
        }
        if (playingHere) PlayerBar(play)
        renaming?.let { who ->
            val item = Praise.at(praiseItems, who, renamingLine)
            SpeakerNameBar(
                who, praised = item?.let { it.note != null }, onPraise = { item?.let { Praise.toggle(id, it) } },
                // 「注解」は、いろいろな人に付いている印なので、押した1つだけ名前にする
                onDone = { name -> if (who == Praise.UNKNOWN) Praise.nameLine(id, who, renamingLine, name) else Talk.rename(id, who, name); renaming = null },
                onClose = { renaming = null },
            )
        }
        HorizontalDivider()

        // ほかの帯が出ている間・録音中は、場所を取らないよう出さない
        if (hint && !isRec && !marksOpen && cut == null && askRedo == null && !askPlay && !searching && renaming == null && rows.any { it.text.length > 1 }) Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(start = 16.dp),
        ) {
            Text("文を押すと直せます。横になぞるとマーカーを引けます。", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
            IconBtn(Icons.Default.Close, "ヒントを閉じる") { hint = false; hintSt.hintSeen = true }
        }

        // キーボードが出て見える範囲が変わったら、カーソルの行を真ん中へ
        // キーボードが出たら1回だけ、カーソルの行を真ん中へ（ほかのことで高さが変わっても動かさない）
        val imeVisible = androidx.compose.foundation.layout.WindowInsets.isImeVisible
        LaunchedEffect(editing?.first, imeVisible) {
            if (editing == null) return@LaunchedEffect
            delay(if (imeVisible) 350 else 150)
            val y = editCursorY ?: return@LaunchedEffect
            val delta = y - (listTop + listHeight / 2)
            if (kotlin.math.abs(delta) > 24) listState.animateScrollBy(delta)
        }
        // 再生している所（何番目の段落の、どのあたりか）
        val playRow = if (playingHere) remember(rows, play.segIndex, play.segPosMs / 1000) { playPosition(rows, play) } else null
        // 自分でスクロールしたら、しばらく（6秒）自動で動かさない
        var autoScrolling by remember { mutableStateOf(false) }
        var userScrolledAt by remember { mutableLongStateOf(0L) }
        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress && !autoScrolling) userScrolledAt = System.currentTimeMillis()
        }
        // 再生中は、再生している文がだいたい画面の真ん中に来るように動かす
        LaunchedEffect(playingHere, playRow?.first, play.posMs / 1500) {
            val (row, frac) = playRow ?: return@LaunchedEffect
            if (!play.playing || editing != null) return@LaunchedEffect
            if (System.currentTimeMillis() - userScrolledAt < 6000) return@LaunchedEffect
            val item = row + itemOffset
            autoScrolling = true
            try {
                var info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == item }
                if (info == null) {
                    listState.scrollToItem(item)
                    info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == item }
                }
                if (info != null) {
                    val li = listState.layoutInfo
                    val target = info.offset + info.size * frac
                    val center = (li.viewportStartOffset + li.viewportEndOffset) / 2f
                    val delta = target - center
                    if (kotlin.math.abs(delta) > 40) listState.animateScrollBy(delta)
                }
            } finally {
                autoScrolling = false
            }
        }
        // 写真を段落に割り当てる（撮った時刻より前に始まった最後の段落）
        val photosByRow = remember(rows, photos) {
            photos.groupBy { (t, _) -> rows.indexOfLast { it.startMs <= t }.coerceAtLeast(0) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp).onGloballyPositioned {
                val b = it.boundsInWindow()
                listTop = b.top
                listHeight = b.height
            },
            state = listState,
        ) {
            if (s.completed || s.summary != null) {
                item(key = "summary") { SummaryCard(s) }
                item(key = "praise") {
                    PraiseCard(s, praiseItems, praiseOpen, onToggle = { praiseOpen = !praiseOpen }) { p ->
                        val row = rows.indexOfFirst { r -> r.pieces.any { it.seg?.index == p.segIndex } && r.text.contains(p.text.take(12)) }
                        if (row >= 0) scope.launch { listState.animateScrollToItem(row + itemOffset) }
                    }
                }
            }
            items(rows.size, key = { rowKeys[it] }) { i ->
                val para = rows[i]
                val c = cut
                // まとめて消すとき：段落を押して始め・終わりを決める（消す所はうすく赤に）
                val inCut = c != null && c.from != null && cutSegs(rows, i).any { it >= c.from && (c.to == null || it <= c.to) }
                Box(
                    if (inCut) Modifier.background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f), RoundedCornerShape(6.dp)) else Modifier,
                ) {
                ParaView(
                    para, editing?.first, if (searching) query else "",
                    photos = photosByRow[i] ?: emptyList(),
                    onPhoto = { viewPhoto = it },
                    playing = playingHere && playRow?.first == i,
                    talk = s.isTalk || s.isDiscussion,
                    onSpeaker = { who, line -> renaming = who; renamingLine = line },
                    praised = praiseItems.filter { it.note != null },
                    onEdit = { g, cursor -> openEdit(g.index, cursor) },
                    onMark = { Marker.toggleWhole(id, it.index) },
                ) { g ->
                    InlineEditor(
                        s, g, editState ?: EditState(g.index, displayText(g) ?: "", 0, g.edited),
                        onCursorY = { editCursorY = it },
                        onClose = { editState = null },
                        onLearned = { fixes -> learned = g.index to fixes },
                    )
                }
                if (c != null) {
                    Box(Modifier.matchParentSize().clickable { cut = c.pick(rows, i) })
                }
                }
            }
            if (isRec) {
                item(key = "live") {
                    // 直前の数区間の文章（清書・整形済み・自分で直したもの）
                    val reference = remember(s) {
                        s.segments.takeLast(4).filter { it.rawEngine != "local" }.mapNotNull { displayText(it) }.joinToString("")
                    }
                    LiveBlock(live, reference)
                }
            }
            if (rows.isEmpty() && !isRec) {
                item { Text("まだ録音がありません", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(16.dp)) }
            }
        }
        // マーカーを付けた所を、スクロールバーに色の線で出す（押すとそこへ飛ぶ）
        val markTicks = remember(rows, itemOffset) { markerTicks(rows, itemOffset) }
        Scrollbar(listState, Modifier.align(Alignment.CenterEnd), markTicks)
        // 上へ戻って読んでいるとき、最新（いちばん下）へ戻るボタン
        if (isRec && !following && editing == null) {
            Button(
                onClick = {
                    following = true
                    scope.launch {
                        listState.scrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0), Int.MAX_VALUE / 4)
                    }
                },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
            ) { Text("⬇ 最新へ") }
        }
        if (marksOpen && marks.isNotEmpty()) MarkerPanel(marks, onClose = { marksOpen = false }) { m ->
            marksOpen = false
            following = false // 録音中でも、いちばん下へ戻さない
            scope.launch { goTo(m) }
        }
        }

        HorizontalDivider()
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            val p = Processor.pendingCounts(s)
            val act by Processor.activity.collectAsState()
            val pact by Processor.polishActivity.collectAsState()
            var detail by remember { mutableStateOf(false) }
            val working = listOfNotNull(act, pact)
            // ふだんは短く。押すと詳しい状態を出す
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { detail = !detail },
            ) {
                // いつも1行に収める（長いときは「…」で切る。高さが変わって画面が揺れないように）
                if (working.isNotEmpty()) {
                    WritingIcon()
                    Spacer(Modifier.width(6.dp))
                    Text(
                        working.joinToString("・"), style = MaterialTheme.typography.labelMedium,
                        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                val waits = listOfNotNull(
                    if (p.stt > 0) "清書${p.stt}" else null,
                    if (p.fast > 0) "整形${p.fast}" else null,
                    if (p.polish > 0) "仕上げ${p.polish}" else null,
                )
                Text(
                    when {
                        waits.isNotEmpty() -> "待ち " + waits.joinToString("・")
                        working.isEmpty() -> "✓ すべて済み"
                        else -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1, softWrap = false,
                    modifier = if (working.isEmpty()) Modifier.weight(1f) else Modifier,
                )
                Text(if (detail) "▾" else "▸", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
            // どの AI を使っているか（小さく）
            AiLine()
            if (detail) {
                Text(
                    status + (if (polishStatus.isNotEmpty()) "\n$polishStatus" else ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            busy?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
            KeptEditBar(id) { refreshFrozen() }
            // 続けてほかの文を直している間は出さず、入力欄を閉じてから出す（キーボードで狭いため）
            if (editState == null) learned?.let { (segIndex, fixes) ->
                LearnedBar(s, segIndex, fixes) { learned = null }
            }
            noteFor?.let { t ->
                NoteBar(t, onSave = { note ->
                    Repo.update(id) { ss -> ss.copy(marks = ss.marks.map { if (it.timeMs == t) it.copy(note = note) else it }) }
                    noteFor = null
                }, onClose = { noteFor = null })
            }
        }
    }

    // 話し手の写真：記録の画面の上に重ねる（右下に撮影ボタン）
    if (camera) {
        SpeakerCameraLayer(id, nowMs = { if (isRec) live.elapsedMs() else s.durationMs }, onClose = { camera = false })
    }
    // 文章の横のサムネを押したとき：大きく見る（時刻を直す・消す）
    viewPhoto?.let { f ->
        PhotoViewer(
            f, onClose = { viewPhoto = null },
            onRetime = { nf -> viewPhoto = nf; photoTick++ },
        ) { f.delete(); viewPhoto = null; photoTick++ }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("「${s.shownTitle}」をゴミ箱へ移しますか？") },
            text = { Text("${Repo.TRASH_DAYS}日間は一覧のいちばん下の「ゴミ箱」から戻せます。") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        Repo.delete(id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("ゴミ箱へ") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("やめる") } },
        )
    }
}

private enum class RedoKind { LISTEN, FORMAT }

/** 全部やり直す前に、その場で確かめる帯 */
@Composable
private fun RedoBar(s: Session, kind: RedoKind, onCancel: () -> Unit, onOk: () -> Unit) {
    val n = Redo.targets(s)
    val ms = n.sumOf { it.endMs - it.startMs }
    val kept = s.segments.count { it.edited != null }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            if (kind == RedoKind.LISTEN) "🔁 文字起こしから全部やり直しますか？（録音 ${fmtClock(ms)}）" else "✨ 整形を全部やり直しますか？",
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
        )
        Text(
            buildString {
                if (kind == RedoKind.LISTEN) {
                    append("今の文は、新しい文が届くまで残ります。今日の無料枠を使い、長い話は翌日までかかることがあります。")
                    if (s.recording) append("録音が終わってから始めます。")
                } else append("終わるまで、整形する前の文に戻ります。")
                if (kept > 0) append("自分で直した${kept}か所は変えません。")
            },
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
            TextButton(onClick = onCancel) { Text("やめる") }
            Button(onClick = onOk) { Text("やり直す") }
        }
    }
}

/** ✓ を押さずに閉じた直しを保存したときの帯。しばらくすると消える */
@Composable
private fun KeptEditBar(sessionId: String?, onUndone: () -> Unit = {}) {
    val kept by Edits.kept.collectAsState()
    val k = kept ?: return
    if (sessionId != null && k.sessionId != sessionId) return
    LaunchedEffect(k) {
        delay(15_000)
        if (Edits.kept.value == k) Edits.kept.value = null
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = if (sessionId == null) 12.dp else 0.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp))
            .padding(start = 10.dp),
    ) {
        Text("✓ 直した文を保存しました", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
        TextButton(onClick = { Edits.undo(); onUndone() }) { Text("元に戻す") }
    }
}

/** 録音を自動で止めたときの知らせ（✕ で閉じるまで出す） */
@Composable
private fun NoticeBar() {
    val msg by Notice.message.collectAsState()
    val m = msg ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(8.dp))
            .padding(start = 10.dp),
    ) {
        Text("⏹ $m", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
        IconBtn(Icons.Default.Close, "閉じる") { Notice.message.value = null }
    }
}

/** 要約の枠（全文の前）。完了して仕上げが済んだら AI が作る */
@Composable
private fun SummaryCard(s: Session) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp, end = GUTTER)
            .background(cs.secondaryContainer.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📝 要約", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            s.summaryModel?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = cs.outline)
            }
        }
        val sum = s.summary
        if (sum == null) {
            val p = Processor.pendingCounts(s)
            Text(
                if (p.stt + p.fast + p.polish > 0) "仕上げが終わったら要約を作ります（残り ${p.stt + p.fast + p.polish}）" else "要約を作っています…",
                style = MaterialTheme.typography.bodySmall, color = cs.outline,
            )
            return
        }
        // 【見出し】は太字、聖句は JW Library で開くリンク
        val annotated = remember(sum, cs) {
            buildAnnotatedString {
                sum.lines().map { it.trimEnd() }.filter { it.isNotBlank() }.forEach { line ->
                    // 「・」の項目は、2行目以降を「・」の後ろの文字にそろえる（ぶら下げの字下げ）
                    val bullet = line.startsWith("・") || line.startsWith("- ") || line.startsWith("• ")
                    val para = androidx.compose.ui.text.ParagraphStyle(
                        textIndent = if (bullet) androidx.compose.ui.text.style.TextIndent(firstLine = 0.sp, restLine = 1.em)
                        else androidx.compose.ui.text.style.TextIndent.None,
                    )
                    pushStyle(para)
                    val start = length
                    val m = Regex("^【([^】]+)】").find(line)
                    if (m != null) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = cs.primary)) { append(m.value) }
                        append(line.substring(m.range.last + 1))
                    } else append(line)
                    for (r in Scripture.find(line)) {
                        addLink(
                            androidx.compose.ui.text.LinkAnnotation.Clickable("ref") { Scripture.open(context, r) },
                            start + r.start, start + r.end,
                        )
                        addStyle(SpanStyle(color = cs.primary, textDecoration = TextDecoration.Underline), start + r.start, start + r.end)
                    }
                    pop()
                }
            }
        }
        Text(annotated, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    }
}

/** ボタンの文字。大きい文字でも2行に折れないようにする */
@Composable
private fun BtnText(text: String) = Text(text, style = MaterialTheme.typography.labelLarge.capped(1.6f), maxLines = 1, softWrap = false)

/** 画面の上の録音の操作。停止は押し間違えないよう、2回押して止める */
@Composable
private fun RecordControls(s: Session, isRec: Boolean, otherRec: Boolean, live: Live.State, now: Long, nextTitle: String?, onNext: () -> Unit) {
    val context = LocalContext.current
    var stopArmed by remember { mutableStateOf(false) }
    // 「次へ」も、停止と同じく2回押しで動かす（うっかり押しても録音が切れないように）
    var nextArmed by remember { mutableStateOf(false) }
    LaunchedEffect(nextArmed) {
        if (nextArmed) {
            delay(3000)
            nextArmed = false
        }
    }
    // ほかの記録を録音中に、こちらの録音を始めるときも2回押し（前の録音が止まるため）
    var switchArmed by remember(s.id) { mutableStateOf(false) }
    LaunchedEffect(switchArmed) {
        if (switchArmed) {
            delay(3000)
            switchArmed = false
        }
    }
    /** 完了を押したとき、前の要約を作り直すか聞いているところ */
    var askRedo by remember(s.id) { mutableStateOf(false) }
    LaunchedEffect(stopArmed) {
        if (stopArmed) {
            delay(3000)
            stopArmed = false
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        if (isRec) {
            val nextBtn: @Composable (Modifier) -> Unit = { m ->
                OutlinedButton(
                    modifier = m,
                    onClick = {
                        stopArmed = false
                        if (nextArmed) { nextArmed = false; onNext() } else nextArmed = true
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) { BtnText(if (nextArmed) "⏭ もう一度" else "⏭ 次へ") }
            }
            val stopBtn: @Composable (Modifier) -> Unit = { m ->
                Button(
                    modifier = m,
                    onClick = {
                        if (stopArmed) {
                            stopArmed = false
                            RecorderService.stop(context)
                        } else { stopArmed = true; nextArmed = false }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (stopArmed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
                        contentColor = if (stopArmed) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) { BtnText(if (stopArmed) "■ もう一度" else "■ 停止") }
            }
            val k = LocalDensity.current.fontScale
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                // 「もう一度」に変わっても1行に入る幅があれば横1列、なければボタンを下の段に
                val oneRow = maxWidth >= (124 + 195 * k).dp
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RecDot(blink = true, size = 12.dp)
                        Spacer(Modifier.width(6.dp))
                        // 録音中の時間は、音のゲージと同じ緑
                        Text(fmtClock(live.elapsedMs(now)), color = androidx.compose.ui.graphics.Color(0xFF2FB65C), fontWeight = FontWeight.Bold, maxLines = 1)
                        Spacer(Modifier.width(8.dp))
                        LevelBar(Modifier.weight(1f))
                        if (oneRow) {
                            Spacer(Modifier.width(8.dp))
                            nextBtn(Modifier)
                            Spacer(Modifier.width(6.dp))
                            stopBtn(Modifier)
                        }
                    }
                    if (!oneRow) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        nextBtn(Modifier.weight(1f))
                        stopBtn(Modifier.weight(1f))
                    }
                }
            }
            Text(
                if (nextArmed) "もう一度押すと、この話を完了にして、" + (nextTitle?.let { "「$it」" } ?: "新しい話") + "の録音を始めます" else live.engine,
                style = MaterialTheme.typography.labelSmall,
                color = if (nextArmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            )
            live.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            live.warning?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onError,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                        .background(MaterialTheme.colorScheme.error, RoundedCornerShape(6.dp)).padding(6.dp),
                )
            }
        } else if (s.completed) {
            // 完了した話：録音ボタンは出さない（取り消せる）
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("✓ 完了した話です", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                TextButton(onClick = { Repo.update(s.id) { it.copy(completed = false) } }) { Text("完了を取り消す") }
            }
        } else {
            val startBtn: @Composable (Modifier) -> Unit = { m ->
                Button(
                    onClick = {
                        if (otherRec && !switchArmed) switchArmed = true
                        else { switchArmed = false; RecorderService.start(context, s.id) }
                    },
                    // ほかの記録を録音中なら、それを止めてから始める
                    modifier = m,
                ) {
                    RecDot(size = 12.dp)
                    Spacer(Modifier.width(8.dp))
                    BtnText(if (otherRec && switchArmed) "もう一度" else if (s.segments.isEmpty()) "録音を始める" else "続きを録音する")
                }
            }
            val doneBtn: @Composable (Modifier) -> Unit = { m ->
                // 完了：この話にもう録音を足さない。仕上げが済んだら要約を作る
                if (s.segments.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            // 前の要約があれば、作り直すかどうかをその場で聞く
                            if (s.summary != null) askRedo = true
                            else {
                                Repo.update(s.id) { it.copy(completed = true) }
                                Processor.wake()
                            }
                        },
                        modifier = m,
                    ) { BtnText("✓ 完了") }
                }
            }
            val k = LocalDensity.current.fontScale
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                // 横に並べて1行ずつに入らなければ、上下に並べる
                if ((maxWidth - 8.dp) / 3 >= (50 + 43 * k).dp) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    startBtn(Modifier.weight(2f))
                    if (s.segments.isNotEmpty()) doneBtn(Modifier.weight(1f))
                } else Column {
                    startBtn(Modifier.fillMaxWidth())
                    doneBtn(Modifier.fillMaxWidth())
                }
            }
            if (askRedo) {
                val grown = s.durationMs > s.summaryDurationMs + 1000 && s.summaryDurationMs > 0
                Column(
                    Modifier.fillMaxWidth().padding(top = 6.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        "前の要約があります。作り直しますか？" + if (grown) "（そのあと録音が増えています）" else "",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                        TextButton(onClick = {
                            askRedo = false
                            Repo.update(s.id) { it.copy(completed = true) }
                        }) { Text("そのまま") }
                        Button(onClick = {
                            askRedo = false
                            Repo.update(s.id) { it.copy(completed = true, summary = null, summaryModel = null, praiseHints = null) }
                            Processor.wake()
                        }) { Text("作り直す") }
                    }
                }
            }
            if (otherRec) Text(
                if (switchArmed) "もう一度押すと、いま録音中の記録を止めて、こちらで録音を始めます" else "ほかの記録を録音中です",
                style = MaterialTheme.typography.labelSmall,
                color = if (switchArmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            )
        }
    }
}

/** 役割ごとに、いま使っている（最後に使った）AI を小さく出す。まだ使っていなければ、次に使う予定のもの */
@Composable
private fun AiLine() {
    val context = LocalContext.current
    val used by Processor.lastUsed.collectAsState()
    val st = remember { Settings(context) }
    fun name(role: Role): String? = used[role] ?: Catalog.candidates(context, st, role).firstOrNull()?.model
    val parts = listOfNotNull(
        name(Role.STT)?.let { "清書 $it" },
        if (st.formatEnabled) name(Role.FAST)?.let { "整形 $it" } else null,
        if (st.formatEnabled && st.polishEnabled) name(Role.POLISH)?.let { "仕上げ $it" } else null,
    )
    if (parts.isEmpty()) return
    Text(
        "🤖 " + parts.joinToString("・"),
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.outline,
        maxLines = 1,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
    )
}

/** 録音を表す赤 */
val REC_RED = androidx.compose.ui.graphics.Color(0xFFE53935)

/**
 * 録音の赤い丸。blink = true のときは、ゆっくり明るくなったり暗くなったりする
 * （0.6 秒ごとに切り替えるだけ。描き直しは 1 秒に 2 回ほど）。
 */
@Composable
fun RecDot(blink: Boolean = false, size: androidx.compose.ui.unit.Dp = 12.dp) {
    var dim by remember { mutableStateOf(false) }
    if (blink) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(600)
                dim = !dim
            }
        }
    }
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        // 外側にうっすら光の輪
        drawCircle(REC_RED.copy(alpha = if (dim) 0.12f else 0.3f))
        drawCircle(REC_RED.copy(alpha = if (dim) 0.45f else 1f), radius = this.size.minDimension * 0.36f)
    }
}

/**
 * 作業中の印：3つの点が順に跳ねる。
 * なめらかに動かさず、0.2 秒ごとに次の形へ切り替えるだけ（描き直しは1秒に5回ほど。電池にやさしい）。
 */
@Composable
private fun WritingIcon() {
    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(200)
            frame = (frame + 1) % 5 // 0〜2：その点が跳ねる、3〜4：みんな休む（間を置くと「考えている」感じになる）
        }
    }
    val color = MaterialTheme.colorScheme.primary
    androidx.compose.foundation.Canvas(Modifier.size(width = 26.dp, height = 16.dp)) {
        val r = 2.6.dp.toPx()
        val gap = 8.dp.toPx()
        val baseY = size.height - r - 1.dp.toPx()
        for (k in 0 until 3) {
            val up = k == frame
            val y = if (up) baseY - 5.dp.toPx() else baseY
            drawCircle(color.copy(alpha = if (up) 1f else 0.45f), radius = if (up) r * 1.1f else r, center = androidx.compose.ui.geometry.Offset(r + 1.dp.toPx() + k * gap, y))
        }
    }
}

/** 音の大きさ。ここだけが 0.1 秒ごとに描き直される（省電力モードでは 0.5 秒ごと） */
@Composable
private fun LevelBar(modifier: Modifier) {
    val save by Power.save.collectAsState()
    if (save) {
        var level by remember { mutableStateOf(0f) }
        LaunchedEffect(Unit) {
            while (true) {
                level = Live.level.value
                delay(500)
            }
        }
        LedMeter(level, modifier)
    } else {
        val level by Live.level.collectAsState()
        LedMeter(level, modifier)
    }
}

/** 少しレトロな LED 型の音量計（緑 8・黄 4・赤 2）。点いていない LED はうっすら見える */
@Composable
private fun LedMeter(level: Float, modifier: Modifier) {
    val green = androidx.compose.ui.graphics.Color(0xFF3BD16F)
    val yellow = androidx.compose.ui.graphics.Color(0xFFF5C431)
    val red = androidx.compose.ui.graphics.Color(0xFFFF4D4D)
    val n = 14
    val lit = kotlin.math.ceil(level * n).toInt()
    androidx.compose.foundation.Canvas(modifier.height(20.dp)) {
        val gap = 2.5.dp.toPx()
        val w = (size.width - gap * (n - 1)) / n
        val h = 9.dp.toPx()
        val top = (size.height - h) / 2 // 上下の真ん中
        for (i in 0 until n) {
            val c = when {
                i < 8 -> green
                i < 12 -> yellow
                else -> red
            }
            drawRoundRect(
                color = c.copy(alpha = if (i < lit) 1f else 0.13f),
                topLeft = androidx.compose.ui.geometry.Offset(i * (w + gap), top),
                size = androidx.compose.ui.geometry.Size(w, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()),
            )
        }
    }
}

/** 録音中の、まだ区切られていない部分（端末内の仮の文字を、文章の続きとして薄く出す） */
@Composable
private fun LiveBlock(live: Live.State, reference: String) {
    // 途中の文字のうち、すでに確定した文と重なる部分は出さない。
    // さらに、すでに文章として表示している直前の部分（清書・整形済み）に含まれる文も出さない（遅れて返ってきた文の二重表示を防ぐ）
    val text = remember(live.liveText, live.partial, reference) {
        Dedupe.dropCovered((live.liveText + " " + Dedupe.newPart(live.liveText, live.partial)).trim(), reference)
    }
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = REC_RED, fontSize = 10.sp)) { append("● ") }
            append(text.ifEmpty { "…" })
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.outline,
        fontStyle = FontStyle.Italic,
        modifier = Modifier.fillMaxWidth().padding(end = GUTTER, top = 7.dp, bottom = 7.dp),
    )
}

/** 文章の右の余白（スクロールバーのすぐ左に、分の打刻を出す） */
private val GUTTER = 34.dp

/** 右端のスクロールバー。つまんで動かすと、その位置へ飛ぶ */
@Composable
private fun Scrollbar(state: androidx.compose.foundation.lazy.LazyListState, modifier: Modifier, ticks: List<MarkTick> = emptyList()) {
    val scope = rememberCoroutineScope()
    val color = MaterialTheme.colorScheme.outline
    var heightPx by remember { mutableStateOf(1f) }
    val info = state.layoutInfo
    val total = info.totalItemsCount
    if (total == 0) return
    val visible = info.visibleItemsInfo
    val firstSize = visible.firstOrNull()?.size?.coerceAtLeast(1) ?: 1
    val pos = state.firstVisibleItemIndex + state.firstVisibleItemScrollOffset.toFloat() / firstSize
    val shown = visible.size.coerceAtLeast(1)
    val thumbFrac = (shown.toFloat() / total).coerceIn(0.06f, 1f)
    val posFrac = if (total <= shown) 0f else (pos / (total - shown)).coerceIn(0f, 1f)
    fun jump(y: Float) {
        val f = (y / heightPx).coerceIn(0f, 1f)
        scope.launch { state.scrollToItem((f * (total - 1)).toInt()) }
    }
    androidx.compose.foundation.Canvas(
        modifier.fillMaxHeight().width(16.dp)
            .onGloballyPositioned { heightPx = it.size.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(total) {
                detectVerticalDragGestures(onDragStart = { jump(it.y) }) { change, _ -> jump(change.position.y) }
            }
            .pointerInput(total, ticks) {
                detectTapGestures { o ->
                    // マーカーの線の近くを押したら、そのマーカーの所へ（画面の真ん中あたりに）
                    val tol = 14.dp.toPx()
                    val t = ticks.minByOrNull { kotlin.math.abs(tickY(it, total, heightPx) - o.y) }
                    if (t != null && kotlin.math.abs(tickY(t, total, heightPx) - o.y) <= tol) {
                        scope.launch {
                            state.scrollToItem(t.item.coerceIn(0, total - 1))
                            val li = state.layoutInfo
                            val vi = li.visibleItemsInfo.firstOrNull { v -> v.index == t.item } ?: return@launch
                            val center = (li.viewportStartOffset + li.viewportEndOffset) / 2f
                            state.scrollBy(vi.offset + vi.size * t.frac - center)
                        }
                    } else jump(o.y)
                }
            },
    ) {
        val w = 4.dp.toPx()
        val x = size.width - w - 3.dp.toPx()
        drawRoundRect(color.copy(alpha = 0.12f), topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
            size = androidx.compose.ui.geometry.Size(w, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2))
        val th = size.height * thumbFrac
        val ty = (size.height - th) * posFrac
        drawRoundRect(color.copy(alpha = 0.55f), topLeft = androidx.compose.ui.geometry.Offset(x, ty),
            size = androidx.compose.ui.geometry.Size(w, th), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2))
        // マーカーの線（スクロールバーの上に、横向きの短い線）
        val lh = 3.dp.toPx()
        for (t in ticks) {
            // キーボードが出て高さがほとんどないときは、下の端が上の端より上になり、coerceIn だと落ちる
            val y = tickY(t, total, size.height).coerceAtMost(size.height - lh / 2).coerceAtLeast(lh / 2)
            drawRect(
                markerDot(t.color),
                topLeft = androidx.compose.ui.geometry.Offset(size.width - 13.dp.toPx(), y - lh / 2),
                size = androidx.compose.ui.geometry.Size(12.dp.toPx(), lh),
            )
        }
    }
}

/** スクロールバーに出すマーカーの印：何番目の項目の、上から何割の所か */
private data class MarkTick(val item: Int, val frac: Float, val color: Char)

private fun tickY(t: MarkTick, total: Int, height: Float) = height * ((t.item + t.frac) / total.coerceAtLeast(1)).coerceIn(0f, 1f)

/** 段落の中のマーカーの位置を集める（同じ段落の近い所の同じ色は1本にまとめる） */
private fun markerTicks(rows: List<Transcript.Para>, itemOffset: Int): List<MarkTick> {
    val out = ArrayList<MarkTick>()
    for ((i, p) in rows.withIndex()) {
        val content = p.pieces.filter { it.kind != Transcript.Kind.MARK && it.kind != Transcript.Kind.TIME }
        val total = content.sumOf { it.text.length }.coerceAtLeast(1)
        var pos = 0
        for (pc in content) {
            val g = pc.seg
            if (g != null) for (e in g.highlights) {
                val (c, h) = Marker.parse(e)
                val at = if (h == Marker.WHOLE) listOf(0) else Marker.find(pc.text, h).map { it.first }
                for (a in at) {
                    val f = ((pos + a).toFloat() / total).coerceIn(0f, 1f)
                    if (out.none { it.item == i + itemOffset && it.color == c && kotlin.math.abs(it.frac - f) < 0.15f }) {
                        out.add(MarkTick(i + itemOffset, f, c))
                    }
                }
            }
            pos += pc.text.length
        }
    }
    return out
}

/** 会話の話し手の色（Ａ 青・Ｂ 緑・Ｃ 橙・Ｄ 紫） */
private val SPEAKER_COLORS = listOf(
    androidx.compose.ui.graphics.Color(0xFF1E6FD9),
    androidx.compose.ui.graphics.Color(0xFF1E9E4A),
    androidx.compose.ui.graphics.Color(0xFFD9731E),
    androidx.compose.ui.graphics.Color(0xFF8E44C9),
)

/** 検索で見つかった言葉の色（マーカーの緑・黄・赤と見分けやすい青紫） */
private val SEARCH_COLOR = androidx.compose.ui.graphics.Color(0x807C4DFF)

/** マーカーの色（g 緑・y 黄・r 赤）。文字が読めるよう半透明 */
private fun markerColor(c: Char) = when (c) {
    'y' -> androidx.compose.ui.graphics.Color(0x80FFE14D)
    'r' -> androidx.compose.ui.graphics.Color(0x66FF6B6B)
    else -> androidx.compose.ui.graphics.Color(0x7066E08A)
}

/** 色を選ぶ丸 */
internal fun markerDot(c: Char) = when (c) {
    'y' -> androidx.compose.ui.graphics.Color(0xFFFFD43B)
    'r' -> androidx.compose.ui.graphics.Color(0xFFFF6B6B)
    else -> androidx.compose.ui.graphics.Color(0xFF40C057)
}

/** 1つの段落。押したところの区間をその場で直せる。長押しでマーカー。聖句の参照を押すと wol.jw.org を開く */
@Composable
private fun ParaView(
    para: Transcript.Para,
    editingIndex: Int?,
    query: String,
    playing: Boolean = false,
    talk: Boolean = false,
    onSpeaker: (String, String) -> Unit = { _, _ -> },
    praised: List<Praise.Item> = emptyList(),
    photos: List<Pair<Long, java.io.File>> = emptyList(),
    onPhoto: (java.io.File) -> Unit = {},
    onEdit: (Segment, Int) -> Unit,
    onMark: (Segment) -> Unit,
    editor: @Composable (Segment) -> Unit,
) {
    // 再生している段落は、うすく色を付ける
    val playBg = if (playing) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), RoundedCornerShape(6.dp)) else Modifier
    Column(Modifier.fillMaxWidth().then(playBg).padding(vertical = 7.dp)) {
        // 直している区間のところで文を分け、その区間だけ入力欄にする
        val groups = ArrayList<Any>() // List<Piece> か Segment（入力欄）
        var run = ArrayList<Transcript.Piece>()
        for (p in para.pieces) {
            val g = p.seg
            if (g != null && g.index == editingIndex) {
                val dt = displayText(g)
                val first = dt.isNullOrBlank() || dt.trimStart().startsWith(p.text.trimStart())
                // 話し手の前の改行は、入力欄のすぐ前後では要らない
                if (run.isNotEmpty() && run.last().text == "\n") run.removeAt(run.size - 1)
                if (run.isNotEmpty()) { groups.add(run); run = ArrayList() }
                if (first) groups.add(g)
            } else if (run.isNotEmpty() || p.text != "\n") run.add(p)
        }
        if (run.isNotEmpty()) groups.add(run)
        for (gr in groups) {
            if (gr is Segment) Box(Modifier.padding(end = GUTTER)) { editor(gr) }
            else {
                @Suppress("UNCHECKED_CAST")
                PiecesText(gr as List<Transcript.Piece>, query, onEdit, onMark, talk, onSpeaker, photos, onPhoto, praised)
            }
        }
    }
}

/** その位置から行の終わりまで */
private fun lineAfter(text: String, from: Int) = text.substring(from.coerceAtMost(text.length)).substringBefore('\n')

private data class SegRange(val start: Int, val end: Int, val seg: Segment, val text: String)

/** すでにあるマーカーの位置（文字の範囲・区間・語句）。lost は、文が書き換わって区間の最後に 🖍 で残した語句 */
private data class HlRange(val start: Int, val end: Int, val seg: Segment, val entry: String, val lost: Boolean = false)

/** 日本語の単語の切れ目 */
private fun wordRange(text: String, off: Int): IntRange {
    if (text.isEmpty()) return 0 until 0
    val bi = android.icu.text.BreakIterator.getWordInstance(android.icu.util.ULocale.JAPANESE)
    bi.setText(text)
    val o = off.coerceIn(0, text.length - 1)
    var st = if (bi.isBoundary(o)) o else bi.preceding(o)
    var en = bi.following(o)
    if (st == android.icu.text.BreakIterator.DONE) st = 0
    if (en == android.icu.text.BreakIterator.DONE) en = text.length
    return st until en
}

/**
 * 段落の文。
 *  - タップ：その位置にカーソルを置いて直す（マーカーをタップすると、そのマーカーを選ぶ）
 *  - 横になぞる：なぞった単語にマーカー。離すと保存し、両端の ● で長さを調整できる
 *  - 縦に動かす：ふつうにスクロール
 */
@Composable
private fun PiecesText(
    pieces: List<Transcript.Piece>, query: String, onEdit: (Segment, Int) -> Unit, @Suppress("UNUSED_PARAMETER") onMark: (Segment) -> Unit,
    talk: Boolean = false, onSpeaker: (String, String) -> Unit = { _, _ -> },
    photos: List<Pair<Long, java.io.File>> = emptyList(), onPhoto: (java.io.File) -> Unit = {},
    praised: List<Praise.Item> = emptyList(),
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uri = LocalUriHandler.current
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val built = remember(pieces, cs, query, talk, praised) {
        val segRanges = ArrayList<SegRange>()
        val urlRanges = ArrayList<Triple<Int, Int, Scripture.Ref>>()
        val hlRanges = ArrayList<HlRange>()
        val stamps = ArrayList<Pair<Int, String>>() // 文字の位置と、分の打刻
        val notVerse = ArrayList<IntRange>() // 聖句を探さないところ（★の印・🖍 の語句）
        val body = buildAnnotatedString {
            for (p in pieces) {
                val start = length
                if (p.kind == Transcript.Kind.TIME) {
                    stamps.add(start to p.text)
                    continue
                }
                val style = when (p.kind) {
                    Transcript.Kind.RAW -> SpanStyle(color = cs.onSurfaceVariant)
                    Transcript.Kind.DRAFT -> SpanStyle(color = cs.outline, fontStyle = FontStyle.Italic)
                    Transcript.Kind.PENDING -> SpanStyle(color = cs.outline)
                    Transcript.Kind.MARK -> SpanStyle(color = cs.tertiary, fontWeight = FontWeight.Bold)
                    else -> SpanStyle(color = cs.onSurface)
                }
                withStyle(style) { append(if (p.kind == Transcript.Kind.MARK) " ${p.text} " else p.text) }
                if (p.kind == Transcript.Kind.MARK) notVerse.add(start until length)
                p.seg?.let { g ->
                    val full = displayText(g) ?: ""
                    for (e in g.highlights) {
                        val (c, h) = Marker.parse(e)
                        val bg = SpanStyle(background = markerColor(c))
                        if (h == Marker.WHOLE) {
                            addStyle(bg, start, start + p.text.length)
                            hlRanges.add(HlRange(start, start + p.text.length, g, e))
                            continue
                        }
                        for (r in Marker.find(p.text, h)) {
                            addStyle(bg, start + r.first, start + r.last + 1)
                            hlRanges.add(HlRange(start + r.first, start + r.last + 1, g, e))
                        }
                        // AI が書き換えて見つからなくなった語句は、区間の最後に残す
                        if (Marker.find(full, h).isEmpty() && full.trimEnd().endsWith(p.text.trimEnd())) {
                            val ns = length
                            withStyle(bg) { append(" 🖍$h") }
                            hlRanges.add(HlRange(ns, length, g, e, lost = true))
                            notVerse.add(ns until length)
                        }
                    }
                }
                p.seg?.let { segRanges.add(SegRange(start, length, it, p.text)) }
            }
        }
        // 聖句のリンクは、区間の境目をまたいでも見つかるよう、段落の文全体で探す
        val scan = StringBuilder(body.text).also { sb -> notVerse.forEach { r -> for (k in r) sb.setCharAt(k, ' ') } }.toString()
        val speakers = ArrayList<Pair<IntRange, String>>()
        val text = buildAnnotatedString {
            append(body)
            // 会話：行の頭の話し手を、名前ごとの色の太字に（押すと名前を付けられる）
            if (talk) for (m in Talk.SPEAKER.findAll(scan)) {
                val g = m.groups[1] ?: continue
                addStyle(SpanStyle(color = SPEAKER_COLORS[Talk.colorIndex(g.value)], fontWeight = FontWeight.Bold), g.range.first, m.range.last + 1)
                // ♥ を付けた注解は、名前をうすい桃色に
                if (praised.isNotEmpty() && Praise.at(praised, g.value, lineAfter(body.text, m.range.last + 1)) != null) {
                    addStyle(SpanStyle(background = HEART.copy(alpha = 0.28f)), g.range.first, m.range.last + 1)
                }
                speakers.add(g.range.first..m.range.last to g.value)
            }
            for (r in Scripture.find(scan)) {
                addStyle(SpanStyle(color = cs.primary, textDecoration = TextDecoration.Underline), r.start, r.end)
                urlRanges.add(Triple(r.start, r.end, r))
            }
        }
        // 検索で見つかったところ（青っぽく）
        val shown = if (query.isBlank()) text else buildAnnotatedString {
            append(text)
            var from = 0
            while (true) {
                val k = text.text.indexOf(query, from, ignoreCase = true)
                if (k < 0) break
                addStyle(
                    SpanStyle(
                        background = SEARCH_COLOR, fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                    ),
                    k, k + query.length,
                )
                from = k + query.length
            }
        }
        Built(shown, segRanges, urlRanges, hlRanges, stamps, speakers)
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    // マーカーを引いている・選んでいるところ（文字の範囲）と、保存してある語句（区間の番号・語句）
    var selRange by remember { mutableStateOf<IntRange?>(null) }
    var selSaved by remember { mutableStateOf<List<Pair<Segment, String>>>(emptyList()) }
    val st = remember { Settings(context) }
    /** いま選んでいるマーカーの色（新しく引くときはペンの色） */
    var selColor by remember { mutableStateOf(st.markerColor.firstOrNull() ?: 'g') }

    fun segAt(off: Int): SegRange? =
        built.segs.firstOrNull { off in it.start until it.end } ?: built.segs.lastOrNull { it.start <= off }

    /** 範囲を区間ごとの語句にして保存する（前に保存した語句は外す） */
    fun commit(range: IntRange) {
        val sid = currentSessionId ?: return
        selSaved.forEach { (g, ph) -> Marker.remove(sid, g.index, ph) }
        val saved = ArrayList<Pair<Segment, String>>()
        for (sr in built.segs) {
            val textEnd = sr.start + sr.text.length
            val a = maxOf(range.first, sr.start)
            val b = minOf(range.last + 1, textEnd)
            if (b > a) {
                var s0 = a - sr.start
                var e0 = b - sr.start
                // 1文字だけで、同じ字がほかにもあると全部に付いてしまうので、隣の字まで含める
                if (e0 - s0 == 1 && sr.text.count { it == sr.text[s0] } > 1) {
                    if (e0 < sr.text.length) e0++ else if (s0 > 0) s0--
                }
                val ph = sr.text.substring(s0, e0).trim()
                if (ph.isNotEmpty()) {
                    Marker.add(sid, sr.seg.index, ph, selColor)?.let { saved.add(sr.seg to it) }
                }
            }
        }
        selSaved = saved
    }

    /** 押したマーカーを選ぶ。区間をまたいで引いた長いマーカーは、全部まとめて1本として選ぶ */
    fun selectMarker(hl: HlRange) {
        val group = if (hl.lost) listOf(hl) else {
            val hls = built.hls.filter { !it.lost }
            val spans = hls.map { Marker.Span(it.start, it.end, Marker.parse(it.entry).first) }
            Marker.joined(spans, hls.indexOf(hl)) { k ->
                built.text[k].isWhitespace() || built.segs.none { k in it.start until it.start + it.text.length }
            }.map { hls[it] }
        }
        selRange = group.minOf { it.start } until group.maxOf { it.end }
        selSaved = group.map { it.seg to it.entry }.distinctBy { (g, e) -> g.index to e }
        selColor = Marker.parse(hl.entry).first
    }

    fun removeSelected() {
        val sid = currentSessionId ?: return
        selSaved.forEach { (g, ph) -> Marker.remove(sid, g.index, ph) }
        selSaved = emptyList()
        selRange = null
    }

    val handleR = with(density) { 8.dp.toPx() }
    val hitR = with(density) { 28.dp.toPx() }

    fun handlePoints(l: TextLayoutResult, r: IntRange): Pair<androidx.compose.ui.geometry.Offset, androidx.compose.ui.geometry.Offset> {
        val n = built.text.length
        val a = l.getBoundingBox(r.first.coerceIn(0, n - 1))
        val b = l.getBoundingBox(r.last.coerceIn(0, n - 1))
        return androidx.compose.ui.geometry.Offset(a.left, a.bottom) to androidx.compose.ui.geometry.Offset(b.right, b.bottom)
    }

    // 段落のうち画面に見えている範囲（段落の上からの px）。長い段落でも、マーカーの操作を見える所に出すため
    var seenTop by remember { mutableStateOf(0f) }
    var seenBottom by remember { mutableStateOf(Float.MAX_VALUE) }
    var textH by remember { mutableStateOf(0) }

    Box(
        Modifier.fillMaxWidth().onGloballyPositioned {
            val y = it.positionInWindow().y
            val b = it.boundsInWindow()
            seenTop = b.top - y
            seenBottom = b.bottom - y
        },
    ) {
        Row(Modifier.fillMaxWidth().onGloballyPositioned { textH = it.size.height }) {
            Text(
                built.text,
                style = MaterialTheme.typography.bodyLarge,
                onTextLayout = { layout = it },
                modifier = Modifier.weight(1f)
                    .drawWithContent {
                        val l = layout
                        val r = selRange
                        if (l != null && r != null && !r.isEmpty()) {
                            drawPath(l.getPathForRange(r.first, r.last + 1), markerColor(selColor))
                        }
                        drawContent()
                        if (l != null && r != null && !r.isEmpty()) {
                            val (p1, p2) = handlePoints(l, r)
                            drawLine(cs.primary, p1.copy(y = p1.y - handleR * 2), p1, strokeWidth = 2.dp.toPx())
                            drawLine(cs.primary, p2.copy(y = p2.y - handleR * 2), p2, strokeWidth = 2.dp.toPx())
                            drawCircle(cs.primary, handleR, p1.copy(y = p1.y + handleR * 0.6f))
                            drawCircle(cs.primary, handleR, p2.copy(y = p2.y + handleR * 0.6f))
                        }
                    }
                    .pointerInput(built) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val l = layout ?: return@awaitEachGesture
                            val startPos = down.position
                            val startOff = l.getOffsetForPosition(startPos)
                            // ● をつまんだか
                            var handle = -1
                            selRange?.let { r ->
                                val (p1, p2) = handlePoints(l, r)
                                if ((startPos - p1).getDistance() < hitR) handle = 0
                                else if ((startPos - p2).getDistance() < hitR) handle = 1
                            }
                            if (handle >= 0) down.consume()
                            var swiping = false
                            var anchor: IntRange? = null
                            var dx = 0f
                            var dy = 0f
                            var moved = false
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) break
                                val d = ch.positionChange()
                                dx += d.x
                                dy += d.y
                                if (handle < 0 && !swiping) {
                                    if (kotlin.math.abs(dx) > viewConfiguration.touchSlop && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.3f) {
                                        swiping = true
                                        anchor = wordRange(built.text.text, startOff)
                                        selSaved = emptyList()
                                        selColor = st.markerColor.firstOrNull() ?: 'g'
                                        selRange = anchor
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (kotlin.math.abs(dy) > viewConfiguration.touchSlop) {
                                        return@awaitEachGesture // 縦はスクロールに任せる
                                    }
                                }
                                if (kotlin.math.abs(dx) > viewConfiguration.touchSlop || kotlin.math.abs(dy) > viewConfiguration.touchSlop) moved = true
                                val off = l.getOffsetForPosition(ch.position).coerceIn(0, built.text.length)
                                if (swiping) {
                                    ch.consume()
                                    val an = anchor ?: continue
                                    // なぞった単語まで広げる
                                    val w = wordRange(built.text.text, off.coerceAtMost(built.text.length - 1))
                                    selRange = if (off >= an.first) an.first..maxOf(an.last, w.last) else w.first..an.last
                                } else if (handle >= 0) {
                                    ch.consume()
                                    val r = selRange ?: continue
                                    // ● は1文字ずつ動かせる
                                    selRange = if (handle == 0) off.coerceAtMost(r.last)..r.last else r.first..(off - 1).coerceAtLeast(r.first)
                                }
                            }
                            when {
                                swiping || handle >= 0 -> selRange?.let { commit(it) }
                                !moved -> {
                                    // タップ
                                    val url = built.urls.firstOrNull { startOff in it.first until it.second }
                                    val who = built.speakers.firstOrNull { startOff in it.first }
                                    val hl = built.hls.lastOrNull { startOff in it.start until it.end } // 重なっていたら、上に見えている色
                                    when {
                                        selRange != null && hl == null -> { selRange = null; selSaved = emptyList() }
                                        url != null -> Scripture.open(context, url.third)
                                        who != null -> onSpeaker(who.second, lineAfter(built.text.text, who.first.last + 1))
                                        hl != null -> selectMarker(hl)
                                        else -> segAt(startOff)?.let { r ->
                                            // 押した文字の位置 → 区間の文の中の位置（カーソルをそこに置く）
                                            val full = displayText(r.seg) ?: ""
                                            val base = full.indexOf(r.text).coerceAtLeast(0)
                                            val inPiece = (startOff - r.start).coerceIn(0, r.text.length)
                                            onEdit(r.seg, (base + inPiece).coerceIn(0, full.length))
                                        }
                                    }
                                }
                            }
                        }
                    },
            )
            // 右の余白：分の打刻を、その分が始まる行の高さに（スクロールバーのすぐ左）
            Box(Modifier.width(GUTTER), contentAlignment = Alignment.TopEnd) {
                val l = layout
                if (l != null) {
                    val stampLines = HashSet<Int>()
                    for ((off, label) in built.stamps) {
                        val line = l.getLineForOffset(off.coerceIn(0, (built.text.length - 1).coerceAtLeast(0)))
                        stampLines.add(line)
                        val top = with(density) { l.getLineTop(line).toDp() }
                        Text(
                            label,
                            fontSize = 10.sp * minOf(1f, 1.4f / density.fontScale),
                            color = cs.outline.copy(alpha = 0.7f),
                            modifier = Modifier.offset(y = top + 4.dp),
                            maxLines = 1,
                        )
                    }
                    // 撮った写真：撮った時刻の文の行に、小さなサムネ（押すと大きく見る）
                    for ((t, f) in photos) {
                        val r = built.segs.lastOrNull { it.seg.startMs <= t } ?: built.segs.firstOrNull() ?: continue
                        val len = (r.seg.endMs - r.seg.startMs).coerceAtLeast(1)
                        val frac = ((t - r.seg.startMs).toFloat() / len).coerceIn(0f, 1f)
                        val off = (r.start + ((r.end - r.start) * frac).toInt()).coerceIn(0, (built.text.length - 1).coerceAtLeast(0))
                        val line = l.getLineForOffset(off)
                        val top = with(density) { l.getLineTop(line).toDp() } + if (line in stampLines) 16.dp else 2.dp
                        val bmp = remember(f) { Photos.thumb(f, 96) }
                        if (bmp != null) androidx.compose.foundation.Image(
                            bmp.asImageBitmap(), contentDescription = "写真",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.offset(y = top).size(28.dp).clip(RoundedCornerShape(4.dp)).clickable { onPhoto(f) },
                        )
                    }
                }
            }
        }
        // マーカーを選んでいるときの小さな操作。ふだんは段落のすぐ下、そこが画面の外なら、見えている所の下の方に浮かせる
        if (selRange != null) {
            val barH = 44.dp
            val gap = 14.dp // 終わりの ● が隠れないように
            Spacer(Modifier.height(with(density) { textH.toDp() } + gap + barH))
            Surface(
                color = cs.surfaceVariant, shape = RoundedCornerShape(22.dp), shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().padding(end = GUTTER).height(barH).offset {
                    val h = barH.toPx()
                    val low = textH + gap.toPx()
                    val y = if (low + h <= seenBottom + 2f) low
                    else (seenBottom - h - 56.dp.toPx()).coerceAtLeast(seenTop).coerceIn(0f, textH.toFloat())
                    androidx.compose.ui.unit.IntOffset(0, y.toInt())
                },
            ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                // 色：押すとこのマーカーの色が変わり、次から引く色にもなる
                Marker.COLORS.forEach { c ->
                    ColorDot(c, selected = c == selColor) {
                        selColor = c
                        st.markerColor = c.toString()
                        val sid = currentSessionId
                        if (sid != null) {
                            selSaved = selSaved.mapNotNull { (g, e) ->
                                Marker.add(sid, g.index, Marker.parse(e).second, c)?.let { g to it }
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                IconBtn(Icons.Default.Delete, "マーカーを消す", tint = cs.error) { removeSelected() }
                Spacer(Modifier.width(4.dp))
                OkBtn(desc = "マーカーを確定") { selRange = null; selSaved = emptyList() }
            }
            }
        }
    }
}

private class Built(
    val text: androidx.compose.ui.text.AnnotatedString,
    val segs: List<SegRange>,
    val urls: List<Triple<Int, Int, Scripture.Ref>>,
    val hls: List<HlRange>,
    val stamps: List<Pair<Int, String>>,
    /** 会話：行の頭の話し手（文字の範囲と名前） */
    val speakers: List<Pair<IntRange, String>> = emptyList(),
)

/** いま開いている記録（マーカーの保存先） */
private var currentSessionId: String? = null


/** 文章の中でそのまま直す入力欄 */
@Composable
private fun InlineEditor(
    s: Session, g: Segment, state: EditState,
    onCursorY: (Float) -> Unit,
    onClose: () -> Unit, onLearned: (List<Corrections.Fix>) -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val before = state.before
    var field by state::field
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var fieldTop by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(field.selection, textLayout, fieldTop) {
        val tl = textLayout ?: return@LaunchedEffect
        val top = fieldTop ?: return@LaunchedEffect
        val c = field.selection.end.coerceIn(0, field.text.length)
        onCursorY(top + tl.getCursorRect(c).center.y)
    }
    var more by remember { mutableStateOf(false) }
    var showRaw by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(g.index) { runCatching { focus.requestFocus() } }

    fun save() {
        if (Edits.store(s.id, state)) {
            val fixes = Corrections.extract(before, field.text)
            if (fixes.isNotEmpty()) {
                onLearned(fixes)
            }
            Processor.wake()
        }
        onClose()
    }

    Column(
        Modifier.fillMaxWidth().padding(vertical = 2.dp)
            .background(cs.secondaryContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(8.dp),
    ) {
        BasicTextField(
            value = field,
            onValueChange = { field = it },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
            cursorBrush = SolidColor(cs.primary),
            onTextLayout = { textLayout = it },
            // マーカーを、直している欄の中でも同じ黄色で見せる（文字は変えない）
            visualTransformation = remember(g.highlights) { MarkerTransformation(g.highlights) },
            modifier = Modifier.fillMaxWidth().focusRequester(focus)
                .onGloballyPositioned { fieldTop = it.positionInWindow().y },
        )
        // 左：補助（⋯・🖍）　右：✕ と ✓（よく使う確定がいちばん右）
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            val sel = field.selection
            Box {
                IconBtn(Icons.Default.MoreVert, "その他") { more = true }
                DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                    DropdownMenuItem(text = { Text(if (showRaw) "元の文字起こしを隠す" else "元の文字起こしを見る") }, onClick = { more = false; showRaw = !showRaw })
                    if (g.edited != null) {
                        DropdownMenuItem(text = { Text("自分の直しをやめて AI の文に戻す") }, onClick = {
                            more = false
                            Repo.updateSegment(s.id, g.index) { it.copy(edited = null) }
                            Processor.wake(); onClose()
                        })
                    }
                    DropdownMenuItem(text = { Text("整形だけやり直す") }, onClick = {
                        more = false
                        Repo.updateSegment(s.id, g.index) { it.copy(formatted = null, polished = false, edited = null) }
                        Processor.wake(); onClose()
                    })
                    DropdownMenuItem(text = { Text("文字起こしからやり直す") }, onClick = {
                        more = false
                        Repo.updateSegment(s.id, g.index) { Redo.mark(it.copy(edited = null, silent = false)) }
                        Processor.wake(); onClose()
                    })
                }
            }
            EmojiBtn("🖍", "選んだ文字にマーカー", enabled = !sel.collapsed) {
                Marker.add(s.id, g.index, field.text.substring(sel.min, sel.max), Settings(context).markerColor.firstOrNull() ?: 'g')
                field = field.copy(selection = androidx.compose.ui.text.TextRange(sel.max))
            }
            Spacer(Modifier.weight(1f))
            IconBtn(Icons.Default.Close, "やめる") { Edits.cancel(s.id, state); onClose() }
            Spacer(Modifier.width(4.dp))
            OkBtn { save() }
        }
        g.highlights.filter { Marker.parse(it).second != Marker.WHOLE }.forEach { e ->
            val (c, h) = Marker.parse(e)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    buildAnnotatedString { withStyle(SpanStyle(background = markerColor(c))) { append(h) } },
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f),
                )
                IconBtn(Icons.Default.Close, "このマーカーを消す") { Marker.remove(s.id, g.index, e) }
            }
        }
        if (showRaw) {
            Text(
                "元（${engineLabel(g.rawEngine, g.rawModel)}・${fmtClock(g.startMs)}〜${fmtClock(g.endMs)}）：${g.raw ?: "（まだ）"}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.outline,
            )
        }
    }
}

@Composable
private fun SmallBtn(label: String, enabled: Boolean = true, primary: Boolean = false, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        modifier = Modifier.heightIn(min = 36.dp),
    ) { Text(label, fontWeight = if (primary) FontWeight.Bold else FontWeight.Normal) }
}

/** 入力欄の中のマーカー表示。文字の位置は変えず、色だけ付ける */
private class MarkerTransformation(private val highlights: List<String>) : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val t = text.text
        val out = buildAnnotatedString {
            append(text)
            for (e in highlights) {
                val (c, h) = Marker.parse(e)
                val bg = SpanStyle(background = markerColor(c))
                if (h == Marker.WHOLE) addStyle(bg, 0, t.length)
                else for (r in Marker.find(t, h)) addStyle(bg, r.first, r.last + 1)
            }
        }
        return androidx.compose.ui.text.input.TransformedText(out, androidx.compose.ui.text.input.OffsetMapping.Identity)
    }
}

/** マーカーの色の丸 */
@Composable
internal fun ColorDot(c: Char, selected: Boolean, onClick: () -> Unit) {
    val name = when (c) { 'y' -> "黄"; 'r' -> "赤"; else -> "緑" }
    Box(
        Modifier.size(40.dp).clickable(onClick = onClick).semantics { contentDescription = "マーカーの色：$name" },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(if (selected) 26.dp else 20.dp)) {
            drawCircle(markerDot(c))
            if (selected) drawCircle(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
        }
    }
}

/** メニューの分類の見出し */
@Composable
private fun MenuHeader(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
    )
}

/** メニューの1行（絵文字＋短い言葉） */
@Composable
private fun MenuItem(emoji: String, label: String, danger: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        leadingIcon = { Text(emoji, fontSize = 18.sp) },
        text = { Text(label, color = if (danger && enabled) MaterialTheme.colorScheme.error else androidx.compose.ui.graphics.Color.Unspecified) },
        enabled = enabled,
        onClick = onClick,
    )
}

/** 確定（✓）。いつも右端に置く（右手の親指が届くところ） */
@Composable
fun OkBtn(enabled: Boolean = true, desc: String = "確定", onClick: () -> Unit) {
    FilledIconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(40.dp)) {
        Icon(Icons.Default.Check, contentDescription = desc)
    }
}

@Composable
fun IconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String,
    enabled: Boolean = true, tint: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(40.dp)) {
        if (tint != null) Icon(icon, contentDescription = desc, tint = tint) else Icon(icon, contentDescription = desc)
    }
}

@Composable
private fun EmojiBtn(emoji: String, desc: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(40.dp).semantics { contentDescription = desc }) {
        // ボタンの大きさは決まっているので、絵文字も文字の大きさに合わせて大きくしない
        Text(emoji, fontSize = with(LocalDensity.current) { 20.dp.toSp() }, modifier = Modifier.graphicsLayer { alpha = if (enabled) 1f else 0.3f })
    }
}

/** 「直し方を覚えました」を、画面の下に帯で出す */
@Composable
private fun LearnedBar(s: Session, segIndex: Int, fixes: List<Corrections.Fix>, onClose: () -> Unit) {
    val context = LocalContext.current
    // 直した後の文（単語を取り出すため）
    val after = remember(fixes) { s.segments.firstOrNull { it.index == segIndex }?.let { displayText(it) } ?: "" }
    val words = remember(fixes) { WordSuggest.words(context, after, fixes) }
    val others = remember(fixes) { Corrections.countOthers(s, segIndex, fixes) }
    var added by remember(fixes) { mutableStateOf(setOf<String>()) }
    var fixedOthers by remember(fixes) { mutableStateOf(false) }
    // 足す単語も、ほかに直すところもなければ出さない
    if (words.isEmpty() && others == 0) {
        LaunchedEffect(fixes) { onClose() }
        return
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (words.isNotEmpty()) "💡 用語集に足しますか？（押すと足します）" else "💡 同じところがほかにもあります",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
            )
            IconBtn(Icons.Default.Close, "閉じる") { onClose() }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            words.forEach { w ->
                val done = w in added
                AssistChip(
                    onClick = {
                        Glossary.append(context, listOf(w), "直したところから")
                        added = added + w
                    },
                    enabled = !done,
                    label = { Text(if (done) "📖 $w ✓" else "📖 $w") },
                )
            }
            if (others > 0) {
                AssistChip(
                    onClick = {
                        Corrections.applyToOthers(s.id, segIndex, fixes)
                        fixedOthers = true
                    },
                    enabled = !fixedOthers,
                    label = { Text(if (fixedOthers) "🔁 ✓" else "🔁 ほか${others}か所も同じように直す") },
                )
            }
        }
    }
}

/** ★ を付けたあと、メモをその場で書く帯 */
@Composable
private fun NoteBar(timeMs: Long, onSave: (String) -> Unit, onClose: () -> Unit) {
    var note by remember(timeMs) { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text("★ ${fmtClock(timeMs)}", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = note, onValueChange = { note = it },
            placeholder = { Text("メモ") },
            singleLine = true,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        )
        IconBtn(Icons.Default.Close, "メモなしで閉じる") { onClose() }
        OkBtn(enabled = note.isNotBlank(), desc = "メモを保存") { onSave(note.trim()) }
    }
}

// ---------------- 設定 ----------------

@Composable
fun SettingsScreen(onBack: () -> Unit, onGlossary: () -> Unit, onSetup: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val st = remember { Settings(context) }

    var mode by remember { mutableStateOf(st.mode) }
    var groqKey by remember { mutableStateOf(st.groqKey) }
    var geminiKey by remember { mutableStateOf(st.geminiKey) }
    var autoModels by remember { mutableStateOf(st.autoModels) }
    var manualStt by remember { mutableStateOf(st.manualStt) }
    var manualFormat by remember { mutableStateOf(st.manualFormat) }
    var manualPolish by remember { mutableStateOf(st.manualPolish) }
    var polishOn by remember { mutableStateOf(st.polishEnabled) }
    var liveOn by remember { mutableStateOf(st.livePreview) }
    var voiceOn by remember { mutableStateOf(st.voiceChangeHints) }
    var catalogMsg by remember { mutableStateOf("") }
    var tick by remember { mutableStateOf(0) }
    var chunk by remember { mutableStateOf(st.chunkSeconds.toString()) }
    var fastMin by remember { mutableStateOf(st.fastMinSec.toString()) }
    var fastMax by remember { mutableStateOf(st.fastMaxSec.toString()) }
    var formatOn by remember { mutableStateOf(st.formatEnabled) }
    var showKeys by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf("") }
    var updateResult by remember { mutableStateOf("") }

    // タブ：0 よく使う ／ 1 AI モデル ／ 2 録音と整形（試して調整） ／ 3 最初の設定（一度決めたら変えない）
    var tab by remember { mutableStateOf(st.settingsTab) }
    Column(Modifier.fillMaxSize()) {
        Header("設定", onBack)
        val tabs = listOf("よく使う", "AI モデル", "録音・整形", "最初の設定")
        // 名前が切れないよう、入りきらないときは横に動かせるタブにする
        androidx.compose.material3.ScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp) {
            tabs.forEachIndexed { i, t ->
                Tab(
                    selected = tab == i,
                    onClick = { tab = i; st.settingsTab = i },
                    text = { Text(t, maxLines = 1, softWrap = false, fontSize = 13.sp * minOf(1f, 1.2f / LocalDensity.current.fontScale)) },
                )
            }
        }
        val scroll = rememberScrollState()
        LaunchedEffect(tab) { scroll.scrollTo(0) }
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp)) {
            when (tab) {
                0 -> {
                // 更新（よく使うので、いちばん上）
                Section("更新")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            updateResult = "確かめています…"
                            updateResult = withContext(Dispatchers.IO) { Updater.check() }
                        }
                    }) { Text("更新を確かめる") }
                    Spacer(Modifier.width(8.dp))
                    Text("いま ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
                if (updateResult.isNotEmpty()) Text(updateResult, style = MaterialTheme.typography.bodySmall)
                UpdateBanner()
                Section("文字起こしの方法")
                Mode.entries.forEach { m ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = mode == m, onClick = {
                            mode = m; st.mode = m; Processor.wake()
                        }).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mode == m, onClick = null)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(m.label)
                            Text(m.help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
                Section("整形")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = formatOn, onCheckedChange = { formatOn = it; st.formatEnabled = it; Processor.wake() })
                    Text("AI で整形する", Modifier.padding(start = 8.dp))
                }
                Text(
                    "清書（クラウドの文字起こし）が来たら、速いモデルですぐ整形し、あとから頭の良いモデルで仕上げ直します。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = polishOn, onCheckedChange = { polishOn = it; st.polishEnabled = it; Processor.wake() })
                    Text("頭の良いモデルで仕上げ直す", Modifier.padding(start = 8.dp))
                }
                Section("その場の表示")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = liveOn, onCheckedChange = { liveOn = it; st.livePreview = it })
                    Text("端末内の音声認識で、その場で文字を出す", Modifier.padding(start = 8.dp))
                }
                Text(
                    "話した直後に文字が出ます（Android 13 以上）。区切りごとにクラウドの清書で置き換わります。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                Section("要約の形")
                Text("話を「✓ 完了」にすると、仕上げのあとに頭の良い AI がこの形で要約を作ります。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                var sumStyle by remember { mutableStateOf(st.summaryStyle) }
                Summary.Style.entries.forEach { sty ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = sumStyle == sty.key, onClick = { sumStyle = sty.key; st.summaryStyle = sty.key })
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = sumStyle == sty.key, onClick = null)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(sty.label)
                            Text(sty.help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
                Section("電池")
                var saveOn by remember { mutableStateOf(st.powerSave) }
                var dimOn by remember { mutableStateOf(st.dimScreen) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = saveOn, onCheckedChange = { saveOn = it; st.powerSave = it })
                    Text("省電力モード（真っ黒の画面・動きを減らす）", Modifier.padding(start = 8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = dimOn, onCheckedChange = { dimOn = it; st.dimScreen = it })
                    Text("アプリの中だけ画面を暗くする", Modifier.padding(start = 8.dp))
                }
                }
                2 -> {
                Section("録音")
                Text("マイクの取り方（「🎤 音のテスト」で比べて自動で選べます）", style = MaterialTheme.typography.bodySmall)
                var mic by remember { mutableStateOf(st.micSource) }
                MicSource.available(context).forEach { m ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = mic == m.key, onClick = { mic = m.key; st.micSource = m.key })
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mic == m.key, onClick = null)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(m.label)
                            Text(m.help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
                var gainOn by remember { mutableStateOf(st.autoGain) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = gainOn, onCheckedChange = { gainOn = it; st.autoGain = it })
                    Text("小さい音を自動で大きくする（割れない範囲で）", Modifier.padding(start = 8.dp))
                }
                Text("録音中に変えたときは、次に録音を始めたときから効きます。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                var noText by remember { mutableStateOf(st.noTextStopMinutes.toString()) }
                Field("文章にならない音が何分続いたら止めるか（0 = 止めない）", noText, KeyboardType.Number) {
                    noText = it; it.toIntOrNull()?.let { v -> st.noTextStopMinutes = v.coerceIn(0, 240) }
                }
                var autoStop by remember { mutableStateOf(st.autoStopMinutes.toString()) }
                Field("無音が何分続いたら自動で止めるか（0 = 止めない）", autoStop, KeyboardType.Number) {
                    autoStop = it; it.toIntOrNull()?.let { v -> st.autoStopMinutes = v.coerceIn(0, 240) }
                }
                Text(
                    "ほかの記録で録音を始めたときも、前の録音は自動で止めます。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                    Section("清書に送る区切り")
                Field("清書に送る区切りの目安（秒・10〜120）", chunk, KeyboardType.Number) {
                    chunk = it; it.toIntOrNull()?.let { v -> st.chunkSeconds = v.coerceIn(10, 120) }
                }
                Text(
                    "10秒を過ぎたら文の切れ目（0.6秒ほどの間）で区切り、目安を過ぎたら少しでも静かなところで区切ります。短いほど清書が早く出ますが、無料枠の回数を多く使います。録音中に変えても、次の区切りから効きます。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                    Section("すぐの整形の間隔")
                Text(
                    "すぐの整形は、話に長めの間（2秒ほど）があったときに、たまった分をまとめて行います。間がなくても決まった秒数たてば行います。" +
                        "まとめるほど呼び出しの回数とトークンが減り、無料枠が長持ちします。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                Field("間で整形するのは、たまった音声が何秒以上のとき", fastMin, KeyboardType.Number) {
                    fastMin = it; it.toIntOrNull()?.let { v -> st.fastMinSec = v.coerceIn(5, 120) }
                }
                Field("間がなくても整形するまでの秒数", fastMax, KeyboardType.Number) {
                    fastMax = it; it.toIntOrNull()?.let { v -> st.fastMaxSec = v.coerceIn(15, 180) }
                }
                    Section("段落の区切り")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = voiceOn, onCheckedChange = { voiceOn = it; st.voiceChangeHints = it })
                    Text("声の変わり目を、段落を区切る参考にする", Modifier.padding(start = 8.dp))
                }
                Text(
                    "端末の中で声の高さと響きを比べ、話し手が替わったらしいところを AI に伝えます（ネット・無料枠は使いません）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                    Section("端末内の音声認識")
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = { testResult = LocalRecognizer.prepareModel(context) }) { Text("端末内の日本語モデルを準備") }
                    if (testResult.isNotEmpty()) Text(testResult, style = MaterialTheme.typography.bodySmall)
                }
                1 -> {
                Section("モデル")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = autoModels, onCheckedChange = { autoModels = it; st.autoModels = it; Processor.wake() })
                    Text("自動で選ぶ（おすすめ）", Modifier.padding(start = 8.dp))
                }
                Text(
                    "使えるモデルの一覧を取ってきて、役割ごとに合うモデルを選びます。どれか1つを使い切るのではなく、" +
                        "無料枠の「今日の残り」の割合が大きいものから使って、どれも同じくらいずつ減るように分けて使います。" +
                        "1日の枠が小さいもの（質の良いものが多い）ほど、多めに使います。登録でもらえる無料分（Deepgram・AssemblyAI）は、1日30分ぶんを目安にします。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                OutlinedButton(onClick = {
                    scope.launch {
                        catalogMsg = "取っています…"
                        catalogMsg = withContext(Dispatchers.IO) { Catalog.refresh(context, st) }
                        tick++
                    }
                }) { Text("モデルの一覧を取り直す") }
                if (catalogMsg.isNotEmpty()) Text(catalogMsg, style = MaterialTheme.typography.bodySmall)
                if (!autoModels) {
                    Text("1行に「groq:モデル名」か「gemini:モデル名」。上から使います。", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = manualStt, onValueChange = { manualStt = it; st.manualStt = it },
                        label = { Text(Role.STT.label) }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    )
                    OutlinedTextField(
                        value = manualFormat, onValueChange = { manualFormat = it; st.manualFormat = it },
                        label = { Text(Role.FAST.label) }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    )
                    OutlinedTextField(
                        value = manualPolish, onValueChange = { manualPolish = it; st.manualPolish = it },
                        label = { Text(Role.POLISH.label) }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    )
                }
                key(tick, autoModels, mode, groqKey, geminiKey) {
                    ModelOrder(st)
                }
                }
                else -> {
                Section("API キー（無料で取れます）")
                OutlinedButton(onClick = onSetup) { Text("はじめての人の案内を開く") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = showKeys, onCheckedChange = { showKeys = it })
                    Text("キーを表示", Modifier.padding(start = 8.dp))
                }
                KeyField("Groq の API キー", groqKey, showKeys) { groqKey = it; st.groqKey = it.trim() }
                TextButton(onClick = { uri.openUri("https://console.groq.com/keys") }) { Text("Groq のキーを取る →") }
                KeyField("Gemini の API キー", geminiKey, showKeys) { geminiKey = it; st.geminiKey = it.trim() }
                TextButton(onClick = { uri.openUri("https://aistudio.google.com/apikey") }) { Text("Gemini のキーを取る →") }
                // 予備（クレジットカードの登録なしで使える無料枠）
                var cfAcc by remember { mutableStateOf(st.cfAccountId) }
                var cfTok by remember { mutableStateOf(st.cfToken) }
                var orKey by remember { mutableStateOf(st.openRouterKey) }
                Text("予備（なくても動きます）", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
                KeyField("Cloudflare のアカウント ID", cfAcc, true) { cfAcc = it; st.cfAccountId = it.trim() }
                KeyField("Cloudflare の API トークン（Workers AI）", cfTok, showKeys) { cfTok = it; st.cfToken = it.trim() }
                TextButton(onClick = { uri.openUri("https://dash.cloudflare.com/profile/api-tokens") }) { Text("Cloudflare のトークンを作る →") }
                Text(
                    "聞き取りの予備（1日約3.5時間）。トークンは「Workers AI」のひな形で作ります。アカウント ID はダッシュボードの右側に出ています。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                )
                KeyField("OpenRouter の API キー", orKey, showKeys) { orKey = it; st.openRouterKey = it.trim() }
                TextButton(onClick = { uri.openUri("https://openrouter.ai/keys") }) { Text("OpenRouter のキーを取る →") }
                Text(
                    "仕上げ・要約の予備（無料のモデルを1日50回）。入れたら「モデルの一覧を取り直す」を押してください。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                )
                var dgKey by remember { mutableStateOf(st.deepgramKey) }
                var aaKey by remember { mutableStateOf(st.assemblyKey) }
                KeyField("Deepgram の API キー", dgKey, showKeys) { dgKey = it; st.deepgramKey = it.trim() }
                TextButton(onClick = { uri.openUri("https://console.deepgram.com/signup") }) { Text("Deepgram に登録してキーを作る →") }
                Text(
                    "聞き取りの予備（Groq の次に使う）。登録でもらえる無料のクレジットを使います（使い切ったら終わり。1時間で約0.3ドル）。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                )
                KeyField("AssemblyAI の API キー", aaKey, showKeys) { aaKey = it; st.assemblyKey = it.trim() }
                TextButton(onClick = { uri.openUri("https://www.assemblyai.com/dashboard/signup") }) { Text("AssemblyAI に登録してキーを作る →") }
                Text(
                    "聞き取りの予備（Deepgram の次に使う）。登録でもらえる無料分を使います（1時間で約0.15ドル）。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                )
                Text(
                    "※ 無料枠では、送った音声や文章がサービスの改善に使われることがあります。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = {
                    scope.launch {
                        testResult = "確かめています…"
                        testResult = withContext(Dispatchers.IO) { testKeys(st) }
                        Cooldown.clear()
                        Processor.wake()
                    }
                }) { Text("つながるか確かめる（使えるモデルも表示）") }
                if (testResult.isNotEmpty()) Text(testResult, style = MaterialTheme.typography.bodySmall)

                    Section("用語集")
                OutlinedButton(onClick = onGlossary) { Text("用語集を編集する") }

                Section("成員の名前（討議）")
                MembersSettings()

                Section("まるごとの控え（機種変更・なくしたとき）")
                FullBackupSettings()

                Section("Google ドライブに控え")
                DriveBackupSettings()

                Section("Claude に読ませる控え（GitHub）")
                NotesSyncSettings()

                Section("ラベルと話し手")
                LabelSpeakerSettings()

                Section("その他")
                OutlinedButton(onClick = {
                    context.startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }) { Text("電池の最適化の設定を開く") }
                Text(
                    "長時間の録音が止まらないよう、「たぺいノート」を最適化しない（制限なし）にしておくと安心です。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

/** 全部の記録（文章・音声・写真）を1つのファイルに書き出す・戻す */
@Composable
private fun FullBackupSettings() {
    val context = LocalContext.current
    val busy by FullBackup.busy.collectAsState()
    val msg by FullBackup.message.collectAsState()
    val live by Live.state.collectAsState()
    val last = Settings(context).fullBackupAt // 書き出すと msg が変わり、描き直される
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { u -> if (u != null) FullBackup.export(context, u) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) FullBackup.restore(context, u) }
    Text(
        "全部の記録（文章・音声・写真）と用語集・成員の名前・ラベルを、1つのファイルにします。保存先に Google ドライブも選べます。" +
            "戻すときは、今ある記録はそのままで、ないものだけ足します。API キーは入らないので、新しいスマホでは入れ直してください。",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
    )
    Text(
        "前回：" + if (last > 0) fmtDate(last) else "まだ書き出していません",
        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { save.launch(FullBackup.fileName()) }, enabled = busy == null && live.sessionId == null) { Text("📦 書き出す") }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = { open.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) }, enabled = busy == null) { Text("📥 戻す") }
    }
    (busy ?: msg).takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun DriveBackupSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    val uri = LocalUriHandler.current
    val st = remember { Settings(context) }
    var on by remember { mutableStateOf(st.backupEnabled) }
    var url by remember { mutableStateOf(st.backupUrl) }
    var audio by remember { mutableStateOf(st.backupAudio) }
    var wifiOnly by remember { mutableStateOf(st.backupAudioWifiOnly) }
    var msg by remember { mutableStateOf("") }
    val bstatus by Backup.status.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = on, onCheckedChange = { on = it; st.backupEnabled = it; Processor.wake() })
        Text("自動で控えを送る", Modifier.padding(start = 8.dp))
    }
    Text(
        "録音が終わるたび（録音中は10分ごと）に、文章・情報・音声をドライブの「たっぴぃず録音」フォルダに送ります。" +
            "受け口として、自分の Google Apps Script を1回だけ用意します。",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
    )
    // 用意の手順（3つ）
    Text("① スクリプトをコピー（合言葉入り）", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = {
            clip.setText(androidx.compose.ui.text.AnnotatedString(Backup.script(context)))
            msg = "コピーしました"
        }) { Text("📋 コピー") }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = { uri.openUri("https://script.google.com/home/projects/create") }) { Text("GAS を開く ↗") }
    }
    Text(
        "② 新しいプロジェクトに全部貼って保存 →「デプロイ」→「新しいデプロイ」→ 種類「ウェブアプリ」、実行は「自分」、アクセスは「全員」→ デプロイして承認",
        style = MaterialTheme.typography.bodySmall,
    )
    Text("③ ウェブアプリの URL を貼る", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    OutlinedTextField(
        value = url, onValueChange = { url = it; st.backupUrl = it.trim() },
        placeholder = { Text("https://script.google.com/macros/s/…/exec") }, singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = {
            scope.launch {
                msg = "試しています…"
                msg = withContext(Dispatchers.IO) { Backup.ping(context) }
            }
        }, enabled = url.isNotBlank()) { Text("つながるか試す") }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = { Backup.forceAll(context); msg = "送り始めました" }, enabled = on && url.isNotBlank()) { Text("☁ 今すぐ控える") }
    }
    if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.bodySmall)
    if (bstatus.isNotEmpty()) Text(bstatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = audio, onCheckedChange = { audio = it; st.backupAudio = it })
        Text("音声も送る（1時間で約14MB）", Modifier.padding(start = 8.dp))
    }
    if (audio) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = wifiOnly, onCheckedChange = { wifiOnly = it; st.backupAudioWifiOnly = it })
            Text("音声は Wi-Fi のときだけ", Modifier.padding(start = 8.dp))
        }
    }
    Text("合言葉：${Backup.token(context)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
}

/** 成員の名前：ラベル「討議」の記録で、注解した人の名前を聞き取り・整形に使う。スマホの中だけに置く */
@Composable
private fun MembersSettings() {
    val context = LocalContext.current
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    var text by remember { mutableStateOf(Members.load(context).joinToString("\n")) }
    var msg by remember { mutableStateOf("") }
    val count = text.lines().count { it.isNotBlank() }
    Text(
        "ラベル「討議」の記録で使います。司会者が「田中兄弟」と呼んだあとの注解に名前を付け、名前の聞き間違いを直します。" +
            "野外奉仕グループ成員表を、表ごとコピーして「📋 貼り付けから取り出す」を押すと、名前だけを取り出します。" +
            "グループの名前（地名）などが混ざったら、消してから ✓ で保存してください。名前はこのスマホの中だけに置きます。",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
    )
    OutlinedTextField(
        value = text, onValueChange = { text = it; msg = "" },
        label = { Text("1行に1人（$count 人）") },
        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 260.dp),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = {
            val got = Members.parse(clip.getText()?.text ?: "")
            if (got.isEmpty()) msg = "貼り付けられる名前がありません（先に表をコピーしてください）"
            else {
                val cur = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val add = got.filter { it !in cur }
                text = (cur + add).joinToString("\n")
                msg = "${add.size} 人を足しました。確かめて ✓ で保存してください"
            }
        }) { Text("📋 貼り付けから取り出す") }
        Spacer(Modifier.weight(1f))
        OkBtn(desc = "保存") {
            Members.save(context, text.lines())
            text = Members.load(context).joinToString("\n")
            msg = "保存しました（${Members.load(context).size} 人）"
        }
    }
    if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.bodySmall)
}

/** Claude に読ませるための控え：自分だけの非公開の GitHub リポジトリに文章を送る */
@Composable
private fun NotesSyncSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val st = remember { Settings(context) }
    val labels by Meta.labels.collectAsState()
    var on by remember { mutableStateOf(st.notesEnabled) }
    var repo by remember { mutableStateOf(st.notesRepo) }
    var token by remember { mutableStateOf(st.notesToken) }
    var showToken by remember { mutableStateOf(false) }
    var exclude by remember { mutableStateOf(st.notesExclude) }
    var msg by remember { mutableStateOf("") }
    val nstatus by NotesSync.status.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = on, onCheckedChange = { on = it; st.notesEnabled = it; Processor.wake() })
        Text("自動で送る", Modifier.padding(start = 8.dp))
    }
    Text(
        "話ごとの文章（要約と全文）を、自分だけの非公開の GitHub リポジトリに送ります。" +
            "Claude Code でそのリポジトリを開くと、Claude が記録を読んで探したり、まとめたりできます。音声は送りません。",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
    )
    Text("① 非公開のリポジトリを作る（名前の例：tapei-notes。「Private」を選ぶ）", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    OutlinedButton(onClick = { uri.openUri("https://github.com/new") }) { Text("リポジトリを作る ↗") }
    Text(
        "② トークンを作る：「Fine-grained」→ Repository access は「Only select repositories」でそのリポジトリだけ → " +
            "Permissions の「Contents」を「Read and write」→ 作ったトークンをコピー",
        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
    )
    OutlinedButton(onClick = { uri.openUri("https://github.com/settings/personal-access-tokens/new") }) { Text("トークンを作る ↗") }
    Text("③ リポジトリの名前とトークンを入れる", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    OutlinedTextField(
        value = repo, onValueChange = { repo = it; st.notesRepo = it.trim() },
        label = { Text("リポジトリ（持ち主/名前）") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    KeyField("トークン", token, showToken) { token = it; st.notesToken = it.trim() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { showToken = !showToken }) { Text(if (showToken) "隠す" else "見る") }
        OutlinedButton(onClick = {
            scope.launch {
                msg = "確かめています…"
                msg = withContext(Dispatchers.IO) { NotesSync.test(context) }
            }
        }, enabled = repo.isNotBlank() && token.isNotBlank()) { Text("つながるか確かめる") }
    }
    if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.bodySmall)
    if (nstatus.isNotEmpty()) Text(nstatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
    Text("送らないラベル（選んだラベルの記録は送らない。送ってあれば消す）", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEach { l ->
            FilterChip(
                selected = l in exclude,
                onClick = {
                    exclude = if (l in exclude) exclude - l else exclude + l
                    st.notesExclude = exclude
                    Processor.wake()
                },
                label = { Text(if (l in exclude) "🚫 $l" else l) },
            )
        }
    }
    OutlinedButton(onClick = { NotesSync.resendAll(context); msg = "送り直し始めました" }, enabled = on) { Text("全部送り直す") }
}

@Composable
private fun LabelSpeakerSettings() {
    val labels by Meta.labels.collectAsState()
    val speakers by Meta.speakers.collectAsState()
    var newLabel by remember { mutableStateOf("") }
    Text("ラベル（× で一覧から外す。付けてある記録はそのまま）", style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEach { l -> AssistChip(onClick = { Meta.removeLabel(l) }, label = { Text("$l ×") }) }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = newLabel, onValueChange = { newLabel = it },
            placeholder = { Text("新しいラベル") }, singleLine = true, modifier = Modifier.weight(1f),
        )
        IconBtn(Icons.Default.Add, "ラベルを足す", enabled = newLabel.isNotBlank()) { Meta.addLabel(newLabel); newLabel = "" }
    }
    SmallBtn("最初のラベル（${Meta.DEFAULT_LABELS.joinToString("・")}）に戻す") { Meta.resetLabels() }
    Text("話し手の候補（× で消す）", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    if (speakers.isEmpty()) Text("（まだありません。記録の情報に話し手を入れると増えます）", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        speakers.forEach { n -> AssistChip(onClick = { Meta.removeSpeaker(n) }, label = { Text("$n ×") }) }
    }
}

/** 無料枠の残りの目安 */
@Composable
private fun QuotaSummary(st: Settings, @Suppress("UNUSED_PARAMETER") now: Long) {
    val context = LocalContext.current
    val stt = Catalog.candidates(context, st, Role.STT)
    val groqModels = stt.filter { it.provider == "groq" }.map { it.model }
    val gem = stt.filter { it.provider == "gemini" }
    val tired = gem.count { Cooldown.remainingMs(it.key) > 60 * 60_000L }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(8.dp),
    ) {
        Text("今日の無料枠の目安", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        if (groqModels.isNotEmpty()) {
            val left = Usage.groqHoursLeft(groqModels)
            Text(
                "文字起こし：Groq であと約 %d 分ぶん（%d つのモデル、それぞれ1日 %d 回・%d 時間まで）".format(
                    (left * 60).toInt(), groqModels.size, Usage.GROQ_DAILY_REQUESTS, (Usage.GROQ_WHISPER_DAILY_SEC / 3600).toInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (stt.any { it.provider == "cloudflare" }) {
            Text("そのあと Cloudflare であと約 %.1f 時間ぶん（1日約3.5時間、朝9時に戻る）".format(Usage.cloudflareHoursLeft()), style = MaterialTheme.typography.bodySmall)
        }
        if (gem.isNotEmpty()) {
            Text(
                "そのあと Gemini（${gem.size} つ）に回します" + if (tired > 0) "。うち $tired つは今日の上限に達しています" else "",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            "Groq は 1 日の回数と音声の長さ、Gemini は 1 日の回数に上限があります（Gemini の残りはサービスが教えてくれないので、上限に達したら「休み」と出ます）。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun ModelOrder(st: Settings) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            now = System.currentTimeMillis()
        }
    }
    QuotaSummary(st, now)
    Role.entries.forEach { role ->
        Spacer(Modifier.height(8.dp))
        Text("${role.label}の順番", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        val list = remember(now) { Catalog.candidates(context, st, role) }
        if (list.isEmpty()) {
            Text("（使えるモデルがありません。キーを入れてください）", style = MaterialTheme.typography.bodySmall)
        }
        list.forEachIndexed { i, c ->
            val wait = maxOf(Cooldown.remainingMs(c.key), Cooldown.remainingMs("${c.key}#${role.name}"))
            val state = if (wait > 0) {
                val m = wait / 60000
                if (m >= 60) "休み（あと${m / 60}時間${m % 60}分）" else "休み（あと${m + 1}分）"
            } else "使える"
            Text(
                "${i + 1}. ${c.model}（${when (c.provider) { "groq" -> "Groq"; "cloudflare" -> "Cloudflare"; "openrouter" -> "OpenRouter"; "deepgram" -> "Deepgram"; "assemblyai" -> "AssemblyAI"; else -> "Gemini" }}）　$state・今日 ${Usage.get(c.key)} 回" +
                    (if (role == Role.STT && Usage.audioSeconds(c.key) > 0) "・%.1f 時間ぶん".format(Usage.audioSeconds(c.key) / 3600) else "") +
                    (Usage.remainingRequests[c.key]?.let { "・あと $it 回" } ?: "") +
                    "・今日の残り約${(Quota.left(c, role) * 100).toInt()}%" +
                    (Usage.dailyCap(c.key)?.let { cap -> if (cap == 0) "・無料枠では使えない" else "・1日の上限 約${cap}回" } ?: "") +
                    (Latency.avgMs(context, role, c)?.let { "・平均 %.1f 秒".format(it / 1000.0) + if (Latency.slow(context, role, c)) "（遅いので後回し）" else "" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = if (wait > 0) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun testKeys(st: Settings): String = buildString {
    if (st.deepgramKey.isNotBlank()) {
        append("Deepgram：" + runCatching { Deepgram.verify(st.deepgramKey) }.getOrElse { "失敗 ${it.message?.take(120)}" })
        append("\n")
    }
    if (st.assemblyKey.isNotBlank()) {
        append("AssemblyAI：" + runCatching { AssemblyAI.verify(st.assemblyKey) }.getOrElse { "失敗 ${it.message?.take(120)}" })
        append("\n")
    }
    if (st.cfToken.isNotBlank()) {
        append("Cloudflare：" + runCatching { Cloudflare.verify(st.cfToken) }.getOrElse { "失敗 ${it.message?.take(120)}" })
        if (st.cfAccountId.isBlank()) append("（アカウント ID がありません）")
        append("\n")
    }
    if (st.openRouterKey.isNotBlank()) {
        append("OpenRouter：" + runCatching { "OK（無料のモデル ${OpenRouter.listFreeModels(st.openRouterKey).size}個）" }.getOrElse { "失敗 ${it.message?.take(120)}" })
        append("\n")
        // 実際に1回、短い文の整形を頼んでみる（仕上げの順番の最初の OpenRouter のモデル）
        val m = Catalog.openRouterModels(App.instance).firstOrNull()
        if (m != null) {
            append("　試しに整形（$m）：" + runCatching {
                OpenRouter.chat(
                    st.openRouterKey, m,
                    "日本語の文に句読点を付けて、整えた文だけを返してください。",
                    "えーきょうはエホバについてはなしますそれではみていきましょう", 60_000,
                ).trim().take(80)
            }.getOrElse { "失敗 ${it.message?.take(120)}" })
            append("\n")
        }
    }
    if (st.groqKey.isBlank()) {
        append("Groq：キーがありません\n")
    } else {
        try {
            val models = Groq.listModels(st.groqKey)
            append("Groq：OK\n  ${models.joinToString(", ")}\n")
        } catch (e: Exception) {
            append("Groq：失敗 ${e.message?.take(150)}\n")
        }
    }
    if (st.geminiKey.isBlank()) {
        append("Gemini：キーがありません")
    } else {
        try {
            val models = Gemini.listModels(st.geminiKey)
            append("Gemini：OK\n  ${models.joinToString(", ")}")
        } catch (e: Exception) {
            append("Gemini：失敗 ${e.message?.take(150)}")
        }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(16.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun KeyField(label: String, value: String, show: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Field(label: String, value: String, type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    )
}

// ---------------- 用語集 ----------------

@Composable
fun GlossaryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(Glossary.load(context)) }
    var saved by remember { mutableStateOf(true) }
    var confirmReset by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize()) {
        Header("用語集", onBack) {
            TextButton(onClick = { Glossary.save(context, text); saved = true }, enabled = !saved) { Text("保存") }
        }
        Text(
            "1行に1語。「誤→正」と書くとその直し方を AI に伝えます。#で始まる行は説明です。",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 16.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; saved = false },
            modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 200.dp).padding(16.dp),
        )
        Row(Modifier.padding(horizontal = 8.dp)) {
            TextButton(onClick = { importing = true }) { Text("貼り付けて取り込む") }
            TextButton(onClick = { uri.openUri(WOL_GLOSSARY_SEARCH) }) { Text("wol.jw.org を開く") }
        }
        TextButton(onClick = { confirmReset = true }, modifier = Modifier.padding(horizontal = 8.dp)) { Text("最初の内容に戻す") }
    }
    if (importing) {
        ImportDialog(
            onDismiss = { importing = false },
            onAdd = { words ->
                if (!saved) Glossary.save(context, text)
                val n = Glossary.append(context, words, "wol.jw.org から取り込み")
                text = Glossary.load(context)
                saved = true
                importing = false
                message = "${n}語を足しました"
            },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("最初の内容に戻しますか？") },
            text = { Text("書き足した語は消えます。") },
            confirmButton = {
                Button(onClick = {
                    Glossary.reset(context)
                    text = Glossary.load(context)
                    saved = true
                    confirmReset = false
                }) { Text("戻す") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("やめる") } },
        )
    }
}

private const val WOL_GLOSSARY_SEARCH = "https://wol.jw.org/ja/wol/s/r7/lp-j?q=%E7%94%A8%E8%AA%9E%E9%9B%86"

@Composable
private fun ImportDialog(onDismiss: () -> Unit, onAdd: (List<String>) -> Unit) {
    var pasted by remember { mutableStateOf("") }
    var words by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (words == null) "貼り付けて取り込む" else "取り出した語（直せます）") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val w = words
                if (w == null) {
                    Text(
                        "wol.jw.org で聖書の付録の「用語集」などを開き、本文をコピーしてここに貼り付けてください。見出し語だけを取り出します。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = pasted, onValueChange = { pasted = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 320.dp),
                    )
                } else {
                    Text(
                        "${w.lines().count { it.isNotBlank() }}語。余計な語は消してください。すでに用語集にある語は足しません。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = w, onValueChange = { words = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 320.dp),
                    )
                }
            }
        },
        confirmButton = {
            val w = words
            if (w == null) {
                Button(onClick = { words = Glossary.extractHeadwords(pasted).joinToString("\n") }, enabled = pasted.isNotBlank()) { Text("取り出す") }
            } else {
                Button(onClick = { onAdd(w.lines().filter { it.isNotBlank() }) }) { Text("用語集に足す") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("やめる") } },
    )
}


/** 再生している所：何番目の段落か、その段落の上から何割あたりか */
private fun playPosition(rows: List<Transcript.Para>, play: Player.State): Pair<Int, Float>? {
    if (rows.isEmpty()) return null
    for ((i, p) in rows.withIndex()) {
        val content = p.pieces.filter { it.kind != Transcript.Kind.MARK && it.kind != Transcript.Kind.TIME }
        val k = content.indexOfFirst { it.seg?.index == play.segIndex }
        if (k < 0) continue
        val total = content.sumOf { it.text.length }.coerceAtLeast(1)
        val before = content.take(k).sumOf { it.text.length }
        val g = content[k].seg!!
        val segLen = (g.endMs - g.startMs).coerceAtLeast(1)
        val inSeg = (play.segPosMs.toFloat() / segLen).coerceIn(0f, 1f)
        return i to ((before + content[k].text.length * inSeg) / total).coerceIn(0f, 1f)
    }
    // 文のない区間（無音など）は、その時刻より前の最後の段落の終わりあたり
    val i = rows.indexOfLast { it.startMs <= play.posMs }.coerceAtLeast(0)
    return i to 1f
}

/** 再生中の操作（記録の画面の上のほう） */
@Composable
private fun PlayerBar(play: Player.State) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Text(
            "${fmtClock(play.posMs)} / ${fmtClock(play.totalMs)}",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = 4.dp).weight(1f),
        )
        TextButton(onClick = { Player.seekBy(-15_000) }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("−15秒") }
        EmojiBtn(if (play.playing) "⏸" else "▶️", if (play.playing) "一時停止" else "再生") { Player.toggle() }
        TextButton(onClick = { Player.seekBy(15_000) }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("+15秒") }
        EmojiBtn("⏹", "止める") { Player.stop() }
    }
}


/** 会話：話し手に名前を付ける帯（その場で。候補は話し手の一覧から） */
@Composable
private fun SpeakerNameBar(who: String, praised: Boolean?, onPraise: () -> Unit, onDone: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var name by remember(who) { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    // もう名前が付いている人なら、♥ を押すために開くことが多いので、キーボードは出さない
    LaunchedEffect(who) { if (who.length == 1 || who == Praise.UNKNOWN) runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (praised != null) IconBtn(
                if (praised) Icons.Default.Favorite else Icons.Default.FavoriteBorder, if (praised) "♥ を外す" else "♥ を付ける（ほめたい人）",
                tint = if (praised) HEART else MaterialTheme.colorScheme.outline,
            ) { onPraise() }
            Text("$who →", color = SPEAKER_COLORS[Talk.colorIndex(who)], fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                placeholder = { Text("名前", maxLines = 1) }, singleLine = true,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp).focusRequester(focus),
            )
            IconBtn(Icons.Default.Close, "やめる") { onClose() }
            OkBtn(enabled = name.isNotBlank(), desc = "名前を付ける") { onDone(name.trim()) }
        }
        Text(
            if (who == Praise.UNKNOWN) "この注解をした人の名前を入れます" else "この話の「$who」が、すべてこの名前に変わります",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
        )
        val members = remember { Members.load(context) }
        val cands = suggestNames(name, members).filter { it != who }
        if (cands.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cands.forEach { c -> AssistChip(onClick = { onDone(c) }, label = { Text(c) }) }
            }
        }
    }
}


/** ゴミ箱：削除した記録。30日間は戻せる */
@Composable
private fun TrashScreen(onBack: () -> Unit) {
    val trash by Repo.trash.collectAsState()
    var confirm by remember { mutableStateOf<String?>(null) } // 消す記録の id、"*" はすべて
    Column(Modifier.fillMaxSize()) {
        Header("ゴミ箱", onBack) {
            if (trash.isNotEmpty()) TextButton(onClick = { confirm = if (confirm == "*") null else "*" }) {
                Text("すべて消す", color = MaterialTheme.colorScheme.error)
            }
        }
        Text(
            "削除した記録は、${Repo.TRASH_DAYS}日たつと自動で消えます。",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        if (confirm == "*") {
            DeleteConfirmRow("ゴミ箱の ${trash.size} 件をすべて消す？（戻せません）", { confirm = null }) { confirm = null; Repo.purge(null) }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            items(trash.size, key = { trash[it].session.id }) { i ->
                val t = trash[i]
                val s = t.session
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.shownTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(fmtDate(s.startedAt), fmtClock(s.durationMs), s.speaker.ifBlank { null }, "あと${t.daysLeft}日").joinToString("・"),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            TextButton(onClick = { Repo.restore(s.id) }) { Text("↩ 戻す") }
                            IconBtn(Icons.Default.Delete, "完全に消す", tint = MaterialTheme.colorScheme.outline) {
                                confirm = if (confirm == s.id) null else s.id
                            }
                        }
                        if (confirm == s.id) {
                            DeleteConfirmRow("完全に消す？（戻せません）", { confirm = null }) { confirm = null; Repo.purge(s.id) }
                        }
                    }
                }
            }
            if (trash.isEmpty()) {
                item { Text("ゴミ箱は空です", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(16.dp)) }
            }
        }
    }
}

/** まとめて消す範囲（区間の番号）。end が true なら、次に押した段落を終わりにする */
private data class CutSel(val from: Int? = null, val to: Int? = null, val end: Boolean = false) {
    fun pick(rows: List<Transcript.Para>, i: Int): CutSel {
        val (a, b) = cutBounds(rows, i) ?: return this
        return if (!end || from == null) {
            // 始めを決めたら、次は終わり（決めなければ最後まで）
            CutSel(a, to?.takeIf { it >= a }, end = true)
        } else if (b < from) CutSel(a, to, end = true) // 始めより前を押したら、始めを前へ広げる
        else copy(to = b)
    }
}

/** 段落に出ている区間の番号 */
private fun cutSegs(rows: List<Transcript.Para>, i: Int): List<Int> =
    rows.getOrNull(i)?.pieces?.mapNotNull { it.seg?.index }?.distinct() ?: emptyList()

/** 段落を押したときの、消す区間の始め・終わり（前後の段落にまたがる区間は、なるべく残す側にする） */
private fun cutBounds(rows: List<Transcript.Para>, i: Int): Pair<Int, Int>? {
    val segs = cutSegs(rows, i)
    if (segs.isEmpty()) return null
    val prev = cutSegs(rows, i - 1).toSet()
    val next = cutSegs(rows, i + 1).toSet()
    val a = segs.firstOrNull { it !in prev } ?: segs.first()
    val b = segs.lastOrNull { it !in next } ?: segs.last()
    return a to maxOf(a, b)
}

@Composable
private fun CutPick(label: String, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    if (active) Button(onClick = {}, contentPadding = PaddingValues(horizontal = 10.dp)) { Text(label) }
    else OutlinedButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = 10.dp)) { Text(label) }
}

/** まとめて消す帯：始め・終わりを選び、右端の 🗑 で消す */
@Composable
private fun CutBar(s: Session, c: CutSel, onChange: (CutSel) -> Unit, onCancel: () -> Unit, onOk: (Int, Int?) -> Unit) {
    val gone = if (c.from == null) emptyList() else s.segments.filter { it.index >= c.from && (c.to == null || it.index <= c.to) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp)) {
        val head = s.segments.firstOrNull()?.index
        val fromHead = c.from != null && c.from == head
        // いま決めている方（始め・終わり）を塗りつぶす。押すと、どちらを決めるか切り替える
        Row(verticalAlignment = Alignment.CenterVertically) {
            CutPick(
                "始め " + when { fromHead -> "最初から"; else -> gone.firstOrNull()?.let { fmtClock(it.startMs) } ?: "…" },
                active = !c.end, enabled = true,
            ) { onChange(c.copy(end = false)) }
            if (!fromHead && head != null) {
                TextButton(onClick = { onChange(CutSel(head, c.to, end = true)) }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("最初から") }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CutPick(
                "終わり " + if (c.to == null) "最後まで" else (gone.lastOrNull()?.let { fmtClock(it.endMs) } ?: "…"),
                active = c.end, enabled = c.from != null,
            ) { onChange(c.copy(end = true)) }
            if (c.to != null) {
                TextButton(onClick = { onChange(c.copy(to = null)) }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("最後まで") }
            }
        }
        val len = gone.sumOf { it.endMs - it.startMs }
        val mins = if (len < 60_000) "${len / 1000}秒" else "約${(len + 30_000) / 60_000}分"
        DeleteConfirmRow(
            when {
                c.from == null -> "消し始めの段落を押してください（「最初から」も選べます）"
                fromHead && c.to == null -> "全部（${mins}）を消すことになります。終わりの段落を押してください"
                c.end && c.to == null -> "${mins}を消す（終わりの段落を押すと途中まで）。消した部分はゴミ箱へ"
                else -> "${mins}を消す。消した部分はゴミ箱へ"
            },
            onCancel, enabled = gone.isNotEmpty() && !(fromHead && c.to == null),
        ) { c.from?.let { onOk(it, c.to) } }
    }
}

@Composable
private fun DeleteConfirmRow(label: String, onCancel: () -> Unit, enabled: Boolean = true, onOk: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
        IconBtn(Icons.Default.Close, "やめる") { onCancel() }
        Spacer(Modifier.width(4.dp))
        FilledIconButton(
            onClick = onOk,
            enabled = enabled,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.size(40.dp),
        ) { Icon(Icons.Default.Delete, contentDescription = "消す") }
    }
}
