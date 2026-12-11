package com.vekory.team

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AppSignature.isValid(this)) { finish(); return }
        enableEdgeToEdge()
        setContent {
            dark = isSystemInDarkTheme()
            var splash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) { delay(2000); splash = false }
            Crossfade(splash, animationSpec = tween(500), label = "start") { if (it) Splash() else Home() }
        }
    }
}

private var dark by mutableStateOf(true)
val Ink get() = if (dark) Color.White else Color(0xFF0D1B2A)
private val Light get() = if (dark) Color(0xFF29B6F6) else Color(0xFF0288D1)
private val Back get() = Brush.verticalGradient(
    if (dark) listOf(Color(0xFF0A192F), Color(0xFF112240))
    else listOf(Color(0xFFE0F7FA), Color(0xFFB3E5FC), Color(0xFF81D4FA)))

fun Modifier.glass(radius: Int) = clip(RoundedCornerShape(radius.dp))
    .background(Color(0x38FFFFFF))
    .border(1.dp, Brush.verticalGradient(listOf(Color(0x80FFFFFF), Color(0x1AFFFFFF))), RoundedCornerShape(radius.dp))

@Composable
fun Splash() {
    val angle by rememberInfiniteTransition(label = "o").animateFloat(
        0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "a")
    Box(Modifier.fillMaxSize().background(Color(0xFF0A192F)), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_symbol), null, Modifier.size(210.dp).clip(CircleShape))
        Canvas(Modifier.size(240.dp)) {
            rotate(angle) {
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, Color(0xFF7FE3FF))), 0f, 340f, false,
                    style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun Home() {
    var tab by remember { mutableStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val tabs = listOf("السمات" to Icons.Filled.Star, "AI" to Icons.Filled.Face,
        "السحابة" to Icons.Filled.Share, "الإعدادات" to Icons.Filled.Settings)
    // خارج AnimatedContent عشان الثيم يفضل محفوظ لما تغير التبويب
    val themes: @Composable () -> Unit = themeScreen()
    Box(Modifier.fillMaxSize().background(Back).systemBarsPadding().padding(16.dp)) {
        AnimatedContent(tab, Modifier.fillMaxSize().padding(bottom = 80.dp), label = "page",
            transitionSpec = { (fadeIn(tween(300)) + scaleIn(initialScale = 0.9f)) togetherWith fadeOut(tween(150)) }) {
            if (it == 0) themes()
            else if (it == 1) ChatScreen()
            else Box(Modifier.fillMaxSize(), Alignment.Center) { Text("${tabs[it].first}: قريباً", color = Light) }
        }
        BoxWithConstraints(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(68.dp).glass(34).padding(5.dp)) {
            val w = maxWidth / tabs.size
            val x by animateDpAsState(w * tab, spring(dampingRatio = 0.65f, stiffness = 300f), label = "pill")
            Box(Modifier.offset(x = x).width(w).fillMaxHeight().glass(30))
            Row {
                tabs.forEachIndexed { i, (name, icon) ->
                    val s by animateFloatAsState(if (i == tab) 1.12f else 1f, spring(0.4f), label = "s")
                    val color = if (i == tab) Light else Ink
                    Column(Modifier.width(w).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); tab = i }.scale(s),
                        Arrangement.Center, Alignment.CenterHorizontally) {
                        Icon(icon, name, tint = color)
                        Text(name, color = color, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun GlassButton(text: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.93f else 1f, spring(0.4f), label = "b")
    Box(Modifier.fillMaxWidth().scale(s).glass(18).clickable(src, null, onClick = onClick).padding(14.dp), Alignment.Center) {
        Text(text, color = Ink)
    }
}

@Composable
fun themeScreen(): @Composable () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<Map<String, ByteArray>>(emptyMap()) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf<Uri?>(null) }
    var shape by remember { mutableStateOf(0) }
    var blue by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf("") }

    fun work(block: () -> String) = scope.launch {
        if (loading) return@launch
        loading = true
        status = withContext(Dispatchers.IO) { runCatching(block).getOrElse { "Failed" } }
        loading = false
    }
    fun export() = work {
        val (name, uri) = saveTheme(context, files, shape, blue)
        saved = uri
        "$name.zip ✓ Downloads"
    }
    fun wallpaper(lock: Boolean) = work {
        val key = files.keys.filter { it.startsWith("wallpaper/") }.let { all ->
            all.firstOrNull { ("lock" in it) == lock } ?: all.first()
        }
        val flag = if (lock) WallpaperManager.FLAG_LOCK else WallpaperManager.FLAG_SYSTEM
        WallpaperManager.getInstance(context).setStream(files.getValue(key).inputStream(), null, true, flag)
        "تم تغيير الخلفية ✓"
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) work {
            files = context.contentResolver.openInputStream(uri)!!.use { MtzExtractor.read(it) }
            val (name, out) = saveTheme(context, files, 0, false)
            saved = out
            "$name.zip ✓ Downloads"
        }
    }

    return {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.fillMaxWidth().height(180.dp).glass(28).clickable { pick.launch(arrayOf("*/*")) },
                Arrangement.Center, Alignment.CenterHorizontally) {
                Text("+", color = Light, fontSize = 64.sp)
                Text("Files", color = Ink, fontSize = 20.sp)
            }
            AnimatedVisibility(loading || status.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().glass(20).padding(16.dp)) {
                    Text(if (loading) "Loading..." else status, color = Ink)
                    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = Light)
                }
            }
            if (files.isNotEmpty()) {
                GlassButton("شكل الأيقونات: " + listOf("الأصلي", "دايرة", "حواف ناعمة")[shape]) { shape = (shape + 1) % 3 }
                GlassButton(if (blue) "لون أزرق: شغال" else "لون أزرق: مقفول") { blue = !blue }
                GlassButton("معاينة الأيقونات") { preview = if (preview == "icons/") "" else "icons/" }
                GlassButton("معاينة الخلفيات") { preview = if (preview == "wallpaper/") "" else "wallpaper/" }
                if (preview.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState())) {
                    files.filterKeys { it.startsWith(preview) }.values.take(12).forEach { data ->
                        val bmp = remember(data, shape, blue) {
                            val b = if (preview == "icons/") editIcon(data, shape, blue) else data
                            BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply {
                                inSampleSize = if (preview == "icons/") 1 else 4 })?.asImageBitmap()
                        }
                        if (bmp != null) Image(bmp, null, Modifier.padding(4.dp).height(if (preview == "icons/") 64.dp else 180.dp))
                    }
                }
                GlassButton("خلفية الشاشة الرئيسية") { wallpaper(false) }
                GlassButton("خلفية شاشة القفل") { wallpaper(true) }
                GlassButton("حفظ بالتعديلات") { export() }
                GlassButton("مشاركة الملف") {
                    saved?.let {
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/zip")
                            .putExtra(Intent.EXTRA_STREAM, it).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Vekory Team"))
                    }
                }
            }
        }
    }
}
