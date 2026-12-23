package com.roguetrader.companion.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roguetrader.companion.R
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.ComputedShipStats
import com.roguetrader.companion.data.SavedShip
import com.roguetrader.companion.data.ShipComponent
import com.roguetrader.companion.data.ShipEngine
import com.roguetrader.companion.data.ShipHull
import com.roguetrader.companion.data.ShipPreset
import com.roguetrader.companion.data.ShipSlotNames
import com.roguetrader.companion.data.SourceBooks
import com.roguetrader.companion.data.StatPair
import com.roguetrader.companion.ui.MainViewModel
import com.roguetrader.companion.ui.components.AlignedEntityHeader
import com.roguetrader.companion.ui.components.AlignedStatGrid
import com.roguetrader.companion.ui.components.ArtRegistry
import com.roguetrader.companion.ui.components.ArtworkTile
import com.roguetrader.companion.ui.components.CollapsibleSourceFilter
import com.roguetrader.companion.ui.components.CompactChipRow
import com.roguetrader.companion.ui.components.CompactSearchBar
import com.roguetrader.companion.ui.components.EmptySearchPlaceholder
import com.roguetrader.companion.ui.components.ImperialCard
import com.roguetrader.companion.ui.components.SourceBadge
import com.roguetrader.companion.ui.components.StatBadge
import com.roguetrader.companion.ui.components.TagPill
import com.roguetrader.companion.ui.theme.LocalRtColors
import kotlinx.coroutines.launch

private enum class ShipDrawerSection(val title: String, val icon: ImageVector) {
    BRIDGE("Мостик и бой", Icons.Rounded.Dashboard),
    HULL_IDENTITY("Корпус и Дух Машины", Icons.Rounded.Tune),
    ESSENTIALS("Обязательные модули", Icons.Rounded.Build),
    WEAPONS("Вооружение и слоты", Icons.Rounded.GpsFixed),
    SUPPLEMENTALS("Дополнительные отсеки", Icons.Rounded.Extension),
    CATALOG("Каталог модулей", Icons.Rounded.MenuBook)
}

@Composable
fun ShipScreen(
    viewModel: MainViewModel,
    compendium: CompendiumData,
    ships: List<SavedShip>,
    activeShipId: String,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    // Stage 1: Fleet Selection (false) -> Stage 2: Selected Ship Workspace + Side Drawer (true)
    var isShipOpened by remember { mutableStateOf(false) }
    var activeSection by remember { mutableStateOf(ShipDrawerSection.BRIDGE) }
    var showNewShipDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var catalogQuery by remember { mutableStateOf("") }
    var catalogShowHulls by remember { mutableStateOf(false) }

    val activeShip = ships.firstOrNull { it.id == activeShipId } ?: ships.first()
    val stats = remember(activeShip, compendium) { ShipEngine.computeStats(activeShip, compendium) }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            isShipOpened = true
            activeSection = ShipDrawerSection.CATALOG
            val hull = compendium.hullsById[externalSearchFocusId]
            val comp = compendium.componentsById[externalSearchFocusId]
            if (hull != null) {
                catalogShowHulls = true
                catalogQuery = hull.nameRu
            } else if (comp != null) {
                catalogShowHulls = false
                catalogQuery = comp.nameRu
            }
            onConsumeExternalFocus()
        }
    }

    AnimatedContent(
        targetState = isShipOpened,
        transitionSpec = { fadeIn(tween(170)).togetherWith(fadeOut(tween(120))) },
        label = "ship_stage_transition"
    ) { opened ->
        if (!opened) {
            FleetSelectionScreen(
                ships = ships,
                compendium = compendium,
                onOpenShip = { ship ->
                    viewModel.selectShip(ship.id)
                    activeSection = ShipDrawerSection.BRIDGE
                    isShipOpened = true
                },
                onConfigureShip = { ship ->
                    viewModel.selectShip(ship.id)
                    activeSection = ShipDrawerSection.HULL_IDENTITY
                    isShipOpened = true
                },
                onRenameShip = { ship ->
                    viewModel.selectShip(ship.id)
                    showRenameDialog = true
                },
                onDuplicateShip = { ship ->
                    viewModel.selectShip(ship.id)
                    viewModel.duplicateActiveShip()
                    onShowMessage("Создана копия корабля")
                },
                onDeleteShip = { ship ->
                    viewModel.deleteShip(ship.id)
                    onShowMessage("Корабль удалён")
                },
                onAddShipClick = { showNewShipDialog = true }
            )
        } else {
            ShipWorkspaceWithSideMenu(
                ship = activeShip,
                allShips = ships,
                stats = stats,
                compendium = compendium,
                viewModel = viewModel,
                activeSection = activeSection,
                onSelectSection = { activeSection = it },
                onBackToFleet = { isShipOpened = false },
                onSwitchShip = { ship -> viewModel.selectShip(ship.id) },
                onAddShipClick = { showNewShipDialog = true },
                onRenameClick = { showRenameDialog = true },
                onDuplicateClick = {
                    viewModel.duplicateActiveShip()
                    onShowMessage("Создана копия корабля")
                },
                onDeleteClick = {
                    viewModel.deleteShip(activeShip.id)
                    isShipOpened = false
                    onShowMessage("Корабль удалён")
                },
                bookmarks = bookmarks,
                onToggleBookmark = onToggleBookmark,
                catalogQuery = catalogQuery,
                onCatalogQueryChange = { catalogQuery = it },
                catalogShowHulls = catalogShowHulls,
                onCatalogShowHullsChange = { catalogShowHulls = it },
                onShowMessage = onShowMessage
            )
        }
    }

    if (showNewShipDialog) {
        NewShipDialog(
            compendium = compendium,
            onCreatePreset = { preset ->
                viewModel.createShipFromPreset(preset)
                showNewShipDialog = false
                isShipOpened = true
                activeSection = ShipDrawerSection.BRIDGE
                onShowMessage("Добавлен корабль: ${preset.name}")
            },
            onCreateCustom = { name, hull ->
                viewModel.createShipWithHull(name, hull)
                showNewShipDialog = false
                isShipOpened = true
                activeSection = ShipDrawerSection.HULL_IDENTITY
                onShowMessage("Создан корабль: $name")
            },
            onDismiss = { showNewShipDialog = false }
        )
    }

    if (showRenameDialog) {
        RenameShipDialog(
            currentName = activeShip.name,
            onConfirm = { newName ->
                viewModel.renameActiveShip(newName)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }
}

@Composable
private fun FleetSelectionScreen(
    ships: List<SavedShip>,
    compendium: CompendiumData,
    onOpenShip: (SavedShip) -> Unit,
    onConfigureShip: (SavedShip) -> Unit,
    onRenameShip: (SavedShip) -> Unit,
    onDuplicateShip: (SavedShip) -> Unit,
    onDeleteShip: (SavedShip) -> Unit,
    onAddShipClick: () -> Unit
) {
    val rtColors = LocalRtColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "fleet_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Выберите корабль",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Флотилия династии • ${ships.size} судна",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onAddShipClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Корабль")
                }
            }
        }

        items(ships, key = { it.id }) { ship ->
            val stats = remember(ship, compendium) { ShipEngine.computeStats(ship, compendium) }
            val hullFraction = if (stats.maxHullIntegrity > 0) {
                (ship.currentHull.toFloat() / stats.maxHullIntegrity.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val hasAlert = stats.isPowerOverloaded || stats.isSpaceOverloaded || ship.statusFire

            ImperialCard(
                onClick = { onOpenShip(ship) },
                accentBorder = if (hasAlert) rtColors.crimson.copy(alpha = 0.7f) else rtColors.gold.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkTile(resId = R.drawable.art_ship_void, accent = rtColors.gold, size = 54.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ship.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stats.hull.nameRu,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SourceBadge(sourceCode = stats.hull.source)
                                TagPill(text = stats.hull.hullClass, accent = rtColors.gold)
                                TagPill(text = "${stats.totalSpCost} SP", accent = rtColors.voidBlue)
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Открыть",
                            tint = rtColors.gold
                        )
                    }

                    // Compact hull integrity bar
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Корпус: ${ship.currentHull}/${stats.maxHullIntegrity} • Щиты: ${ship.currentVoidShields}/${stats.maxVoidShields}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Эн. ${stats.powerUsed}/${stats.powerGenerated} • М. ${stats.spaceUsed}/${stats.spaceMax}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = if (stats.isPowerOverloaded || stats.isSpaceOverloaded) rtColors.crimson else rtColors.emerald
                            )
                        }
                        LinearProgressIndicator(
                            progress = { hullFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp),
                            color = if (hullFraction <= 0.35f) rtColors.crimson else rtColors.emerald,
                            trackColor = rtColors.cardBorder
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { onOpenShip(ship) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Dashboard, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Мостик", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { onConfigureShip(ship) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Настройка", style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(onClick = { onRenameShip(ship) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Переименовать", modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = { onDuplicateShip(ship) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать", modifier = Modifier.size(17.dp))
                        }
                        if (ships.size > 1) {
                            IconButton(onClick = { onDeleteShip(ship) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = rtColors.crimson, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShipWorkspaceWithSideMenu(
    ship: SavedShip,
    allShips: List<SavedShip>,
    stats: ComputedShipStats,
    compendium: CompendiumData,
    viewModel: MainViewModel,
    activeSection: ShipDrawerSection,
    onSelectSection: (ShipDrawerSection) -> Unit,
    onBackToFleet: () -> Unit,
    onSwitchShip: (SavedShip) -> Unit,
    onAddShipClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    onDeleteClick: () -> Unit,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    catalogQuery: String,
    onCatalogQueryChange: (String) -> Unit,
    catalogShowHulls: Boolean,
    onCatalogShowHullsChange: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val rtColors = LocalRtColors.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            onBackToFleet()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(288.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Drawer Ship Identity Header
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkTile(resId = R.drawable.art_ship_void, accent = rtColors.gold, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ship.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${stats.hull.hullClass} • ${stats.totalSpCost} SP",
                                style = MaterialTheme.typography.labelMedium,
                                color = rtColors.gold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatBadge(
                            label = "Энергия",
                            value = "${stats.powerUsed}/${stats.powerGenerated}",
                            valueColor = if (stats.isPowerOverloaded) rtColors.crimson else rtColors.emerald,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            label = "Место",
                            value = "${stats.spaceUsed}/${stats.spaceMax}",
                            valueColor = if (stats.isSpaceOverloaded) rtColors.crimson else rtColors.voidBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch { drawerState.close() }
                            onBackToFleet()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Все корабли флота")
                    }

                    HorizontalDivider(color = rtColors.cardBorder)

                    Text(
                        text = "Управление и настройка",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ShipDrawerSection.entries.forEach { section ->
                        val selected = section == activeSection
                        val badgeText = when (section) {
                            ShipDrawerSection.WEAPONS -> "${ship.weapons.size}"
                            ShipDrawerSection.SUPPLEMENTALS -> "${ship.supplementalIds.size}"
                            else -> null
                        }
                        NavigationDrawerItem(
                            selected = selected,
                            onClick = {
                                onSelectSection(section)
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(section.icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
                            label = {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            badge = badgeText?.let { b ->
                                {
                                    Text(
                                        text = b,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                        color = rtColors.gold
                                    )
                                }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    HorizontalDivider(color = rtColors.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Быстрый выбор корабля",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                scope.launch { drawerState.close() }
                                onAddShipClick()
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("+ Новый", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    allShips.forEach { other ->
                        val isCurrent = other.id == ship.id
                        NavigationDrawerItem(
                            selected = isCurrent,
                            onClick = {
                                onSwitchShip(other)
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = {
                                Text(
                                    text = other.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Compact Ship Workspace Header Bar (Menu button + Ship Name & Section + Back to Fleet)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, rtColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { scope.launch { drawerState.open() } },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Боковое меню корабля",
                            tint = rtColors.gold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ship.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeSection.title} • Эн. ${stats.powerUsed}/${stats.powerGenerated} • Мес. ${stats.spaceUsed}/${stats.spaceMax}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = if (stats.isPowerOverloaded || stats.isSpaceOverloaded) rtColors.crimson else rtColors.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onBackToFleet,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Флот", style = MaterialTheme.typography.labelMedium, color = rtColors.voidBlue)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = activeSection,
                transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(110))) },
                label = "ship_drawer_section"
            ) { section ->
                when (section) {
                    ShipDrawerSection.BRIDGE -> BridgeTabContent(
                        ship = ship,
                        stats = stats,
                        compendium = compendium,
                        viewModel = viewModel,
                        canDeleteShip = allShips.size > 1,
                        onRenameClick = onRenameClick,
                        onDuplicateClick = onDuplicateClick,
                        onDeleteClick = onDeleteClick
                    )

                    ShipDrawerSection.HULL_IDENTITY -> HullIdentitySection(
                        ship = ship,
                        stats = stats,
                        compendium = compendium,
                        viewModel = viewModel,
                        onRenameClick = onRenameClick,
                        onShowMessage = onShowMessage
                    )

                    ShipDrawerSection.ESSENTIALS -> EssentialsSection(
                        ship = ship,
                        stats = stats,
                        compendium = compendium,
                        viewModel = viewModel
                    )

                    ShipDrawerSection.WEAPONS -> WeaponsSection(
                        ship = ship,
                        stats = stats,
                        compendium = compendium,
                        viewModel = viewModel
                    )

                    ShipDrawerSection.SUPPLEMENTALS -> SupplementalsSection(
                        ship = ship,
                        stats = stats,
                        compendium = compendium,
                        viewModel = viewModel
                    )

                    ShipDrawerSection.CATALOG -> CatalogTabContent(
                        compendium = compendium,
                        activeHull = stats.hull,
                        bookmarks = bookmarks,
                        query = catalogQuery,
                        onQueryChange = onCatalogQueryChange,
                        showHulls = catalogShowHulls,
                        onShowHullsChange = onCatalogShowHullsChange,
                        onToggleBookmark = onToggleBookmark,
                        onInstallComponent = { comp -> onShowMessage(viewModel.installFromCatalog(comp)) },
                        onSelectHull = { hull ->
                            viewModel.changeActiveShipHull(hull)
                            onShowMessage("Корпус изменён: ${hull.nameRu}")
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BridgeTabContent(
    ship: SavedShip,
    stats: ComputedShipStats,
    compendium: CompendiumData,
    viewModel: MainViewModel,
    canDeleteShip: Boolean,
    onRenameClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val rtColors = LocalRtColors.current
    var showCrits by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ImperialCard(
                accentBorder = if (stats.isPowerOverloaded || stats.isSpaceOverloaded) rtColors.crimson else rtColors.gold.copy(alpha = 0.5f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkTile(resId = R.drawable.art_ship_void, accent = rtColors.gold, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stats.hull.nameRu, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${stats.hull.hullClass} • Всего ${stats.totalSpCost} SP", style = MaterialTheme.typography.labelMedium, color = rtColors.gold)
                        }
                        IconButton(onClick = onRenameClick, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Переименовать", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDuplicateClick, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать", modifier = Modifier.size(18.dp))
                        }
                        if (canDeleteShip) {
                            IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = rtColors.crimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    AlignedStatGrid(
                        stats = listOf(
                            StatPair("Скорость", "${stats.speed} VU"),
                            StatPair("Манёвр.", ShipEngine.formatSigned(stats.manoeuvrability)),
                            StatPair("Обнаруж.", ShipEngine.formatSigned(stats.detection)),
                            StatPair("Броня", if (stats.foreArmourBonus > 0) "${stats.armour} (Нос ${stats.armour + stats.foreArmourBonus})" else "${stats.armour}"),
                            StatPair("ПВО", "${stats.turretRating}"),
                            StatPair("Экипаж", "${ship.crewRating}")
                        ),
                        columns = 3
                    )

                    if (stats.warnings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = rtColors.crimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, rtColors.crimson.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                stats.warnings.forEach { w ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = rtColors.crimson, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(w, style = MaterialTheme.typography.labelMedium, color = rtColors.crimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            ImperialCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Стратегический ход", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Ход #${ship.turnNumber}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                            color = rtColors.gold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { viewModel.resetTurnCounter() }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Button(onClick = { viewModel.nextCombatTurn() }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                            Text("След. ход (+Щиты)")
                        }
                    }
                }
            }
        }

        item {
            ImperialCard {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TrackerBarControl(
                        title = "Целостность корпуса (Hull)",
                        current = ship.currentHull,
                        max = stats.maxHullIntegrity,
                        unit = "",
                        accent = if (ship.currentHull <= stats.maxHullIntegrity / 3) rtColors.crimson else rtColors.emerald,
                        stepLarge = 5,
                        onAdjust = { viewModel.adjustHull(it) }
                    )

                    HorizontalDivider(color = rtColors.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Пустотные щиты", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${ship.currentVoidShields} / ${stats.maxVoidShields}" + if (ship.statusSilentRunning) " (Тихий ход)" else "",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                color = rtColors.voidBlue
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(onClick = { viewModel.adjustVoidShields(-1) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("−1") }
                            FilledTonalButton(onClick = { viewModel.adjustVoidShields(+1) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("+1") }
                            OutlinedButton(onClick = { viewModel.resetVoidShields() }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    HorizontalDivider(color = rtColors.cardBorder)

                    TrackerBarControl(
                        title = "Экипаж (Crew Population)",
                        current = ship.crewPopulation,
                        max = 100,
                        unit = "%",
                        accent = if (ship.crewPopulation <= 40) rtColors.crimson else rtColors.voidBlue,
                        stepLarge = 5,
                        onAdjust = { viewModel.adjustCrewPopulation(it) }
                    )

                    HorizontalDivider(color = rtColors.cardBorder)

                    TrackerBarControl(
                        title = "Мораль экипажа (Morale)",
                        current = ship.morale,
                        max = 100,
                        unit = "%",
                        accent = if (ship.morale <= 40) rtColors.crimson else rtColors.gold,
                        stepLarge = 5,
                        onAdjust = { viewModel.adjustMorale(it) }
                    )
                }
            }
        }

        item {
            ImperialCard {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Аварийные статусы и режимы", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusToggleChip("Пожар", Icons.Rounded.LocalFireDepartment, ship.statusFire, rtColors.crimson) { viewModel.toggleFire() }
                        StatusToggleChip("Разгермет.", Icons.Rounded.Air, ship.statusDepressurised, rtColors.crimson) { viewModel.toggleDepressurised() }
                        StatusToggleChip("Тихий ход", Icons.Rounded.VisibilityOff, ship.statusSilentRunning, rtColors.warpViolet) { viewModel.toggleSilentRunning() }
                        StatusToggleChip("Двигатель", Icons.Rounded.Build, ship.statusEnginesDamaged, rtColors.gold) { viewModel.toggleEnginesDamaged() }
                        StatusToggleChip("Мостик", Icons.Rounded.Warning, ship.statusBridgeDamaged, rtColors.crimson) { viewModel.toggleBridgeDamaged() }
                    }
                }
            }
        }

        if (ship.weapons.isNotEmpty()) {
            item {
                ImperialCard {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Вооружение на борту (${ship.weapons.size})", style = MaterialTheme.typography.titleMedium, color = rtColors.gold)
                        ship.weapons.forEach { installed ->
                            val comp = compendium.componentsById[installed.componentId]
                            if (comp != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = rtColors.subtleSurface,
                                    border = BorderStroke(1.dp, rtColors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ArtworkTile(resId = R.drawable.art_ship_weapon, accent = rtColors.crimson, size = 38.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(comp.nameRu, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                TagPill(ShipSlotNames.weaponSlotRu(installed.slot), rtColors.crimson)
                                            }
                                            comp.weaponStats?.let { ws ->
                                                val critTxt = if (ws.critRating > 0) "Крит ${ws.critRating}" else "Крит: Особый"
                                                val rangeTxt = if (ws.range > 0) "${ws.range} VU" else "МКА"
                                                Text(
                                                    text = "Сила ${ws.strength} • ${ws.damage} • $critTxt • $rangeTxt",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                                    color = rtColors.gold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            ImperialCard {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Сводка проверок мостика", style = MaterialTheme.typography.titleMedium)
                    stats.bridgeChecks.forEach { check ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = rtColors.subtleSurface,
                            border = BorderStroke(1.dp, rtColors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(check.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${check.skill} • ${check.note}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                TagPill(check.modifierText, rtColors.gold)
                            }
                        }
                    }
                }
            }
        }

        item {
            val chevRot by animateFloatAsState(if (showCrits) 180f else 0f, tween(200), label = "crit_chev")
            ImperialCard(onClick = { showCrits = !showCrits }) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Критические попадания (Табл. 8-12)", style = MaterialTheme.typography.titleMedium, color = rtColors.crimson)
                            Text("Обычный крит: 1d5 • Crippled (0 HI): 1–10+", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = rtColors.crimson, modifier = Modifier.rotate(chevRot))
                    }
                    AnimatedVisibility(
                        visible = showCrits,
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(color = rtColors.cardBorder)
                            compendium.shipCriticalHits.forEach { crit ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = rtColors.crimson.copy(alpha = 0.16f)) {
                                        Text(
                                            text = crit.roll,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                            color = rtColors.crimson,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${crit.nameRu} (${crit.nameEn})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(crit.effect, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            ImperialCard {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Бортовой журнал", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = ship.notes,
                        onValueChange = { viewModel.updateShipNotes(it) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4,
                        placeholder = { Text("Груз, повреждённые модули, маршруты Варпа...") }
                    )
                }
            }
        }
    }
}

@Composable
private fun HullIdentitySection(
    ship: SavedShip,
    stats: ComputedShipStats,
    compendium: CompendiumData,
    viewModel: MainViewModel,
    onRenameClick: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val rtColors = LocalRtColors.current
    var showHullPicker by remember { mutableStateOf(false) }
    var showSpiritPicker by remember { mutableStateOf(false) }
    var showHistoryPicker by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ImperialCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Название судна", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(ship.name, style = MaterialTheme.typography.titleLarge)
                    }
                    FilledTonalButton(onClick = onRenameClick) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Имя")
                    }
                }
            }
        }

        item {
            ImperialCard {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkTile(resId = R.drawable.art_ship_void, accent = rtColors.gold, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Корпус корабля", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stats.hull.nameRu, style = MaterialTheme.typography.titleMedium)
                            Text("${stats.hull.nameEn} • ${stats.hull.hullClass}", style = MaterialTheme.typography.labelMedium, color = rtColors.gold)
                        }
                        FilledTonalButton(onClick = { showHullPicker = true }) { Text("Сменить") }
                    }
                    AlignedStatGrid(
                        stats = listOf(
                            StatPair("Очки SP", "${stats.hull.spCost}"),
                            StatPair("Место", "${stats.hull.space}"),
                            StatPair("Скорость", "${stats.hull.speed} VU"),
                            StatPair("Манёвр.", ShipEngine.formatSigned(stats.hull.manoeuvrability)),
                            StatPair("Броня", "${stats.hull.armour}"),
                            StatPair("Корпус", "${stats.hull.hullIntegrity}")
                        ),
                        columns = 3
                    )
                    Text(stats.hull.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            ImperialCard {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Рейтинг экипажа (Crew Rating)", style = MaterialTheme.typography.titleMedium)
                    CompactChipRow(
                        options = listOf("20", "30", "40", "50", "60"),
                        selected = "${ship.crewRating}",
                        onSelect = { viewModel.setCrewRating(it.toInt()) },
                        labelTransform = { r ->
                            when (r) {
                                "20" -> "20 Некомп. (−5 SP)"
                                "30" -> "30 Компет. (0 SP)"
                                "40" -> "40 Опытн. (+5 SP)"
                                "50" -> "50 Ветер. (+15 SP)"
                                else -> "60 Элита (+25 SP)"
                            }
                        }
                    )
                }
            }
        }

        item {
            ImperialCard(onClick = { showSpiritPicker = true }) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Дух Машины (Machine Spirit)", style = MaterialTheme.typography.labelMedium, color = rtColors.gold)
                        Text("Выбрать", style = MaterialTheme.typography.labelMedium, color = rtColors.voidBlue)
                    }
                    Text("${stats.machineSpirit.nameRu} (${stats.machineSpirit.nameEn})", style = MaterialTheme.typography.titleMedium)
                    Text(stats.machineSpirit.effect, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            ImperialCard(onClick = { showHistoryPicker = true }) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Прошлое корабля (Past History)", style = MaterialTheme.typography.labelMedium, color = rtColors.gold)
                        Text("Выбрать", style = MaterialTheme.typography.labelMedium, color = rtColors.voidBlue)
                    }
                    Text("${stats.pastHistory.nameRu} (${stats.pastHistory.nameEn})", style = MaterialTheme.typography.titleMedium)
                    Text(stats.pastHistory.effect, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showHullPicker) {
        SimplePickerSheet("Выберите корпус корабля", { showHullPicker = false }) {
            compendium.hulls.forEach { hull ->
                ImperialCard(
                    onClick = {
                        viewModel.changeActiveShipHull(hull)
                        showHullPicker = false
                        onShowMessage("Установлен корпус: ${hull.nameRu}")
                    },
                    accentBorder = if (hull.id == ship.hullId) rtColors.gold else null
                ) {
                    Row(modifier = Modifier.padding(11.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        ArtworkTile(resId = R.drawable.art_ship_void, accent = rtColors.gold, size = 42.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                SourceBadge(hull.source)
                                TagPill(hull.hullClass, rtColors.gold)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("${hull.nameRu} (${hull.nameEn})", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "SP ${hull.spCost} • Скор. ${hull.speed} • Ман. ${ShipEngine.formatSigned(hull.manoeuvrability)} • Броня ${hull.armour} • Корп. ${hull.hullIntegrity}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = rtColors.gold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSpiritPicker) {
        SimplePickerSheet("Дух Машины", { showSpiritPicker = false }) {
            compendium.machineSpirits.forEach { ms ->
                ImperialCard(
                    onClick = { viewModel.setMachineSpirit(ms.id); showSpiritPicker = false },
                    accentBorder = if (ms.id == ship.machineSpiritId) rtColors.gold else null
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            SourceBadge(ms.source)
                            Text("${ms.nameRu} (${ms.nameEn})", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(ms.effect, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showHistoryPicker) {
        SimplePickerSheet("Прошлое корабля", { showHistoryPicker = false }) {
            compendium.pastHistories.forEach { ph ->
                ImperialCard(
                    onClick = { viewModel.setPastHistory(ph.id); showHistoryPicker = false },
                    accentBorder = if (ph.id == ship.pastHistoryId) rtColors.gold else null
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            SourceBadge(ph.source)
                            Text("${ph.nameRu} (${ph.nameEn})", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(ph.effect, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun EssentialsSection(
    ship: SavedShip,
    stats: ComputedShipStats,
    compendium: CompendiumData,
    viewModel: MainViewModel
) {
    val rtColors = LocalRtColors.current
    var pickingEssentialSlot by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(ShipSlotNames.essentialSlots) { slot ->
            val comp = ship.essentialIds[slot]?.let { compendium.componentsById[it] }
            ImperialCard(onClick = { pickingEssentialSlot = slot }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkTile(resId = ArtRegistry.drawableForShipComponent("Обязательный", slot), accent = rtColors.gold, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot, style = MaterialTheme.typography.labelMedium, color = rtColors.gold)
                        Text(
                            text = comp?.nameRu ?: "Не установлен!",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (comp == null) rtColors.crimson else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (comp != null) {
                            val effPwr = comp.effectivePower(stats.hull)
                            val effSp = comp.effectiveSpace(stats.hull)
                            val pwr = if (effPwr >= 0) "+$effPwr Эн." else "$effPwr Эн."
                            Text("$pwr • $effSp Места • ${comp.spCost} SP", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = if (effPwr >= 0) rtColors.emerald else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("Изм.", style = MaterialTheme.typography.labelMedium, color = rtColors.voidBlue)
                }
            }
        }
    }

    pickingEssentialSlot?.let { slot ->
        val options = compendium.components.filter { it.category == "Обязательный" && it.slotType == slot && it.isCompatibleWith(stats.hull) }
        SimplePickerSheet("Модуль: $slot", { pickingEssentialSlot = null }) {
            options.forEach { comp ->
                ComponentPickerCard(comp, stats.hull, ship.essentialIds[slot] == comp.id) {
                    viewModel.setEssentialComponent(slot, comp.id)
                    pickingEssentialSlot = null
                }
            }
        }
    }
}

@Composable
private fun WeaponsSection(
    ship: SavedShip,
    stats: ComputedShipStats,
    compendium: CompendiumData,
    viewModel: MainViewModel
) {
    val rtColors = LocalRtColors.current
    var pickingWeaponSlot by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(ShipSlotNames.weaponSlots.filter { stats.hull.weaponCapacity.capacityFor(it) > 0 }) { slot ->
            val cap = stats.hull.weaponCapacity.capacityFor(slot)
            val installedInSlot = ship.weapons.filter { it.slot == slot }
            ImperialCard {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${ShipSlotNames.weaponSlotRu(slot)} (${installedInSlot.size}/$cap)", style = MaterialTheme.typography.titleMedium, color = rtColors.crimson)
                        if (installedInSlot.size < cap) {
                            FilledTonalButton(onClick = { pickingWeaponSlot = slot }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Орудие")
                            }
                        }
                    }
                    if (installedInSlot.isEmpty()) {
                        Text("Слот пуст", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        installedInSlot.forEach { w ->
                            val comp = compendium.componentsById[w.componentId]
                            if (comp != null) {
                                Surface(shape = RoundedCornerShape(10.dp), color = rtColors.subtleSurface, border = BorderStroke(1.dp, rtColors.cardBorder)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ArtworkTile(resId = R.drawable.art_ship_weapon, accent = rtColors.crimson, size = 40.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(comp.nameRu, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${comp.effectivePower(stats.hull)} Эн. • ${comp.effectiveSpace(stats.hull)} М. • ${comp.spCost} SP" + (comp.weaponStats?.let { " • С:${it.strength} ${it.damage}" } ?: ""),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                                color = rtColors.gold
                                            )
                                        }
                                        IconButton(onClick = { viewModel.removeWeapon(w.id) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Снять", tint = rtColors.crimson, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pickingWeaponSlot?.let { slot ->
        val options = compendium.components.filter { it.category == "Вооружение" && it.isCompatibleWith(stats.hull) && slot in it.allowedWeaponSlots }
        SimplePickerSheet("Орудие: ${ShipSlotNames.weaponSlotRu(slot)}", { pickingWeaponSlot = null }) {
            if (options.isEmpty()) Text("Нет подходящих орудий для этого класса и слота.")
            else options.forEach { comp ->
                ComponentPickerCard(comp, stats.hull, false) {
                    viewModel.addWeapon(slot, comp.id)
                    pickingWeaponSlot = null
                }
            }
        }
    }
}

@Composable
private fun SupplementalsSection(
    ship: SavedShip,
    stats: ComputedShipStats,
    compendium: CompendiumData,
    viewModel: MainViewModel
) {
    val rtColors = LocalRtColors.current
    var showSupplementalPicker by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Установлено отсеков: ${ship.supplementalIds.size}", style = MaterialTheme.typography.titleMedium, color = rtColors.voidBlue)
                Button(onClick = { showSupplementalPicker = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Добавить отсек")
                }
            }
        }
        if (ship.supplementalIds.isEmpty()) {
            item { EmptySearchPlaceholder("Дополнительные отсеки ещё не установлены. Нажмите «Добавить отсек».") }
        } else {
            items(ship.supplementalIds.distinct(), key = { it }) { supId ->
                val comp = compendium.componentsById[supId]
                if (comp != null) {
                    ImperialCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkTile(resId = ArtRegistry.drawableForShipComponent(comp.category, comp.slotType), accent = rtColors.voidBlue, size = 44.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SourceBadge(comp.source)
                                    Text(comp.nameRu, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${comp.effectivePower(stats.hull)} Эн. • ${comp.effectiveSpace(stats.hull)} Места • ${comp.spCost} SP", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = rtColors.gold)
                                Text(comp.description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.toggleSupplemental(comp.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Убрать", tint = rtColors.crimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSupplementalPicker) {
        val options = compendium.components.filter { it.category == "Дополнительный" && it.isCompatibleWith(stats.hull) }
        SimplePickerSheet("Дополнительные модули", { showSupplementalPicker = false }) {
            options.forEach { comp ->
                ComponentPickerCard(comp, stats.hull, comp.id in ship.supplementalIds) {
                    viewModel.toggleSupplemental(comp.id)
                    showSupplementalPicker = false
                }
            }
        }
    }
}

@Composable
private fun TrackerBarControl(
    title: String,
    current: Int,
    max: Int,
    unit: String,
    accent: Color,
    stepLarge: Int,
    onAdjust: (Int) -> Unit
) {
    val targetFraction = if (max > 0) (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(targetValue = targetFraction, animationSpec = tween(250), label = "bar_$title")

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "$current$unit / $max$unit",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp),
            color = accent,
            trackColor = accent.copy(alpha = 0.16f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(onClick = { onAdjust(-stepLarge) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text("−$stepLarge") }
            FilledTonalButton(onClick = { onAdjust(-1) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text("−1") }
            FilledTonalButton(onClick = { onAdjust(+1) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text("+1") }
            FilledTonalButton(onClick = { onAdjust(+stepLarge) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text("+$stepLarge") }
        }
    }
}

@Composable
private fun StatusToggleChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp)) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor.copy(alpha = 0.2f),
            selectedLabelColor = activeColor,
            selectedLeadingIconColor = activeColor
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimplePickerSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content() } }
            }
        }
    }
}

@Composable
private fun ComponentPickerCard(
    comp: ShipComponent,
    hull: ShipHull,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val rtColors = LocalRtColors.current
    val effPwr = comp.effectivePower(hull)
    val effSp = comp.effectiveSpace(hull)
    ImperialCard(onClick = onClick, accentBorder = if (isHighlighted) rtColors.gold else null) {
        Row(modifier = Modifier.padding(11.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            ArtworkTile(resId = ArtRegistry.drawableForShipComponent(comp.category, comp.slotType), accent = rtColors.voidBlue, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SourceBadge(comp.source)
                    Text(comp.nameRu, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val pwr = if (effPwr >= 0) "+$effPwr Эн." else "$effPwr Эн."
                val wpnSummary = comp.weaponStats?.let { ws ->
                    val critStr = if (ws.critRating > 0) "Крит ${ws.critRating}" else "Особый"
                    val rngStr = if (ws.range > 0) "${ws.range} VU" else "МКА"
                    " • С:${ws.strength}, ${ws.damage}, $critStr, $rngStr"
                } ?: ""
                Text(
                    "$pwr • $effSp Места • ${comp.spCost} SP$wpnSummary",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = if (effPwr >= 0) rtColors.emerald else rtColors.gold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(comp.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CatalogTabContent(
    compendium: CompendiumData,
    activeHull: ShipHull,
    bookmarks: Set<String>,
    query: String,
    onQueryChange: (String) -> Unit,
    showHulls: Boolean,
    onShowHullsChange: (Boolean) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onInstallComponent: (ShipComponent) -> Unit,
    onSelectHull: (ShipHull) -> Unit
) {
    val rtColors = LocalRtColors.current
    var selectedCategory by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSourceFilter by remember { mutableStateOf(false) }

    val filteredHulls = remember(compendium, query, selectedSource, favoritesOnly, bookmarks) {
        compendium.hulls.filter { h ->
            (selectedSource == SourceBooks.ALL || h.source == selectedSource) &&
                (!favoritesOnly || h.id in bookmarks) &&
                CompendiumRepository.matchesQuery(query, h.nameRu, h.nameEn, h.hullClass, h.description)
        }
    }

    val filteredComps = remember(compendium, query, selectedCategory, selectedSource, favoritesOnly, bookmarks) {
        compendium.components.filter { c ->
            (selectedCategory == "Все" || c.category == selectedCategory) &&
                (selectedSource == SourceBooks.ALL || c.source == selectedSource) &&
                (!favoritesOnly || c.id in bookmarks) &&
                CompendiumRepository.matchesQuery(query, c.nameRu, c.nameEn, c.category, c.slotType, c.description)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "ship_catalog_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactSearchBar(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = if (showHulls) "Корпус: Lunar, Меч, Dauntless..." else "Модуль: Лэнс, Jovian, Choir...",
                    favoritesOnly = favoritesOnly,
                    onToggleFavorites = { favoritesOnly = !favoritesOnly },
                    showFilterToggle = true,
                    filterActive = selectedSource != SourceBooks.ALL,
                    filterExpanded = showSourceFilter,
                    onToggleFilterPanel = { showSourceFilter = !showSourceFilter }
                )
                CompactChipRow(
                    options = listOf("Модули (${compendium.components.size})", "Корпуса (${compendium.hulls.size})"),
                    selected = if (showHulls) "Корпуса (${compendium.hulls.size})" else "Модули (${compendium.components.size})",
                    onSelect = { onShowHullsChange(it.startsWith("Корпуса")) }
                )
                if (!showHulls) {
                    CompactChipRow(
                        options = listOf("Все", "Обязательный", "Вооружение", "Дополнительный"),
                        selected = selectedCategory,
                        onSelect = { selectedCategory = it }
                    )
                }
                CollapsibleSourceFilter(
                    visible = showSourceFilter,
                    selectedSource = selectedSource,
                    onSelectSource = { selectedSource = it }
                )
            }
        }

        if (showHulls) {
            if (filteredHulls.isEmpty()) {
                item { EmptySearchPlaceholder() }
            } else {
                items(filteredHulls, key = { it.id }) { hull ->
                    ImperialCard {
                        Column(modifier = Modifier.padding(12.dp)) {
                            AlignedEntityHeader(
                                artRes = R.drawable.art_ship_void,
                                accent = rtColors.gold,
                                titleRu = hull.nameRu,
                                titleEn = hull.nameEn,
                                categoryTag = hull.hullClass,
                                sourceCode = hull.source,
                                extraMeta = "${hull.spCost} SP",
                                isBookmarked = hull.id in bookmarks,
                                onToggleBookmark = { onToggleBookmark(hull.id) }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            AlignedStatGrid(
                                stats = listOf(
                                    StatPair("Скорость", "${hull.speed} VU"),
                                    StatPair("Манёвр.", ShipEngine.formatSigned(hull.manoeuvrability)),
                                    StatPair("Обнаруж.", ShipEngine.formatSigned(hull.detection)),
                                    StatPair("Броня", "${hull.armour}"),
                                    StatPair("Корпус", "${hull.hullIntegrity}"),
                                    StatPair("Место", "${hull.space}")
                                ),
                                columns = 3
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(hull.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            FilledTonalButton(onClick = { onSelectHull(hull) }) {
                                Text("Выбрать корпус для активного корабля")
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredComps.isEmpty()) {
                item { EmptySearchPlaceholder() }
            } else {
                items(filteredComps, key = { it.id }) { comp ->
                    val compatible = comp.isCompatibleWith(activeHull)
                    val accent = when (comp.category) {
                        "Вооружение" -> rtColors.crimson
                        "Обязательный" -> rtColors.gold
                        else -> rtColors.voidBlue
                    }
                    ImperialCard {
                        Column(modifier = Modifier.padding(12.dp)) {
                            AlignedEntityHeader(
                                artRes = ArtRegistry.drawableForShipComponent(comp.category, comp.slotType),
                                accent = accent,
                                titleRu = comp.nameRu,
                                titleEn = comp.nameEn,
                                categoryTag = comp.slotType,
                                sourceCode = comp.source,
                                extraMeta = "${comp.spCost} SP",
                                isBookmarked = comp.id in bookmarks,
                                onToggleBookmark = { onToggleBookmark(comp.id) }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val pwrBase = if (comp.power >= 0) "+${comp.power}" else "${comp.power}"
                            val pwrStr = if (comp.capitalPower != null && comp.capitalPower != comp.power) {
                                val pwrCap = if (comp.capitalPower >= 0) "+${comp.capitalPower}" else "${comp.capitalPower}"
                                "$pwrBase / $pwrCap (крейс.)"
                            } else pwrBase
                            val spStr = if (comp.capitalSpace != null && comp.capitalSpace != comp.space) {
                                "${comp.space} / ${comp.capitalSpace} (крейс.)"
                            } else "${comp.space}"
                            val gridStats = buildList {
                                add(StatPair("Энергия", pwrStr))
                                add(StatPair("Место", spStr))
                                comp.weaponStats?.let { ws ->
                                    add(StatPair("Сила / Урон", "${ws.strength} / ${ws.damage}"))
                                    val critTxt = if (ws.critRating > 0) "${ws.critRating}" else "Особый"
                                    val rngTxt = if (ws.range > 0) "${ws.range} VU" else "МКА"
                                    add(StatPair("Крит / Дальн.", "$critTxt / $rngTxt"))
                                }
                            }
                            AlignedStatGrid(stats = gridStats, columns = 2)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(comp.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            FilledTonalButton(onClick = { onInstallComponent(comp) }, enabled = compatible) {
                                Text(if (compatible) "Установить на активный корабль" else "Несовместимо (${activeHull.hullClass})")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewShipDialog(
    compendium: CompendiumData,
    onCreatePreset: (ShipPreset) -> Unit,
    onCreateCustom: (String, ShipHull) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedHullIdx by remember { mutableIntStateOf(6) }
    val chosenHull = compendium.hulls.getOrElse(selectedHullIdx) { compendium.hulls.first() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить корабль во флот") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Готовые пресеты:", style = MaterialTheme.typography.labelMedium)
                compendium.shipPresets.forEach { preset ->
                    OutlinedButton(onClick = { onCreatePreset(preset) }, modifier = Modifier.fillMaxWidth()) {
                        Text(preset.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                HorizontalDivider()
                Text("Или создать с нуля:", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("Название судна") }
                )
                CompactChipRow(
                    options = compendium.hulls.map { "${it.hullClass}: ${it.nameRu}" },
                    selected = "${chosenHull.hullClass}: ${chosenHull.nameRu}",
                    onSelect = { label ->
                        val idx = compendium.hulls.indexOfFirst { "${it.hullClass}: ${it.nameRu}" == label }
                        if (idx >= 0) selectedHullIdx = idx
                    }
                )
            }
        },
        confirmButton = { Button(onClick = { onCreateCustom(name, chosenHull) }) { Text("Создать") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun RenameShipDialog(
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переименовать корабль") },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text("Название") }) },
        confirmButton = { Button(onClick = { onConfirm(text) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
