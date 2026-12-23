package com.roguetrader.companion.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roguetrader.companion.ui.components.DiceRollerSheet
import com.roguetrader.companion.ui.components.GlobalSearchSheet
import com.roguetrader.companion.ui.screens.ActionsScreen
import com.roguetrader.companion.ui.screens.ItemsScreen
import com.roguetrader.companion.ui.screens.PowersScreen
import com.roguetrader.companion.ui.screens.RulesScreen
import com.roguetrader.companion.ui.screens.ShipScreen
import com.roguetrader.companion.ui.theme.LocalRtColors
import com.roguetrader.companion.ui.theme.RogueTraderTheme
import kotlinx.coroutines.launch

private data class NavDestination(
    val label: String,
    val subtitle: String,
    val icon: ImageVector
)

private val mainDestinations = listOf(
    NavDestination("Правила", "Справочник • CRB, ItS, BFK, NP...", Icons.Rounded.MenuBook),
    NavDestination("Предметы", "Арсенал, броня, импланты, транспорт", Icons.Rounded.Inventory2),
    NavDestination("Психосилы", "Псайкеры, Навигаторы, Варп", Icons.Rounded.AutoAwesome),
    NavDestination("Действия", "Личный и космический бой", Icons.Rounded.FlashOn),
    NavDestination("Корабль", "Мостик, модули, флот", Icons.Rounded.RocketLaunch)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RogueTraderApp(
    viewModel: MainViewModel = viewModel()
) {
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val diceHistory by viewModel.diceHistory.collectAsState()
    val lastRoll by viewModel.lastRoll.collectAsState()
    val ships by viewModel.ships.collectAsState()
    val activeShipId by viewModel.activeShipId.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDiceSheet by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var externalFocusId by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    RogueTraderTheme(darkTheme = isDarkTheme) {
        val rtColors = LocalRtColors.current
        val currentDest = mainDestinations[selectedTab]

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = currentDest.label,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentDest.subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showGlobalSearch = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Глобальный поиск",
                                tint = rtColors.gold
                            )
                        }
                        IconButton(onClick = { viewModel.toggleTheme() }) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) "Светлая тема «Пергамент»" else "Тёмная тема «Когитатор»",
                                tint = rtColors.gold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    mainDestinations.forEachIndexed { index, dest ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Icon(imageVector = dest.icon, contentDescription = dest.label)
                            },
                            label = {
                                Text(
                                    text = dest.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = rtColors.gold,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showDiceSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = "d100"
                        )
                    },
                    text = {
                        Text(
                            text = lastRoll?.let { "d100: ${if (it.value < 10) "0${it.value}" else "${it.value}"}" } ?: "d100",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> RulesScreen(
                        compendium = viewModel.compendium,
                        bookmarks = bookmarks,
                        onToggleBookmark = viewModel::toggleBookmark,
                        externalSearchFocusId = externalFocusId,
                        onConsumeExternalFocus = { externalFocusId = null }
                    )

                    1 -> ItemsScreen(
                        compendium = viewModel.compendium,
                        bookmarks = bookmarks,
                        onToggleBookmark = viewModel::toggleBookmark,
                        externalSearchFocusId = externalFocusId,
                        onConsumeExternalFocus = { externalFocusId = null }
                    )

                    2 -> PowersScreen(
                        compendium = viewModel.compendium,
                        bookmarks = bookmarks,
                        onToggleBookmark = viewModel::toggleBookmark,
                        externalSearchFocusId = externalFocusId,
                        onConsumeExternalFocus = { externalFocusId = null }
                    )

                    3 -> ActionsScreen(
                        compendium = viewModel.compendium,
                        bookmarks = bookmarks,
                        onToggleBookmark = viewModel::toggleBookmark,
                        externalSearchFocusId = externalFocusId,
                        onConsumeExternalFocus = { externalFocusId = null }
                    )

                    else -> ShipScreen(
                        viewModel = viewModel,
                        compendium = viewModel.compendium,
                        ships = ships,
                        activeShipId = activeShipId,
                        bookmarks = bookmarks,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        externalSearchFocusId = externalFocusId,
                        onConsumeExternalFocus = { externalFocusId = null }
                    )
                }
            }
        }

        if (showDiceSheet) {
            DiceRollerSheet(
                lastRoll = lastRoll,
                history = diceHistory,
                onRoll = { viewModel.rollD100() },
                onClearHistory = { viewModel.clearDiceHistory() },
                onDismiss = { showDiceSheet = false }
            )
        }

        if (showGlobalSearch) {
            GlobalSearchSheet(
                compendium = viewModel.compendium,
                onNavigateToHit = { hit ->
                    showGlobalSearch = false
                    selectedTab = hit.tabIndex
                    externalFocusId = hit.id
                },
                onDismiss = { showGlobalSearch = false }
            )
        }
    }
}
