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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Battlecard
import com.example.domain.model.Deal
import com.example.domain.model.Stakeholder
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BattlecardsScreen(
    deals: List<Deal>,
    activeDeal: Deal?,
    stakeholders: List<Stakeholder>,
    battlecards: List<Battlecard>,
    onGenerateBattlecard: (String, String) -> Unit,
    onSaveEdit: (Battlecard) -> Unit,
    onGenerateEmail: suspend (String, String) -> String,
    onFormatMarkdown: (Battlecard) -> String,
    onNotify: (String) -> Unit
) {
    var selectedDealId by remember(activeDeal?.id) { mutableStateOf(activeDeal?.id ?: deals.firstOrNull()?.id.orEmpty()) }
    var targetStakeholder by remember { mutableStateOf("Full Buying Committee") }
    var expandedCardId by remember(battlecards.firstOrNull()?.id) { mutableStateOf(battlecards.firstOrNull()?.id) }
    var editingCard by remember { mutableStateOf<Battlecard?>(null) }
    var emailPreview by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val stakeholderOptions = remember(stakeholders) {
        listOf("Full Buying Committee") + stakeholders.map { it.name }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("battlecards_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExecutiveCard {
                Text("Battlecards Workspace", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Review, edit, export as Markdown, and draft evidence-backed follow-up emails.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                Text("Target Deal", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    deals.forEach { d ->
                        FilterChip(
                            selected = selectedDealId == d.id,
                            onClick = { selectedDealId = d.id },
                            label = { Text(d.companyName) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Target Stakeholder", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    stakeholderOptions.forEach { st ->
                        FilterChip(
                            selected = targetStakeholder == st,
                            onClick = { targetStakeholder = st },
                            label = { Text(st) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (selectedDealId.isNotBlank()) {
                                onGenerateBattlecard(selectedDealId, targetStakeholder)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("generate_battlecard_button")
                    ) {
                        Icon(Icons.Rounded.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Battlecard")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                emailPreview = onGenerateEmail(selectedDealId, targetStakeholder)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Follow-Up Email")
                    }
                }
            }
        }

        if (battlecards.isEmpty()) {
            item {
                ExecutiveCard {
                    Text(
                        "No saved battlecards yet. Tap 'Generate Battlecard' above or launch the Multi-Agent Collaboration Room to synthesize one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(battlecards, key = { it.id }) { card ->
            val isExpanded = expandedCardId == card.id
            val dateStr = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(card.createdAtMillis))

            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(card.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$dateStr • Target: ${card.targetStakeholder} • ${card.evidenceReferences.size} Evidence Refs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { expandedCardId = if (isExpanded) null else card.id }) {
                        Icon(
                            if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Expand Battlecard"
                        )
                    }
                }

                if (isExpanded) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(10.dp))

                    BattlecardSection("1. Deal Overview", card.dealOverview)
                    BattlecardSection("2. Stakeholder Map", card.stakeholderMap)
                    BattlecardListSection("3. Buyer Priorities (Confirmed)", card.buyerPriorities)
                    BattlecardListSection("4. Known Objections (Confirmed)", card.knownObjections)
                    BattlecardListSection("5. Winning Responses (Strategic Recommendation)", card.winningResponses)
                    BattlecardSection("6. Competitor Intelligence", card.competitorIntel)
                    BattlecardSection("7. Pricing Strategy (Strategic Recommendation)", card.pricingStrategy)
                    BattlecardListSection("8. Recommended Call Agenda", card.recommendedAgenda)
                    BattlecardListSection("9. Personalized Talking Points (Recommendation)", card.talkingPoints)
                    BattlecardListSection("10. Risks & Open Questions", card.risksAndOpenQuestions)
                    BattlecardListSection("11. Suggested Next Actions", card.nextActions)
                    BattlecardListSection("12. Evidence & Confidence References", card.evidenceReferences)
                    BattlecardSection("Follow-Up Email Draft", card.followUpEmail)

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { editingCard = card },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = {
                                val md = onFormatMarkdown(card)
                                ShareUtils.copyToClipboard(context, card.title, md)
                                onNotify("Copied Battlecard Markdown to clipboard.")
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy MD")
                        }
                        Button(
                            onClick = {
                                val md = onFormatMarkdown(card)
                                ShareUtils.shareText(context, card.title, md)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export")
                        }
                    }
                }
            }
        }
    }

    editingCard?.let { card ->
        var editedTitle by remember(card.id) { mutableStateOf(card.title) }
        var editedPricing by remember(card.id) { mutableStateOf(card.pricingStrategy) }
        var editedEmail by remember(card.id) { mutableStateOf(card.followUpEmail) }

        AlertDialog(
            onDismissRequest = { editingCard = null },
            title = { Text("Edit Battlecard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedTitle,
                        onValueChange = { editedTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedPricing,
                        onValueChange = { editedPricing = it },
                        label = { Text("Pricing Strategy") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedEmail,
                        onValueChange = { editedEmail = it },
                        label = { Text("Follow-Up Email") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveEdit(
                        card.copy(
                            title = editedTitle,
                            pricingStrategy = editedPricing,
                            followUpEmail = editedEmail
                        )
                    )
                    editingCard = null
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCard = null }) { Text("Cancel") }
            }
        )
    }

    emailPreview?.let { email ->
        AlertDialog(
            onDismissRequest = { emailPreview = null },
            title = { Text("Personalized Follow-Up Email") },
            text = {
                Text(email, style = MaterialTheme.typography.bodySmall)
            },
            confirmButton = {
                Button(onClick = {
                    ShareUtils.copyToClipboard(context, "Follow-Up Email", email)
                    onNotify("Copied email to clipboard.")
                    emailPreview = null
                }) {
                    Text("Copy Email")
                }
            },
            dismissButton = {
                TextButton(onClick = { emailPreview = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun BattlecardSection(heading: String, body: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(heading, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Indigo700)
        Text(body, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun BattlecardListSection(heading: String, items: List<String>) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(heading, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Indigo700)
        items.forEach { item ->
            Text("• $item", style = MaterialTheme.typography.bodySmall)
        }
    }
}
