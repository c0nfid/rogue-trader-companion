package com.roguetrader.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.ComputedShipStats
import com.roguetrader.companion.data.SavedShip
import com.roguetrader.companion.data.ShipComponent
import com.roguetrader.companion.data.ShipEngine
import com.roguetrader.companion.data.ShipHull
import com.roguetrader.companion.data.ShipSlotNames
import com.roguetrader.companion.data.SourceBooks
import com.roguetrader.companion.ui.MainViewModel
import com.roguetrader.companion.ui.components.BookmarkIconButton
import com.roguetrader.companion.ui.components.EmptySearchPlaceholder
import com.roguetrader.companion.ui.components.FilterChipRow
import com.roguetrader.companion.ui.components.ImperialCard
import com.roguetrader.companion.ui.components.SearchInputBar
import com.roguetrader.companion.ui.components.SourceBadge
import com.roguetrader.companion.ui.components.SourceBookFilterRow
import com.roguetrader.companion.ui.components.StatBadge
import com.roguetrader.companion.ui.components.TagPill
import com.roguetrader.companion.ui.theme.LocalRtColors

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
    val activeShip = ships.firstOrNull { it.id == activeShipId } ?: ships.first()
    val stats = remember(activeShip, compendium) {
        ShipEngine.computeStats(activeShip, compendium)
    }

    var subTab by remember { mutableIntStateOf(0) } // 0=Bridge, 1=Builder, 2=Catalog
    var showNewShipDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var catalogQuery by remember { mutableStateOf("") }
    var catalogShowHulls by remember { mutableStateOf(false) }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            subTab = 2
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Fleet selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ships.forEach { ship ->
                val isSelected = ship.id == activeShip.id
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectShip(ship.id) },
                    label = {
                        Text(
                            text = ship.name,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
            }
            FilledTonalButton(
                onClick = { showNewShipDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Корабль", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Sub-tab bar
        FilterChipRow(
            options = listOf("Мостик и управление", "Конструктор модулей", "Каталог модулей"),
            selected = when (subTab) {
                0 -> "Мостик и управление"
                1 -> "Конструктор модулей"
                else -> "Каталог модулей"
            },
            onSelect = { label ->
                subTab = when (label) {
                    "Мостик и управление" -> 0
                    "Конструктор модулей" -> 1
                    else -> 2
                }
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        when (subTab) {
            0 -> BridgeTabContent(
                ship = activeShip,
                stats = stats,
                compendium = compendium,
                viewModel = viewModel,
                canDeleteShip = ships.size > 1,
                onRenameClick = { showRenameDialog = true },
                onDuplicateClick = {
                    viewModel.duplicateActiveShip()
                    onShowMessage("Создана копия корабля")
                },
                onDeleteClick = {
                    viewModel.deleteShip(activeShip.id)
                    onShowMessage("Корабль удалён")
                }
            )

            1 -> BuilderTabContent(
                ship = activeShip,
                stats = stats,
                compendium = compendium,
                viewModel = viewModel,
                onShowMessage = onShowMessage
            )

            else -> CatalogTabContent(
                compendium = compendium,
                activeHullClass = stats.hull.hullClass,
                bookmarks = bookmarks,
                query = catalogQuery,
                onQueryChange = { catalogQuery = it },
                showHulls = catalogShowHulls,
                onShowHullsChange = { catalogShowHulls = it },
                onToggleBookmark = onToggleBookmark,
                onInstallComponent = { comp ->
                    val msg = viewModel.installFromCatalog(comp)
                    onShowMessage(msg)
                },
                onSelectHull = { hull ->
                    viewModel.changeActiveShipHull(hull)
                    onShowMessage("Корпус изменён: ${hull.nameRu}")
                }
            )
        }
    }

    if (showNewShipDialog) {
        NewShipDialog(
            compendium = compendium,
            onCreatePreset = { preset ->
                viewModel.createShipFromPreset(preset)
                showNewShipDialog = false
                onShowMessage("Добавлен корабль: ${preset.name}")
            },
            onCreateCustom = { name, hull ->
                viewModel.createShipWithHull(name, hull)
                showNewShipDialog = false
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
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Ship identity & core budget card
        item {
            ImperialCard(
                accentBorder = if (stats.isPowerOverloaded || stats.isSpaceOverloaded) rtColors.crimson else rtColors.gold.copy(alpha = 0.5f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ship.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${stats.hull.nameRu} • ${stats.hull.hullClass} • SP: ${stats.totalSpCost}",
                                style = MaterialTheme.typography.labelMedium,
                                color = rtColors.gold
                            )
                        }
                        IconButton(onClick = onRenameClick) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Переименовать", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDuplicateClick) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать", modifier = Modifier.size(18.dp))
                        }
                        if (canDeleteShip) {
                            IconButton(onClick = onDeleteClick) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = rtColors.crimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Power / Space / Turn
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        StatBadge(
                            label = "Очки (SP)",
                            value = "${stats.totalSpCost}",
                            valueColor = rtColors.gold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatBadge("Скорость", "${stats.speed} VU")
                        StatBadge("Манёвр.", ShipEngine.formatSigned(stats.manoeuvrability))
                        StatBadge("Обнаруж.", ShipEngine.formatSigned(stats.detection))
                        StatBadge("Броня", "${stats.armour}")
                        StatBadge("ПВО", "${stats.turretRating}")
                        StatBadge("Экипаж", "${ship.crewRating}")
                    }

                    if (stats.warnings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = rtColors.crimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, rtColors.crimson.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                stats.warnings.forEach { w ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = rtColors.crimson,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = w,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = rtColors.crimson
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Turn counter & Shields reset
        item {
            ImperialCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Стратегический ход",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Ход #${ship.turnNumber}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = rtColors.gold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.resetTurnCounter() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Button(
                            onClick = { viewModel.nextCombatTurn() },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("След. ход (+Щиты)")
                        }
                    }
                }
            }
        }

        // Live Trackers: Hull, Shields, Crew %, Morale %
        item {
            ImperialCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TrackerBarControl(
                        title = "Целостность корпуса (Hull Integrity)",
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
                            Text(
                                text = "Пустотные щиты (Void Shields)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${ship.currentVoidShields} / ${stats.maxVoidShields}" +
                                    if (ship.statusSilentRunning) " (Тихий ход)" else "",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = rtColors.voidBlue
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = { viewModel.adjustVoidShields(-1) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("−1") }
                            FilledTonalButton(
                                onClick = { viewModel.adjustVoidShields(+1) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("+1") }
                            OutlinedButton(
                                onClick = { viewModel.resetVoidShields() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    HorizontalDivider(color = rtColors.cardBorder)

                    TrackerBarControl(
                        title = "Население экипажа (Crew Population)",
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

        // Active statuses / emergencies
        item {
            ImperialCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Аварийные статусы и режимы",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusToggleChip(
                            label = "Пожар",
                            icon = Icons.Rounded.LocalFireDepartment,
                            active = ship.statusFire,
                            activeColor = rtColors.crimson,
                            onClick = { viewModel.toggleFire() }
                        )
                        StatusToggleChip(
                            label = "Разгерметизация",
                            icon = Icons.Rounded.Air,
                            active = ship.statusDepressurised,
                            activeColor = rtColors.crimson,
                            onClick = { viewModel.toggleDepressurised() }
                        )
                        StatusToggleChip(
                            label = "Тихий ход",
                            icon = Icons.Rounded.VisibilityOff,
                            active = ship.statusSilentRunning,
                            activeColor = rtColors.warpViolet,
                            onClick = { viewModel.toggleSilentRunning() }
                        )
                        StatusToggleChip(
                            label = "Двигатель повреждён",
                            icon = Icons.Rounded.Build,
                            active = ship.statusEnginesDamaged,
                            activeColor = rtColors.gold,
                            onClick = { viewModel.toggleEnginesDamaged() }
                        )
                        StatusToggleChip(
                            label = "Мостик повреждён",
                            icon = Icons.Rounded.Warning,
                            active = ship.statusBridgeDamaged,
                            activeColor = rtColors.crimson,
                            onClick = { viewModel.toggleBridgeDamaged() }
                        )
                    }
                }
            }
        }

        // Installed weapons firing summary
        if (ship.weapons.isNotEmpty()) {
            item {
                ImperialCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Вооружение на борту (${ship.weapons.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = rtColors.gold
                        )
                        ship.weapons.forEach { installed ->
                            val comp = compendium.componentsById[installed.componentId]
                            if (comp != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = rtColors.subtleSurface,
                                    border = BorderStroke(1.dp, rtColors.cardBorder)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = comp.nameRu,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TagPill(
                                                text = ShipSlotNames.weaponSlotRu(installed.slot),
                                                accent = rtColors.crimson
                                            )
                                        }
                                        comp.weaponStats?.let { ws ->
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Сила ${ws.strength} • Урон ${ws.damage} • Крит ${ws.critRating} • Дальность ${ws.range} VU",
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

        // Bridge Checks Reference
        item {
            ImperialCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Сводка проверок мостика (справочно)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    stats.bridgeChecks.forEach { check ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = rtColors.subtleSurface,
                            border = BorderStroke(1.dp, rtColors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = check.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${check.skill} • ${check.note}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                TagPill(text = check.modifierText, accent = rtColors.gold)
                            }
                        }
                    }
                }
            }
        }

        // Critical Hit Reference Table (1d10)
        item {
            ImperialCard(onClick = { showCrits = !showCrits }) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Таблица критических попаданий корабля (1d10)",
                                style = MaterialTheme.typography.titleMedium,
                                color = rtColors.crimson
                            )
                            Text(
                                text = "Справочная таблица повреждений узлов",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showCrits) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = rtColors.crimson
                        )
                    }
                    AnimatedVisibility(visible = showCrits) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = rtColors.cardBorder)
                            compendium.shipCriticalHits.forEach { crit ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = rtColors.crimson.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = crit.roll,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = rtColors.crimson,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${crit.nameRu} (${crit.nameEn})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = crit.effect,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ship Notes
        item {
            ImperialCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Бортовой журнал (заметки)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ship.notes,
                        onValueChange = { viewModel.updateShipNotes(it) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 5,
                        placeholder = { Text("Груз, повреждённые модули, маршруты Варпа...") }
                    )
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
    val fraction = if (max > 0) (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$current$unit / $max$unit",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = accent,
            trackColor = accent.copy(alpha = 0.16f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { onAdjust(-stepLarge) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) { Text("−$stepLarge") }
            FilledTonalButton(
                onClick = { onAdjust(-1) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) { Text("−1") }
            FilledTonalButton(
                onClick = { onAdjust(+1) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) { Text("+1") }
            FilledTonalButton(
                onClick = { onAdjust(+stepLarge) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) { Text("+$stepLarge") }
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
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor.copy(alpha = 0.2f),
            selectedLabelColor = activeColor,
            selectedLeadingIconColor = activeColor
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuilderTabContent(
    ship: SavedShip,
    stats: ComputedShipStats,
    compendium: CompendiumData,
    viewModel: MainViewModel,
    onShowMessage: (String) -> Unit
) {
    val rtColors = LocalRtColors.current

    var showHullPicker by remember { mutableStateOf(false) }
    var pickingEssentialSlot by remember { mutableStateOf<String?>(null) }
    var pickingWeaponSlot by remember { mutableStateOf<String?>(null) }
    var showSupplementalPicker by remember { mutableStateOf(false) }
    var showSpiritPicker by remember { mutableStateOf(false) }
    var showHistoryPicker by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Budget summary bar
        item {
            ImperialCard(
                accentBorder = if (stats.isPowerOverloaded || stats.isSpaceOverloaded) rtColors.crimson else rtColors.gold.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    StatBadge(
                        label = "Всего SP",
                        value = "${stats.totalSpCost}",
                        valueColor = rtColors.gold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hull & Crew Rating & Machine Spirit & Past History
        item {
            ImperialCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Корпус корабля", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stats.hull.nameRu, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${stats.hull.nameEn} • ${stats.hull.hullClass} • ${stats.hull.spCost} SP",
                                style = MaterialTheme.typography.labelMedium,
                                color = rtColors.gold
                            )
                        }
                        FilledTonalButton(onClick = { showHullPicker = true }) {
                            Text("Сменить")
                        }
                    }

                    HorizontalDivider(color = rtColors.cardBorder)

                    Text("Рейтинг экипажа (Crew Rating)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilterChipRow(
                        options = listOf("20", "30", "40", "50", "60"),
                        selected = "${ship.crewRating}",
                        onSelect = { viewModel.setCrewRating(it.toInt()) },
                        labelTransform = { rating ->
                            when (rating) {
                                "20" -> "20 Некомп."
                                "30" -> "30 Компет."
                                "40" -> "40 Опытн."
                                "50" -> "50 Ветер."
                                else -> "60 Элита"
                            }
                        }
                    )

                    HorizontalDivider(color = rtColors.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Дух Машины (Machine Spirit)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${stats.machineSpirit.nameRu} (${stats.machineSpirit.nameEn})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(stats.machineSpirit.effect, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { showSpiritPicker = true }) { Text("Выбрать") }
                    }

                    HorizontalDivider(color = rtColors.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Прошлое корабля (Past History)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${stats.pastHistory.nameRu} (${stats.pastHistory.nameEn})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(stats.pastHistory.effect, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { showHistoryPicker = true }) { Text("Выбрать") }
                    }
                }
            }
        }

        // Essential Components (8 slots)
        item {
            Text(
                text = "Обязательные модули (Essential)",
                style = MaterialTheme.typography.titleMedium,
                color = rtColors.gold
            )
        }
        items(ShipSlotNames.essentialSlots) { slot ->
            val comp = ship.essentialIds[slot]?.let { compendium.componentsById[it] }
            ImperialCard(onClick = { pickingEssentialSlot = slot }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot, style = MaterialTheme.typography.labelMedium, color = rtColors.gold)
                        Text(
                            text = comp?.nameRu ?: "Не установлен!",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (comp == null) rtColors.crimson else MaterialTheme.colorScheme.onSurface
                        )
                        if (comp != null) {
                            val pwrText = if (comp.power >= 0) "+${comp.power} Энерг." else "${comp.power} Энерг."
                            Text(
                                text = "$pwrText • ${comp.space} Места • ${comp.spCost} SP",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text("Изменить", style = MaterialTheme.typography.labelMedium, color = rtColors.voidBlue)
                }
            }
        }

        // Weapon Slots
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Слоты вооружения (Нос / Спина / Борта / Киль)",
                style = MaterialTheme.typography.titleMedium,
                color = rtColors.crimson
            )
        }
        items(ShipSlotNames.weaponSlots.filter { stats.hull.weaponCapacity.capacityFor(it) > 0 }) { slot ->
            val cap = stats.hull.weaponCapacity.capacityFor(slot)
            val installedInSlot = ship.weapons.filter { it.slot == slot }
            ImperialCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${ShipSlotNames.weaponSlotRu(slot)} (${installedInSlot.size}/$cap)",
                            style = MaterialTheme.typography.titleMedium,
                            color = rtColors.crimson
                        )
                        if (installedInSlot.size < cap) {
                            FilledTonalButton(
                                onClick = { pickingWeaponSlot = slot },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Орудие")
                            }
                        }
                    }
                    if (installedInSlot.isEmpty()) {
                        Text(
                            text = "Слот пуст",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        installedInSlot.forEach { w ->
                            val comp = compendium.componentsById[w.componentId]
                            if (comp != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = rtColors.subtleSurface,
                                    border = BorderStroke(1.dp, rtColors.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(comp.nameRu, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${comp.power} Эн. • ${comp.space} Места • ${comp.spCost} SP" +
                                                    (comp.weaponStats?.let { " • С:${it.strength} ${it.damage}" } ?: ""),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { viewModel.removeWeapon(w.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Снять", tint = rtColors.crimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Supplemental Components
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Дополнительные модули (${ship.supplementalIds.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = rtColors.voidBlue
                )
                FilledTonalButton(
                    onClick = { showSupplementalPicker = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Добавить")
                }
            }
        }
        if (ship.supplementalIds.isEmpty()) {
            item {
                Text(
                    text = "Дополнительные отсеки ещё не установлены.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(ship.supplementalIds.distinct(), key = { it }) { supId ->
                val comp = compendium.componentsById[supId]
                if (comp != null) {
                    ImperialCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(comp.nameRu, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    SourceBadge(comp.source)
                                }
                                Text(
                                    "${comp.power} Эн. • ${comp.space} Места • ${comp.spCost} SP",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = rtColors.gold
                                )
                                Text(
                                    comp.description,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.toggleSupplemental(comp.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Убрать", tint = rtColors.crimson)
                            }
                        }
                    }
                }
            }
        }
    }

    // Bottom sheets for pickers
    if (showHullPicker) {
        SimplePickerSheet(
            title = "Выберите корпус корабля",
            onDismiss = { showHullPicker = false }
        ) {
            compendium.hulls.forEach { hull ->
                ImperialCard(
                    onClick = {
                        viewModel.changeActiveShipHull(hull)
                        showHullPicker = false
                        onShowMessage("Установлен корпус: ${hull.nameRu}")
                    },
                    accentBorder = if (hull.id == ship.hullId) rtColors.gold else null
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TagPill(hull.hullClass, rtColors.gold)
                            SourceBadge(hull.source)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${hull.nameRu} (${hull.nameEn})", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "SP ${hull.spCost} • Скор. ${hull.speed} • Ман. ${ShipEngine.formatSigned(hull.manoeuvrability)} • Броня ${hull.armour} • Корпус ${hull.hullIntegrity} • Место ${hull.space}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = rtColors.gold
                        )
                    }
                }
            }
        }
    }

    pickingEssentialSlot?.let { slot ->
        val options = compendium.components.filter {
            it.category == "Обязательный" && it.slotType == slot && stats.hull.hullClass in it.allowedClasses
        }
        SimplePickerSheet(
            title = "Модуль: $slot",
            onDismiss = { pickingEssentialSlot = null }
        ) {
            options.forEach { comp ->
                val isCurrent = ship.essentialIds[slot] == comp.id
                ComponentPickerCard(
                    comp = comp,
                    isHighlighted = isCurrent,
                    onClick = {
                        viewModel.setEssentialComponent(slot, comp.id)
                        pickingEssentialSlot = null
                    }
                )
            }
        }
    }

    pickingWeaponSlot?.let { slot ->
        val options = compendium.components.filter {
            it.category == "Вооружение" &&
                stats.hull.hullClass in it.allowedClasses &&
                slot in it.allowedWeaponSlots
        }
        SimplePickerSheet(
            title = "Орудие в слот: ${ShipSlotNames.weaponSlotRu(slot)}",
            onDismiss = { pickingWeaponSlot = null }
        ) {
            if (options.isEmpty()) {
                Text("Нет подходящих орудий для этого класса и слота.")
            } else {
                options.forEach { comp ->
                    ComponentPickerCard(
                        comp = comp,
                        isHighlighted = false,
                        onClick = {
                            viewModel.addWeapon(slot, comp.id)
                            pickingWeaponSlot = null
                        }
                    )
                }
            }
        }
    }

    if (showSupplementalPicker) {
        val options = compendium.components.filter {
            it.category == "Дополнительный" && stats.hull.hullClass in it.allowedClasses
        }
        SimplePickerSheet(
            title = "Дополнительные модули (${stats.hull.hullClass})",
            onDismiss = { showSupplementalPicker = false }
        ) {
            options.forEach { comp ->
                val installed = comp.id in ship.supplementalIds
                ComponentPickerCard(
                    comp = comp,
                    isHighlighted = installed,
                    onClick = {
                        viewModel.toggleSupplemental(comp.id)
                        showSupplementalPicker = false
                    }
                )
            }
        }
    }

    if (showSpiritPicker) {
        SimplePickerSheet(
            title = "Дух Машины (Machine Spirit)",
            onDismiss = { showSpiritPicker = false }
        ) {
            compendium.machineSpirits.forEach { ms ->
                ImperialCard(
                    onClick = {
                        viewModel.setMachineSpirit(ms.id)
                        showSpiritPicker = false
                    },
                    accentBorder = if (ms.id == ship.machineSpiritId) rtColors.gold else null
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${ms.nameRu} (${ms.nameEn})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            SourceBadge(ms.source)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(ms.effect, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showHistoryPicker) {
        SimplePickerSheet(
            title = "Прошлое корабля (Past History)",
            onDismiss = { showHistoryPicker = false }
        ) {
            compendium.pastHistories.forEach { ph ->
                ImperialCard(
                    onClick = {
                        viewModel.setPastHistory(ph.id)
                        showHistoryPicker = false
                    },
                    accentBorder = if (ph.id == ship.pastHistoryId) rtColors.gold else null
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${ph.nameRu} (${ph.nameEn})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            SourceBadge(ph.source)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(ph.effect, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimplePickerSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun ComponentPickerCard(
    comp: ShipComponent,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val rtColors = LocalRtColors.current
    ImperialCard(
        onClick = onClick,
        accentBorder = if (isHighlighted) rtColors.gold else null
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${comp.nameRu} (${comp.nameEn})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                SourceBadge(comp.source)
            }
            Spacer(modifier = Modifier.height(4.dp))
            val pwr = if (comp.power >= 0) "+${comp.power} Эн." else "${comp.power} Эн."
            Text(
                text = "$pwr • ${comp.space} Места • ${comp.spCost} SP" +
                    (comp.weaponStats?.let { " • Сила ${it.strength}, ${it.damage}, Крит ${it.critRating}, ${it.range} VU" } ?: ""),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = if (comp.power >= 0) rtColors.emerald else rtColors.gold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = comp.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogTabContent(
    compendium: CompendiumData,
    activeHullClass: String,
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

    Column(modifier = Modifier.fillMaxSize()) {
        FilterChipRow(
            options = listOf("Модули (${compendium.components.size})", "Корпуса (${compendium.hulls.size})"),
            selected = if (showHulls) "Корпуса (${compendium.hulls.size})" else "Модули (${compendium.components.size})",
            onSelect = { onShowHullsChange(it.startsWith("Корпуса")) },
            showFavoritesToggle = true,
            favoritesOnly = favoritesOnly,
            onToggleFavorites = { favoritesOnly = !favoritesOnly }
        )
        Spacer(modifier = Modifier.height(8.dp))
        SearchInputBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = if (showHulls) "Поиск корпуса: Lunar, Меч, Dauntless..." else "Поиск модуля: Лэнс, Jovian, Choir..."
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (!showHulls) {
            FilterChipRow(
                options = listOf("Все", "Обязательный", "Вооружение", "Дополнительный"),
                selected = selectedCategory,
                onSelect = { selectedCategory = it }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        SourceBookFilterRow(
            selectedSource = selectedSource,
            onSelectSource = { selectedSource = it }
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (showHulls) {
            val filteredHulls = remember(compendium, query, selectedSource, favoritesOnly, bookmarks) {
                compendium.hulls.filter { h ->
                    (selectedSource == SourceBooks.ALL || h.source == selectedSource) &&
                        (!favoritesOnly || h.id in bookmarks) &&
                        CompendiumRepository.matchesQuery(query, h.nameRu, h.nameEn, h.hullClass, h.description)
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredHulls.isEmpty()) {
                    item { EmptySearchPlaceholder() }
                } else {
                    items(filteredHulls, key = { it.id }) { hull ->
                        ImperialCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TagPill(hull.hullClass, rtColors.gold)
                                    Spacer(modifier = Modifier.weight(1f))
                                    SourceBadge(hull.source)
                                    BookmarkIconButton(hull.id in bookmarks) { onToggleBookmark(hull.id) }
                                }
                                Text("${hull.nameRu} (${hull.nameEn})", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatBadge("SP", "${hull.spCost}", rtColors.gold)
                                    StatBadge("Скор.", "${hull.speed} VU")
                                    StatBadge("Ман.", ShipEngine.formatSigned(hull.manoeuvrability))
                                    StatBadge("Обн.", ShipEngine.formatSigned(hull.detection))
                                    StatBadge("Броня", "${hull.armour}")
                                    StatBadge("Корпус", "${hull.hullIntegrity}")
                                    StatBadge("Место", "${hull.space}")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(hull.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                FilledTonalButton(onClick = { onSelectHull(hull) }) {
                                    Text("Выбрать корпус для активного корабля")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filteredComps = remember(compendium, query, selectedCategory, selectedSource, favoritesOnly, bookmarks) {
                compendium.components.filter { c ->
                    (selectedCategory == "Все" || c.category == selectedCategory) &&
                        (selectedSource == SourceBooks.ALL || c.source == selectedSource) &&
                        (!favoritesOnly || c.id in bookmarks) &&
                        CompendiumRepository.matchesQuery(query, c.nameRu, c.nameEn, c.category, c.slotType, c.description)
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredComps.isEmpty()) {
                    item { EmptySearchPlaceholder() }
                } else {
                    items(filteredComps, key = { it.id }) { comp ->
                        val compatible = activeHullClass in comp.allowedClasses
                        ImperialCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TagPill("${comp.category} • ${comp.slotType}", rtColors.voidBlue)
                                    Spacer(modifier = Modifier.weight(1f))
                                    SourceBadge(comp.source)
                                    BookmarkIconButton(comp.id in bookmarks) { onToggleBookmark(comp.id) }
                                }
                                Text("${comp.nameRu} (${comp.nameEn})", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val pwrStr = if (comp.power >= 0) "+${comp.power}" else "${comp.power}"
                                    StatBadge("Энергия", pwrStr, if (comp.power >= 0) rtColors.emerald else MaterialTheme.colorScheme.onSurface)
                                    StatBadge("Место", "${comp.space}")
                                    StatBadge("SP", "${comp.spCost}", rtColors.gold)
                                    comp.weaponStats?.let { ws ->
                                        StatBadge("Сила / Урон", "${ws.strength} / ${ws.damage}", rtColors.crimson)
                                        StatBadge("Крит / Дальн.", "${ws.critRating} / ${ws.range} VU")
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(comp.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                FilledTonalButton(
                                    onClick = { onInstallComponent(comp) },
                                    enabled = compatible
                                ) {
                                    Text(if (compatible) "Установить на активный корабль" else "Несовместимо ($activeHullClass)")
                                }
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
    onCreatePreset: (com.roguetrader.companion.data.ShipPreset) -> Unit,
    onCreateCustom: (String, ShipHull) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedHullIdx by remember { mutableIntStateOf(6) } // Sword Frigate default
    val chosenHull = compendium.hulls.getOrElse(selectedHullIdx) { compendium.hulls.first() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить корабль во флот") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Готовые пресеты:", style = MaterialTheme.typography.labelMedium)
                compendium.shipPresets.forEach { preset ->
                    OutlinedButton(
                        onClick = { onCreatePreset(preset) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(preset.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                HorizontalDivider()
                Text("Или создать с нуля:", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("Название судна (напр. «Клинок Императора»)") }
                )
                FilterChipRow(
                    options = compendium.hulls.map { "${it.hullClass}: ${it.nameRu}" },
                    selected = "${chosenHull.hullClass}: ${chosenHull.nameRu}",
                    onSelect = { label ->
                        val idx = compendium.hulls.indexOfFirst { "${it.hullClass}: ${it.nameRu}" == label }
                        if (idx >= 0) selectedHullIdx = idx
                    }
                )
            }
        },
        confirmButton = {
            Button(onClick = { onCreateCustom(name, chosenHull) }) {
                Text("Создать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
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
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("Название") }
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(text) }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
