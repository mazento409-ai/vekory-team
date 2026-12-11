package com.vekory.team

import android.content.Context
import android.net.Uri
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.sin
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.ai.edge.litertlm.*
import java.io.File
import kotlinx.coroutines.*

// تغيير الموديل بعدين بيتم من هنا بس
object LocalAI {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var engine: Engine? = null
    private var chat: Conversation? = null
    val messages = mutableStateListOf<String>()
    var busy by mutableStateOf(false)
    var status by mutableStateOf("")

    fun file(context: Context) = File(context.filesDir, "model.litertlm")

    private fun start(context: Context, backend: Backend) =
        Engine(EngineConfig(modelPath = file(context).path, backend = backend, visionBackend = backend, cacheDir = context.cacheDir.path))
            .also { it.initialize() }

    fun import(context: Context, uri: Uri) = run("Loading...") {
        val temp = File(context.filesDir, "model.tmp")
        context.contentResolver.openInputStream(uri)!!.use { i -> temp.outputStream().use { i.copyTo(it) } }
        chat?.close(); engine?.close(); chat = null; engine = null
        check(temp.renameTo(file(context)))
    }

    fun send(context: Context, text: String, image: String?, shown: String, done: (String) -> Unit) = run("بيفكر...") {
        if (chat == null) {
            val e = runCatching { start(context, Backend.GPU()) }.getOrElse { start(context, Backend.CPU()) }
            engine = e
            chat = e.createConversation()
        }
        messages.add("إنت: $shown")
        messages.add("Vekory: ")
        val last = messages.lastIndex
        val parts = if (image == null) Contents.of(Content.Text(text))
            else Contents.of(Content.ImageFile(image), Content.Text(text))
        chat!!.sendMessageAsync(parts).collect { messages[last] = messages[last] + it.toString() }
        withContext(Dispatchers.Main) { done(messages[last].removePrefix("Vekory: ")) }
    }

    private fun run(label: String, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        status = label
        scope.launch {
            status = try { block(); "" } catch (e: Exception) { "حصل خطأ: ${e.message}" }
            busy = false
        }
    }
}

@Composable
fun ChatScreen() {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var image by remember { mutableStateOf<String?>(null) }
    var fileText by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var task by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(LocalAI.file(context).exists()) }
    LaunchedEffect(LocalAI.busy) { ready = LocalAI.file(context).exists() }
    val tts = remember { TextToSpeech(context.applicationContext) {} }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    fun send(message: String, speak: Boolean) {
        if (!ready || LocalAI.busy || (message.isBlank() && fileName.isEmpty())) return
        val prompt = (if (task) "نفذ المهمة دي خطوة بخطوة: " else "") + message + fileText
        LocalAI.send(context.applicationContext, prompt, image, "$message $fileName") {
            if (speak) { tts.language = Locale("ar"); tts.speak(it.take(3900), TextToSpeech.QUEUE_FLUSH, null, "r") }
        }
        text = ""; image = null; fileText = ""; fileName = ""
    }

    val model = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) LocalAI.import(context.applicationContext, it)
    }
    val attach = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
            image = null; fileText = ""
            if (context.contentResolver.getType(uri)?.startsWith("image/") == true) {
                image = File(context.cacheDir, "attach.jpg").apply { writeBytes(bytes) }.path
                fileName = "📷 صورة"
            } else {
                require(0.toByte() !in bytes)
                fileText = "\nمحتوى الملف:\n" + String(bytes).take(6000)
                fileName = "📄 ملف"
            }
        }.onFailure { fileName = ""; LocalAI.status = "الملف ده مش مدعوم" }
    }
    var speakNext by remember { mutableStateOf(false) }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val said = it.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (said != null) { if (speakNext) send(said, true) else text = said }
    }
    fun listen(talk: Boolean) {
        speakNext = talk; tts.stop()
        runCatching {
            voice.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG"))
        }.onFailure { LocalAI.status = "الموبايل مفيهوش تعرف على الصوت" }
    }
    val wave by rememberInfiniteTransition(label = "w").animateFloat(
        0f, 6.28f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "v")

    val ink = Ink
    Column(Modifier.fillMaxSize().imePadding(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LocalAI.messages) {
                SelectionContainer {
                    Text(it, Modifier.fillMaxWidth().appear(0).glass(22).padding(14.dp).animateContentSize(), color = Ink)
                }
            }
        }
        if (!ready) GlassButton("اختار ملف الموديل (litertlm)") { model.launch(arrayOf("*/*")) }
        Text(listOf(LocalAI.status, fileName).filter { it.isNotEmpty() }.joinToString("  "), color = Ink)
        if (LocalAI.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Row(Modifier.glass(30).padding(4.dp)) {
            listOf("Chat", "Task").forEachIndexed { i, label ->
                val on = task == (i == 1)
                val bg by animateColorAsState(if (on) Color(0x66000000) else Color.Transparent, label = "t")
                Text(label, Modifier.clip(CircleShape).background(bg).clickable { task = i == 1 }
                    .padding(horizontal = 18.dp, vertical = 8.dp), color = Ink)
            }
        }
        Row(Modifier.fillMaxWidth().glass(40).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ attach.launch(arrayOf("*/*")) }) { Icon(Icons.Filled.Add, "إرفاق", tint = Ink) }
            TextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("Ask Vekory") }, maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Ink, unfocusedTextColor = Ink))
            Canvas(Modifier.size(40.dp).clickable { listen(false) }.padding(10.dp)) {
                val w = size.width; val h = size.height; val s = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                drawRoundRect(ink, Offset(w * 0.3f, 0f), Size(w * 0.4f, h * 0.6f), CornerRadius(w * 0.2f), style = s)
                drawArc(ink, 0f, 180f, false, Offset(w * 0.1f, h * 0.1f), Size(w * 0.8f, h * 0.7f), style = s)
                drawLine(ink, Offset(w / 2, h * 0.8f), Offset(w / 2, h), s.width)
            }
            Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xFF1B2A66))
                .clickable { if (text.isBlank() && fileName.isEmpty()) listen(true) else send(text, false) }, Alignment.Center) {
                if (text.isNotBlank() || fileName.isNotEmpty()) Text("↑", color = Color.White, fontSize = 24.sp)
                else Canvas(Modifier.size(22.dp)) {
                    repeat(4) { i ->
                        val len = size.height * (0.55f + 0.35f * sin(wave + i * 1.5f))
                        val x = size.width * (0.1f + i * 0.27f)
                        drawLine(Color.White, Offset(x, (size.height - len) / 2), Offset(x, (size.height + len) / 2), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
    }
}
