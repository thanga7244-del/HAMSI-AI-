package com.hamsi.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val messages = remember {
        mutableStateListOf(ChatMessage("assistant", "வணக்கம்! நான் HAMSI AI. உங்களுக்கு என்ன உதவி வேண்டும்?"))
    }
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("chat") }
    var language by remember { mutableStateOf("Python") }
    var languageMenu by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val modes = listOf("chat" to "AI Chat", "code" to "Code", "website" to "Website", "android" to "Android App")
    val languages = listOf("Python", "Kotlin", "Java", "JavaScript", "HTML/CSS", "C++", "C#")

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Navy, surface = Panel, primary = Purple,
            secondary = Cyan, onBackground = Color.White, onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Navy,
            topBar = {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF201044), Color(0xFF10243A))))
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, null, tint = Cyan, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("HAMSI AI", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Your intelligent coding assistant", fontSize = 12.sp, color = Color.LightGray)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        modes.forEach { (value, label) ->
                            FilterChip(
                                selected = mode == value,
                                onClick = { mode = value; error = null },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Purple, selectedLabelColor = Color.White,
                                    containerColor = Panel, labelColor = Color.LightGray
                                )
                            )
                        }
                    }
                    if (mode == "code") {
                        Spacer(Modifier.height(10.dp))
                        Text("CODE STUDIO  •  Choose language", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Box {
                            OutlinedButton(
                                onClick = { languageMenu = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(language, color = Color.White)
                                Text("  ▼", color = Cyan)
                            }
                            DropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                                languages.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item) },
                                        onClick = { language = item; languageMenu = false }
                                    )
                                }
                            }
                        }
                        Text("உங்கள் தேவையை எழுதுங்கள். HAMSI AI code உருவாக்க உதவும்.", color = Color.LightGray, fontSize = 11.sp)
                    }
                }
            },
            bottomBar = {
                Column(
                    Modifier.fillMaxWidth().background(Panel)
                        .navigationBarsPadding().padding(12.dp)
                ) {
                    error?.let { Text(it, color = Color(0xFFFF8D8D), fontSize = 12.sp); Spacer(Modifier.height(6.dp)) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.weight(1f)
                                .background(Color(0xFF222640), RoundedCornerShape(22.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                            decorationBox = { inner ->
                                Box {
                                    if (input.isEmpty()) {
                                        Text(
                                            if (mode == "code") "$language code என்ன செய்ய வேண்டும்?"
                                            else "HAMSI AI-யிடம் கேளுங்கள்...",
                                            color = Color.Gray
                                        )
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
                                        val answer = askHamsi(messages.toList(), mode, language)
                                        messages.add(ChatMessage("assistant", answer))
                                    } catch (e: Exception) {
                                        error = "இணைப்பில் சிக்கல்: ${e.message ?: "மீண்டும் முயற்சிக்கவும்"}"
                                        messages.add(ChatMessage("assistant", "மன்னிக்கவும், இப்போது பதில் பெற முடியவில்லை. Backend இயங்குகிறதா என்று சரிபார்த்து மீண்டும் முயற்சிக்கவும்."))
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = if (input.isNotBlank() && !busy) Cyan else Color.Gray)
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp),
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
                            Modifier.widthIn(max = 330.dp)
                                .background(if (mine) Color(0xFF39266C) else Panel, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (mine) "You" else "HAMSI AI",
                                    color = if (mine) Color(0xFFD7C8FF) else Cyan,
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.weight(1f))
                                if (!mine) {
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("HAMSI AI response", message.content))
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy response", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(message.content, color = Color.White, fontSize = 14.sp, lineHeight = 21.sp)
                        }
                    }
                }
                if (busy) item {
                    Text("HAMSI AI பதில் தயார் செய்கிறது...", color = Cyan, modifier = Modifier.padding(8.dp))
                }
            }
        }
    }
}

private suspend fun askHamsi(history: List<ChatMessage>, mode: String, language: String): String =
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
            history.takeLast(30).forEachIndexed { index, msg ->
                var content = msg.content
                if (mode == "code" && msg.role == "user" && index == history.lastIndex) {
                    content = "Programming language: $language.\n" +
                        "Task: $content\n" +
                        "Give complete runnable code, a brief explanation, setup steps, and likely error checks. " +
                        "Do not claim execution unless actually run."
                }
                items.put(JSONObject().put("role", msg.role).put("content", content))
            }
            val payload = JSONObject().put("messages", items).put("mode", mode)
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(body).optString("detail") }.getOrDefault(body)
                throw IllegalStateException("HTTP $code: $detail")
            }
            JSONObject(body).optString("answer").ifBlank { "பதில் காலியாக உள்ளது. மீண்டும் முயற்சிக்கவும்." }
        } finally {
            connection.disconnect()
        }
    }
