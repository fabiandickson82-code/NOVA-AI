package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.StreamState
import com.example.core.WorkspaceDocument
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.components.NovaToolHeader
import com.example.ui.components.StreamOutputCard
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaDeepSpaceNavy
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaOutlineGlow
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaStellarWhite
import com.example.ui.theme.NovaSurfaceSubtle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentsScreen(
    documents: List<WorkspaceDocument>,
    selectedDocIds: Set<String>,
    streamState: StreamState,
    statusMessage: String?,
    onUploadDocument: (Context, Uri) -> Unit,
    onToggleSelect: (String) -> Unit,
    onAskDocument: (WorkspaceDocument, String) -> Unit,
    onSummarizeDocument: (WorkspaceDocument) -> Unit,
    onAskSelectedDocuments: (String) -> Unit,
    onDeleteDocument: (String) -> Unit
) {
    val context = LocalContext.current
    var multiQuestion by remember { mutableStateOf("") }
    var singleQuestion by remember { mutableStateOf("") }

    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadDocument(context, uri)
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
                eyebrow = "DOCUMENT INTELLIGENCE",
                title = "Documents",
                subtitle = "Upload TXT, MD, CSV, JSON, PDF, DOCX, or XLSX (up to 1 MiB) and question up to 10 documents simultaneously.",
                accentColor = NovaAuroraMint,
                trailing = {
                    Button(
                        onClick = {
                            pickerLauncher.launch(
                                arrayOf(
                                    "text/plain",
                                    "text/markdown",
                                    "text/csv",
                                    "application/json",
                                    "application/pdf",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "*/*"
                                )
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("documents_upload_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElectricCyan,
                            contentColor = NovaDeepSpaceNavy
                        )
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload")
                    }
                }
            )

            if (!statusMessage.isNullOrBlank()) {
                NovaStatusChip(text = statusMessage, color = NovaAuroraMint)
            }

            // Multi-doc question card
            if (documents.isNotEmpty()) {
                NovaGlassCard(highlighted = selectedDocIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cross-Document Analysis",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaStellarWhite
                        )
                        NovaStatusChip(
                            text = "${selectedDocIds.size}/10 selected",
                            color = NovaElectricCyan
                        )
                    }
                    OutlinedTextField(
                        value = multiQuestion,
                        onValueChange = { multiQuestion = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("documents_multi_question_input"),
                        placeholder = { Text("Ask across selected documents (e.g., Compare milestones or extract action items)...") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle,
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle
                        )
                    )
                    Button(
                        onClick = { onAskSelectedDocuments(multiQuestion) },
                        enabled = selectedDocIds.isNotEmpty() && multiQuestion.isNotBlank(),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("documents_ask_selected_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NovaElectricCyan,
                            contentColor = NovaDeepSpaceNavy
                        )
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ask Selected Documents")
                    }
                }
            }

            StreamOutputCard(
                title = "Document Intelligence Output",
                streamState = streamState
            )

            if (documents.isEmpty()) {
                NovaEmptyState(
                    icon = Icons.Rounded.Description,
                    title = "No documents uploaded yet",
                    subtitle = "Tap Upload to import a PDF, Word, Excel, CSV, JSON, Markdown, or text file into your workspace."
                )
            } else {
                NovaGlassCard {
                    Text(
                        text = "Quick Single-Document Question",
                        style = MaterialTheme.typography.labelMedium,
                        color = NovaMutedText
                    )
                    OutlinedTextField(
                        value = singleQuestion,
                        onValueChange = { singleQuestion = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("documents_single_question_input"),
                        placeholder = { Text("Type a question, then tap Ask on any file card below...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle,
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle
                        )
                    )
                }

                documents.forEach { doc ->
                    val isSelected = doc.id in selectedDocIds
                    NovaGlassCard(highlighted = isSelected) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onToggleSelect(doc.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.filename,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NovaStellarWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${doc.sizeBytes / 1024.coerceAtLeast(1)} KB · ${doc.content.length} chars extracted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaMutedText
                                )
                            }
                            IconButton(
                                onClick = { onDeleteDocument(doc.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${doc.filename}",
                                    tint = NovaMutedText
                                )
                            }
                        }

                        if (!doc.lastSummary.isNullOrBlank()) {
                            Text(
                                text = "Saved summary: ${doc.lastSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NovaAuroraMint,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSummarizeDocument(doc) },
                                modifier = Modifier.height(48.dp),
                                border = BorderStroke(1.dp, NovaOutlineGlow)
                            ) {
                                Icon(Icons.Rounded.Summarize, contentDescription = null, tint = NovaElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Summarize", color = NovaStellarWhite)
                            }
                            Button(
                                onClick = {
                                    val q = singleQuestion.trim().ifBlank {
                                        "Extract the key facts, entities, and takeaways from ${doc.filename}."
                                    }
                                    onAskDocument(doc, q)
                                },
                                modifier = Modifier.height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NovaElectricCyan,
                                    contentColor = NovaDeepSpaceNavy
                                )
                            ) {
                                Text("Ask File")
                            }
                        }
                    }
                }
            }
        }
    }
}
