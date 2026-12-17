package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.DealMindTheme

private fun iconForSection(section: AppSection, selected: Boolean): ImageVector {
    return when (section) {
        AppSection.COMMAND_CENTER -> if (selected) Icons.Rounded.CompareArrows else Icons.Outlined.CompareArrows
        AppSection.PIPELINE -> if (selected) Icons.Rounded.BusinessCenter else Icons.Outlined.BusinessCenter
        AppSection.INGEST -> if (selected) Icons.Rounded.PostAdd else Icons.Outlined.PostAdd
        AppSection.MEMORY_EXPLORER -> if (selected) Icons.Rounded.Psychology else Icons.Outlined.Psychology
        AppSection.AGENT_ROOM -> if (selected) Icons.Rounded.Groups else Icons.Outlined.Groups
        AppSection.BATTLECARDS -> if (selected) Icons.Rounded.Style else Icons.Outlined.Style
        AppSection.ACTIVITY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    }
}

@Composable
fun DealMindApp(viewModel: DealMindViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessionToken by viewModel.sessionToken.collectAsStateWithLifecycle()
    val deals by viewModel.deals.collectAsStateWithLifecycle()
    val activeDeal by viewModel.activeDeal.collectAsStateWithLifecycle()
    val activeDealId by viewModel.activeDealId.collectAsStateWithLifecycle()
    val stakeholders by viewModel.stakeholders.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val facts by viewModel.facts.collectAsStateWithLifecycle()
    val relationships by viewModel.relationships.collectAsStateWithLifecycle()
    val observations by viewModel.observations.collectAsStateWithLifecycle()
    val mentalModels by viewModel.mentalModels.collectAsStateWithLifecycle()
    val disposition by viewModel.disposition.collectAsStateWithLifecycle()
    val battlecards by viewModel.allBattlecards.collectAsStateWithLifecycle()
    val activities by viewModel.allActivities.collectAsStateWithLifecycle()

    val currentSection by viewModel.currentSection.collectAsStateWithLifecycle()
    val comparisonState by viewModel.comparisonState.collectAsStateWithLifecycle()
    val ingestState by viewModel.ingestState.collectAsStateWithLifecycle()
    val agentState by viewModel.agentRoomState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isTestingConnection by viewModel.isTestingConnection.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }
    var showDemoGuide by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    if (currentSection != AppSection.COMMAND_CENTER) {
        BackHandler {
            viewModel.navigateTo(AppSection.COMMAND_CENTER)
        }
    }

    val primaryBottomSections = remember {
        listOf(
            AppSection.COMMAND_CENTER,
            AppSection.INGEST,
            AppSection.MEMORY_EXPLORER,
            AppSection.AGENT_ROOM,
            AppSection.BATTLECARDS
        )
    }

    DealMindTheme(darkTheme = settings.darkMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 820.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        DealMindTopBar(
                            deals = deals,
                            activeDeal = activeDeal,
                            settings = settings,
                            onSelectDeal = { viewModel.selectDeal(it) },
                            onToggleDarkMode = {
                                viewModel.saveSettings(
                                    engineType = settings.engineType,
                                    apiUrl = settings.apiUrl,
                                    bankIdOverride = settings.bankIdOverride,
                                    token = sessionToken,
                                    darkMode = !settings.darkMode
                                )
                            },
                            onOpenSettings = { showSettings = true },
                            onOpenDemoGuide = { showDemoGuide = true }
                        )
                        if (!isExpandedScreen) {
                            // Compact quick-access bar so all 7 sections including Pipeline & Activity are 1 tap away
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppSection.entries.forEach { section ->
                                        FilterChip(
                                            selected = currentSection == section,
                                            onClick = { viewModel.navigateTo(section) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = iconForSection(section, currentSection == section),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(section.label, maxLines = 1) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("nav_chip_${section.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!isExpandedScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            primaryBottomSections.forEach { section ->
                                val selected = currentSection == section
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(section) },
                                    icon = {
                                        Icon(
                                            imageVector = iconForSection(section, selected),
                                            contentDescription = section.label
                                        )
                                    },
                                    label = { Text(section.shortLabel, maxLines = 1) },
                                    modifier = Modifier.testTag("bottom_nav_${section.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpandedScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(Modifier.height(8.dp))
                            AppSection.entries.forEach { section ->
                                val selected = currentSection == section
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(section) },
                                    icon = {
                                        Icon(
                                            imageVector = iconForSection(section, selected),
                                            contentDescription = section.label
                                        )
                                    },
                                    label = { Text(section.shortLabel, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_nav_${section.name.lowercase()}")
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outline)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        when (currentSection) {
                            AppSection.COMMAND_CENTER -> CommandCenterScreen(
                                activeDeal = activeDeal,
                                allDeals = deals,
                                stakeholders = stakeholders,
                                memories = memories,
                                observations = observations,
                                comparisonState = comparisonState,
                                aiNotice = viewModel.aiNotice,
                                onQuestionChange = viewModel::updateComparisonQuestion,
                                onRunComparison = { q -> viewModel.runComparison(q) },
                                onRunPreCall5Prep = {
                                    viewModel.runMultiAgentCollaboration(
                                        customFocus = "Prepare Pre-Call #5 closing battlecard addressing RBAC auditability and quarterly milestones",
                                        customTarget = "Full Buying Committee",
                                        navigateToAgents = true
                                    )
                                },
                                onGoToIngest = { viewModel.navigateTo(AppSection.INGEST) },
                                onGoToMemory = { viewModel.navigateTo(AppSection.MEMORY_EXPLORER) }
                            )

                            AppSection.PIPELINE -> DealPipelineScreen(
                                deals = deals,
                                activeDealId = activeDealId,
                                onSelectDealAndOpenCommand = { id ->
                                    viewModel.selectDeal(id)
                                    viewModel.navigateTo(AppSection.COMMAND_CENTER)
                                },
                                onSelectDealAndOpenMemory = { id ->
                                    viewModel.selectDeal(id)
                                    viewModel.navigateTo(AppSection.MEMORY_EXPLORER)
                                },
                                onExportDealJson = { id -> viewModel.repository.exportDealMemoryJson(id) },
                                onNotify = viewModel::showMessage
                            )

                            AppSection.INGEST -> IngestRetainScreen(
                                deals = deals,
                                ingestState = ingestState,
                                onUpdateFields = viewModel::updateIngestFields,
                                onLoadSampleCall5 = viewModel::loadSampleCall5,
                                onRetainAndLearn = viewModel::retainAndLearn,
                                onGoToMemoryExplorer = { viewModel.navigateTo(AppSection.MEMORY_EXPLORER) },
                                onGoToAgentRoom = { viewModel.navigateTo(AppSection.AGENT_ROOM) }
                            )

                            AppSection.MEMORY_EXPLORER -> MemoryExplorerScreen(
                                activeDeal = activeDeal,
                                observations = observations,
                                mentalModels = mentalModels,
                                memories = memories,
                                facts = facts,
                                relationships = relationships,
                                disposition = disposition,
                                onUpdateDisposition = viewModel::updateDisposition
                            )

                            AppSection.AGENT_ROOM -> AgentCollaborationScreen(
                                activeDeal = activeDeal,
                                stakeholders = stakeholders,
                                agentState = agentState,
                                aiNotice = viewModel.aiNotice,
                                onUpdateFocus = viewModel::updateAgentFocus,
                                onRunCollaboration = { viewModel.runMultiAgentCollaboration() },
                                onExportMarkdown = viewModel::formatBattlecardMarkdown,
                                onOpenBattlecards = { viewModel.navigateTo(AppSection.BATTLECARDS) },
                                onNotify = viewModel::showMessage
                            )

                            AppSection.BATTLECARDS -> BattlecardsScreen(
                                deals = deals,
                                activeDeal = activeDeal,
                                stakeholders = stakeholders,
                                battlecards = battlecards,
                                onGenerateBattlecard = viewModel::generateBattlecardForDeal,
                                onSaveEdit = viewModel::saveBattlecardEdit,
                                onGenerateEmail = viewModel::generateFollowUpEmail,
                                onFormatMarkdown = viewModel::formatBattlecardMarkdown,
                                onNotify = viewModel::showMessage
                            )

                            AppSection.ACTIVITY -> ActivityHistoryScreen(
                                deals = deals,
                                activities = activities,
                                onSelectDeal = { id ->
                                    viewModel.selectDeal(id)
                                    viewModel.navigateTo(AppSection.COMMAND_CENTER)
                                }
                            )
                        }
                    }
                }
            }

            if (showSettings) {
                SettingsDialog(
                    settings = settings,
                    sessionToken = sessionToken,
                    activeDeal = activeDeal,
                    isTestingConnection = isTestingConnection,
                    onDismiss = { showSettings = false },
                    onSave = viewModel::saveSettings,
                    onTestConnection = viewModel::testConnection,
                    onClearKeys = viewModel::clearKeys,
                    onExportJson = viewModel::exportActiveDealJson,
                    onResetDemo = viewModel::resetDemoData,
                    onNotify = viewModel::showMessage
                )
            }

            if (showDemoGuide) {
                DemoGuideDialog(
                    onDismiss = { showDemoGuide = false },
                    onJumpTo = viewModel::navigateTo
                )
            }
        }
    }
}
