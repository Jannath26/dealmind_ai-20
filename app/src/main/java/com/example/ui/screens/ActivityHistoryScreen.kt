package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityLogEntry
import com.example.domain.model.ActivityType
import com.example.domain.model.Deal
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActivityHistoryScreen(
    deals: List<Deal>,
    activities: List<ActivityLogEntry>,
    onSelectDeal: (String) -> Unit
) {
    var selectedDealId by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf<ActivityType?>(null) }

    val filtered = remember(activities, selectedDealId, selectedType) {
        activities.filter { act ->
            (selectedDealId == null || act.dealId == selectedDealId) &&
                (selectedType == null || act.type == selectedType)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("activity_history_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExecutiveCard {
                Text("Activity & Memory Audit History", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Chronological ledger of retained calls, evolved observations, reflected models, and generated battlecards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDealId == null,
                        onClick = { selectedDealId = null },
                        label = { Text("All Deals") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    deals.forEach { d ->
                        FilterChip(
                            selected = selectedDealId == d.id,
                            onClick = { selectedDealId = if (selectedDealId == d.id) null else d.id },
                            label = { Text(d.companyName) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        label = { Text("All Events") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    ActivityType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = if (selectedType == t) null else t },
                            label = { Text(t.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { act ->
            val timeStr = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(act.timestampMillis))
            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(act.type.label, Indigo50, Indigo700)
                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = Slate500)
                }
                Spacer(Modifier.height(6.dp))
                Text(act.title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(act.detail, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${act.dealName} • ${act.sourceRef ?: "System"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { onSelectDeal(act.dealId) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open Deal")
                    }
                }
            }
        }
    }
}
