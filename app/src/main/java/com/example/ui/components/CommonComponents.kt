package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.theme.*

@Composable
fun ExecutiveCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ProofBadge(proofCount: Int, modifier: Modifier = Modifier) {
    StatusPill(
        text = "Proof: $proofCount",
        containerColor = Indigo50,
        contentColor = Indigo700,
        icon = Icons.Rounded.Verified,
        modifier = modifier
    )
}

@Composable
fun SentimentPill(sentiment: Sentiment, modifier: Modifier = Modifier) {
    val (bg, fg) = when (sentiment) {
        Sentiment.POSITIVE -> Emerald50 to Emerald700
        Sentiment.CAUTIOUS -> Amber50 to Amber700
        Sentiment.NEUTRAL -> Slate100 to Slate700
        Sentiment.CONCERNED -> Amber50 to Amber700
        Sentiment.BLOCKER -> Crimson50 to Crimson700
    }
    StatusPill(text = sentiment.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun AiEngineNoticeBanner(notice: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = Sky50,
        border = BorderStroke(1.dp, Sky500.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "AI Engine Status",
                tint = Sky600,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = Slate700
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealMindTopBar(
    deals: List<Deal>,
    activeDeal: Deal?,
    settings: HindsightSettings,
    onSelectDeal: (String) -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDemoGuide: () -> Unit
) {
    var dealMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Slate900),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = "DealMind AI Logo",
                            tint = Indigo500,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DealMind AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = settings.engineType.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settings.connectionStatus == ConnectionStatus.ERROR) Crimson600 else Emerald600,
                                maxLines = 1
                            )
                            Text("•", style = MaterialTheme.typography.labelSmall, color = Slate400)
                            Text(
                                text = "Local Demo Reasoning",
                                style = MaterialTheme.typography.labelSmall,
                                color = Sky600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onOpenDemoGuide,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("demo_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = null,
                            tint = Indigo600,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("60s Guide", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (settings.darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = "Toggle Light or Dark Theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "API & Hindsight Settings",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Active Deal Bank Selector Row
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { dealMenuExpanded = true }
                        .testTag("active_deal_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Indigo600)
                            )
                            Text(
                                text = activeDeal?.let { "${it.companyName} — $${"%,d".format(it.arrUsd)} ARR" }
                                    ?: "Select Deal Bank",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            activeDeal?.let {
                                Text(
                                    text = it.stage.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Indigo600,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = "Switch active deal",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = dealMenuExpanded,
                    onDismissRequest = { dealMenuExpanded = false }
                ) {
                    deals.forEach { deal ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "${deal.companyName} ($${"%,d".format(deal.arrUsd)})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${deal.productName} • Bank: ${deal.bankId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = {
                                if (deal.id == activeDeal?.id) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Indigo600)
                                } else {
                                    Icon(Icons.Outlined.Business, contentDescription = null)
                                }
                            },
                            onClick = {
                                dealMenuExpanded = false
                                onSelectDeal(deal.id)
                            }
                        )
                    }
                }
            }
        }
    }
}
