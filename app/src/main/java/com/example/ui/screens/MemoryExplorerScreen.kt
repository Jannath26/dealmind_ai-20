package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class MemoryTab(val label: String) {
    OBSERVATIONS("Observations"),
    MENTAL_MODELS("Mental Models"),
    FACT_GRAPH("Fact Graph & Timeline"),
    DISPOSITION("Disposition")
}

@Composable
fun MemoryExplorerScreen(
    activeDeal: Deal?,
    observations: List<ConsolidatedObservation>,
    mentalModels: List<MentalModel>,
    memories: List<InteractionMemory>,
    facts: List<ExtractedFact>,
    relationships: List<EntityRelationship>,
    disposition: BankDisposition,
    onUpdateDisposition: (Int, Int, Int) -> Unit
) {
    var selectedTab by remember { mutableStateOf(MemoryTab.OBSERVATIONS) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("memory_explorer_screen")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = "Hindsight Brain Inspector — ${activeDeal?.companyName ?: ""}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Isolated Bank: ${activeDeal?.bankId.orEmpty()} • ${observations.size} Observations • ${facts.size} Facts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MemoryTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("memory_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            MemoryTab.OBSERVATIONS -> ObservationsTab(observations)
            MemoryTab.MENTAL_MODELS -> MentalModelsTab(mentalModels, disposition)
            MemoryTab.FACT_GRAPH -> FactGraphTab(memories, facts, relationships)
            MemoryTab.DISPOSITION -> DispositionTab(disposition, onUpdateDisposition)
        }
    }
}

@Composable
private fun ObservationsTab(observations: List<ConsolidatedObservation>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(observations, key = { it.id }) { obs ->
            var expanded by remember(obs.id) { mutableStateOf(true) }
            ExecutiveCard(
                modifier = Modifier.testTag("observation_card_${obs.topicKey}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(obs.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Confidence: ${(obs.confidence * 100).toInt()}% • Updated ${obs.lastUpdatedLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald700
                        )
                    }
                    ProofBadge(obs.proofCount)
                }

                Spacer(Modifier.height(8.dp))
                Text(obs.belief, style = MaterialTheme.typography.bodyMedium)

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    obs.relatedStakeholders.forEach { st ->
                        StatusPill(st, Slate100, Slate700)
                    }
                    obs.relatedCalls.forEach { call ->
                        StatusPill(call, Indigo50, Indigo700)
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Supporting Evidence (${obs.evidenceRefs.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = Indigo700
                        )
                        Spacer(Modifier.height(4.dp))
                        obs.evidenceRefs.forEach { ref ->
                            Text(
                                text = "• $ref",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MentalModelsTab(mentalModels: List<MentalModel>, disposition: BankDisposition) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = Indigo50,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Indigo500.copy(alpha = 0.25f))
            ) {
                Text(
                    text = "Living Mental Models are synthesized summaries calibrated by Disposition (Skepticism ${disposition.skepticism}/5, Literalism ${disposition.literalism}/5, Empathy ${disposition.empathy}/5). Always distinguish synthesized summaries below from raw source quotes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Indigo700,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        items(mentalModels, key = { it.id }) { mm ->
            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(mm.type.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    StatusPill("Summary", Sky50, Sky600)
                }
                Text(
                    text = "${mm.type.subtitle} • Updated ${mm.lastUpdatedLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(mm.summary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                mm.keyPoints.forEach { kp ->
                    Text("• $kp", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = mm.dispositionNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
            }
        }
    }
}

@Composable
private fun FactGraphTab(
    memories: List<InteractionMemory>,
    facts: List<ExtractedFact>,
    relationships: List<EntityRelationship>
) {
    var categoryFilter by remember { mutableStateOf<FactCategory?>(null) }
    var searchText by remember { mutableStateOf("") }

    val filteredFacts = remember(facts, categoryFilter, searchText) {
        facts.filter { f ->
            val catOk = categoryFilter == null || f.category == categoryFilter
            val q = searchText.trim().lowercase()
            val textOk = q.isEmpty() ||
                f.content.lowercase().contains(q) ||
                f.stakeholderName.orEmpty().lowercase().contains(q) ||
                f.competitorName.orEmpty().lowercase().contains(q) ||
                f.factType.lowercase().contains(q)
            catOk && textOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Graphical Entity Relationship Canvas
        item {
            ExecutiveCard {
                Text("Entity & Relationship Graph", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Visualizing stakeholders, competitors, compliance gates, and commercial signals",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                EntityRelationshipGraphCanvas(
                    relationships = relationships.take(6),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                )
                Spacer(Modifier.height(8.dp))
                relationships.forEach { rel ->
                    Text(
                        text = "• ${rel.sourceEntity} —[${rel.relation}]→ ${rel.targetEntity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Filters
        item {
            ExecutiveCard {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = { Text("Filter by stakeholder, competitor, or keyword...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null },
                        label = { Text("All Facts (${facts.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = categoryFilter == FactCategory.WORLD,
                        onClick = { categoryFilter = if (categoryFilter == FactCategory.WORLD) null else FactCategory.WORLD },
                        label = { Text("World") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = categoryFilter == FactCategory.EXPERIENCE,
                        onClick = { categoryFilter = if (categoryFilter == FactCategory.EXPERIENCE) null else FactCategory.EXPERIENCE },
                        label = { Text("Experience") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Chronological Timeline of Calls & Extracted Facts
        items(filteredFacts, key = { it.id }) { fact ->
            val mem = memories.firstOrNull { it.id == fact.memoryId }
            ExecutiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = fact.category.label,
                        containerColor = if (fact.category == FactCategory.WORLD) Sky50 else Emerald50,
                        contentColor = if (fact.category == FactCategory.WORLD) Sky600 else Emerald700
                    )
                    Text(
                        text = mem?.interactionDateLabel ?: "Recorded",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("${fact.factType}: ${fact.content}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Quote (${mem?.title ?: "Source"}): \"${fact.evidenceQuote}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (fact.outcome != null || fact.stakeholderName != null || fact.competitorName != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fact.stakeholderName?.let { StatusPill(it, Slate100, Slate700) }
                        fact.competitorName?.let { StatusPill("Competitor: $it", Amber50, Amber700) }
                        fact.outcome?.let { StatusPill(it, Emerald50, Emerald700) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntityRelationshipGraphCanvas(
    relationships: List<EntityRelationship>,
    modifier: Modifier = Modifier
) {
    val textMeasurer: TextMeasurer = rememberTextMeasurer()
    val nodes = remember(relationships) {
        val list = linkedSetOf<Pair<String, String>>()
        relationships.forEach { r ->
            list.add(r.sourceEntity to r.sourceType)
            list.add(r.targetEntity.take(20) to r.targetType)
        }
        list.toList().take(8)
    }
    val lineColor = Slate300
    val stakeholderColor = Indigo600
    val competitorColor = Crimson600
    val otherColor = Sky600
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier) {
        if (nodes.isEmpty()) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width * 0.36f
        val ry = size.height * 0.34f

        val positions = nodes.mapIndexed { idx, pair ->
            val angle = (2.0 * PI * idx / nodes.size) - (PI / 2.0)
            val x = cx + (rx * cos(angle)).toFloat()
            val y = cy + (ry * sin(angle)).toFloat()
            pair.first to Offset(x, y)
        }.toMap()

        // Draw edges
        relationships.forEach { rel ->
            val p1 = positions[rel.sourceEntity]
            val p2 = positions[rel.targetEntity.take(20)]
            if (p1 != null && p2 != null) {
                drawLine(
                    color = lineColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 2.5f
                )
            }
        }

        // Draw nodes & crisp labels
        nodes.forEach { (label, type) ->
            val pos = positions[label] ?: return@forEach
            val nodeColor = when {
                type.contains("Stakeholder", true) -> stakeholderColor
                type.contains("Competitor", true) -> competitorColor
                else -> otherColor
            }
            drawCircle(color = surfaceColor, radius = 14.dp.toPx(), center = pos)
            drawCircle(color = nodeColor, radius = 14.dp.toPx(), center = pos, style = Stroke(width = 3.dp.toPx()))
            drawCircle(color = nodeColor.copy(alpha = 0.2f), radius = 10.dp.toPx(), center = pos)

            val measured = textMeasurer.measure(
                text = label.take(16),
                style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = textColor)
            )
            val tx = (pos.x - measured.size.width / 2f).coerceIn(4f, size.width - measured.size.width - 4f)
            val ty = (pos.y + 16.dp.toPx()).coerceIn(4f, size.height - measured.size.height - 4f)
            drawText(measured, topLeft = Offset(tx, ty))
        }
    }
}

@Composable
private fun DispositionTab(
    disposition: BankDisposition,
    onUpdateDisposition: (Int, Int, Int) -> Unit
) {
    var skepticism by remember(disposition.dealId, disposition.skepticism) { mutableStateOf(disposition.skepticism.toFloat()) }
    var literalism by remember(disposition.dealId, disposition.literalism) { mutableStateOf(disposition.literalism.toFloat()) }
    var empathy by remember(disposition.dealId, disposition.empathy) { mutableStateOf(disposition.empathy.toFloat()) }

    val previewDisposition = BankDisposition(
        dealId = disposition.dealId,
        skepticism = skepticism.toInt(),
        literalism = literalism.toInt(),
        empathy = empathy.toInt()
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExecutiveCard {
                Text("Hindsight Bank Disposition Controls", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Configure how this deal bank weighs evidence, risk, and stakeholder psychology during Reflect & Recall.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))

                DispositionSliderRow(
                    title = "Skepticism",
                    value = skepticism,
                    onValueChange = { skepticism = it },
                    caption = "Higher skepticism enforces stricter proof thresholds (>=2 refs) and cautious risk scoring.",
                    testTag = "slider_skepticism"
                )
                Spacer(Modifier.height(10.dp))
                DispositionSliderRow(
                    title = "Literalism",
                    value = literalism,
                    onValueChange = { literalism = it },
                    caption = "Higher literalism anchors intelligence strictly to verbatim buyer statements.",
                    testTag = "slider_literalism"
                )
                Spacer(Modifier.height(10.dp))
                DispositionSliderRow(
                    title = "Empathy",
                    value = empathy,
                    onValueChange = { empathy = it },
                    caption = "Higher empathy emphasizes executive pressures, anxieties, and communication framing.",
                    testTag = "slider_empathy"
                )

                Spacer(Modifier.height(12.dp))
                Surface(
                    color = Indigo50,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "Active Reasoning Effect: ${previewDisposition.describeEffect()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Indigo700,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onUpdateDisposition(skepticism.toInt(), literalism.toInt(), empathy.toInt())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("apply_disposition_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reflect & Recalibrate Models")
                }
            }
        }
    }
}

@Composable
private fun DispositionSliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    caption: String,
    testTag: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            StatusPill("${value.toInt()} / 5", Slate100, Slate800)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..5f,
            steps = 3,
            modifier = Modifier.testTag(testTag)
        )
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
