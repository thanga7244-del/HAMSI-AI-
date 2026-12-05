
package com.hamsi.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HamsiAIApp()
        }
    }
}

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

@Composable
fun HamsiAIApp() {
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "வணக்கம்! நான் HAMSI AI. உங்களுக்கு எப்படி உதவலாம்?",
                false
            )
        )
    }

    val scope = rememberCoroutineScope()

    val purple = Color(0xFF8B5CF6)
    val background = Color(0xFF090B18)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF17112D),
                        background
                    )
                )
            )
            .padding(16.dp)
    ) {
        Text(
            text = "HAMSI AI",
            color = Color.White,
            fontSize = 28.sp
        )

        Text(
            text = "Your Intelligent AI Assistant",
            color = Color(0xFFB9A5FF),
            fontSize = 14.sp
        )

        Spacer(Modifier.height(18.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.isUser)
                        Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (message.isUser)
                            Color(0xFF6338C8)
                        else
                            Color(0xFF20243A),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 300.dp)
                    ) {
                        Text(
                            text = message.text,
                            color = Color.White,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (loading) {
                item {
                    Text(
                        "HAMSI AI பதில் தயாரிக்கிறது...",
                        color = Color.LightGray
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text("உங்கள் கேள்வியை எழுதுங்கள்...")
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = purple,
                    unfocusedBorderColor = Color.Gray
                )
            )

            Spacer(Modifier.width(8.dp))

            IconButton(
                onClick = {
                    val question = input.trim()

                    if (question.isNotEmpty() && !loading) {
                        messages.add(
                            ChatMessage(question, true)
                        )
                        input = ""
                        loading = true

                        scope.launch {
                            val answer = withContext(Dispatchers.IO) {
                                sendToHamsiAI(question)
                            }

                            messages.add(
                                ChatMessage(answer, false)
                            )
                            loading = false
                        }
                    }
                },
                enabled = !loading
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send",
                    tint = purple
                )
            }
        }
    }
}

suspend fun sendToHamsiAI(question: String): String {
    return try {
        val url = URL(
            "https://hamsi-ai-backend.onrender.com/api/chat"
        )

        val connection = url.openConnection() as HttpURLConnection

        connection.requestMethod = "POST"
        connection.connectTimeout = 20000
        connection.readTimeout = 60000
        connection.doOutput = true
        connection.setRequestProperty(
            "Content-Type",
            "application/json"
        )

        val body = JSONObject().apply {
            put("message", question)
        }

        connection.outputStream.use {
            it.write(body.toString().toByteArray(Charsets.UTF_8))
        }

        val responseCode = connection.responseCode

        val stream = if (responseCode in 200..299) {
            connection.inputStream
        } else {
            connection.errorStream
        }

        val response = stream.bufferedReader().use {
            it.readText()
        }

        connection.disconnect()

        if (responseCode !in 200..299) {
            "Server error: $responseCode - $response"
        } else {
            val json = JSONObject(response)
            json.optString(
                "reply",
                json.optString(
                    "response",
                    json.optString("message", response)
                )
            )
        }
    } catch (e: Exception) {
        "இணைப்பில் சிக்கல் ஏற்பட்டுள்ளது: ${e.message}"
    }
}
