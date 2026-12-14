package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ChatMessage
import com.example.core.Conversation
import com.example.core.StreamState
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaStatusChip
import com.example.ui.components.StreamOutputCard
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaCosmicViolet
import com.example.ui.theme.NovaDeepSpaceNavy
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaElevatedNavy
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaNebulaNavy
import com.example.ui.theme.NovaOutlineGlow
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaStellarWhite
import com.example.ui.theme.NovaSurfaceSubtle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    conversations: List<Conversation>,
    activeConversationId: String?,
    messages: List<ChatMessage>,
    streamState: StreamState,
    voiceLocale: String,
    includeMemoryInChat: Boolean,
    onNewConversation: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onSendMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                val locale = if (voiceLocale.startsWith("sw")) Locale("sw", "TZ") else Locale.US
                instance?.language = locale
            }
        }
        instance
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                draft = if (draft.isBlank()) spoken else "$draft $spoken"
            }
        }
    }

    LaunchedEffect(messages.size, streamState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val isGenerating = streamState is StreamState.Loading || streamState is StreamState.Streaming

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Conversation Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Chat",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = NovaStellarWhite
                    )
                    Text(
                        text = if (includeMemoryInChat) "Memory context active · English & Kiswahili" else "Standard context · English & Kiswahili",
                        style = MaterialTheme.typography.bodySmall,
                        color = NovaAuroraMint
                    )
                }
                OutlinedButton(
                    onClick = onNewConversation,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_new_button"),
                    border = BorderStroke(1.dp, NovaOutlineGlow)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = NovaElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New chat", color = NovaStellarWhite)
                }
            }

            if (conversations.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    conversations.take(8).forEach { conv ->
                        val selected = conv.id == activeConversationId
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectConversation(conv.id) },
                            label = { Text(conv.title.take(26)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NovaElevatedNavy,
                                selectedLabelColor = NovaElectricCyan,
                                containerColor = NovaSurfaceSubtle,
                                labelColor = NovaMutedText
                            )
                        )
                    }
                }
            }

            // Message Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && streamState is StreamState.Idle) {
                    item {
                        NovaEmptyState(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Start a conversation with NOVA AI",
                            subtitle = "Ask questions, brainstorm strategies, write in English or Kiswahili, or tap a starter prompt below."
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val starters = listOf(
                                    "Summarize the main ring divisions of Saturn",
                                    "Niandikie mpango mfupi wa biashara ya kahawa",
                                    "Help me design a clean Kotlin coroutine retry pattern"
                                )
                                starters.forEach { starter ->
                                    OutlinedButton(
                                        onClick = { onSendMessage(starter) },
                                        border = BorderStroke(1.dp, NovaOutlineSubtle)
                                    ) {
                                        Text(starter, color = NovaStellarWhite, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id.ifBlank { "${it.role}_${it.content.hashCode()}" } }) { msg ->
                    val isUser = msg.role == "user"
                    val isSpeaking = speakingMessageId == msg.id
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 680.dp),
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isUser) 18.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 18.dp
                            ),
                            color = if (isUser) NovaElevatedNavy else NovaNebulaNavy,
                            border = BorderStroke(1.dp, if (isUser) NovaOutlineGlow else NovaOutlineSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isUser) "You" else "NOVA AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUser) NovaElectricCyan else NovaAuroraMint
                                    )
                                    if (!isUser) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!msg.model.isNullOrBlank()) {
                                                NovaStatusChip(text = msg.model, color = NovaCosmicViolet)
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (isSpeaking) {
                                                        tts.stop()
                                                        speakingMessageId = null
                                                    } else if (ttsReady) {
                                                        speakingMessageId = msg.id
                                                        tts.speak(msg.content, TextToSpeech.QUEUE_FLUSH, null, msg.id)
                                                    }
                                                },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = if (isSpeaking) "Stop reading aloud" else "Read message aloud",
                                                    tint = NovaElectricCyan,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NovaStellarWhite
                                )
                            }
                        }
                    }
                }

                if (streamState !is StreamState.Idle) {
                    item {
                        StreamOutputCard(
                            title = "NOVA AI",
                            streamState = streamState
                        )
                    }
                }
            }

            // Composer
            Surface(
                shape = MaterialTheme.shapes.large,
                color = NovaNebulaNavy,
                border = BorderStroke(1.dp, NovaOutlineGlow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLocale)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to NOVA AI")
                            }
                            runCatching { speechLauncher.launch(intent) }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice input",
                            tint = NovaElectricCyan
                        )
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                        placeholder = { Text("Message NOVA AI...") },
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle,
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle
                        )
                    )

                    Button(
                        onClick = {
                            val clean = draft.trim()
                            if (clean.isNotEmpty()) {
                                draft = ""
                                onSendMessage(clean)
                            }
                        },
                        enabled = !isGenerating && draft.isNotBlank(),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("chat_send_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElectricCyan,
                            contentColor = NovaDeepSpaceNavy
                        )
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = "Send message")
                    }
                }
            }
        }
    }
}
