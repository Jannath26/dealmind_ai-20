package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.AgentRoomUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AgentCollaborationScreen(
    activeDeal: Deal?,
    stakeholders: List<Stakeholder>,
    agentState: AgentRoomUiState,
    aiNotice: String,
    onUpdateFocus: (String, String) -> Unit,
    onRunCollaboration: () -> Unit,
    onExportMarkdown: (Battlecard) -> String,
    onOpenBattlecards: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val targetOptions = remember(stakeholders) {
        listOf("Full Buying Committee") + stakeholders.map { it.name }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("agent_collaboration_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Multi-Agent Collaboration Room", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Band AI-inspired orchestrated workflow across Deal Scout, Objection Strategist, and Closer Brief.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill("3 Agents", Indigo50, Indigo700)
                }

                Spacer(Modifier.height(8.dp))
                AiEngineNoticeBanner(aiNotice)
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = agentState.focusPrompt,
                    onValueChange = { onUpdateFocus(it, agentState.targetStakeholder) },
                    label = { Text("Mission Objective") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(Modifier.height(8.dp))
                Text("Target Stakeholder", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    targetOptions.forEach { target ->
                        FilterChip(
                            selected = agentState.targetStakeholder == target,
                            onClick = { onUpdateFocus(agentState.focusPrompt, target) },
                            label = { Text(target) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRunCollaboration,
                    enabled = !agentState.isRunning && activeDeal != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("run_agents_button")
                ) {
                    if (agentState.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Orchestrating Agents (Step ${agentState.activeStepIndex + 1}/3)...")
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Launch 3-Agent Collaboration")
                    }
                }

                agentState.errorMessage?.let { err ->
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Crimson600, modifier = Modifier.weight(1f))
                        TextButton(onClick = onRunCollaboration) { Text("Retry") }
                    }
                }
            }
        }

        // Agent 1 — Deal Scout
        item {
            AgentCard(
                role = AgentRole.DEAL_SCOUT,
                icon = Icons.Rounded.Search,
                isActive = agentState.isRunning && agentState.activeStepIndex == 0,
                output = agentState.scoutOutput,
                placeholderText = "Retrieves isolated memories, temporal trajectory, stakeholder signals, and missing gaps."
            )
        }

        // Agent 2 — Objection Strategist
        item {
            AgentCard(
                role = AgentRole.OBJECTION_STRATEGIST,
                icon = Icons.Rounded.Shield,
                isActive = agentState.isRunning && agentState.activeStepIndex == 1,
                output = agentState.strategistOutput,
                placeholderText = "Evaluates pricing & security objections, competitor vulnerabilities, and winning vs failed tactics."
            )
        }

        // Agent 3 — Closer Brief
        item {
            AgentCard(
                role = AgentRole.CLOSER_BRIEF,
                icon = Icons.Rounded.EditNote,
                isActive = agentState.isRunning && agentState.activeStepIndex == 2,
                output = agentState.closerOutput,
                placeholderText = "Synthesizes the 12-section pre-call battlecard, demo talking points, and follow-up email."
            )
        }

        // Final Battlecard Output
        agentState.generatedBattlecard?.let { card ->
            item {
                ExecutiveCard(
                    borderColor = Emerald600,
                    modifier = Modifier.testTag("agent_battlecard_result")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill("Battlecard Synthesized", Emerald50, Emerald700, Icons.Rounded.Verified)
                        Text("${card.evidenceReferences.size} Citations", style = MaterialTheme.typography.labelSmall, color = Slate500)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(card.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(card.dealOverview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))

                    Text("Recommended Talking Points", style = MaterialTheme.typography.titleSmall)
                    card.talkingPoints.forEach { tp ->
                        Text("• $tp", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Pricing Strategy (Recommendation)", style = MaterialTheme.typography.titleSmall)
                    Text(card.pricingStrategy, style = MaterialTheme.typography.bodySmall)

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val md = onExportMarkdown(card)
                                ShareUtils.shareText(context, card.title, md)
                                onNotify("Exported Battlecard Markdown.")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_battlecard_md_button")
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Markdown")
                        }
                        Button(
                            onClick = onOpenBattlecards,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Open Full Battlecard")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentCard(
    role: AgentRole,
    icon: ImageVector,
    isActive: Boolean,
    output: AgentStepOutput?,
    placeholderText: String
) {
    val borderColor = when {
        isActive -> Indigo600
        output != null -> Emerald600.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outline
    }
    ExecutiveCard(borderColor = borderColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (output != null || isActive) Indigo50 else Slate100
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = role.displayName,
                        tint = if (output != null || isActive) Indigo600 else Slate600,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Column {
                    Text(role.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(role.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            when {
                isActive -> StatusPill("Working...", Indigo50, Indigo700)
                output != null -> StatusPill("${output.durationMs}ms", Emerald50, Emerald700, Icons.Rounded.Check)
                else -> StatusPill("Standby", Slate100, Slate600)
            }
        }

        Spacer(Modifier.height(8.dp))
        if (output == null) {
            Text(placeholderText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            if (output.contextBadges.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    output.contextBadges.forEach { badge ->
                        StatusPill(badge, Slate100, Slate700)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            output.findings.forEach { f ->
                Text("• $f", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
            }

            if (output.retrievedEvidence.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("Evidence Citations", style = MaterialTheme.typography.labelMedium, color = Indigo700)
                output.retrievedEvidence.forEach { ev ->
                    Text("  – $ev", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                color = Indigo50.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Indigo500.copy(alpha = 0.2f))
            ) {
                Text(
                    text = output.handoffMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = Indigo700,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}
