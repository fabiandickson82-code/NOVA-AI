package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AdminAuditLog
import com.example.core.AdminModel
import com.example.core.AdminPlan
import com.example.core.AdminPricing
import com.example.core.UserProfile
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.components.NovaToolHeader
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaCosmicViolet
import com.example.ui.theme.NovaDeepSpaceNavy
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaStellarWhite
import com.example.ui.theme.NovaSurfaceSubtle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    users: List<UserProfile>,
    models: List<AdminModel>,
    pricing: List<AdminPricing>,
    plans: List<AdminPlan>,
    auditLogs: List<AdminAuditLog>,
    statusMessage: String?,
    onToggleUserActive: (String, Boolean) -> Unit,
    onAddModel: (String, String) -> Unit,
    onSavePricing: (String, String, String) -> Unit,
    onCreatePlan: (String, String, String, String) -> Unit
) {
    var modelName by remember { mutableStateOf("") }
    var modelId by remember { mutableStateOf("") }

    var pricingModelId by remember { mutableStateOf("gemini-4-hydrogen") }
    var inputRate by remember { mutableStateOf("") }
    var outputRate by remember { mutableStateOf("") }

    var planName by remember { mutableStateOf("") }
    var planDesc by remember { mutableStateOf("") }
    var planPrice by remember { mutableStateOf("") }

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
                eyebrow = "PLATFORM GOVERNANCE",
                title = "Admin Center",
                subtitle = "Manage workspace users, AI model registry, TZS pricing rates, subscription plans, and audit logs.",
                accentColor = NovaCosmicViolet
            )

            if (!statusMessage.isNullOrBlank()) {
                NovaStatusChip(text = statusMessage, color = NovaAuroraMint)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NovaStatusChip(text = "${users.size} users", color = NovaElectricCyan)
                NovaStatusChip(text = "${models.size} registered models", color = NovaCosmicViolet)
                NovaStatusChip(text = "${pricing.size} TZS rate cards", color = NovaAuroraMint)
                NovaStatusChip(text = "${plans.size} plans", color = NovaElectricCyan)
            }

            // Users Management
            NovaGlassCard(highlighted = true) {
                Text("Workspace Users", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NovaStellarWhite)
                users.forEach { user ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = NovaStellarWhite)
                            Text("${user.email ?: user.userId} · ${user.planName}", style = MaterialTheme.typography.bodySmall, color = NovaMutedText)
                        }
                        Switch(
                            checked = user.active,
                            onCheckedChange = { onToggleUserActive(user.userId.ifBlank { user.id }, it) }
                        )
                    }
                }
            }

            // Model Registry
            NovaGlassCard {
                Text("AI Model Registry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NovaStellarWhite)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Display Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle,
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle
                        )
                    )
                    OutlinedTextField(
                        value = modelId,
                        onValueChange = { modelId = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Model ID") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle,
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle
                        )
                    )
                }
                Button(
                    onClick = {
                        onAddModel(modelName, modelId)
                        modelName = ""
                        modelId = ""
                    },
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NovaElectricCyan, contentColor = NovaDeepSpaceNavy)
                ) {
                    Text("Register Model")
                }
                models.forEach { m ->
                    Text("${m.name} (${m.modelId})", style = MaterialTheme.typography.bodySmall, color = NovaAuroraMint)
                }
            }

            // TZS Pricing
            NovaGlassCard {
                Text("TZS Model Pricing (per 1M tokens)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NovaStellarWhite)
                OutlinedTextField(
                    value = pricingModelId,
                    onValueChange = { pricingModelId = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Model ID") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle,
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle
                    )
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputRate,
                        onValueChange = { inputRate = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Input TZS") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle,
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle
                        )
                    )
                    OutlinedTextField(
                        value = outputRate,
                        onValueChange = { outputRate = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Output TZS") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle,
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle
                        )
                    )
                }
                Button(
                    onClick = { onSavePricing(pricingModelId, inputRate, outputRate) },
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NovaElectricCyan, contentColor = NovaDeepSpaceNavy)
                ) {
                    Text("Save TZS Rates")
                }
                pricing.forEach { p ->
                    Text(
                        "${p.modelId}: In ${p.inputCostPer1m} ${p.currency} / Out ${p.outputCostPer1m} ${p.currency}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NovaMutedText
                    )
                }
            }

            // Subscription Plans
            NovaGlassCard {
                Text("Subscription Plans", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NovaStellarWhite)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = planName,
                        onValueChange = { planName = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Plan Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle,
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle
                        )
                    )
                    OutlinedTextField(
                        value = planPrice,
                        onValueChange = { planPrice = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Price (TZS)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NovaSurfaceSubtle,
                            unfocusedContainerColor = NovaSurfaceSubtle,
                            focusedBorderColor = NovaElectricCyan,
                            unfocusedBorderColor = NovaOutlineSubtle
                        )
                    )
                }
                OutlinedTextField(
                    value = planDesc,
                    onValueChange = { planDesc = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Description") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NovaSurfaceSubtle,
                        unfocusedContainerColor = NovaSurfaceSubtle,
                        focusedBorderColor = NovaElectricCyan,
                        unfocusedBorderColor = NovaOutlineSubtle
                    )
                )
                Button(
                    onClick = {
                        onCreatePlan(planName, planDesc, planPrice, "monthly")
                        planName = ""
                        planDesc = ""
                        planPrice = ""
                    },
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NovaElectricCyan, contentColor = NovaDeepSpaceNavy)
                ) {
                    Text("Create Plan")
                }
                plans.forEach { pl ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = NovaSurfaceSubtle,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, NovaOutlineSubtle)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("${pl.name} · ${pl.priceTzs ?: 0.0} TZS/${pl.billingPeriod}", style = MaterialTheme.typography.titleSmall, color = NovaStellarWhite)
                            if (!pl.description.isNullOrBlank()) {
                                Text(pl.description, style = MaterialTheme.typography.bodySmall, color = NovaMutedText)
                            }
                        }
                    }
                }
            }

            // Audit Logs
            if (auditLogs.isNotEmpty()) {
                NovaGlassCard {
                    Text("Admin Audit Log", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NovaStellarWhite)
                    auditLogs.take(15).forEach { log ->
                        Text("${log.action}: ${log.details}", style = MaterialTheme.typography.bodySmall, color = NovaMutedText)
                    }
                }
            }
        }
    }
}
