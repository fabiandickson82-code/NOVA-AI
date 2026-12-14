package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.core.CodeFile
import com.example.core.Conversation
import com.example.core.EditorialSubject
import com.example.core.MemoryItem
import com.example.core.NovaDestination
import com.example.core.ResearchSession
import com.example.core.StreamState
import com.example.core.WorkspaceDocument
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaCosmicViolet
import com.example.ui.theme.NovaCrimsonError
import com.example.ui.theme.NovaDeepSpaceNavy
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaElevatedNavy
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaNebulaNavy
import com.example.ui.theme.NovaOutlineGlow
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaStellarWhite
import com.example.ui.theme.NovaSurfaceSubtle

@Composable
fun CosmicAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NovaDeepSpaceNavy)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NovaElectricCyan.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.15f, h * 0.10f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.15f, h * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NovaCosmicViolet.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.25f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.88f, h * 0.25f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NovaAuroraMint.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.92f),
                    radius = w * 0.75f
                ),
                radius = w * 0.75f,
                center = Offset(w * 0.50f, h * 0.92f)
            )
        }
        content()
    }
}

@Composable
fun NovaGlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = if (highlighted) NovaOutlineGlow else NovaOutlineSubtle
    val shape = MaterialTheme.shapes.large
    val cardModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else modifier

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = NovaNebulaNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun NovaToolHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    accentColor: Color = NovaElectricCyan,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = NovaStellarWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = NovaMutedText
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun NovaEditorialBanner(
    subject: EditorialSubject,
    badgeText: String = subject.category,
    height: Dp = 152.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = NovaNebulaNavy,
        border = BorderStroke(1.dp, NovaOutlineGlow)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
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
                        Brush.horizontalGradient(
                            listOf(
                                NovaDeepSpaceNavy.copy(alpha = 0.92f),
                                NovaDeepSpaceNavy.copy(alpha = 0.62f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NovaStatusChip(text = badgeText, color = NovaElectricCyan)
                Text(
                    text = subject.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = NovaStellarWhite
                )
                Text(
                    text = subject.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaStellarWhite.copy(alpha = 0.86f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subject.attribution,
                    style = MaterialTheme.typography.labelSmall,
                    color = NovaMutedText
                )
            }
        }
    }
}

@Composable
fun NovaStatusChip(
    text: String,
    color: Color = NovaAuroraMint,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun NovaEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    NovaGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(NovaElevatedNavy),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NovaElectricCyan,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = NovaStellarWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NovaMutedText
            )
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                action()
            }
        }
    }
}

@Composable
fun NovaShimmerBox(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp)
) {
    val transition = rememberInfiniteTransition(label = "nova_shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            NovaElevatedNavy,
            NovaElectricCyan.copy(alpha = 0.25f),
            NovaCosmicViolet.copy(alpha = 0.25f),
            NovaElevatedNavy
        ),
        start = Offset(progress * 600f - 300f, 0f),
        end = Offset(progress * 600f + 300f, 400f)
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun StreamOutputCard(
    title: String,
    streamState: StreamState,
    modifier: Modifier = Modifier
) {
    when (streamState) {
        StreamState.Idle -> Unit
        StreamState.Loading -> {
            NovaGlassCard(modifier = modifier.fillMaxWidth(), highlighted = true) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = NovaElectricCyan
                )
                NovaShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                )
            }
        }
        is StreamState.Streaming -> {
            NovaGlassCard(modifier = modifier.fillMaxWidth(), highlighted = true) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = NovaElectricCyan
                    )
                    NovaStatusChip(text = "Streaming", color = NovaAuroraMint)
                }
                Text(
                    text = streamState.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaStellarWhite
                )
            }
        }
        is StreamState.Success -> {
            NovaGlassCard(modifier = modifier.fillMaxWidth(), highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = NovaElectricCyan
                    )
                    if (streamState.model.isNotBlank()) {
                        NovaStatusChip(text = streamState.model, color = NovaAuroraMint)
                    }
                }
                Text(
                    text = streamState.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaStellarWhite
                )
            }
        }
        is StreamState.Error -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = NovaCrimsonError.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, NovaCrimsonError.copy(alpha = 0.5f))
            ) {
                Text(
                    text = streamState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NovaCrimsonError,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

private data class GlobalSearchMatch(
    val category: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onSelect: () -> Unit
)

@Composable
fun GlobalSearchDialog(
    conversations: List<Conversation>,
    documents: List<WorkspaceDocument>,
    codeFiles: List<CodeFile>,
    memories: List<MemoryItem>,
    researchSessions: List<ResearchSession>,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onNavigate: (NovaDestination) -> Unit,
    onSelectConversation: (String) -> Unit,
    onSelectCodeFile: (CodeFile) -> Unit,
    onSelectResearch: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val matches = remember(q, conversations, documents, codeFiles, memories, researchSessions, isAdmin) {
        val list = mutableListOf<GlobalSearchMatch>()
        NovaDestination.entries
            .filter { it != NovaDestination.ADMIN || isAdmin }
            .filter { q.isBlank() || it.label.lowercase().contains(q) }
            .forEach { dest ->
                list.add(
                    GlobalSearchMatch(
                        category = "Workspace Tool",
                        title = dest.label,
                        subtitle = "Jump to ${dest.label}",
                        icon = Icons.Rounded.AutoAwesome,
                        onSelect = { onNavigate(dest); onDismiss() }
                    )
                )
            }

        conversations
            .filter { q.isNotBlank() && (it.title.lowercase().contains(q) || it.lastMessage.orEmpty().lowercase().contains(q)) }
            .take(5)
            .forEach { conv ->
                list.add(
                    GlobalSearchMatch(
                        category = "Conversation",
                        title = conv.title,
                        subtitle = conv.lastMessage.orEmpty().ifBlank { "Saved AI conversation" },
                        icon = Icons.Rounded.AutoAwesome,
                        onSelect = { onSelectConversation(conv.id); onDismiss() }
                    )
                )
            }

        memories
            .filter { q.isNotBlank() && (it.title.lowercase().contains(q) || it.content.lowercase().contains(q)) }
            .take(5)
            .forEach { mem ->
                list.add(
                    GlobalSearchMatch(
                        category = "Memory · ${mem.category}",
                        title = mem.title,
                        subtitle = mem.content.take(90),
                        icon = Icons.Rounded.Psychology,
                        onSelect = { onNavigate(NovaDestination.MEMORY); onDismiss() }
                    )
                )
            }

        documents
            .filter { q.isNotBlank() && (it.filename.lowercase().contains(q) || it.content.lowercase().contains(q)) }
            .take(5)
            .forEach { doc ->
                list.add(
                    GlobalSearchMatch(
                        category = "Document",
                        title = doc.filename,
                        subtitle = "${doc.sizeBytes} bytes",
                        icon = Icons.Rounded.Description,
                        onSelect = { onNavigate(NovaDestination.DOCUMENTS); onDismiss() }
                    )
                )
            }

        codeFiles
            .filter { q.isNotBlank() && (it.filename.lowercase().contains(q) || it.content.lowercase().contains(q)) }
            .take(5)
            .forEach { file ->
                list.add(
                    GlobalSearchMatch(
                        category = "Code Studio · ${file.language}",
                        title = file.filename,
                        subtitle = file.content.lines().firstOrNull().orEmpty(),
                        icon = Icons.Rounded.Code,
                        onSelect = { onSelectCodeFile(file); onNavigate(NovaDestination.CODE_STUDIO); onDismiss() }
                    )
                )
            }

        researchSessions
            .filter { q.isNotBlank() && it.query.lowercase().contains(q) }
            .take(5)
            .forEach { session ->
                list.add(
                    GlobalSearchMatch(
                        category = "Research",
                        title = session.query,
                        subtitle = "${session.results.size} sources",
                        icon = Icons.Rounded.TravelExplore,
                        onSelect = { onSelectResearch(session.id); onNavigate(NovaDestination.RESEARCH); onDismiss() }
                    )
                )
            }

        list
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = NovaNebulaNavy,
            border = BorderStroke(1.dp, NovaOutlineGlow)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Search NOVA AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = NovaStellarWhite
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close global search",
                            tint = NovaMutedText
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input"),
                    placeholder = { Text("Search tools, chats, docs, code, memories, research...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = NovaElectricCyan)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle
                    )
                )

                HorizontalDivider(color = NovaOutlineSubtle)

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matches) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(onClick = item.onSelect),
                            color = NovaSurfaceSubtle,
                            border = BorderStroke(1.dp, NovaOutlineSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = NovaElectricCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NovaAuroraMint
                                    )
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NovaStellarWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NovaMutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
