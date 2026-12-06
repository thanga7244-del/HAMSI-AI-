package com.hamsi.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

private const val CHAT_API_URL = "https://hamsi-ai-backend.onrender.com/api/chat"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HamsiApp() }
    }
}

private data class ChatMessage(val text: String, val fromUser: Boolean)

@Composable
private fun HamsiApp() {
    val background = Color(0xFF080B16)
    val purple = Color(0xFF8B5CF6)
    val blue = Color(0xFF2563EB)
    val messages = remember {
        mutableStateListOf(
            ChatMessage("Vanakkam! Naan HAMSI AI. Ungalukku enna help venum?", false)
        )
    }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun sendMessage() {
        val prompt = input.trim()
        if (prompt.isEmpty() || loading) return
        messages.add(ChatMessage(prompt, true))
        input = ""
        loading = true
        error = null
        scope.launch {
            try {
                val answer = withContext(Dispatchers.IO) { callHamsiApi(prompt) }
                messages.add(ChatMessage(answer, false))
            } catch (e: Exception) {
                error = e.message ?: "Connection error. Please try again."
                messages.add(ChatMessage("Ippodhu server-ai connect panna mudiyavillai. Konjam neram kazhithu meendum try pannunga.", false))
            } finally {
                loading = false
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = purple,
        secondary = blue,
        background = background,
        surface = Color(0xFF12182A)
    )) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF11102A), background, Color(0xFF080B16))))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 18.dp)) {
                Box(
                    modifier = Modifier.size(46.dp).background(Brush.linearGradient(listOf(purple, blue)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("H", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("HAMSI AI", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Your intelligent coding assistant", color = Color(0xFFAAA9C7), fontSize = 12.sp)
                }
                Text("ONLINE", color = Color(0xFF6EE7B7), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Surface(
                color = Color(0x661A2140),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("AI CHAT", color = Color(0xFFB9A5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Ask. Build. Create.", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Code generation and project tools will be added in the next development steps.", color = Color(0xFFB8BED2), fontSize = 12.sp)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(messages) { message ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (message.fromUser) Color(0xFF423080) else Color(0xFF171E32),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Text(
                                message.text,
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
                if (loading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(17.dp), color = Color(0xFFB9A5FF), strokeWidth = 2.dp)
                            Spacer(Modifier.width(9.dp))
                            Text("HAMSI AI is thinking...", color = Color(0xFFB8BED2), fontSize = 12.sp)
                        }
                    }
                }
            }

            if (error != null) {
                Text("Connection: $error", color = Color(0xFFFCA5A5), fontSize = 11.sp, modifier = Modifier.padding(bottom = 6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF171D30), RoundedCornerShape(24.dp)).padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message HAMSI AI...", color = Color(0xFF858CA5), fontSize = 14.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = Color(0xFFB9A5FF)
                    ),
                    maxLines = 4
                )
                Button(
                    onClick = { sendMessage() },
                    enabled = !loading && input.isNotBlank(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = purple)
                ) {
                    Text("➤", color = Color.White, fontSize = 20.sp)
                }
            }
            Text("HAMSI AI • Android", color = Color(0xFF6E7690), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 9.dp, bottom = 4.dp))
        }
    }
}

private fun callHamsiApi(message: String): String {
    val connection = (URL(CHAT_API_URL).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 20000
        readTimeout = 60000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
    }

    try {
        val body = JSONObject().put("message", message).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IllegalStateException("Server returned HTTP $status: ${responseText.take(250)}")

        val json = JSONObject(responseText)
        val keys = listOf("reply", "response", "answer", "message", "text", "output")
        for (key in keys) {
            val value = json.opt(key)
            if (value is String && value.isNotBlank()) return value
        }
        return responseText.ifBlank { "Server response empty-a irukku." }
    } finally {
        connection.disconnect()
    }
}
