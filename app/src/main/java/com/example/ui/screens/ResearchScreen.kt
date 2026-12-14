package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.NovaEditorialAssets
import com.example.core.ResearchSession
import com.example.core.StreamState
import com.example.ui.components.NovaEditorialBanner
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.components.NovaToolHeader
import com.example.ui.components.StreamOutputCard
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaCrimsonError
import com.example.ui.theme.NovaDeepSpaceNavy
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaOutlineGlow
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaStellarWhite
import com.example.ui.theme.NovaSurfaceSubtle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResearchScreen(
    sessions: List<ResearchSession>,
    activeResearchId: String?,
    searching: Boolean,
    errorMessage: String?,
    synthState: StreamState,
    customSearchUrl: String,
    onRunResearch: (String, Int) -> Unit,
    onSelectSession: (String) -> Unit,
    onSynthesize: (ResearchSession) -> Unit,
    onDeleteSession: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var limit by remember { mutableIntStateOf(5) }
    val uriHandler = LocalUriHandler.current

    val activeSession = remember(sessions, activeResearchId) {
        sessions.firstOrNull { it.id == activeResearchId } ?: sessions.firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 1000.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NovaToolHeader(
                eyebrow = "KNOWLEDGE DISCOVERY",
                title = "Research",
                subtitle = if (customSearchUrl.isBlank()) {
                    "Live web research via Wikipedia API with Gemini cited briefing synthesis."
                } else {
                    "Live web research via custom SearXNG endpoint with Gemini synthesis."
                }
            )

            NovaEditorialBanner(
                subject = NovaEditorialAssets.milkyWay,
                badgeText = "SCIENTIFIC DISCOVERY",
                height = 148.dp
            )

            NovaGlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("research_query_input"),
                        placeholder = { Text("Enter a topic, paper subject, or technical question...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle,
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle
                        )
                    )
                    Button(
                        onClick = { onRunResearch(query, limit) },
                        enabled = !searching && query.trim().length >= 3,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("research_search_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElectricCyan,
                            contentColor = NovaDeepSpaceNavy
                        )
                    ) {
                        if (searching) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NovaDeepSpaceNavy)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Run research search")
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Sources:", style = MaterialTheme.typography.labelSmall, color = NovaMutedText)
                    listOf(3, 5, 8).forEach { count ->
                        FilterChip(
                            selected = limit == count,
                            onClick = { limit = count },
                            label = { Text("$count") }
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = NovaCrimsonError
                    )
                }
            }

            if (activeSession != null) {
                NovaGlassCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeSession.query,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = NovaStellarWhite
                            )
                            Text(
                                text = "${activeSession.results.size} sources captured",
                                style = MaterialTheme.typography.bodySmall,
                                color = NovaAuroraMint
                            )
                        }
                        Button(
                            onClick = { onSynthesize(activeSession) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("research_synthesize_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NovaElectricCyan,
                                contentColor = NovaDeepSpaceNavy
                            )
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Synthesize")
                        }
                    }

                    StreamOutputCard(
                        title = "NOVA Research Synthesis",
                        streamState = synthState
                    )

                    if (synthState is StreamState.Idle && !activeSession.summary.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = NovaSurfaceSubtle,
                            border = BorderStroke(1.dp, NovaOutlineGlow)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Saved Briefing", style = MaterialTheme.typography.labelMedium, color = NovaElectricCyan)
                                    if (!activeSession.summaryModel.isNullOrBlank()) {
                                        NovaStatusChip(text = activeSession.summaryModel, color = NovaAuroraMint)
                                    }
                                }
                                Text(
                                    text = activeSession.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NovaStellarWhite
                                )
                            }
                        }
                    }

                    activeSession.results.forEachIndexed { index, item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    runCatching { uriHandler.openUri(item.url) }
                                },
                            color = NovaSurfaceSubtle,
                            border = BorderStroke(1.dp, NovaOutlineSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "[${index + 1}] ${item.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NovaElectricCyan,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open external source",
                                        tint = NovaMutedText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = item.snippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaStellarWhite.copy(alpha = 0.9f),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.source} · ${item.url}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NovaMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                NovaEmptyState(
                    icon = Icons.Rounded.TravelExplore,
                    title = "No research sessions yet",
                    subtitle = "Search any subject above to fetch web sources and synthesize an AI research briefing."
                )
            }

            if (sessions.size > 1) {
                NovaGlassCard {
                    Text(
                        text = "Saved Research History",
                        style = MaterialTheme.typography.titleMedium,
                        color = NovaStellarWhite
                    )
                    sessions.forEach { sess ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onSelectSession(sess.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sess.query,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (sess.id == activeSession?.id) NovaElectricCyan else NovaStellarWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sess.results.size} sources" + if (!sess.summary.isNullOrBlank()) " · Synthesized" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaMutedText
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSession(sess.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete research session", tint = NovaMutedText)
                            }
                        }
                    }
                }
            }
        }
    }
}
