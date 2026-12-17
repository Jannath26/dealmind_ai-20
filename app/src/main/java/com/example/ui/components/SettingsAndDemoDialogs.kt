package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.*
import com.example.ui.AppSection
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SettingsDialog(
    settings: HindsightSettings,
    sessionToken: String,
    activeDeal: Deal?,
    isTestingConnection: Boolean,
    onDismiss: () -> Unit,
    onSave: (EngineType, String, String, String, Boolean) -> Unit,
    onTestConnection: (EngineType, String, String, String) -> Unit,
    onClearKeys: () -> Unit,
    onExportJson: suspend () -> String,
    onResetDemo: () -> Unit,
    onNotify: (String) -> Unit
) {
    var selectedEngine by remember(settings.engineType) { mutableStateOf(settings.engineType) }
    var apiUrl by remember(settings.apiUrl) { mutableStateOf(settings.apiUrl) }
    var bankIdOverride by remember(settings.bankIdOverride) { mutableStateOf(settings.bankIdOverride) }
    var tokenInput by remember(sessionToken) { mutableStateOf(sessionToken) }
    var showToken by remember { mutableStateOf(false) }
    var darkMode by remember(settings.darkMode) { mutableStateOf(settings.darkMode) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var exportedJsonPreview by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("API & Hindsight Settings", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Configure memory engine, session credentials, and demo controls",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_settings_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Settings")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Gemini AI Status Card (honest reporting after Firebase decline)
                    ExecutiveCard(containerColor = Sky50, borderColor = Sky500.copy(alpha = 0.3f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Sky600)
                            Text("Gemini Cloud AI Status", style = MaterialTheme.typography.titleSmall, color = Slate900)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Gemini in Android apps built in AI Studio uses Firebase AI Logic (no embedded API keys). Because Firebase setup was declined, AI synthesis runs in Local Demo Reasoning mode using verified Hindsight memories.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate700
                        )
                    }

                    // Hindsight Engine Selector
                    ExecutiveCard {
                        Text("Hindsight Memory Engine", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Active Status: ${settings.connectionStatus.label} — ${settings.lastTestMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.connectionStatus == ConnectionStatus.ERROR) Crimson600 else Emerald600
                        )
                        Spacer(Modifier.height(10.dp))

                        EngineType.entries.forEach { engine ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedEngine == engine,
                                    onClick = {
                                        selectedEngine = engine
                                        if (engine == EngineType.SELF_HOSTED && apiUrl.contains("api.hindsight.ai")) {
                                            apiUrl = "http://localhost:8888"
                                        } else if (engine == EngineType.HINDSIGHT_CLOUD && apiUrl.contains("localhost")) {
                                            apiUrl = "https://api.hindsight.ai"
                                        }
                                    }
                                )
                                Column(modifier = Modifier.padding(start = 6.dp)) {
                                    Text(engine.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        when (engine) {
                                            EngineType.LOCAL_DEMO -> "Zero credentials required; persistent SQLite/Room memory engine."
                                            EngineType.HINDSIGHT_CLOUD -> "Connects to https://api.hindsight.ai with session Bearer token."
                                            EngineType.SELF_HOSTED -> "Connects to your local/self-hosted Hindsight server (e.g. http://localhost:8888)."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = apiUrl,
                            onValueChange = { apiUrl = it },
                            label = { Text("Hindsight API URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = bankIdOverride,
                            onValueChange = { bankIdOverride = it },
                            label = { Text("Bank ID Override (Optional)") },
                            placeholder = { Text(activeDeal?.bankId ?: "acme-corp-enterprise") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            label = { Text("Hindsight API Token (Session Memory Only)") },
                            singleLine = true,
                            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(
                                        if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle token visibility"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Security: User-entered tokens stay strictly in RAM for this session, are never written to disk, and are excluded from all exports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = Indigo50,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                "Note: Hindsight hackathon participants may have access to promotional credits using code MEMHACK1218. Verify availability with the provider.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Indigo700,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onTestConnection(selectedEngine, apiUrl, bankIdOverride, tokenInput) },
                                enabled = !isTestingConnection,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("test_connection_button")
                            ) {
                                if (isTestingConnection) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text("Test Connection")
                            }
                            Button(
                                onClick = { onSave(selectedEngine, apiUrl, bankIdOverride, tokenInput, darkMode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("save_settings_button")
                            ) {
                                Text("Save Config")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                tokenInput = ""
                                onClearKeys()
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("clear_keys_button")
                        ) {
                            Icon(Icons.Outlined.KeyOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Session Keys")
                        }
                    }

                    // Appearance & Data Management
                    ExecutiveCard {
                        Text("Workspace & Data Management", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Dark Executive Theme", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = darkMode,
                                onCheckedChange = {
                                    darkMode = it
                                    onSave(selectedEngine, apiUrl, bankIdOverride, tokenInput, it)
                                }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        exportedJsonPreview = onExportJson()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("export_json_button")
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export Deal JSON")
                            }
                            OutlinedButton(
                                onClick = { showResetConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Crimson600),
                                border = BorderStroke(1.dp, Crimson600.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_demo_button")
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reset Demo Data")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Demo Data?") },
            text = {
                Text("This restores the original 3 enterprise deals (Acme Corp with 4 calls, Vanguard Logistics, FinPulse Health), consolidated observations, mental models, and clears demo battlecards. Your API configuration and session keys will be preserved.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetDemo()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Crimson600),
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text("Reset Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    exportedJsonPreview?.let { json ->
        AlertDialog(
            onDismissRequest = { exportedJsonPreview = null },
            title = { Text("Exported Memory Bank JSON") },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        text = json,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    ShareUtils.shareText(context, "${activeDeal?.companyName ?: "Deal"} Memory Bank JSON", json)
                    exportedJsonPreview = null
                }) {
                    Text("Share JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    ShareUtils.copyToClipboard(context, "Deal Memory JSON", json)
                    onNotify("Copied Memory Bank JSON to clipboard.")
                    exportedJsonPreview = null
                }) {
                    Text("Copy")
                }
            }
        )
    }
}

@Composable
fun DemoGuideDialog(
    onDismiss: () -> Unit,
    onJumpTo: (AppSection) -> Unit
) {
    val steps = listOf(
        "1. Command Center" to "Inspect Acme Corp ($180K ARR, 4 calls retained) and compare Stateless AI vs. DealMind AI on pricing & security objections.",
        "2. Memory Explorer" to "Inspect Consolidated Observations ([Proof: 2] RBAC & Quarterly Milestones), 4 Living Mental Models, and Disposition sliders.",
        "3. Ingest Call #5" to "Open Ingest & Retain, tap 'Load Sample Call #5', and tap 'Retain & Learn' to watch Proof: 2 -> Proof: 3 evolve live.",
        "4. Multi-Agent Room" to "Run Deal Scout -> Objection Strategist -> Closer Brief to synthesize the 12-section Call #5 Battlecard & email.",
        "5. Export & Reset" to "Export Battlecard Markdown or Deal JSON without leaking credentials, and reset demo state anytime in Settings."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = Indigo600)
                Text("60-Second Judge Demo Guide", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                steps.forEach { (title, body) ->
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                onJumpTo(AppSection.INGEST)
            }) {
                Text("Go to Ingest Call #5")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
