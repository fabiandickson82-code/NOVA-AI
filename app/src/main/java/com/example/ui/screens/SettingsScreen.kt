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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UsageRecord
import com.example.core.UserProfile
import com.example.data.UserPreferences
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.components.NovaToolHeader
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaCosmicViolet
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
fun SettingsScreen(
    userProfile: UserProfile?,
    userEmail: String?,
    prefs: UserPreferences,
    usageRecords: List<UsageRecord>,
    onSetVoiceLocale: (String) -> Unit,
    onSetCustomSearchUrl: (String) -> Unit,
    onSetIncludeMemoryInChat: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    var searchUrlDraft by remember { mutableStateOf(prefs.customSearchUrl) }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefs.customSearchUrl) {
        searchUrlDraft = prefs.customSearchUrl
    }

    val totalTokens = remember(usageRecords) { usageRecords.sumOf { it.totalTokens } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 920.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NovaToolHeader(
                eyebrow = "WORKSPACE PREFERENCES",
                title = "Settings",
                subtitle = "Manage your Google account, voice language, research endpoint, and personal usage metrics."
            )

            // Account Card
            NovaGlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userProfile?.displayName ?: "Workspace owner",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = NovaStellarWhite
                        )
                        Text(
                            text = userEmail ?: "Google Authenticated",
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaMutedText
                        )
                    }
                    NovaStatusChip(text = userProfile?.planName ?: "Free plan", color = NovaAuroraMint)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NovaStatusChip(text = "Firebase Auth Active", color = NovaElectricCyan)
                    NovaStatusChip(text = "Firestore Sync Enabled", color = NovaAuroraMint)
                    NovaStatusChip(text = "Firebase AI Logic + App Check", color = NovaCosmicViolet)
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_sign_out_button"),
                    border = BorderStroke(1.dp, NovaCrimsonError.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = NovaCrimsonError, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign out", color = NovaCrimsonError)
                }
            }

            // AI & Voice Preferences
            NovaGlassCard {
                Text(
                    text = "Voice & Context Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NovaStellarWhite
                )

                Text(
                    text = "Speech input & read-aloud locale",
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaMutedText
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.voiceLocale == "en-US",
                        onClick = { onSetVoiceLocale("en-US") },
                        label = { Text("English (en-US)") }
                    )
                    FilterChip(
                        selected = prefs.voiceLocale == "sw-TZ",
                        onClick = { onSetVoiceLocale("sw-TZ") },
                        label = { Text("Kiswahili (sw-TZ)") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include saved Memory in AI Chat",
                            style = MaterialTheme.typography.titleSmall,
                            color = NovaStellarWhite
                        )
                        Text(
                            text = "Automatically injects pinned and relevant memory items into chat prompts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaMutedText
                        )
                    }
                    Switch(
                        checked = prefs.includeMemoryInChat,
                        onCheckedChange = onSetIncludeMemoryInChat
                    )
                }
            }

            // Custom Research Endpoint
            NovaGlassCard {
                Text(
                    text = "Research Search Engine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NovaStellarWhite
                )
                Text(
                    text = "Leave blank to use Wikipedia API, or enter a custom HTTPS SearXNG instance URL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaMutedText
                )
                OutlinedTextField(
                    value = searchUrlDraft,
                    onValueChange = { searchUrlDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://search.example.org") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle
                    )
                )
                if (!savedBanner.isNullOrBlank()) {
                    NovaStatusChip(text = savedBanner!!, color = NovaAuroraMint)
                }
                Button(
                    onClick = {
                        onSetCustomSearchUrl(searchUrlDraft)
                        savedBanner = "Research endpoint updated."
                    },
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NovaElectricCyan,
                        contentColor = NovaDeepSpaceNavy
                    )
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Endpoint")
                }
            }

            // Usage Summary
            NovaGlassCard {
                Text(
                    text = "Personal Usage Telemetry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NovaStellarWhite
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NovaStatusChip(text = "${usageRecords.size} recent runs", color = NovaElectricCyan)
                    NovaStatusChip(text = "$totalTokens tokens metered", color = NovaAuroraMint)
                }
            }
        }
    }
}
