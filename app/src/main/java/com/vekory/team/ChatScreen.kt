package com.vekory.team

import android.content.Context
import android.net.Uri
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
        Engine(EngineConfig(modelPath = file(context).path, backend = backend, cacheDir = context.cacheDir.path))
            .also { it.initialize() }

    fun import(context: Context, uri: Uri) = run("Loading...") {
        val temp = File(context.filesDir, "model.tmp")
        context.contentResolver.openInputStream(uri)!!.use { i -> temp.outputStream().use { i.copyTo(it) } }
        chat?.close(); engine?.close(); chat = null; engine = null
        check(temp.renameTo(file(context)))
    }

    fun send(context: Context, text: String) = run("بيفكر...") {
        if (chat == null) {
            val e = runCatching { start(context, Backend.GPU()) }.getOrElse { start(context, Backend.CPU()) }
            engine = e
            chat = e.createConversation()
        }
        messages.add("إنت: $text")
        messages.add("Vekory: ")
        val last = messages.lastIndex
        chat!!.sendMessageAsync(text).collect { messages[last] = messages[last] + it.toString() }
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
    var ready by remember { mutableStateOf(LocalAI.file(context).exists()) }
    LaunchedEffect(LocalAI.busy) { ready = LocalAI.file(context).exists() }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) LocalAI.import(context.applicationContext, it)
    }
    Column(Modifier.fillMaxSize().imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!ready) GlassButton("اختار ملف الموديل (litertlm)") { pick.launch(arrayOf("*/*")) }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LocalAI.messages) {
                SelectionContainer {
                    Text(it, Modifier.fillMaxWidth().glass(18).padding(14.dp).animateContentSize(), color = Ink)
                }
            }
        }
        if (LocalAI.status.isNotEmpty()) Text(LocalAI.status, color = Ink)
        if (LocalAI.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (ready) {
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("اكتب رسالتك") },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink, unfocusedTextColor = Ink))
            GlassButton("إرسال") {
                if (text.isNotBlank() && !LocalAI.busy) { LocalAI.send(context.applicationContext, text); text = "" }
            }
        }
    }
}
