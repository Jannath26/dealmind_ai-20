package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.seed.SeedDataGenerator
import com.example.domain.model.*
import com.example.ui.ComparisonUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun CommandCenterScreen(
    activeDeal: Deal?,
    allDeals: List<Deal>,
    stakeholders: List<Stakeholder>,
    memories: List<InteractionMemory>,
    observations: List<ConsolidatedObservation>,
    comparisonState: ComparisonUiState,
    aiNotice: String,
    onQuestionChange: (String) -> Unit,
    onRunComparison: (String) -> Unit,
    onRunPreCall5Prep: () -> Unit,
    onGoToIngest: () -> Unit,
    onGoToMemory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("command_center_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Deal Intelligence Hero Card
        item {
            ExecutiveCard(
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = Indigo600.copy(alpha = 0.3f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill(
                                text = activeDeal?.stage?.label ?: "Active Deal",
                                containerColor = Indigo50,
                                contentColor = Indigo700,
                                icon = Icons.Rounded.TrendingUp
                            )
                            StatusPill(
                                text = "${allDeals.size} Deals Loaded",
                                containerColor = Slate100,
                                contentColor = Slate700
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = activeDeal?.let { "${it.companyName} — ${it.productName}" } ?: "Loading Deal...",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = activeDeal?.summary.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Key Metrics Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricChip(
                        label = "ARR",
                        value = activeDeal?.let { "$${"%,d".format(it.arrUsd)}" } ?: "$0"
                    )
                    MetricChip(
                        label = "Calls Retained",
                        value = "${memories.size}"
                    )
                    MetricChip(
                        label = "Observations",
                        value = "${observations.size} (${observations.sumOf { it.proofCount }} proofs)"
                    )
                    MetricChip(
                        label = "Next",
                        value = activeDeal?.nextActivity ?: "Demo"
                    )
                }

                if (stakeholders.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stakeholders.forEach { st ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(st.name, style = MaterialTheme.typography.labelLarge)
                                    SentimentPill(st.sentiment)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRunPreCall5Prep,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pre_call_5_prep_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (activeDeal?.id == SeedDataGenerator.ACME_DEAL_ID) "Pre-Call #5 Battlecard Prep" else "Run Agent Battlecard Prep",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onGoToIngest,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_ingest_button")
                    ) {
                        Icon(Icons.Outlined.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ingest Call")
                    }
                }
            }
        }

        // Before vs. After Memory Arena Header & Prompt Input
        item {
            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Before vs. After Memory Arena",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "A stateless AI forgets. DealMind remembers, learns, and cites verified deal proof.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onGoToMemory,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Inspect Memory")
                    }
                }

                Spacer(Modifier.height(10.dp))
                AiEngineNoticeBanner(aiNotice)
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = comparisonState.question,
                    onValueChange = onQuestionChange,
                    label = { Text("Ask any deal intelligence question") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("arena_question_input"),
                    minLines = 2,
                    maxLines = 3
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SeedDataGenerator.PRELOADED_COMMAND_CENTER_QUESTIONS.forEachIndexed { idx, q ->
                        FilterChip(
                            selected = comparisonState.question == q,
                            onClick = { onRunComparison(q) },
                            label = {
                                Text(
                                    text = q.take(38) + if (q.length > 38) "…" else "",
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("preset_question_$idx")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onRunComparison(comparisonState.question) },
                    enabled = !comparisonState.isLoading && comparisonState.question.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("compare_memory_button")
                ) {
                    if (comparisonState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Comparing Stateless vs. DealMind Memory...")
                    } else {
                        Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Compare Stateless AI vs. DealMind AI")
                    }
                }

                comparisonState.errorMessage?.let { err ->
                    Spacer(Modifier.height(8.dp))
                    Text(err, style = MaterialTheme.typography.bodySmall, color = Crimson600)
                }
            }
        }

        // Side-by-Side (Tablet/Landscape) or Stacked (Phone) Comparison Cards
        comparisonState.result?.let { res ->
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 700.dp
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            StatelessAiPanel(res, Modifier.weight(1f))
                            DealMindMemoryPanel(res, Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatelessAiPanel(res, Modifier.fillMaxWidth())
                            DealMindMemoryPanel(res, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatelessAiPanel(res: ComparisonPanelResult, modifier: Modifier = Modifier) {
    ExecutiveCard(
        modifier = modifier.testTag("stateless_ai_panel"),
        borderColor = Slate300,
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = "Without Hindsight Memory",
                containerColor = Crimson50,
                contentColor = Crimson700,
                icon = Icons.Outlined.PsychologyAlt
            )
            Text("${res.statelessDurationMs}ms", style = MaterialTheme.typography.labelSmall, color = Slate500)
        }
        Spacer(Modifier.height(8.dp))
        Text("Stateless AI", style = MaterialTheme.typography.titleMedium)
        Text(
            "Generic prompt-only response — zero historical deal retrieval",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Text(res.statelessAnswer, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(8.dp))
        Text("Missing Context", style = MaterialTheme.typography.labelLarge, color = Crimson700)
        Spacer(Modifier.height(4.dp))
        res.statelessLimitations.forEach { gap ->
            Row(
                modifier = Modifier.padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null, tint = Crimson600, modifier = Modifier.size(14.dp))
                Text(gap, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DealMindMemoryPanel(res: ComparisonPanelResult, modifier: Modifier = Modifier) {
    var showEvidence by remember { mutableStateOf(true) }

    ExecutiveCard(
        modifier = modifier.testTag("dealmind_memory_panel"),
        borderColor = Indigo600,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = "With Hindsight Memory",
                containerColor = Emerald50,
                contentColor = Emerald700,
                icon = Icons.Rounded.Memory
            )
            Text("${res.memoryDurationMs}ms", style = MaterialTheme.typography.labelSmall, color = Indigo600)
        }
        Spacer(Modifier.height(8.dp))
        Text("DealMind AI — ${res.dealName}", style = MaterialTheme.typography.titleMedium)
        Text(
            res.confidenceLabel,
            style = MaterialTheme.typography.labelMedium,
            color = Emerald700
        )
        Spacer(Modifier.height(6.dp))
        Surface(
            color = Indigo50.copy(alpha = 0.7f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = res.retrievalSummary,
                style = MaterialTheme.typography.bodySmall,
                color = Indigo700,
                modifier = Modifier.padding(10.dp)
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(res.memoryAnswer, style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { showEvidence = !showEvidence }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Consolidated Observations & Evidence (${res.citedObservations.size})",
                style = MaterialTheme.typography.titleSmall,
                color = Indigo600
            )
            Icon(
                imageVector = if (showEvidence) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = "Toggle evidence",
                tint = Indigo600
            )
        }

        AnimatedVisibility(visible = showEvidence) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                res.citedObservations.forEach { obs ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = obs.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                ProofBadge(obs.proofCount)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(obs.belief, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                            obs.evidenceRefs.forEach { ev ->
                                Text(
                                    text = "• $ev",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (res.confirmedFacts.isNotEmpty()) {
                    Text("Confirmed Source Facts", style = MaterialTheme.typography.labelLarge, color = Slate700)
                    res.confirmedFacts.forEach { fact ->
                        Text("• $fact", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (res.interpretations.isNotEmpty()) {
                    Text("AI Interpretations & Recommendations", style = MaterialTheme.typography.labelLarge, color = Indigo700)
                    res.interpretations.forEach { interp ->
                        Text("• $interp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
