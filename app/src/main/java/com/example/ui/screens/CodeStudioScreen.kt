package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CodeFile
import com.example.core.CodeSyntaxChecker
import com.example.core.StreamState
import com.example.core.SyntaxCheckResult
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.components.NovaToolHeader
import com.example.ui.components.StreamOutputCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaCosmicViolet
import com.example.ui.theme.NovaCrimsonError
import com.example.ui.theme.NovaDeepSpaceNavy
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaElevatedNavy
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaOutlineGlow
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaSolarAmber
import com.example.ui.theme.NovaStellarWhite
import com.example.ui.theme.NovaSurfaceSubtle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodeStudioScreen(
    codeFiles: List<CodeFile>,
    activeFileId: String?,
    filename: String,
    content: String,
    syntaxResult: SyntaxCheckResult?,
    streamState: StreamState,
    statusMessage: String?,
    onSelectFile: (CodeFile) -> Unit,
    onNewFile: (String) -> Unit,
    onFilenameChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onSaveFile: () -> Unit,
    onSyntaxCheck: () -> Unit,
    onRunAssist: (String, String) -> Unit,
    onDeleteFile: (String) -> Unit
) {
    var assistQuestion by remember { mutableStateOf("") }
    val detectedLang = remember(filename) { CodeSyntaxChecker.detectLanguage(filename) }
    val lineCount = remember(content) { content.lines().size }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 1040.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NovaToolHeader(
                eyebrow = "DEVELOPMENT ENVIRONMENT",
                title = "Code Studio",
                subtitle = "Edit cloud-persisted scripts, run static syntax verification, and stream AI Explain, Review, or Fix.",
                accentColor = NovaCosmicViolet,
                trailing = {
                    OutlinedButton(
                        onClick = { onNewFile("script_${codeFiles.size + 1}.py") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("code_new_file_button"),
                        border = BorderStroke(1.dp, NovaOutlineGlow)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = NovaElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New file", color = NovaStellarWhite)
                    }
                }
            )

            // File Switcher
            if (codeFiles.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    codeFiles.forEach { file ->
                        val selected = file.id == activeFileId
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFile(file) },
                            label = { Text(file.filename) },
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

            if (!statusMessage.isNullOrBlank()) {
                NovaStatusChip(text = statusMessage, color = NovaAuroraMint)
            }

            // IDE Toolbar & Editor Card
            NovaGlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filename,
                        onValueChange = onFilenameChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("code_filename_input"),
                        label = { Text("Filename (.py, .kt, .ts, .json...)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle,
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle
                        )
                    )
                    NovaStatusChip(text = detectedLang.uppercase(), color = NovaCosmicViolet)
                    if (!activeFileId.isNullOrBlank()) {
                        IconButton(
                            onClick = { onDeleteFile(activeFileId) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete active code file",
                                tint = NovaMutedText
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = onContentChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 420.dp)
                        .testTag("code_editor_input"),
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = NovaStellarWhite
                    ),
                    placeholder = { Text("Write or paste source code here...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaCosmicViolet,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaDeepSpaceNavy,
                        unfocusedContainerColor = NovaDeepSpaceNavy
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$lineCount lines · ${content.length} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaMutedText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSyntaxCheck,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("code_syntax_check_button"),
                            border = BorderStroke(1.dp, NovaOutlineGlow)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NovaAuroraMint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Check", color = NovaStellarWhite)
                        }
                        Button(
                            onClick = onSaveFile,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("code_save_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NovaElectricCyan,
                                contentColor = NovaDeepSpaceNavy
                            )
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                }

                if (syntaxResult != null) {
                    val accent = when (syntaxResult.valid) {
                        true -> NovaAuroraMint
                        false -> NovaCrimsonError
                        null -> NovaSolarAmber
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val lineLabel = syntaxResult.line?.let { " (Line $it)" } ?: ""
                        Text(
                            text = "${syntaxResult.message}$lineLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // AI Code Assistant
            NovaGlassCard {
                Text(
                    text = "AI Code Assistant",
                    style = MaterialTheme.typography.titleMedium,
                    color = NovaStellarWhite
                )
                OutlinedTextField(
                    value = assistQuestion,
                    onValueChange = { assistQuestion = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_assist_question_input"),
                    placeholder = { Text("Optional context or focus (e.g., Check for null-safety or optimize loop)...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle
                    )
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onRunAssist("explain", assistQuestion) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("code_explain_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElevatedNavy,
                            contentColor = NovaElectricCyan
                        ),
                        border = BorderStroke(1.dp, NovaOutlineGlow)
                    ) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Explain")
                    }
                    Button(
                        onClick = { onRunAssist("review", assistQuestion) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("code_review_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElevatedNavy,
                            contentColor = NovaAuroraMint
                        ),
                        border = BorderStroke(1.dp, NovaAuroraMint.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Review")
                    }
                    Button(
                        onClick = { onRunAssist("fix", assistQuestion) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("code_fix_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaCosmicViolet,
                            contentColor = NovaStellarWhite
                        )
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fix")
                    }
                }
            }

            StreamOutputCard(
                title = "Code Studio AI Analysis",
                streamState = streamState
            )
        }
    }
}
