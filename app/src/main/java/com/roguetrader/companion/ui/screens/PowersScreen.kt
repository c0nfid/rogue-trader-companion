package com.roguetrader.companion.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.PowerEntry
import com.roguetrader.companion.data.PsyCastMode
import com.roguetrader.companion.data.ReferenceCalculators
import com.roguetrader.companion.data.ShipEngine
import com.roguetrader.companion.data.SourceBooks
import com.roguetrader.companion.data.StatPair
import com.roguetrader.companion.data.WarpTableEntry
import com.roguetrader.companion.ui.components.AlignedEntityHeader
import com.roguetrader.companion.ui.components.AlignedStatGrid
import com.roguetrader.companion.ui.components.ArtRegistry
import com.roguetrader.companion.ui.components.CollapsibleSourceFilter
import com.roguetrader.companion.ui.components.CompactChipRow
import com.roguetrader.companion.ui.components.CompactSearchBar
import com.roguetrader.companion.ui.components.CompactSegmentedBar
import com.roguetrader.companion.ui.components.EmptySearchPlaceholder
import com.roguetrader.companion.ui.components.ImperialCard
import com.roguetrader.companion.ui.components.StatBadge
import com.roguetrader.companion.ui.theme.LocalRtColors

@Composable
fun PowersScreen(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    val rtColors = LocalRtColors.current
    var subTab by remember { mutableIntStateOf(0) } // 0=Powers, 1=Cast Calc, 2=Warp Tables
    var query by remember { mutableStateOf("") }
    var selectedTradition by remember { mutableStateOf("Все") }
    var selectedDiscipline by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSourceFilter by remember { mutableStateOf(false) }
    var expandedPowerIds by remember { mutableStateOf(setOf<String>()) }
    var warpTableTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            val found = compendium.powers.firstOrNull { it.id == externalSearchFocusId }
            if (found != null) {
                subTab = 0
                selectedTradition = "Все"
                selectedDiscipline = "Все"
                selectedSource = SourceBooks.ALL
                favoritesOnly = false
                query = found.nameRu
                expandedPowerIds = expandedPowerIds + found.id
            }
            onConsumeExternalFocus()
        }
    }

    val disciplines = remember(compendium, selectedTradition) {
        val relevant = if (selectedTradition == "Все") compendium.powers else compendium.powers.filter { it.tradition == selectedTradition }
        listOf("Все") + relevant.map { it.discipline }.distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        CompactSegmentedBar(
            options = listOf("Способности", "Калькулятор", "Варп-таблицы"),
            selectedIndex = subTab,
            onSelect = { subTab = it }
        )
        Spacer(modifier = Modifier.height(6.dp))

        AnimatedContent(
            targetState = subTab,
            transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(110))) },
            label = "powers_subtab"
        ) { tab ->
            when (tab) {
                0 -> {
                    val filtered = remember(compendium, query, selectedTradition, selectedDiscipline, selectedSource, favoritesOnly, bookmarks) {
                        compendium.powers.filter { p ->
                            (selectedTradition == "Все" || p.tradition == selectedTradition) &&
                                (selectedDiscipline == "Все" || p.discipline == selectedDiscipline) &&
                                (selectedSource == SourceBooks.ALL || p.source == selectedSource) &&
                                (!favoritesOnly || p.id in bookmarks) &&
                                CompendiumRepository.matchesQuery(
                                    query, p.nameRu, p.nameEn, p.tradition, p.discipline, p.description, p.overbleedOrMastery
                                )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "powers_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CompactSearchBar(
                                    query = query,
                                    onQueryChange = { query = it },
                                    placeholder = "Взгляд без века, Mind Link, Voidfrost...",
                                    favoritesOnly = favoritesOnly,
                                    onToggleFavorites = { favoritesOnly = !favoritesOnly },
                                    showFilterToggle = true,
                                    filterActive = selectedSource != SourceBooks.ALL,
                                    filterExpanded = showSourceFilter,
                                    onToggleFilterPanel = { showSourceFilter = !showSourceFilter }
                                )
                                CompactChipRow(
                                    options = listOf("Все", "Психосилы", "Силы Навигаторов"),
                                    selected = selectedTradition,
                                    onSelect = {
                                        selectedTradition = it
                                        selectedDiscipline = "Все"
                                    }
                                )
                                CompactChipRow(
                                    options = disciplines,
                                    selected = selectedDiscipline,
                                    onSelect = { selectedDiscipline = it }
                                )
                                CollapsibleSourceFilter(
                                    visible = showSourceFilter,
                                    selectedSource = selectedSource,
                                    onSelectSource = { selectedSource = it },
                                    availableSources = listOf("CRB", "ItS", "NP")
                                )
                            }
                        }

                        if (filtered.isEmpty()) {
                            item { EmptySearchPlaceholder() }
                        } else {
                            items(filtered, key = { it.id }) { power ->
                                val isExpanded = power.id in expandedPowerIds
                                PowerCard(
                                    power = power,
                                    isExpanded = isExpanded,
                                    isBookmarked = power.id in bookmarks,
                                    onToggleExpand = {
                                        expandedPowerIds = if (isExpanded) expandedPowerIds - power.id else expandedPowerIds + power.id
                                    },
                                    onToggleBookmark = { onToggleBookmark(power.id) }
                                )
                            }
                        }
                    }
                }

                1 -> PsyCastCalculatorView()

                else -> {
                    val entries = if (warpTableTab == 0) compendium.phenomenaTable else compendium.perilsTable
                    val isPerils = warpTableTab == 1

                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "warp_toggle") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CompactChipRow(
                                    options = listOf("Психические феномены (01–100)", "Угрозы Варпа (01–100)"),
                                    selected = if (warpTableTab == 0) "Психические феномены (01–100)" else "Угрозы Варпа (01–100)",
                                    onSelect = { warpTableTab = if (it.startsWith("Психические")) 0 else 1 }
                                )
                                Text(
                                    text = if (isPerils) "Угрозы Варпа: +1 Очко Порчи (CP) автоматически"
                                    else "При результате 75+ перейдите к таблице Угроз Варпа",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isPerils) rtColors.crimson else rtColors.warpViolet
                                )
                            }
                        }
                        items(entries, key = { "${warpTableTab}_${it.roll}" }) { entry ->
                            WarpTableCard(entry = entry, isPerils = isPerils)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerCard(
    power: PowerEntry,
    isExpanded: Boolean,
    isBookmarked: Boolean,
    onToggleExpand: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val rtColors = LocalRtColors.current
    val accent = if (power.tradition == "Силы Навигаторов") rtColors.voidBlue else rtColors.warpViolet

    ImperialCard(onClick = onToggleExpand) {
        Column(modifier = Modifier.padding(12.dp)) {
            AlignedEntityHeader(
                artRes = ArtRegistry.drawableForPower(power.tradition, power.discipline),
                accent = accent,
                titleRu = power.nameRu,
                titleEn = power.nameEn,
                categoryTag = power.discipline,
                sourceCode = power.source,
                extraMeta = power.xpCost,
                isBookmarked = isBookmarked,
                onToggleBookmark = onToggleBookmark,
                isExpanded = isExpanded
            )
            Spacer(modifier = Modifier.height(8.dp))
            AlignedStatGrid(
                stats = listOf(
                    StatPair("Действие", power.action),
                    StatPair("Проверка", power.focusTest),
                    StatPair("Дальность", power.range),
                    StatPair("Поддержание", power.sustained)
                ),
                columns = 2
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
            ) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = rtColors.cardBorder)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Требования: ${power.prerequisites}", style = MaterialTheme.typography.labelMedium, color = rtColors.gold)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(power.description, style = MaterialTheme.typography.bodyMedium)
                    if (power.overbleedOrMastery.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = power.overbleedOrMastery,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PsyCastCalculatorView() {
    val rtColors = LocalRtColors.current
    var basePr by remember { mutableIntStateOf(3) }
    var focusStat by remember { mutableIntStateOf(40) }
    var sustained by remember { mutableIntStateOf(0) }
    var mode by remember { mutableStateOf(PsyCastMode.UNFETTERED) }
    var isRenegade by remember { mutableStateOf(false) }
    var testMod by remember { mutableIntStateOf(0) }

    val result = ReferenceCalculators.calculatePsyCast(
        basePsyRating = basePr,
        focusStat = focusStat,
        sustainedCount = sustained,
        mode = mode,
        pushBonus = if (isRenegade) 4 else 3,
        powerTestMod = testMod
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ImperialCard {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Режим сотворения (CRB / Errata v1.4)", style = MaterialTheme.typography.labelMedium, color = rtColors.warpViolet, fontWeight = FontWeight.SemiBold)
                CompactChipRow(
                    options = PsyCastMode.entries.map { "${it.labelRu} (${it.labelEn})" },
                    selected = "${mode.labelRu} (${mode.labelEn})",
                    onSelect = { label ->
                        mode = PsyCastMode.entries.first { "${it.labelRu} (${it.labelEn})" == label }
                    }
                )
                StepperRow("Базовый Пси-рейтинг (PR)", "$basePr", { basePr = (basePr - 1).coerceAtLeast(1) }, { basePr = (basePr + 1).coerceAtMost(10) })
                StepperRow("Сила Воли / Псинаука (Focus)", "$focusStat", { focusStat = (focusStat - 5).coerceAtLeast(10) }, { focusStat = (focusStat + 5).coerceAtMost(100) })
                StepperRow("Поддерживаемых сил (−1 ПР, +10 Фен.)", "$sustained", { sustained = (sustained - 1).coerceAtLeast(0) }, { sustained = (sustained + 1).coerceAtMost(6) })
                StepperRow("Модификатор / Пси-фокус", ShipEngine.formatSigned(testMod), { testMod = (testMod - 10).coerceAtLeast(-40) }, { testMod = (testMod + 10).coerceAtMost(40) })
                if (mode == PsyCastMode.PUSH) {
                    CompactChipRow(
                        options = listOf("Санкционированный (+3 ПР / +15)", "Отступник (+4 ПР / +20)"),
                        selected = if (isRenegade) "Отступник (+4 ПР / +20)" else "Санкционированный (+3 ПР / +15)",
                        onSelect = { isRenegade = it.startsWith("Отступник") }
                    )
                }
            }
        }

        val riskColor = when {
            !result.canManifest -> rtColors.crimson
            result.isSafe -> rtColors.emerald
            mode == PsyCastMode.PUSH -> rtColors.crimson
            else -> rtColors.gold
        }

        ImperialCard(accentBorder = riskColor.copy(alpha = 0.55f)) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatBadge("Эфф. ПР", "${result.effectivePr}", if (result.canManifest) rtColors.warpViolet else rtColors.crimson, Modifier.weight(1f))
                    StatBadge("Бонус ПР", "+${result.focusBonus}", rtColors.gold, Modifier.weight(1f))
                    StatBadge("Порог d100", if (result.canManifest) "≤ ${result.targetNumber}" else "—", if (result.canManifest) rtColors.emerald else rtColors.crimson, Modifier.weight(1f))
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = riskColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, riskColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = result.phenomenaRisk,
                        style = MaterialTheme.typography.bodyMedium,
                        color = riskColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val rtColors = LocalRtColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(onClick = onDecrement, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("−") }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = rtColors.gold
            )
            FilledTonalButton(onClick = onIncrement, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("+") }
        }
    }
}

@Composable
private fun WarpTableCard(
    entry: WarpTableEntry,
    isPerils: Boolean
) {
    val rtColors = LocalRtColors.current
    val isExtreme = entry.roll.startsWith("75") || entry.roll == "100" || (isPerils && (entry.roll.startsWith("8") || entry.roll.startsWith("9")))
    val accent = when {
        isExtreme -> rtColors.crimson
        isPerils -> rtColors.gold
        else -> rtColors.warpViolet
    }
    ImperialCard(accentBorder = if (isExtreme) rtColors.crimson.copy(alpha = 0.55f) else null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
            ) {
                Text(
                    text = entry.roll,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("${entry.nameRu} (${entry.nameEn})", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(3.dp))
                Text(entry.effect, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
