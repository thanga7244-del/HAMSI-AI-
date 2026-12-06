package com.hamsi.ai

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val API_URL = "https://hamsi-ai-backend.onrender.com/api/chat"
private val Navy = Color(0xFF090B18)
private val Panel = Color(0xFF15182B)
private val Purple = Color(0xFF875BFF)
private val Cyan = Color(0xFF45D9F5)
private val ALLOWED_EXT = setOf("kt", "kts", "java", "xml", "gradle", "properties", "py", "js", "ts", "html", "css", "json", "md", "txt", "yml", "yaml")
private const val MAX_FILES = 35
private const val MAX_FILE_CHARS = 45000
private const val MAX_TOTAL_CHARS = 220000

data class ChatMessage(val role: String, val content: String)
data class ProjectFile(val path: String, val content: String)
data class ProposedChange(val path: String, val content: String, val oldContent: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HamsiApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HamsiApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val messages = remember { mutableStateListOf(ChatMessage("assistant", "வணக்கம்! நான் HAMSI AI. உங்களுக்கு என்ன உதவி வேண்டும்?")) }
    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("chat") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var projectUri by remember { mutableStateOf<Uri?>(null) }
    var projectName by remember { mutableStateOf("Project Folder தேர்வு செய்யப்படவில்லை") }
    var goal by remember { mutableStateOf("") }
    var proposal by remember { mutableStateOf<List<ProposedChange>>(emptyList()) }
    var proposalSummary by remember { mutableStateOf("") }
    var proposalTests by remember { mutableStateOf<List<String>>(emptyList()) }
    val scope = rememberCoroutineScope()

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                projectUri = uri
                projectName = DocumentFile.fromTreeUri(context, uri)?.name ?: "Selected Project"
                proposal = emptyList()
                status = "Project Folder இணைக்கப்பட்டது: $projectName"
            } catch (e: Exception) {
                status = "Folder அனுமதி பெற முடியவில்லை: ${e.message}"
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Navy, surface = Panel, primary = Purple, secondary = Cyan,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Navy, topBar = {
            Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF201044), Color(0xFF10243A)))).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Cyan, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("HAMSI AI", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("AI Coding Assistant + Self-Modify Studio", fontSize = 11.sp, color = Color.LightGray)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = mode == "chat", onClick = { mode = "chat" }, label = { Text("AI Chat") })
                    FilterChip(selected = mode == "code", onClick = { mode = "code" }, label = { Text("Code") })
                    FilterChip(selected = mode == "self_modify", onClick = { mode = "self_modify" }, label = { Text("Self Modify") })
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (mode == "self_modify") {
                    Column(Modifier.fillMaxWidth().padding(12.dp).background(Panel, RoundedCornerShape(16.dp)).padding(12.dp)) {
                        Text("Android Project Self-Modify", color = Cyan, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(projectName, color = Color.LightGray, fontSize = 12.sp)
                        Button(onClick = { folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                            Text("1. Project Folder தேர்வு செய்")
                        }
                        BasicTextField(
                            value = goal, onValueChange = { goal = it },
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF222640), RoundedCornerShape(10.dp)).padding(12.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                            decorationBox = { inner ->
                                Box {
                                    if (goal.isEmpty()) Text("எதை மேம்படுத்த வேண்டும்? உதா: Project-ல் error fix செய்", color = Color.Gray)
                                    inner()
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            enabled = !busy && projectUri != null && goal.trim().length >= 5,
                            onClick = {
                                val uri = projectUri ?: return@Button
                                busy = true
                                status = "Project கோப்புகளைப் படிக்கிறது..."
                                proposal = emptyList()
                                scope.launch {
                                    try {
                                        val files = withContext(Dispatchers.IO) { readProject(context, uri) }
                                        if (files.isEmpty()) throw IllegalStateException("படிக்கக்கூடிய source files கிடைக்கவில்லை.")
                                        status = "${files.size} கோப்புகள் AI-க்கு அனுப்பப்படுகின்றன..."
                                        val result = createProposal(files, goal.trim())
                                        proposal = result.first
                                        proposalSummary = result.second.first
                                        proposalTests = result.second.second
                                        status = if (proposal.isEmpty()) "AI பாதுகாப்பான மாற்றம் பரிந்துரைக்கவில்லை." else "Preview தயாராகிவிட்டது. ஒவ்வொரு மாற்றத்தையும் சரிபார்."
                                    } catch (e: Exception) {
                                        status = "பிழை: ${e.message ?: "மீண்டும் முயற்சி செய்"}"
                                    } finally { busy = false }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("2. AI மாற்றத்தை உருவாக்கு") }

                        status?.let { Text(it, color = if (it.startsWith("பிழை")) Color(0xFFFF8D8D) else Cyan, fontSize = 12.sp) }

                        if (proposal.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Preview: $proposalSummary", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("மாற்றப்படும் கோப்புகள்: ${proposal.size}", color = Cyan, fontSize = 12.sp)
                            proposal.forEach { change ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(Color(0xFF20243B), RoundedCornerShape(10.dp)).padding(9.dp)) {
                                    Text(change.path, color = Cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("பழையது: ${change.oldContent.length} எழுத்துகள் → புதியது: ${change.content.length} எழுத்துகள்", color = Color.LightGray, fontSize = 11.sp)
                                    Text(change.content.take(500), color = Color.White, fontSize = 10.sp, lineHeight = 14.sp)
                                    if (change.content.length > 500) Text("... (முழு கோப்பு Save செய்யப்படும்)", color = Color.Gray, fontSize = 10.sp)
                                }
                            }
                            if (proposalTests.isNotEmpty()) {
                                Text("Save செய்த பிறகு சோதிக்க வேண்டியது:", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                proposalTests.forEach { Text("• $it", color = Color.LightGray, fontSize = 11.sp) }
                            }
                            Text("குறிப்பு: Save செய்வதற்கு முன் backup folder உருவாக்கப்படும். உன் அனுமதி இல்லாமல் கோப்புகள் மாற்றப்படாது.", color = Color(0xFFFFD479), fontSize = 11.sp)
                            Button(
                                onClick = {
                                    val uri = projectUri ?: return@Button
                                    busy = true
                                    scope.launch {
                                        try {
                                            val backup = withContext(Dispatchers.IO) { applyChanges(context, uri, proposal) }
                                            status = "மாற்றங்கள் சேமிக்கப்பட்டன. Backup: $backup"
                                            proposal = emptyList()
                                        } catch (e: Exception) {
                                            status = "Save பிழை: ${e.message}"
                                        } finally { busy = false }
                                    }
                                },
                                enabled = !busy && proposal.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF176B55)),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("3. நான் ஒப்புக்கொள்கிறேன் – Backup எடுத்து Save செய்") }
                            OutlinedButton(onClick = { proposal = emptyList(); status = "மாற்றம் நிராகரிக்கப்பட்டது." }, modifier = Modifier.fillMaxWidth()) {
                                Text("மாற்றத்தை நிராகரி")
                            }
                        }
                    }
                    Text("பாதுகாப்பு: .env, .git, build, node_modules மற்றும் APK கோப்புகள் மாற்றப்படாது.", color = Color.LightGray, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 14.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages) { message ->
                            val mine = message.role == "user"
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                                Column(
                                    Modifier.widthIn(max = 310.dp)
                                        .background(if (mine) Color(0xFF39266C) else Panel, RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    Text(if (mine) "You" else "HAMSI AI", color = if (mine) Color(0xFFD7C8FF) else Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(5.dp))
                                    Text(message.content, color = Color.White, fontSize = 14.sp, lineHeight = 21.sp)
                                }
                            }
                        }
                        if (busy) item { Text("HAMSI AI பதில் தயார் செய்கிறது...", color = Cyan) }
                    }
                    Column(Modifier.fillMaxWidth().background(Panel).navigationBarsPadding().padding(12.dp)) {
                        status?.let { Text(it, color = Cyan, fontSize = 11.sp) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                value = input, onValueChange = { input = it },
                                modifier = Modifier.weight(1f).background(Color(0xFF222640), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                                decorationBox = { inner -> Box { if (input.isEmpty()) Text("HAMSI AI-யிடம் கேளுங்கள்...", color = Color.Gray); inner() } }
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(enabled = !busy && input.isNotBlank(), onClick = {
                                val prompt = input.trim(); input = ""; messages.add(ChatMessage("user", prompt)); busy = true
                                scope.launch {
                                    try { messages.add(ChatMessage("assistant", askHamsi(messages.toList(), mode))) }
                                    catch (e: Exception) { status = "இணைப்பில் சிக்கல்: ${e.message}"; messages.add(ChatMessage("assistant", "Backend பதில் கிடைக்கவில்லை. மீண்டும் முயற்சிக்கவும்.")) }
                                    finally { busy = false }
                                }
                            }) { Icon(Icons.Default.Send, contentDescription = "Send", tint = Cyan) }
                        }
                    }
                }
            }
        }
    }
}

private fun readProject(context: android.content.Context, treeUri: Uri): List<ProjectFile> {
    val root = DocumentFile.fromTreeUri(context, treeUri) ?: error("Folder-ஐத் திறக்க முடியவில்லை")
    val output = mutableListOf<ProjectFile>()
    var total = 0
    val blocked = setOf(".git", ".gradle", "build", ".idea", ".hamsi-backups", "node_modules", ".venv")
    fun walk(dir: DocumentFile, prefix: String) {
        for (child in dir.listFiles()) {
            if (output.size >= MAX_FILES || total >= MAX_TOTAL_CHARS) return
            val name = child.name ?: continue
            if (child.isDirectory) {
                if (name !in blocked && !name.startsWith(".")) walk(child, if (prefix.isEmpty()) name else "$prefix/$name")
            } else {
                val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (ext in ALLOWED_EXT && name != ".env" && !name.contains("secret", true) && !name.contains("key", true)) {
                    if (child.length() > MAX_FILE_CHARS * 4L) continue
                    val text = context.contentResolver.openInputStream(child.uri)?.bufferedReader()?.use { it.readText() } ?: continue
                    if (text.length <= MAX_FILE_CHARS && total + text.length <= MAX_TOTAL_CHARS) {
                        val path = if (prefix.isEmpty()) name else "$prefix/$name"
                        output.add(ProjectFile(path, text)); total += text.length
                    }
                }
            }
        }
    }
    walk(root, "")
    return output
}

private suspend fun createProposal(files: List<ProjectFile>, goal: String): Pair<List<ProposedChange>, Pair<String, List<String>>> = withContext(Dispatchers.IO) {
    val source = JSONArray()
    files.forEach { source.put(JSONObject().put("path", it.path).put("content", it.content)) }
    val instruction = """
You are HAMSI AI's Android project code modification planner.
User goal: $goal
Selected project source files (JSON): $source

Return ONLY a valid JSON object with this schema:
{"summary":"short summary","tests":["test step"],"changes":[{"path":"exact existing path from supplied files","content":"complete replacement file content"}]}

Rules:
- Modify only paths exactly present in supplied files. Never invent new paths.
- Return complete replacement content for each changed file.
- Preserve unrelated existing features and package names.
- Never output secrets or ask for API keys.
- Do not add malware, hidden behavior, arbitrary shell execution, or code that disables security.
- Do not change Android permissions unless essential; explain in summary if needed.
- Keep response concise enough to fit.
- If uncertain, return empty changes and explain.
""".trimIndent()
    val answer = askHamsi(listOf(ChatMessage("user", instruction)), "self_modify")
    val cleaned = answer.replace(Regex("^```(?:json)?\\s*", RegexOption.IGNORE_CASE), "").replace(Regex("\\s*```$"), "").trim()
    val jsonText = cleaned.substring(cleaned.indexOf('{').coerceAtLeast(0), cleaned.lastIndexOf('}') + 1)
    val obj = JSONObject(jsonText)
    val allowed = files.associateBy { it.path }
    val changes = mutableListOf<ProposedChange>()
    val array = obj.optJSONArray("changes") ?: JSONArray()
    require(array.length() <= 12) { "AI அதிகமான கோப்புகளை மாற்ற முயன்றது." }
    for (i in 0 until array.length()) {
        val item = array.getJSONObject(i)
        val path = item.getString("path")
        val original = allowed[path] ?: error("தேர்ந்தெடுக்காத கோப்பை மாற்ற AI முயன்றது: $path")
        val content = item.getString("content")
        require(content.length <= MAX_FILE_CHARS * 2) { "புதிய கோப்பு மிகப் பெரியது: $path" }
        if (content != original.content) changes.add(ProposedChange(path, content, original.content))
    }
    val testsJson = obj.optJSONArray("tests") ?: JSONArray()
    val tests = (0 until testsJson.length()).map { testsJson.optString(it) }.take(12)
    Pair(changes, Pair(obj.optString("summary", "AI code changes"), tests))
}

private fun applyChanges(context: android.content.Context, treeUri: Uri, changes: List<ProposedChange>): String {
    require(changes.isNotEmpty()) { "மாற்றங்கள் இல்லை." }
    val root = DocumentFile.fromTreeUri(context, treeUri) ?: error("Project Folder கிடைக்கவில்லை")
    val backupName = ".hamsi-backups"
    val backupRoot = root.findFile(backupName) ?: root.createDirectory(backupName) ?: error("Backup Folder உருவாக்க முடியவில்லை")
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val backupFolder = backupRoot.createDirectory(stamp) ?: error("Backup subfolder உருவாக்க முடியவில்லை")

    // First create every backup. Do not write source files until all backups succeed.
    for (change in changes) {
        val original = findFile(root, change.path) ?: error("Source file காணவில்லை: ${change.path}")
        val backup = createNestedFile(backupFolder, change.path) ?: error("Backup file உருவாக்க முடியவில்லை: ${change.path}")
        val oldBytes = context.contentResolver.openInputStream(original.uri)?.use { it.readBytes() } ?: error("Backup படிக்க முடியவில்லை")
        context.contentResolver.openOutputStream(backup.uri, "w")?.use { it.write(oldBytes) } ?: error("Backup எழுத முடியவில்லை")
    }

    val written = mutableListOf<ProposedChange>()
    try {
        for (change in changes) {
            val target = findFile(root, change.path) ?: error("Target file காணவில்லை: ${change.path}")
            context.contentResolver.openOutputStream(target.uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(change.content) }
                ?: error("கோப்பில் எழுத முடியவில்லை: ${change.path}")
            written.add(change)
        }
    } catch (e: Exception) {
        // Best effort rollback from backups.
        for (change in written) {
            val backup = findFile(backupFolder, change.path) ?: continue
            val target = findFile(root, change.path) ?: continue
            val bytes = context.contentResolver.openInputStream(backup.uri)?.use { it.readBytes() } ?: continue
            context.contentResolver.openOutputStream(target.uri, "w")?.use { it.write(bytes) }
        }
        throw IllegalStateException("Save தோல்வி. Backup மூலம் பழைய கோப்புகளை மீட்டெடுக்க முயற்சி செய்தது. ${e.message}")
    }
    return "$backupName/$stamp"
}

private fun findFile(root: DocumentFile, relative: String): DocumentFile? {
    val parts = relative.split('/').filter { it.isNotBlank() }
    if (parts.isEmpty() || parts.any { it == "." || it == ".." || it.startsWith(".") }) return null
    var current = root
    for (part in parts.dropLast(1)) current = current.findFile(part)?.takeIf { it.isDirectory } ?: return null
    return current.findFile(parts.last())?.takeIf { it.isFile }
}

private fun createNestedFile(root: DocumentFile, relative: String): DocumentFile? {
    val parts = relative.split('/').filter { it.isNotBlank() }
    if (parts.isEmpty() || parts.any { it == "." || it == ".." || it.startsWith(".") }) return null
    var current = root
    for (part in parts.dropLast(1)) current = current.findFile(part)?.takeIf { it.isDirectory } ?: current.createDirectory(part) ?: return null
    return current.createFile("application/octet-stream", parts.last())
}

private suspend fun askHamsi(history: List<ChatMessage>, mode: String): String = withContext(Dispatchers.IO) {
    val connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 20000
        readTimeout = 120000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
    }
    try {
        val items = JSONArray()
        history.takeLast(30).forEach { msg -> items.put(JSONObject().put("role", msg.role).put("content", msg.content)) }
        val payload = JSONObject().put("messages", items).put("mode", mode)
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        if (code !in 200..299) {
            val detail = runCatching { JSONObject(body).optString("detail") }.getOrDefault(body)
            throw IllegalStateException("HTTP $code: $detail")
        }
        JSONObject(body).optString("answer").ifBlank { throw IllegalStateException("Backend answer காலியாக உள்ளது.") }
    } finally { connection.disconnect() }
}
