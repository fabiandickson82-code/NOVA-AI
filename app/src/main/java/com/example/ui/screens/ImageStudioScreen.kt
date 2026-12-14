package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ImageHistoryRecord
import com.example.core.NovaEditorialAssets
import com.example.ui.components.NovaEditorialBanner
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaShimmerBox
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
fun ImageStudioScreen(
    isLoading: Boolean,
    bitmap: Bitmap?,
    modelUsed: String?,
    promptUsed: String?,
    errorMessage: String?,
    history: List<ImageHistoryRecord>,
    onGenerateImage: (String, String) -> Unit
) {
    var prompt by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf("1:1") }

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
                eyebrow = "VISUAL CREATION",
                title = "Image Studio",
                subtitle = "Generate high-resolution artwork and product concepts powered by Firebase AI Logic.",
                accentColor = NovaCosmicViolet
            )

            NovaEditorialBanner(
                subject = NovaEditorialAssets.tanzanite,
                badgeText = "COLOR & LIGHT INSPIRATION",
                height = 148.dp
            )

            NovaGlassCard(highlighted = true) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_prompt_input"),
                    label = { Text("Describe the visual you want to create") },
                    placeholder = { Text("e.g., Illuminated deep-space observatory overlooking Mount Kilimanjaro at twilight") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NovaCosmicViolet,
                        unfocusedBorderColor = NovaOutlineSubtle,
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle
                    )
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("1:1", "16:9", "4:3", "9:16").forEach { ratio ->
                        FilterChip(
                            selected = aspectRatio == ratio,
                            onClick = { aspectRatio = ratio },
                            label = { Text(ratio) }
                        )
                    }
                }

                Button(
                    onClick = { onGenerateImage(prompt, aspectRatio) },
                    enabled = !isLoading && prompt.trim().length >= 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("image_generate_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NovaCosmicViolet,
                        contentColor = NovaStellarWhite
                    )
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isLoading) "Generating visual..." else "Generate Image")
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = NovaCrimsonError.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NovaCrimsonError.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaCrimsonError,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (isLoading) {
                NovaGlassCard(highlighted = true) {
                    Text(
                        text = "Rendering in Cosmic Aurora Studio...",
                        style = MaterialTheme.typography.labelMedium,
                        color = NovaElectricCyan
                    )
                    NovaShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    )
                }
            } else if (bitmap != null) {
                NovaGlassCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Generated Output",
                            style = MaterialTheme.typography.titleMedium,
                            color = NovaStellarWhite
                        )
                        if (!modelUsed.isNullOrBlank()) {
                            NovaStatusChip(text = modelUsed, color = NovaAuroraMint)
                        }
                    }
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = promptUsed ?: "Generated AI artwork",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    if (!promptUsed.isNullOrBlank()) {
                        Text(
                            text = promptUsed,
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaMutedText
                        )
                    }
                }
            }

            if (history.isNotEmpty()) {
                NovaGlassCard {
                    Text(
                        text = "Generation History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = NovaStellarWhite
                    )
                    history.take(12).forEach { record ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = NovaSurfaceSubtle,
                            border = BorderStroke(1.dp, NovaOutlineSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, tint = NovaCosmicViolet, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = record.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NovaStellarWhite
                                    )
                                    Text(
                                        text = "${record.aspectRatio} · ${record.modelId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NovaMutedText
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
