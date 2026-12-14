package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MemoryItem
import com.example.core.NovaEditorialAssets
import com.example.ui.components.NovaEditorialBanner
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.components.NovaToolHeader
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaDeepSpaceNavy
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaOutlineGlow
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaSolarAmber
import com.example.ui.theme.NovaStellarWhite
import com.example.ui.theme.NovaSurfaceSubtle

private val MEMORY_CATEGORIES = listOf("general", "preference", "project", "work", "goal", "instruction")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryScreen(
    memories: List<MemoryItem>,
    statusMessage: String?,
    onSaveMemory: (String?, String, String, String, String, Boolean) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("general") }
    var tagsRaw by remember { mutableStateOf("") }
    var pinned by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var filterCategory by remember { mutableStateOf("all") }

    val filtered = remember(memories, searchQuery, filterCategory) {
        val q = searchQuery.trim().lowercase()
        memories.filter { item ->
            val catOk = filterCategory == "all" || item.category == filterCategory
            val qOk = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.content.lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) }
            catOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 980.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NovaToolHeader(
                eyebrow = "LONG-TERM CONTEXT",
                title = "Memory",
                subtitle = "Save persistent notes, preferences, goals, and project facts that NOVA AI references during chats.",
                accentColor = NovaAuroraMint
            )

            NovaEditorialBanner(
                subject = NovaEditorialAssets.honeyBadger,
                badgeText = "ADAPTIVE INTELLIGENCE",
                height = 148.dp
            )

            if (!statusMessage.isNullOrBlank()) {
                NovaStatusChip(text = statusMessage, color = NovaAuroraMint)
            }

            // Create / Edit Form
            NovaGlassCard(highlighted = true) {
                Text(
                    text = if (editingId == null) "Save a New Memory" else "Edit Memory",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NovaStellarWhite
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_title_input"),
                    label = { Text("Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle
                    )
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_content_input"),
                    label = { Text("Details NOVA should remember") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle
                    )
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MEMORY_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                OutlinedTextField(
                    value = tagsRaw,
                    onValueChange = { tagsRaw = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Tags (comma-separated, optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(checked = pinned, onCheckedChange = { pinned = it })
                        Text("Pin to top of AI context", style = MaterialTheme.typography.bodySmall, color = NovaStellarWhite)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (editingId != null) {
                            OutlinedButton(
                                onClick = {
                                    editingId = null
                                    title = ""
                                    content = ""
                                    tagsRaw = ""
                                    pinned = false
                                }
                            ) {
                                Text("Cancel", color = NovaMutedText)
                            }
                        }
                        Button(
                            onClick = {
                                onSaveMemory(editingId, title, content, category, tagsRaw, pinned)
                                editingId = null
                                title = ""
                                content = ""
                                tagsRaw = ""
                                pinned = false
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("memory_save_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NovaElectricCyan,
                                contentColor = NovaDeepSpaceNavy
                            )
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (editingId == null) "Save" else "Update")
                        }
                    }
                }
            }

            // Search & Filter
            NovaGlassCard {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Filter memories by keyword or tag...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NovaElectricCyan) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle
                    )
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf("all") + MEMORY_CATEGORIES).forEach { cat ->
                        FilterChip(
                            selected = filterCategory == cat,
                            onClick = { filterCategory = cat },
                            label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                NovaEmptyState(
                    icon = Icons.Rounded.Psychology,
                    title = "No matching memories",
                    subtitle = "Create a memory note above to personalize NOVA AI across future chats."
                )
            } else {
                filtered.forEach { item ->
                    NovaGlassCard(highlighted = item.pinned) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                NovaStatusChip(
                                    text = item.category.uppercase(),
                                    color = if (item.pinned) NovaSolarAmber else NovaElectricCyan
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NovaStellarWhite
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onTogglePin(item.id, !item.pinned) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = if (item.pinned) "Unpin memory" else "Pin memory",
                                        tint = if (item.pinned) NovaSolarAmber else NovaMutedText
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingId = item.id
                                        title = item.title
                                        content = item.content
                                        category = item.category
                                        tagsRaw = item.tags.joinToString(", ")
                                        pinned = item.pinned
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", tint = NovaElectricCyan)
                                }
                                IconButton(
                                    onClick = { onDeleteMemory(item.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = NovaMutedText)
                                }
                            }
                        }

                        Text(
                            text = item.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaStellarWhite.copy(alpha = 0.9f)
                        )

                        if (item.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.tags.forEach { tag ->
                                    NovaStatusChip(text = "#$tag", color = NovaAuroraMint)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
