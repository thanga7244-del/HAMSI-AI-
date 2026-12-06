package com.hamsi.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.filled.Preview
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
import androidx.compose.ui.viewinterop.AndroidView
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

private enum class WebsiteTab { HTML, CSS, JS }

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
        mutableStateListOf(ChatMessage("assistant", "வணக்கம்! நான் HAMSI AI. உங்களுக்கு என்ன உதவி வேண்டும்?"))
    }
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("chat") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var websiteOpen by remember { mutableStateOf(false) }
    var websitePreview by remember { mutableStateOf(false) }
    var websiteTab by remember { mutableStateOf(WebsiteTab.HTML) }
    var editorCode by remember { mutableStateOf("# HAMSI AI Code Editor\n\nprint('Hello HAMSI AI!')\n") }
    var htmlCode by remember { mutableStateOf("""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>My HAMSI Website</title>
  <link rel="stylesheet" href="style.css">
</head>
<body>
  <main class="container">
    <h1>Welcome to HAMSI AI</h1>
    <p>Your website preview is ready.</p>
    <button id="helloButton">Click me</button>
  </main>
  <script src="script.js"></script>
</body>
</html>
""") }
    var cssCode by remember { mutableStateOf("""body {
  margin: 0;
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: #090b18;
  color: white;
  font-family: Arial, sans-serif;
}
.container { text-align: center; padding: 24px; }
button { background: #875bff; color: white; border: 0; padding: 12px 20px; border-radius: 10px; }
""") }
    var jsCode by remember { mutableStateOf("document.getElementById('helloButton')?.addEventListener('click', () => alert('Hello from HAMSI AI!'));\n") }
    val scope = rememberCoroutineScope()

    val saveCodeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-python")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(editorCode.toByteArray(Charsets.UTF_8)) }
                ?: error("Unable to open file")
        }.onSuccess { Toast.makeText(context, "Code file saved", Toast.LENGTH_LONG).show() }
            .onFailure { Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_LONG).show() }
    }
    val saveHtmlLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri ->
        if (uri != null) saveText(context, uri, htmlCode)
    }
    val saveCssLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/css")) { uri ->
        if (uri != null) saveText(context, uri, cssCode)
    }
    val saveJsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/javascript")) { uri ->
        if (uri != null) saveText(context, uri, jsCode)
    }

    fun copyText(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }
    fun sendPrompt(prompt: String) {
        if (prompt.isBlank() || busy) return
        error = null
        messages.add(ChatMessage("user", prompt))
        busy = true
        scope.launch {
            try {
                val answer = askHamsi(messages.toList(), mode)
                messages.add(ChatMessage("assistant", answer))
                if (mode == "website") {
                    val generatedHtml = extractCodeBlock(answer, "html|htm")
                    val generatedCss = extractCodeBlock(answer, "css")
                    val generatedJs = extractCodeBlock(answer, "javascript|js")
                    var foundCode = false
                    if (!generatedHtml.isNullOrBlank()) { htmlCode = generatedHtml.trim(); foundCode = true }
                    if (!generatedCss.isNullOrBlank()) { cssCode = generatedCss.trim(); foundCode = true }
                    if (!generatedJs.isNullOrBlank()) { jsCode = generatedJs.trim(); foundCode = true }
                    if (foundCode) {
                        websiteOpen = true
                        websitePreview = false
                        websiteTab = when {
                            !generatedHtml.isNullOrBlank() -> WebsiteTab.HTML
                            !generatedCss.isNullOrBlank() -> WebsiteTab.CSS
                            else -> WebsiteTab.JS
                        }
                        Toast.makeText(context, "AI code Website Builder-ல் சேர்க்கப்பட்டது", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                error = "இணைப்பில் சிக்கல்: ${e.message ?: "மீண்டும் முயற்சிக்கவும்"}"
                messages.add(ChatMessage("assistant", "மன்னிக்கவும், இப்போது பதில் பெற முடியவில்லை. Backend இயங்குகிறதா என்று சரிபார்த்து மீண்டும் முயற்சிக்கவும்."))
            } finally { busy = false }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Navy, surface = Panel, primary = Purple, secondary = Cyan,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Navy,
            topBar = {
                Column(
                    Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF201044), Color(0xFF10243A)))).padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (editorOpen || websiteOpen) {
                            IconButton(onClick = {
                                if (websitePreview) websitePreview = false
                                else { editorOpen = false; websiteOpen = false }
                            }) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
                        } else Icon(Icons.Default.AutoAwesome, null, tint = Cyan, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("HAMSI AI", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                when { websitePreview -> "Website Preview"; websiteOpen -> "Website Builder"; editorOpen -> "Code Editor"; else -> "Your intelligent coding assistant" },
                                fontSize = 12.sp, color = Color.LightGray
                            )
                        }
                    }
                    if (!editorOpen && !websiteOpen) {
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("chat" to "AI Chat", "code" to "Code", "website" to "Website", "android" to "Android App").forEach { (value, label) ->
                                FilterChip(selected = mode == value, onClick = { mode = value }, label = { Text(label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Purple, selectedLabelColor = Color.White, containerColor = Panel, labelColor = Color.LightGray))
                            }
                        }
                        if (mode == "code" || mode == "website") {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (mode == "code") Button(onClick = { editorOpen = true }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("Open Code Editor") }
                                if (mode == "website") Button(onClick = { websiteOpen = true }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("Open Website Builder") }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!editorOpen && !websiteOpen) {
                    Column(Modifier.fillMaxWidth().background(Panel).navigationBarsPadding().padding(12.dp)) {
                        error?.let { Text(it, color = Color(0xFFFF8D8D), fontSize = 12.sp); Spacer(Modifier.height(6.dp)) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f).background(Color(0xFF222640), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
                                textStyle = TextStyle(color = Color.White, fontSize = 15.sp), decorationBox = { inner -> Box { if (input.isEmpty()) Text("HAMSI AI-யிடம் கேளுங்கள்...", color = Color.Gray); inner() } })
                            Spacer(Modifier.width(8.dp))
                            IconButton(enabled = !busy && input.isNotBlank(), onClick = { val prompt = input.trim(); input = ""; sendPrompt(prompt) }) {
                                Icon(Icons.Default.Send, "Send", tint = if (input.isNotBlank() && !busy) Cyan else Color.Gray)
                            }
                        }
                    }
                }
            }
        ) { padding ->
            when {
                websiteOpen -> WebsiteBuilder(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    html = htmlCode, onHtml = { htmlCode = it }, css = cssCode, onCss = { cssCode = it },
                    js = jsCode, onJs = { jsCode = it }, tab = websiteTab, onTab = { websiteTab = it },
                    preview = websitePreview, onPreview = { websitePreview = it },
                    onSaveHtml = { saveHtmlLauncher.launch("index.html") },
                    onSaveCss = { saveCssLauncher.launch("style.css") }, onSaveJs = { saveJsLauncher.launch("script.js") },
                    onCopy = { label, value -> copyText(label, value) }
                )
                editorOpen -> Column(Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
                    Text("உங்கள் code-ஐ இங்கே எழுதலாம் அல்லது திருத்தலாம்.", color = Cyan, fontSize = 14.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copyText("HAMSI AI code", editorCode) }) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(5.dp)); Text("Copy") }
                        OutlinedButton(onClick = { saveCodeLauncher.launch("hamsi_code.py") }) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(5.dp)); Text("Save") }
                        OutlinedButton(onClick = { Toast.makeText(context, "Code Run செய்ய பாதுகாப்பான backend execution service இன்னும் இணைக்கப்படவில்லை.", Toast.LENGTH_LONG).show() }) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(5.dp)); Text("Run") }
                    }
                    Spacer(Modifier.height(10.dp))
                    BasicTextField(value = editorCode, onValueChange = { editorCode = it }, modifier = Modifier.fillMaxSize().background(Color(0xFF101426), RoundedCornerShape(12.dp)).padding(14.dp),
                        textStyle = TextStyle(color = Color(0xFFE7EAF5), fontSize = 14.sp, lineHeight = 21.sp))
                }
                else -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(messages) { message ->
                        val mine = message.role == "user"
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Column(Modifier.widthIn(max = 310.dp).background(if (mine) Color(0xFF39266C) else Panel, RoundedCornerShape(18.dp)).padding(14.dp)) {
                                Text(if (mine) "You" else "HAMSI AI", color = if (mine) Color(0xFFD7C8FF) else Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(5.dp)); Text(message.content, color = Color.White, fontSize = 14.sp, lineHeight = 21.sp)
                            }
                        }
                    }
                    if (busy) item { Text("HAMSI AI பதில் தயார் செய்கிறது...", color = Cyan, modifier = Modifier.padding(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun WebsiteBuilder(
    modifier: Modifier, html: String, onHtml: (String) -> Unit, css: String, onCss: (String) -> Unit,
    js: String, onJs: (String) -> Unit, tab: WebsiteTab, onTab: (WebsiteTab) -> Unit,
    preview: Boolean, onPreview: (Boolean) -> Unit, onSaveHtml: () -> Unit, onSaveCss: () -> Unit,
    onSaveJs: () -> Unit, onCopy: (String, String) -> Unit
) {
    Column(modifier.padding(12.dp)) {
        if (preview) {
            Text("உங்கள் website preview", color = Cyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            AndroidView(
                modifier = Modifier.fillMaxSize().background(Color.White, RoundedCornerShape(12.dp)),
                factory = { ctx -> WebView(ctx).apply { webViewClient = WebViewClient(); settings.javaScriptEnabled = true; settings.domStorageEnabled = false } },
                update = { webView ->
                    val fullHtml = html.replace("</head>", "<style>\n$css\n</style>\n</head>")
                        .replace("</body>", "<script>\n$js\n</script>\n</body>")
                    webView.loadDataWithBaseURL("https://localhost/", fullHtml, "text/html", "UTF-8", null)
                }
            )
        } else {
            Text("HTML, CSS, JavaScript code-ஐ தனித்தனியாக edit செய்து preview பார்க்கலாம்.", color = Cyan, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(WebsiteTab.HTML, WebsiteTab.CSS, WebsiteTab.JS).forEach { item ->
                    FilterChip(selected = tab == item, onClick = { onTab(item) }, label = { Text(item.name) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Purple, selectedLabelColor = Color.White, containerColor = Panel, labelColor = Color.LightGray))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { when (tab) { WebsiteTab.HTML -> onCopy("HTML", html); WebsiteTab.CSS -> onCopy("CSS", css); WebsiteTab.JS -> onCopy("JavaScript", js) } }) { Icon(Icons.Default.ContentCopy, null); Text("Copy") }
                OutlinedButton(onClick = { when (tab) { WebsiteTab.HTML -> onSaveHtml(); WebsiteTab.CSS -> onSaveCss(); WebsiteTab.JS -> onSaveJs() } }) { Icon(Icons.Default.Save, null); Text("Save") }
                Button(onClick = { onPreview(true) }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Icon(Icons.Default.Preview, null); Text("Preview") }
            }
            Spacer(Modifier.height(10.dp))
            val current = when (tab) { WebsiteTab.HTML -> html; WebsiteTab.CSS -> css; WebsiteTab.JS -> js }
            BasicTextField(value = current, onValueChange = { value -> when (tab) { WebsiteTab.HTML -> onHtml(value); WebsiteTab.CSS -> onCss(value); WebsiteTab.JS -> onJs(value) } },
                modifier = Modifier.fillMaxSize().background(Color(0xFF101426), RoundedCornerShape(12.dp)).padding(14.dp),
                textStyle = TextStyle(color = Color(0xFFE7EAF5), fontSize = 13.sp, lineHeight = 20.sp))
        }
    }
}

private fun extractCodeBlock(answer: String, languagePattern: String): String? {
    val pattern = Regex("(?is)```\\s*(?:$languagePattern)\\s*\\r?\\n(.*?)```")
    return pattern.find(answer)?.groupValues?.getOrNull(1)?.trim()
}

private fun saveText(context: Context, uri: android.net.Uri, text: String) {
    runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } ?: error("Unable to open file") }
        .onSuccess { Toast.makeText(context, "File saved", Toast.LENGTH_LONG).show() }
        .onFailure { Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_LONG).show() }
}

private suspend fun askHamsi(history: List<ChatMessage>, mode: String): String = withContext(Dispatchers.IO) {
    val connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"; connectTimeout = 20000; readTimeout = 90000; doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
    }
    try {
        val items = JSONArray()
        val recentHistory = history.takeLast(30)
        recentHistory.forEachIndexed { index, msg ->
            val isLastMessage = index == recentHistory.lastIndex
            val content = if (mode == "website" && msg.role == "user" && isLastMessage) {
                msg.content + "\n\nIMPORTANT: Return the complete website source in three separate fenced code blocks, labelled exactly ```html, ```css, and ```javascript. Include all three blocks. Keep explanations outside the code blocks."
            } else msg.content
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
    } finally { connection.disconnect() }
}
