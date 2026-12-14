package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.CodeFile
import com.example.core.Conversation
import com.example.core.EditorialSubject
import com.example.core.MemoryItem
import com.example.core.NovaDestination
import com.example.core.NovaEditorialAssets
import com.example.core.ResearchSession
import com.example.core.UserProfile
import com.example.core.WorkspaceDocument
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
    userProfile: UserProfile?,
    conversations: List<Conversation>,
    documents: List<WorkspaceDocument>,
    codeFiles: List<CodeFile>,
    memories: List<MemoryItem>,
    researchSessions: List<ResearchSession>,
    onNavigate: (NovaDestination) -> Unit,
    onQuickPrompt: (String) -> Unit,
    onSelectConversation: (String) -> Unit,
    onExploreInChat: (EditorialSubject) -> Unit,
    onExploreInResearch: (EditorialSubject) -> Unit
) {
    var quickPrompt by remember { mutableStateOf("") }
    val todayLabel = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }
    val firstName = userProfile?.displayName?.split(' ')?.firstOrNull().orEmpty().ifBlank { "Explorer" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 1040.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Welcome & Quick Prompt Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NovaStatusChip(text = todayLabel, color = NovaAuroraMint)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Welcome back, $firstName",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = NovaStellarWhite
                    )
                    Text(
                        text = "Your Cosmic Aurora AI workspace is synced and ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NovaMutedText
                    )
                }
            }

            // Quick Ask Bar
            NovaGlassCard(highlighted = true) {
                Text(
                    text = "LAUNCH A THOUGHT",
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaElectricCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = quickPrompt,
                        onValueChange = { quickPrompt = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("overview_quick_prompt_input"),
                        placeholder = { Text("Ask NOVA AI anything or launch a task...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle,
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle
                        )
                    )
                    Button(
                        onClick = {
                            val trimmed = quickPrompt.trim()
                            if (trimmed.isNotEmpty()) {
                                quickPrompt = ""
                                onQuickPrompt(trimmed)
                            }
                        },
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("overview_quick_send_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElectricCyan,
                            contentColor = NovaDeepSpaceNavy
                        )
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = "Send prompt to AI Chat")
                    }
                }
            }

            // Hero Editorial Showcase (Saturn)
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = NovaNebulaNavy,
                border = BorderStroke(1.dp, NovaOutlineGlow)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = NovaEditorialAssets.saturn.imageUrl,
                        contentDescription = "${NovaEditorialAssets.saturn.title} — ${NovaEditorialAssets.saturn.attribution}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        NovaDeepSpaceNavy.copy(alpha = 0.94f),
                                        NovaDeepSpaceNavy.copy(alpha = 0.72f),
                                        NovaDeepSpaceNavy.copy(alpha = 0.25f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NovaStatusChip(text = "COSMIC AURORA PLATFORM", color = NovaElectricCyan)
                        Text(
                            text = "Think deeper. Explore further.",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = NovaStellarWhite
                        )
                        Text(
                            text = "Conversational AI, Code Studio, Document Intelligence, Live Research, Memory, and Image Studio in one unified workspace.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaStellarWhite.copy(alpha = 0.88f)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onNavigate(NovaDestination.CHAT) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("overview_start_chat_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NovaElectricCyan,
                                    contentColor = NovaDeepSpaceNavy
                                )
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open AI Chat")
                            }
                            OutlinedButton(
                                onClick = { onNavigate(NovaDestination.WORKBENCH) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("overview_open_workbench_button"),
                                border = BorderStroke(1.dp, NovaOutlineGlow)
                            ) {
                                Icon(Icons.Rounded.GridView, contentDescription = null, tint = NovaStellarWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Workbench", color = NovaStellarWhite)
                            }
                        }
                        Text(
                            text = NovaEditorialAssets.saturn.attribution,
                            style = MaterialTheme.typography.labelSmall,
                            color = NovaMutedText
                        )
                    }
                }
            }

            // Tool Grid
            Text(
                text = "Workspace Studios",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = NovaStellarWhite
            )

            val toolCards = listOf(
                ToolTileData("AI Chat", "${conversations.size} chats", "Stream multi-turn answers with Memory context & voice.", Icons.Rounded.AutoAwesome, NovaElectricCyan, NovaDestination.CHAT),
                ToolTileData("Documents", "${documents.size} files", "Upload PDF, DOCX, XLSX, CSV, TXT & ask multi-doc questions.", Icons.Rounded.Description, NovaAuroraMint, NovaDestination.DOCUMENTS),
                ToolTileData("Code Studio", "${codeFiles.size} scripts", "Edit, syntax-check, explain, review, and fix source files.", Icons.Rounded.Code, NovaCosmicViolet, NovaDestination.CODE_STUDIO),
                ToolTileData("Research", "${researchSessions.size} sessions", "Run live web research and synthesize cited briefings.", Icons.Rounded.TravelExplore, NovaElectricCyan, NovaDestination.RESEARCH),
                ToolTileData("Image Studio", "Nano Banana", "Generate visual concepts across four aspect ratios.", Icons.Rounded.Image, NovaCosmicViolet, NovaDestination.IMAGE_STUDIO),
                ToolTileData("Memory", "${memories.size} notes", "Pin preferences, goals, and project facts for NOVA.", Icons.Rounded.Psychology, NovaAuroraMint, NovaDestination.MEMORY)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 3
            ) {
                toolCards.forEach { tile ->
                    Surface(
                        modifier = Modifier
                            .widthIn(min = 160.dp, max = 330.dp)
                            .weight(1f, fill = false)
                            .clip(MaterialTheme.shapes.large)
                            .clickable { onNavigate(tile.destination) }
                            .testTag("overview_tool_${tile.destination.name.lowercase()}"),
                        shape = MaterialTheme.shapes.large,
                        color = NovaNebulaNavy.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, NovaOutlineSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(tile.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = tile.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                NovaStatusChip(text = tile.badge, color = tile.accent)
                            }
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = NovaStellarWhite
                            )
                            Text(
                                text = tile.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = NovaMutedText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Explore the NOVA Universe — 4 Real Photographic Elements
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Explore the NOVA Universe",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = NovaStellarWhite
                )
                Text(
                    text = "Four curated natural and astronomical studies — tap Ask NOVA or Research to explore with live AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaMutedText
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 2
            ) {
                NovaEditorialAssets.allSubjects.forEach { subject ->
                    EditorialDiscoveryCard(
                        subject = subject,
                        modifier = Modifier
                            .widthIn(min = 260.dp, max = 500.dp)
                            .weight(1f, fill = false),
                        onAskNova = { onExploreInChat(subject) },
                        onResearch = { onExploreInResearch(subject) }
                    )
                }
            }

            // Recent Activity & System Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NovaGlassCard(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Conversations",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaStellarWhite
                        )
                        TextButton(onClick = { onNavigate(NovaDestination.CHAT) }) {
                            Text("View all", color = NovaElectricCyan)
                        }
                    }
                    if (conversations.isEmpty()) {
                        Text(
                            text = "Start a conversation to see recent activity here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaMutedText
                        )
                    } else {
                        conversations.take(4).forEach { conv ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectConversation(conv.id) },
                                color = NovaSurfaceSubtle,
                                border = BorderStroke(1.dp, NovaOutlineSubtle)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NovaStellarWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = conv.lastMessage.orEmpty().ifBlank { "Open conversation" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NovaMutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = NovaElectricCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ToolTileData(
    val title: String,
    val badge: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color,
    val destination: NovaDestination
)

@Composable
private fun EditorialDiscoveryCard(
    subject: EditorialSubject,
    modifier: Modifier = Modifier,
    onAskNova: () -> Unit,
    onResearch: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = NovaNebulaNavy,
        border = BorderStroke(1.dp, NovaOutlineSubtle)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                AsyncImage(
                    model = subject.imageUrl,
                    contentDescription = "${subject.title} — ${subject.attribution}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, NovaDeepSpaceNavy.copy(alpha = 0.84f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = subject.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaElectricCyan
                    )
                    Text(
                        text = subject.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = NovaStellarWhite
                    )
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = subject.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaStellarWhite.copy(alpha = 0.9f)
                )
                Text(
                    text = subject.attribution,
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaMutedText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAskNova,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("explore_chat_${subject.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElevatedNavy,
                            contentColor = NovaElectricCyan
                        ),
                        border = BorderStroke(1.dp, NovaOutlineGlow)
                    ) {
                        Text("Ask NOVA")
                    }
                    OutlinedButton(
                        onClick = onResearch,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("explore_research_${subject.id}"),
                        border = BorderStroke(1.dp, NovaOutlineSubtle)
                    ) {
                        Text("Research", color = NovaStellarWhite)
                    }
                }
            }
        }
    }
}
