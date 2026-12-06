package com.hamsi.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val API_URL = "https://hamsi-ai-backend.onrender.com/api/chat"
private val Navy = Color(0xFF090B18)
private val Panel = Color(0xFF15182B)
private val Purple = Color(0xFF875BFF)
private val Cyan = Color(0xFF45D9F5)

data class ChatMessage(val role: String, val content: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HamsiApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HamsiApp() {
    val context = LocalContext.current
    val messages = remember {
        mutableStateListOf(
            ChatMessage("assistant", "வணக்கம்! நான் HAMSI AI. உங்களுக்கு என்ன உதவி வேண்டும்?")
        )
    }
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("chat") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var editorCode by remember { mutableStateOf("# HAMSI AI Code Editor\n\nprint('Hello HAMSI AI!')\n") }
    val scope = rememberCoroutineScope()

    val saveCodeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-python")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(editorCode.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open file")
            }.onSuccess {
                Toast.makeText(context, "Code file saved", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun copyCode() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("HAMSI AI code", editorCode))
        Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Navy,
            surface = Panel,
            primary = Purple,
            secondary = Cyan,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Navy,
            topBar = {
                Column(
                    Modifier.fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF201044), Color(0xFF10243A))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (editorOpen) {
                            IconButton(onClick = { editorOpen = false }) {
                                Icon(Icons.Default.ArrowBack, "Back", tint = Color.White)
                            }
                        } else {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Cyan,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "HAMSI AI",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                if (editorOpen) "Code Editor" else "Your intelligent coding assistant",
                                fontSize = 12.sp,
                                color = Color.LightGray
                            )
                        }
                    }

                    if (!editorOpen) {
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "chat" to "AI Chat",
                                "code" to "Code",
                                "website" to "Website",
                                "android" to "Android App"
                            ).forEach { (value, label) ->
                                FilterChip(
                                    selected = mode == value,
                                    onClick = { mode = value },
                                    label = { Text(label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Purple,
                                        selectedLabelColor = Color.White,
                                        containerColor = Panel,
                                        labelColor = Color.LightGray
                                    )
                                )
                            }
                        }
                        if (mode == "code") {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { editorOpen = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Purple)
                            ) {
                                Text("Open Code Editor")
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!editorOpen) {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Panel)
                            .navigationBarsPadding()
                            .padding(12.dp)
                    ) {
                        error?.let {
                            Text(it, color = Color(0xFFFF8D8D), fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.weight(1f)
                                    .background(Color(0xFF222640), RoundedCornerShape(22.dp))
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                                decorationBox = { inner ->
                                    Box {
                                        if (input.isEmpty()) {
                                            Text("HAMSI AI-யிடம் கேளுங்கள்...", color = Color.Gray)
                                        }
                                        inner()
                                    }
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                enabled = !busy && input.isNotBlank(),
                                onClick = {
                                    val prompt = input.trim()
                                    input = ""
                                    error = null
                                    messages.add(ChatMessage("user", prompt))
                                    busy = true
                                    scope.launch {
                                        try {
                                            val answer = askHamsi(messages.toList(), mode)
                                            messages.add(ChatMessage("assistant", answer))
                                        } catch (e: Exception) {
                                            error = "இணைப்பில் சிக்கல்: ${e.message ?: "மீண்டும் முயற்சிக்கவும்"}"
                                            messages.add(
                                                ChatMessage(
                                                    "assistant",
                                                    "மன்னிக்கவும், இப்போது பதில் பெற முடியவில்லை. Backend இயங்குகிறதா என்று சரிபார்த்து மீண்டும் முயற்சிக்கவும்."
                                                )
                                            )
                                        } finally {
                                            busy = false
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Default.Send,
                                    contentDescription = "Send",
                                    tint = if (input.isNotBlank() && !busy) Cyan else Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            if (editorOpen) {
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(12.dp)
                ) {
                    Text(
                        "உங்கள் code-ஐ இங்கே எழுதலாம் அல்லது திருத்தலாம்.",
                        color = Cyan,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copyCode() }) {
                            Icon(Icons.Default.ContentCopy, null)
                            Spacer(Modifier.width(5.dp))
                            Text("Copy")
                        }
                        OutlinedButton(onClick = { saveCodeLauncher.launch("hamsi_code.py") }) {
                            Icon(Icons.Default.Save, null)
                            Spacer(Modifier.width(5.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = {
                                Toast.makeText(
                                    context,
                                    "Code Run செய்ய backend execution service இன்னும் இணைக்கப்படவில்லை.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        ) {
                            Icon(Icons.Default.PlayArrow, null)
                            Spacer(Modifier.width(5.dp))
                            Text("Run")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BasicTextField(
                        value = editorCode,
                        onValueChange = { editorCode = it },
                        modifier = Modifier.fillMaxSize()
                            .background(Color(0xFF101426), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        textStyle = TextStyle(
                            color = Color(0xFFE7EAF5),
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages) { message ->
                        val mine = message.role == "user"
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                        ) {
                            Column(
                                Modifier.widthIn(max = 310.dp)
                                    .background(
                                        if (mine) Color(0xFF39266C) else Panel,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .padding(14.dp)
                            ) {
                                Text(
                                    if (mine) "You" else "HAMSI AI",
                                    color = if (mine) Color(0xFFD7C8FF) else Cyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    message.content,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp
                                )
                            }
                        }
                    }
                    if (busy) {
                        item {
                            Text(
                                "HAMSI AI பதில் தயார் செய்கிறது...",
                                color = Cyan,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun askHamsi(history: List<ChatMessage>, mode: String): String =
    withContext(Dispatchers.IO) {
        val connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 90000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            val items = JSONArray()
            history.takeLast(30).forEach { msg ->
                items.put(JSONObject().put("role", msg.role).put("content", msg.content))
            }
            val payload = JSONObject().put("messages", items).put("mode", mode)
            connection.outputStream.use {
                it.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) {
                val detail = runCatching {
                    JSONObject(body).optString("detail")
                }.getOrDefault(body)
                throw IllegalStateException("HTTP $code: $detail")
            }
            JSONObject(body).optString("answer")
                .ifBlank { "பதில் காலியாக உள்ளது. மீண்டும் முயற்சிக்கவும்." }
        } finally {
            connection.disconnect()
        }
    }
