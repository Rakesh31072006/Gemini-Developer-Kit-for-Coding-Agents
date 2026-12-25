package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.ThemeMode
import com.example.ui.screens.AskAiScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.McpScreen
import com.example.ui.screens.SkillDetailScreen
import com.example.ui.screens.SkillsScreen
import kotlinx.coroutines.launch

const val ROUTE_HUB = "hub"
const val ROUTE_SKILLS = "skills"
const val ROUTE_MCP = "mcp"
const val ROUTE_ASK_AI = "ask_ai"
const val ROUTE_SKILL_DETAIL = "skill_detail/{skillId}"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelTabs = listOf(
    NavTab(ROUTE_HUB, R.string.nav_hub, Icons.Rounded.Home, Icons.Outlined.Home, "nav_hub"),
    NavTab(ROUTE_SKILLS, R.string.nav_skills, Icons.Rounded.Extension, Icons.Outlined.Extension, "nav_skills"),
    NavTab(ROUTE_MCP, R.string.nav_mcp, Icons.Rounded.Hub, Icons.Outlined.Hub, "nav_mcp"),
    NavTab(ROUTE_ASK_AI, R.string.nav_ask_ai, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ask_ai")
)

@Composable
fun SkillMcpApp(
    viewModel: SkillMcpViewModel
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showThemeDialog by remember { mutableStateOf(false) }

    val savedSkillIds by viewModel.savedSkillIds.collectAsStateWithLifecycle()
    val filteredSkills by viewModel.filteredSkills.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val globalInstall by viewModel.globalInstall.collectAsStateWithLifecycle()
    val quickSetupUsesPlugin by viewModel.quickSetupUsesPlugin.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val mcpConfig by viewModel.mcpConfig.collectAsStateWithLifecycle()
    val probeState by viewModel.probeState.collectAsStateWithLifecycle()
    val probeHistory by viewModel.probeHistory.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTopLevelRoute = TopLevelTabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToAskAiWithPrompt: (String?) -> Unit = { prompt ->
        navigateToTab(ROUTE_ASK_AI)
        if (!prompt.isNullOrBlank()) {
            viewModel.sendPrompt(prompt)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && isTopLevelRoute) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        TopLevelTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                if (useRail && isTopLevelRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TopLevelTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HUB
                    ) {
                        composable(ROUTE_HUB) {
                            HubScreen(
                                featuredSkills = viewModel.allSkills.filter { it.isFeatured },
                                savedSkillIds = savedSkillIds,
                                globalInstall = globalInstall,
                                quickSetupUsesPlugin = quickSetupUsesPlugin,
                                probeState = probeState,
                                endpointUrl = mcpConfig.endpointUrl,
                                onToggleGlobalInstall = viewModel::setGlobalInstall,
                                onSetQuickSetupMode = viewModel::setQuickSetupMode,
                                onRunProbe = { viewModel.runMcpProbe() },
                                onOpenSkill = { id -> navController.navigate("skill_detail/$id") },
                                onToggleSaveSkill = viewModel::toggleSavedSkill,
                                onNavigateToSkills = { navigateToTab(ROUTE_SKILLS) },
                                onNavigateToMcp = { navigateToTab(ROUTE_MCP) },
                                onNavigateToAskAi = navigateToAskAiWithPrompt,
                                onOpenThemeDialog = { showThemeDialog = true },
                                onShowMessage = showMessage
                            )
                        }

                        composable(ROUTE_SKILLS) {
                            SkillsScreen(
                                skills = filteredSkills,
                                savedSkillIds = savedSkillIds,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onToggleSave = viewModel::toggleSavedSkill,
                                onOpenSkill = { id -> navController.navigate("skill_detail/$id") }
                            )
                        }

                        composable(
                            route = ROUTE_SKILL_DETAIL,
                            arguments = listOf(navArgument("skillId") { type = NavType.StringType })
                        ) { entry ->
                            val skillId = entry.arguments?.getString("skillId").orEmpty()
                            val skill = viewModel.getSkillById(skillId)
                            if (skill != null) {
                                SkillDetailScreen(
                                    skill = skill,
                                    isSaved = savedSkillIds.contains(skill.id),
                                    globalInstall = globalInstall,
                                    onBack = { navController.popBackStack() },
                                    onToggleSave = { viewModel.toggleSavedSkill(skill.id) },
                                    onToggleGlobalInstall = viewModel::setGlobalInstall,
                                    onAskAi = { prompt -> navigateToAskAiWithPrompt(prompt) },
                                    onShowMessage = showMessage
                                )
                            } else {
                                androidx.compose.runtime.LaunchedEffect(Unit) {
                                    navController.popBackStack()
                                }
                            }
                        }

                        composable(ROUTE_MCP) {
                            McpScreen(
                                config = mcpConfig,
                                probeState = probeState,
                                probeHistory = probeHistory,
                                onUrlChange = viewModel::updateMcpUrl,
                                onResetUrl = viewModel::resetMcpUrl,
                                onAliasChange = viewModel::updateServerAlias,
                                onSelectClient = viewModel::selectMcpClient,
                                onSelectTransport = viewModel::selectMcpTransport,
                                onRunProbe = { viewModel.runMcpProbe() },
                                onShowMessage = showMessage
                            )
                        }

                        composable(ROUTE_ASK_AI) {
                            AskAiScreen(
                                messages = messages,
                                aiState = aiState,
                                composerText = composerText,
                                onComposerChange = viewModel::updateComposerText,
                                onSend = { viewModel.sendPrompt(it) },
                                onRetry = viewModel::retryFailedPrompt,
                                onClear = viewModel::clearConversation,
                                onShowMessage = showMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            selectedMode = themeMode,
            onSelectMode = { mode ->
                viewModel.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }
}

@Composable
private fun ThemePickerDialog(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_dialog_title)) },
        text = {
            Column {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .selectable(
                                selected = mode == selectedMode,
                                onClick = { onSelectMode(mode) },
                                role = Role.RadioButton
                            )
                            .testTag("theme_option_${mode.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == selectedMode,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
