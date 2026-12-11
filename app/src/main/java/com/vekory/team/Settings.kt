package com.vekory.team

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.*
import kotlinx.coroutines.*

object Prefs {
    var theme by mutableStateOf(0)
    var alpha by mutableStateOf(0.22f)
    var admin by mutableStateOf(false)
    private fun p(c: Context) = c.getSharedPreferences("settings", 0)
    fun load(c: Context) { theme = p(c).getInt("theme", 0); alpha = p(c).getFloat("alpha", 0.22f); admin = p(c).getBoolean("admin", false) }
    fun save(c: Context) = p(c).edit().putInt("theme", theme).putFloat("alpha", alpha).putBoolean("admin", admin).apply()

    // التطبيق فيه بصمة الباسورد بس، مش الباسورد نفسه
    fun check(password: String): Boolean {
        val spec = PBEKeySpec(password.toCharArray(), hex("6d2fb13c72fdc5ae7cd1deeae2f42701"), 200000, 256)
        val hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return hash.contentEquals(hex("5f96b5b946b0aeb24931d87cbe989cba59881ff861d0f6acd802c9c803a446ce"))
    }
    private fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}

// دخول العناصر واحد ورا التاني
fun Modifier.appear(index: Int) = composed {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(index * 70L); a.animateTo(1f, spring(0.55f, 200f)) }
    graphicsLayer { alpha = a.value.coerceIn(0f, 1f); translationY = (1f - a.value) * 120f; scaleX = 0.85f + 0.15f * a.value }
}

@Composable
fun Bubbles(color: Color) {
    val t by rememberInfiniteTransition(label = "bg").animateFloat(
        0f, 2 * PI.toFloat(), infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "t")
    Canvas(Modifier.fillMaxSize()) {
        repeat(7) { i ->
            val x = size.width * (0.5f + 0.45f * sin(t + i * 1.7f))
            val y = size.height * (0.5f + 0.45f * cos(t + i * 2.3f))
            val r = (40 + i * 14).dp.toPx() * (1f + 0.2f * sin(t * 3 + i))
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.3f), Color.Transparent), Offset(x, y), r), r, Offset(x, y))
        }
    }
}

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val spin by rememberInfiniteTransition(label = "r").animateFloat(
        0f, 360f, infiniteRepeatable(tween(2500, easing = LinearEasing)), label = "a")
    val names = listOf("الأسود والأزرق", "المحيط العميق", "الجليد الفضي", "الشفق القطبي (Pro)", "الذهبي الليلي (Pro)")

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().appear(0).glass(24).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).rotate(spin).border(3.dp, Brush.sweepGradient(listOf(Color.Transparent, Color(0xFF29B6F6))), CircleShape))
            Spacer(Modifier.width(14.dp))
            AnimatedContent(Prefs.admin, label = "rank") { Text(if (it) "Admin 👑 كل المميزات مفتوحة" else "الباقة المجانية", color = Ink) }
        }
        names.forEachIndexed { i, name ->
            Box(Modifier.appear(i + 1)) {
                GlassButton((if (Prefs.theme == i) "✓ " else "") + name) {
                    if (i >= 3 && !Prefs.admin) note = "الثيم ده للـ Pro" else { Prefs.theme = i; note = ""; Prefs.save(context) }
                }
            }
        }
        Text("شفافية الزجاج", color = Ink)
        Slider(Prefs.alpha, { Prefs.alpha = it }, valueRange = 0.08f..0.5f, onValueChangeFinished = { Prefs.save(context) })
        GlassButton("مسح الذاكرة المؤقتة") { context.cacheDir.deleteRecursively(); note = "تم المسح ✓" }
        GlassButton("مسح موديل الـ AI") {
            note = if (LocalAI.busy) "استنى الـ AI يخلص" else if (File(context.filesDir, "model.litertlm").delete()) "تم المسح، اقفل التطبيق وافتحه" else "مفيش موديل"
        }
        AnimatedVisibility(note.isNotEmpty(), enter = scaleIn() + fadeIn()) { Text(note, color = Ink) }
        Text("الإصدار 0.5", Modifier.align(Alignment.CenterHorizontally).padding(16.dp)
            .pointerInput(Unit) { detectTapGestures(onLongPress = { dialog = true }) }, color = Ink, fontSize = 12.sp)
    }
    if (dialog) AlertDialog(
        onDismissRequest = { dialog = false; password = "" },
        title = { Text("دخول المطور") },
        text = { OutlinedTextField(password, { password = it }, singleLine = true, visualTransformation = PasswordVisualTransformation()) },
        confirmButton = {
            TextButton({
                val typed = password.trim(); password = ""; dialog = false
                scope.launch {
                    val ok = withContext(Dispatchers.Default) { Prefs.check(typed) }
                    if (ok) { Prefs.admin = true; Prefs.save(context) }
                    note = if (ok) "أهلاً يا مدير 👑" else "كلمة السر غلط"
                }
            }) { Text("دخول") }
        })
}
