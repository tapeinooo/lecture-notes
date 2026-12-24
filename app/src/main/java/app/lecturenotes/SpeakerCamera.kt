package app.lecturenotes

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.HapticFeedbackConstants
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 話し手の写真。記録のフォルダの photos/ に JPEG で置く（ファイル名に、記録の中の時刻を入れる） */
object Photos {
    fun dir(id: String) = File(Repo.dir(id), "photos").apply { mkdirs() }

    fun list(id: String): List<File> =
        dir(id).listFiles { f -> f.name.endsWith(".jpg") }?.sortedBy { it.name } ?: emptyList()

    /** 記録の中の時刻（ミリ秒）。ファイル名「p_<時刻>_<撮った日時>.jpg」から読む */
    fun timeOf(f: File): Long? = f.name.split('_').getOrNull(1)?.toLongOrNull()

    /** 撮った時刻（記録の中の位置）を変える。ファイル名の時刻を書き換える */
    fun retime(f: File, atMs: Long): File {
        val parts = f.name.removeSuffix(".jpg").split('_')
        val shot = parts.getOrNull(2) ?: System.currentTimeMillis().toString()
        val to = File(f.parentFile, "p_%09d_%s.jpg".format(atMs.coerceAtLeast(0), shot))
        return if (to != f && f.renameTo(to)) to else f
    }

    fun save(id: String, bmp: Bitmap, atMs: Long): File {
        val f = File(dir(id), "p_%09d_%d.jpg".format(atMs.coerceAtLeast(0), System.currentTimeMillis()))
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return f
    }

    /** 一覧用の小さな画像 */
    fun thumb(f: File, size: Int = 240): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var s = 1
        while (o.outWidth / (s * 2) >= size && o.outHeight / (s * 2) >= size) s *= 2
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    }
}

/**
 * 撮影の層（記録の画面の上に重ねる）。
 *  - 写真は、カメラの映像（プレビュー）の1コマを保存する。撮影の仕組みを使わないので、シャッター音は鳴らない
 *  - 映像は 小（左下）・全画面・出さない を選べる。右下に撮影ボタン
 *  - 3秒タイマー（最初）か、すぐ撮る
 */
@Composable
fun SpeakerCameraLayer(id: String, nowMs: () -> Long, onClose: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val st = remember { Settings(context) }
    var mode by remember { mutableStateOf(st.camView) } // small / full / off
    var timer by remember { mutableStateOf(st.camTimer) } // 3 か 0
    var countdown by remember { mutableStateOf<Int?>(null) }
    var flash by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var photos by remember(id) { mutableStateOf(Photos.list(id)) }
    var showList by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<File?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    // ズーム（指で広げる・つまむ、または倍率のボタン）
    var cam by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }
    var zoom by remember { mutableStateOf(1f) }
    fun setZoom(z: Float) {
        val c = cam ?: return
        val zs = c.cameraInfo.zoomState.value
        val v = z.coerceIn(zs?.minZoomRatio ?: 1f, zs?.maxZoomRatio ?: 1f)
        zoom = v
        c.cameraControl.setZoomRatio(v)
    }

    val preview = remember {
        PreviewView(context).apply {
            // TextureView を使う（小さく・透明にしても映像の1コマを取り出せるように）
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    DisposableEffect(lifecycle) {
        var provider: ProcessCameraProvider? = null
        var disposed = false
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (disposed) return@addListener
            try {
                val p = future.get()
                provider = p
                val use = Preview.Builder().build().also { it.setSurfaceProvider(preview.surfaceProvider) }
                p.unbindAll()
                cam = p.bindToLifecycle(lifecycle, CameraSelector.DEFAULT_BACK_CAMERA, use)
            } catch (e: Exception) {
                cameraError = "カメラを使えません：${e.message?.take(80)}"
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            provider?.unbindAll()
        }
    }

    fun shoot() {
        val bmp = preview.bitmap
        if (bmp == null) {
            message = "まだ映像が来ていません。少し待ってからもう一度"
            return
        }
        val at = nowMs()
        // 周りの邪魔にならないよう、知らせは控えめに（画面は光らせず、ボタンの縁が一瞬変わるのと、文字だけ）
        flash = true
        scope.launch {
            withContext(Dispatchers.IO) { Photos.save(id, bmp, at) }
            photos = Photos.list(id)
            message = "保存しました（${photos.size}枚）"
            delay(400)
            flash = false
        }
    }

    // 3秒タイマー：押すと 3→2→1 で撮る。数えている間にもう一度押すと、すぐ撮る
    LaunchedEffect(countdown) {
        val c = countdown ?: return@LaunchedEffect
        if (c <= 0) {
            countdown = null
            shoot()
        } else {
            delay(1000)
            if (countdown == c) countdown = c - 1
        }
    }

    Box(Modifier.fillMaxSize()) {
        // カメラの映像
        val pm = when (mode) {
            "full" -> Modifier.fillMaxSize()
            "small" -> Modifier.align(Alignment.BottomStart).padding(12.dp).size(width = 120.dp, height = 160.dp)
                .clip(RoundedCornerShape(10.dp)).border(2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
            // 出さない：映像は小さく透明にして動かし続ける（撮れるように）
            else -> Modifier.align(Alignment.BottomStart).size(4.dp).alpha(0f)
        }
        // 映像の上で指を広げる・つまむとズーム
        AndroidView(
            factory = { preview },
            modifier = pm.pointerInput(Unit) {
                detectTransformGestures { _, _, z, _ -> if (z != 1f) setZoom(zoom * z) }
            },
        )

        // 右下：操作（上から 閉じる・映像・タイマー・写真・撮影）
        Column(
            Modifier.align(Alignment.BottomEnd).padding(12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (message.isNotEmpty() || cameraError != null) {
                Text(
                    cameraError ?: message, color = Color.White, fontSize = 12.sp,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Pill("✕ 閉じる") { onClose() }
            Pill(when (mode) { "full" -> "⛶ 全画面"; "off" -> "🚫 映像なし"; else -> "▫ 小さく" }) {
                mode = when (mode) { "small" -> "full"; "full" -> "off"; else -> "small" }
                st.camView = mode
            }
            Pill(if (timer > 0) "⏱ 3秒" else "⚡ すぐ") {
                timer = if (timer > 0) 0 else 3
                st.camTimer = timer
            }
            // 倍率：押すたびに 1× → 2× → 4× → 1×（指でも細かく変えられる）
            Pill("🔍 ${"%.1f".format(zoom)}×") {
                setZoom(when { zoom < 1.9f -> 2f; zoom < 3.9f -> 4f; else -> 1f })
            }
            Pill("🖼 ${photos.size}枚") { showList = !showList }
            // 撮影ボタン（タイマーの残りはボタンの中に小さく出す）
            Surface(
                shape = CircleShape,
                color = if (countdown != null) Color(0xFF8D6E63) else MaterialTheme.colorScheme.primary,
                shadowElevation = 2.dp,
                modifier = Modifier.size(60.dp)
                    .border(if (flash) 3.dp else 0.dp, Color.White, CircleShape)
                    .clickable {
                    when {
                        // 数えている間にもう一度押したら、待たずにすぐ撮る
                        countdown != null -> { countdown = null; shoot() }
                        timer > 0 -> countdown = timer
                        else -> shoot()
                    }
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(countdown?.toString() ?: "📷", fontSize = if (countdown != null) 20.sp else 24.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 撮った写真の一覧（下に横並び）
        if (showList) {
            Row(
                Modifier.align(Alignment.BottomStart).padding(start = 12.dp, end = 110.dp, bottom = if (mode == "small") 184.dp else 12.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).padding(6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (photos.isEmpty()) Text("まだありません", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
                photos.asReversed().forEach { f ->
                    val bmp = remember(f) { Photos.thumb(f, 160) }
                    if (bmp != null) Image(
                        bmp.asImageBitmap(), contentDescription = "写真",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(6.dp)).clickable { viewing = f },
                    )
                }
            }
        }

        // 1枚を大きく見る（消せる）
        viewing?.let { f ->
            PhotoViewer(
                f, onClose = { viewing = null },
                onRetime = { nf -> viewing = nf; photos = Photos.list(id) },
            ) { f.delete(); photos = Photos.list(id); viewing = null; message = "消しました（${photos.size}枚）" }
        }
    }
}

@Composable
private fun Pill(label: String, onClick: () -> Unit) {
    Text(
        label, color = Color.White, fontSize = 14.sp,
        modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(16.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** 写真を大きく見る。🗑 → その場で確かめてから消す */
@Composable
fun PhotoViewer(f: File, onClose: () -> Unit, onRetime: ((File) -> Unit)? = null, onDelete: () -> Unit) {
    var ask by remember(f) { mutableStateOf(false) }
    val bmp = remember(f) { Photos.thumb(f, 1600) }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(enabled = false) {}) {
        if (bmp != null) Image(bmp.asImageBitmap(), contentDescription = "写真", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                Photos.timeOf(f)?.let { "記録の ${fmtClock(it)}" } ?: "", color = Color.White, fontSize = 14.sp,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            // 撮った時刻（文章の横に出す位置）をあとから直す
            if (onRetime != null && !ask) {
                val t = Photos.timeOf(f) ?: 0L
                listOf("−1分" to -60_000L, "−10秒" to -10_000L, "+10秒" to 10_000L, "+1分" to 60_000L).forEach { (label, d) ->
                    TextButton(onClick = { onRetime(Photos.retime(f, (t + d).coerceAtLeast(0))) }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text(label, color = Color.White, fontSize = 12.sp)
                    }
                }
            }
            if (ask) {
                Text("消す？（戻せません）", color = Color(0xFFFF8A80), fontSize = 14.sp)
                TextButton(onClick = { ask = false }) { Text("✕", color = Color.White) }
                TextButton(onClick = onDelete) { Text("🗑 消す", color = Color(0xFFFF8A80)) }
            } else {
                TextButton(onClick = { ask = true }) { Text("🗑", color = Color.White, fontSize = 18.sp) }
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = onClose) { Text("✕ 閉じる", color = Color.White) }
            }
        }
    }
}
