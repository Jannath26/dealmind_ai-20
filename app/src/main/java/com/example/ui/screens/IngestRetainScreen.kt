package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.IngestUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun IngestRetainScreen(
    deals: List<Deal>,
    ingestState: IngestUiState,
    onUpdateFields: (String, String, SourceType, String, String, String) -> Unit,
    onLoadSampleCall5: () -> Unit,
    onRetainAndLearn: () -> Unit,
    onGoToMemoryExplorer: () -> Unit,
    onGoToAgentRoom: () -> Unit
) {
    var dealMenuExpanded by remember { mutableStateOf(false) }
    val selectedDeal = deals.firstOrNull { it.id == ingestState.dealId } ?: deals.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ingest_retain_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ingest & Retain — Watch the Agent Learn", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Submit transcripts, Slack notes, or emails to extract facts, evolve observations, and refresh mental models.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onLoadSampleCall5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("load_sample_call_5_button")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Load Sample Call #5 (Acme Corp Live Demo & Security Sign-Off)")
                }

                Spacer(Modifier.height(12.dp))
                Box {
                    OutlinedButton(
                        onClick = { dealMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Target Deal Bank: ${selectedDeal?.companyName ?: "Select Deal"}")
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Rounded.ExpandMore, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = dealMenuExpanded,
                        onDismissRequest = { dealMenuExpanded = false }
                    ) {
                        deals.forEach { d ->
                            DropdownMenuItem(
                                text = { Text("${d.companyName} (${d.bankId})") },
                                onClick = {
                                    dealMenuExpanded = false
                                    onUpdateFields(
                                        d.id,
                                        ingestState.title,
                                        ingestState.sourceType,
                                        ingestState.interactionDate,
                                        ingestState.participants,
                                        ingestState.transcript
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Source Type", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SourceType.entries.forEach { st ->
                        FilterChip(
                            selected = ingestState.sourceType == st,
                            onClick = {
                                onUpdateFields(
                                    ingestState.dealId,
                                    ingestState.title,
                                    st,
                                    ingestState.interactionDate,
                                    ingestState.participants,
                                    ingestState.transcript
                                )
                            },
                            label = { Text(st.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = ingestState.title,
                    onValueChange = {
                        onUpdateFields(
                            ingestState.dealId,
                            it,
                            ingestState.sourceType,
                            ingestState.interactionDate,
                            ingestState.participants,
                            ingestState.transcript
                        )
                    },
                    label = { Text("Interaction Title") },
                    placeholder = { Text("e.g., Call #5 — Live Demo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = ingestState.interactionDate,
                        onValueChange = {
                            onUpdateFields(
                                ingestState.dealId,
                                ingestState.title,
                                ingestState.sourceType,
                                it,
                                ingestState.participants,
                                ingestState.transcript
                            )
                        },
                        label = { Text("Interaction Date") },
                        singleLine = true,
                        modifier = Modifier.weight(0.4f)
                    )
                    OutlinedTextField(
                        value = ingestState.participants,
                        onValueChange = {
                            onUpdateFields(
                                ingestState.dealId,
                                ingestState.title,
                                ingestState.sourceType,
                                ingestState.interactionDate,
                                it,
                                ingestState.transcript
                            )
                        },
                        label = { Text("Participants (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = ingestState.transcript,
                    onValueChange = {
                        onUpdateFields(
                            ingestState.dealId,
                            ingestState.title,
                            ingestState.sourceType,
                            ingestState.interactionDate,
                            ingestState.participants,
                            it
                        )
                    },
                    label = { Text("Transcript / Notes Editor") },
                    placeholder = { Text("Paste sales call transcript, Slack notes, or email thread...") },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transcript_editor_input")
                )

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onRetainAndLearn,
                    enabled = !ingestState.isProcessing && ingestState.transcript.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("retain_and_learn_button")
                ) {
                    if (ingestState.isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Running 6-Step Hindsight Pipeline...")
                    } else {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retain & Learn")
                    }
                }

                ingestState.errorMessage?.let { err ->
                    Spacer(Modifier.height(8.dp))
                    Text(err, style = MaterialTheme.typography.bodySmall, color = Crimson600)
                }
            }
        }

        if (ingestState.steps.isNotEmpty()) {
            item {
                ExecutiveCard(modifier = Modifier.testTag("ingestion_pipeline_card")) {
                    Text("Memory Consolidation Pipeline", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    ingestState.steps.forEach { step ->
                        val (bg, fg, icon) = when (step.status) {
                            StepStatus.SUCCESS -> Triple(Emerald50, Emerald700, Icons.Rounded.CheckCircle)
                            StepStatus.RUNNING -> Triple(Indigo50, Indigo700, Icons.Rounded.Sync)
                            StepStatus.FAILED -> Triple(Crimson50, Crimson700, Icons.Rounded.Error)
                            StepStatus.SKIPPED -> Triple(Amber50, Amber700, Icons.Rounded.SkipNext)
                            StepStatus.PENDING -> Triple(Slate100, Slate500, Icons.Outlined.HourglassEmpty)
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = bg,
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(
                                        text = "STEP ${step.stepNumber} — ${step.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = fg
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(step.detail, style = MaterialTheme.typography.bodySmall, color = Slate800)
                                }
                            }
                        }
                    }

                    ingestState.lastResult?.remoteStatusNote?.let { note ->
                        Spacer(Modifier.height(8.dp))
                        Text(note, style = MaterialTheme.typography.bodySmall, color = Indigo700)
                    }

                    if (!ingestState.isProcessing) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onGoToMemoryExplorer,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("inspect_updated_memory_button")
                            ) {
                                Text("Inspect Proof Counts")
                            }
                            Button(
                                onClick = onGoToAgentRoom,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Run Agent Room")
                            }
                        }
                    }
                }
            }
        }
    }
}
