package com.vekory.team

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AppSignature.isValid(this)) { finish(); return }
        setContent { VekoryApp() }
    }
}

private val Navy = Color(0xFF0D1B2A)
private val Accent = Color(0xFF0288D1)

fun Modifier.glass(radius: Int) = clip(RoundedCornerShape(radius.dp))
    .background(Color.White.copy(alpha = 0.35f))
    .border(1.dp, Brush.verticalGradient(listOf(Color(0x80FFFFFF), Color(0x1AFFFFFF))), RoundedCornerShape(radius.dp))

@Composable
fun VekoryApp() {
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf("الثيمات", "AI", "السحابة", "الإعدادات")
    val sky = Brush.verticalGradient(listOf(Color(0xFFE0F7FA), Color(0xFFB3E5FC), Color(0xFF81D4FA)))
    Box(Modifier.fillMaxSize().background(sky).systemBarsPadding().padding(16.dp)) {
        if (tab == 0) ThemeScreen()
        else Text("${tabs[tab]}: قريباً", Modifier.align(Alignment.Center), color = Navy)
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().glass(32).padding(6.dp)) {
            tabs.forEachIndexed { i, name ->
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(26.dp))
                        .background(if (i == tab) Accent else Color.Transparent)
                        .clickable { tab = i }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) { Text(name, color = if (i == tab) Color.White else Navy, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
fun ThemeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf<android.net.Uri?>(null) }
    var status by remember { mutableStateOf("اختار ملف ثيم شاومي بصيغة mtz") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) { source = it; status = "تم اختيار الملف. احفظ محتوياته." }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { out ->
        val src = source
        if (out != null && src != null) scope.launch {
            status = "جاري الاستخراج..."
            status = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(src)!!.use { i ->
                        context.contentResolver.openOutputStream(out)!!.use { o -> MtzExtractor.extract(i, o) }
                    }
                }.fold({ "تم استخراج $it صورة" }, { "الملف ده مش ثيم mtz سليم" })
            }
        }
    }
    Column(Modifier.fillMaxWidth().glass(24).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(painterResource(R.drawable.logo), "Vekory Team", Modifier.size(180.dp).align(Alignment.CenterHorizontally).clip(RoundedCornerShape(24.dp)))
        Text("خلفيات وأيقونات ثيم شاومي", color = Navy, fontSize = 20.sp)
        Text(status, color = Navy)
        Button(onClick = { pick.launch(arrayOf("*/*")) }) { Text("اختيار الثيم") }
        Button(onClick = { save.launch("vekory_theme.zip") }, enabled = source != null) { Text("استخراج وحفظ") }
    }
}
