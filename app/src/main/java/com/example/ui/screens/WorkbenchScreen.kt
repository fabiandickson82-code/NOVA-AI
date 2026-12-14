package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.NovaDestination
import com.example.ui.components.NovaStatusChip
import com.example.ui.components.NovaToolHeader
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaCosmicViolet
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaNebulaNavy
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaStellarWhite

private data class WorkbenchModule(
    val title: String,
    val countLabel: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color,
    val destination: NovaDestination
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkbenchScreen(
    conversationsCount: Int,
    documentsCount: Int,
    codeFilesCount: Int,
    researchCount: Int,
    memoriesCount: Int,
    imageHistoryCount: Int,
    onNavigate: (NovaDestination) -> Unit
) {
    val modules = listOf(
        WorkbenchModule("AI Chat", "$conversationsCount threads", "Multi-turn assistant with Memory context, voice input & speech playback.", Icons.Rounded.AutoAwesome, NovaElectricCyan, NovaDestination.CHAT),
        WorkbenchModule("Documents Studio", "$documentsCount documents", "Extract PDF, DOCX, XLSX, CSV, JSON, MD, TXT and analyze up to 10 files at once.", Icons.Rounded.Description, NovaAuroraMint, NovaDestination.DOCUMENTS),
        WorkbenchModule("Code Studio", "$codeFilesCount files", "Syntax-checked cloud editor with AI Explain, Review, and Fix workflows.", Icons.Rounded.Code, NovaCosmicViolet, NovaDestination.CODE_STUDIO),
        WorkbenchModule("Live Research", "$researchCount briefings", "Query Wikipedia/SearXNG and synthesize cited briefings with Gemini.", Icons.Rounded.TravelExplore, NovaElectricCyan, NovaDestination.RESEARCH),
        WorkbenchModule("Image Studio", "$imageHistoryCount generated", "Create studio visuals with Nano Banana 2.1 across 4 aspect ratios.", Icons.Rounded.Image, NovaCosmicViolet, NovaDestination.IMAGE_STUDIO),
        WorkbenchModule("Memory Library", "$memoriesCount memories", "Curate pinned preferences, project specs, goals, and custom instructions.", Icons.Rounded.Psychology, NovaAuroraMint, NovaDestination.MEMORY),
        WorkbenchModule("Workspace Settings", "Preferences", "Configure voice locale, custom SearXNG endpoint, and view usage.", Icons.Rounded.Settings, NovaElectricCyan, NovaDestination.SETTINGS)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 1040.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            NovaToolHeader(
                eyebrow = "UNIFIED LAUNCHPAD",
                title = "NOVA Workbench",
                subtitle = "Jump directly into any specialized studio with live workspace telemetry."
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 2
            ) {
                modules.forEach { mod ->
                    Surface(
                        modifier = Modifier
                            .widthIn(min = 250.dp, max = 500.dp)
                            .weight(1f, fill = false)
                            .clip(MaterialTheme.shapes.large)
                            .clickable { onNavigate(mod.destination) }
                            .testTag("workbench_card_${mod.destination.name.lowercase()}"),
                        shape = MaterialTheme.shapes.large,
                        color = NovaNebulaNavy,
                        border = BorderStroke(1.dp, NovaOutlineSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = mod.icon,
                                        contentDescription = null,
                                        tint = mod.accent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = mod.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = NovaStellarWhite
                                    )
                                }
                                NovaStatusChip(text = mod.countLabel, color = mod.accent)
                            }
                            Text(
                                text = mod.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = NovaMutedText
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Open studio",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = mod.accent
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = mod.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
