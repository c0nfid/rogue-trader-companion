package com.roguetrader.companion.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roguetrader.companion.R
import com.roguetrader.companion.ui.components.DiceRollerSheet
import com.roguetrader.companion.ui.components.GlobalSearchSheet
import com.roguetrader.companion.ui.screens.ActionsScreen
import com.roguetrader.companion.ui.screens.ArmoryHubScreen
import com.roguetrader.companion.ui.screens.CodexHubScreen
import com.roguetrader.companion.ui.screens.PowersScreen
import com.roguetrader.companion.ui.screens.ShipScreen
import com.roguetrader.companion.ui.theme.LocalRtColors
import com.roguetrader.companion.ui.theme.RogueTraderTheme
import kotlinx.coroutines.launch

private data class NavDestination(
    val label: String,
    val headerTitle: String,
    val icon: ImageVector
)

private val mainDestinations = listOf(
    NavDestination("Кодекс", "Кодекс • Правила и Классы", Icons.Rounded.MenuBook),
    NavDestination("Арсенал", "Арсенал • Предметы и Импланты", Icons.Rounded.Inventory2),
    NavDestination("Психосилы", "Психосилы и Навигация", Icons.Rounded.AutoAwesome),
    NavDestination("Действия", "Боевые действия", Icons.Rounded.FlashOn),
    NavDestination("Корабль", "Пустотный корабль", Icons.Rounded.RocketLaunch)
)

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
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = currentDest.headerTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showGlobalSearch = true },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Глобальный поиск",
                                        tint = rtColors.gold,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.toggleTheme() },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "Переключить тему",
                                        tint = rtColors.gold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = rtColors.cardBorder)
                    }
                }
            },
            bottomBar = {
                Column {
                    HorizontalDivider(color = rtColors.cardBorder)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        mainDestinations.forEachIndexed { index, dest ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        fontSize = 11.sp,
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
                            contentDescription = "d100",
                            modifier = Modifier.size(20.dp)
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
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 32 })
                            .togetherWith(fadeOut(tween(120)))
                    },
                    label = "main_tab_transition"
                ) { tab ->
                    when (tab) {
                        0 -> CodexHubScreen(
                            compendium = viewModel.compendium,
                            bookmarks = bookmarks,
                            onToggleBookmark = viewModel::toggleBookmark,
                            externalSearchFocusId = externalFocusId,
                            onConsumeExternalFocus = { externalFocusId = null }
                        )

                        1 -> ArmoryHubScreen(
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
