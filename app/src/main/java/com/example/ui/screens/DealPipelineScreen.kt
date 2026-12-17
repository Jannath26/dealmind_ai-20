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
import com.example.domain.model.Deal
import com.example.domain.model.DealStage
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun DealPipelineScreen(
    deals: List<Deal>,
    activeDealId: String,
    onSelectDealAndOpenCommand: (String) -> Unit,
    onSelectDealAndOpenMemory: (String) -> Unit,
    onExportDealJson: suspend (String) -> String,
    onNotify: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var stageFilter by remember { mutableStateOf<DealStage?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val filteredDeals = remember(deals, searchQuery, stageFilter) {
        deals.filter { deal ->
            val matchesStage = stageFilter == null || deal.stage == stageFilter
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                deal.companyName.lowercase().contains(q) ||
                deal.productName.lowercase().contains(q) ||
                deal.bankId.lowercase().contains(q)
            matchesStage && matchesQuery
        }
    }

    val totalArr = filteredDeals.sumOf { it.arrUsd }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("deal_pipeline_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExecutiveCard {
                Text("Enterprise Deal Pipeline", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${filteredDeals.size} isolated memory banks • $${"%,d".format(totalArr)} total ARR",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search deal, product, or bank ID...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = stageFilter == null,
                        onClick = { stageFilter = null },
                        label = { Text("All Stages") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    DealStage.entries.filter { st -> deals.any { it.stage == st } }.forEach { st ->
                        FilterChip(
                            selected = stageFilter == st,
                            onClick = { stageFilter = if (stageFilter == st) null else st },
                            label = { Text(st.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (filteredDeals.isEmpty()) {
            item {
                ExecutiveCard {
                    Text("No deals match your search filter.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        items(filteredDeals, key = { it.id }) { deal ->
            val isActive = deal.id == activeDealId
            ExecutiveCard(
                borderColor = if (isActive) Indigo600 else MaterialTheme.colorScheme.outline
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
                            Text(deal.companyName, style = MaterialTheme.typography.titleLarge)
                            if (isActive) {
                                StatusPill("Active Bank", Indigo50, Indigo700)
                            }
                        }
                        Text(
                            text = "${deal.productName} • Bank: ${deal.bankId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$${"%,d".format(deal.arrUsd)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Indigo600
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(deal.stage.label, Slate100, Slate700)
                    StatusPill("Health ${deal.healthScore}/100", Emerald50, Emerald700)
                }
                Spacer(Modifier.height(8.dp))
                Text(deal.summary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Owner: ${deal.owner} • Next: ${deal.nextActivity}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSelectDealAndOpenCommand(deal.id) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("activate_deal_${deal.id}")
                    ) {
                        Text("Command Arena")
                    }
                    OutlinedButton(
                        onClick = { onSelectDealAndOpenMemory(deal.id) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Memory Bank")
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                val json = onExportDealJson(deal.id)
                                ShareUtils.shareText(context, "${deal.companyName} Memory Bank JSON", json)
                                onNotify("Exported ${deal.companyName} JSON memory bank.")
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = "Export ${deal.companyName} JSON")
                    }
                }
            }
        }
    }
}
