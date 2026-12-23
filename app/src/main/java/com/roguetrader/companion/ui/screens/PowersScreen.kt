package com.roguetrader.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.roguetrader.companion.data.WarpTableEntry
import com.roguetrader.companion.ui.components.BookmarkIconButton
import com.roguetrader.companion.ui.components.EmptySearchPlaceholder
import com.roguetrader.companion.ui.components.FilterChipRow
import com.roguetrader.companion.ui.components.ImperialCard
import com.roguetrader.companion.ui.components.SearchInputBar
import com.roguetrader.companion.ui.components.SourceBadge
import com.roguetrader.companion.ui.components.StatBadge
import com.roguetrader.companion.ui.components.TagPill
import com.roguetrader.companion.ui.theme.LocalRtColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowersScreen(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    val rtColors = LocalRtColors.current
    var subTab by remember { mutableIntStateOf(0) } // 0=Powers, 1=Cast Calculator, 2=Phenomena & Perils
    var query by remember { mutableStateOf("") }
    var selectedTradition by remember { mutableStateOf("Все") }
    var selectedDiscipline by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var expandedPowerIds by remember { mutableStateOf(setOf<String>()) }

    var warpTableTab by remember { mutableIntStateOf(0) } // 0=Phenomena, 1=Perils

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
        val relevant = if (selectedTradition == "Все") {
            compendium.powers
        } else {
            compendium.powers.filter { it.tradition == selectedTradition }
        }
        listOf("Все") + relevant.map { it.discipline }.distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        FilterChipRow(
            options = listOf("Психосилы и Навигация", "Калькулятор каста", "Феномены и Угрозы"),
            selected = when (subTab) {
                0 -> "Психосилы и Навигация"
                1 -> "Калькулятор каста"
                else -> "Феномены и Угрозы"
            },
            onSelect = { label ->
                subTab = when (label) {
                    "Психосилы и Навигация" -> 0
                    "Калькулятор каста" -> 1
                    else -> 2
                }
            }
        )
        Spacer(modifier = Modifier.height(8.dp))

        when (subTab) {
            0 -> {
                SearchInputBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Взгляд без века, Mind Link, Voidfrost..."
                )
                Spacer(modifier = Modifier.height(8.dp))
                FilterChipRow(
                    options = listOf("Все", "Психосилы", "Силы Навигаторов"),
                    selected = selectedTradition,
                    onSelect = {
                        selectedTradition = it
                        selectedDiscipline = "Все"
                    },
                    showFavoritesToggle = true,
                    favoritesOnly = favoritesOnly,
                    onToggleFavorites = { favoritesOnly = !favoritesOnly }
                )
                Spacer(modifier = Modifier.height(6.dp))
                FilterChipRow(
                    options = disciplines,
                    selected = selectedDiscipline,
                    onSelect = { selectedDiscipline = it }
                )
                Spacer(modifier = Modifier.height(6.dp))
                FilterChipRow(
                    options = listOf(SourceBooks.ALL, "CRB", "ItS", "NP"),
                    selected = selectedSource,
                    onSelect = { selectedSource = it },
                    labelTransform = { if (it == SourceBooks.ALL) "Все книги" else SourceBooks.shortLabel(it) }
                )
                Spacer(modifier = Modifier.height(8.dp))

                val filtered = remember(
                    compendium, query, selectedTradition, selectedDiscipline, selectedSource, favoritesOnly, bookmarks
                ) {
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
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                    expandedPowerIds = if (isExpanded) {
                                        expandedPowerIds - power.id
                                    } else {
                                        expandedPowerIds + power.id
                                    }
                                },
                                onToggleBookmark = { onToggleBookmark(power.id) }
                            )
                        }
                    }
                }
            }

            1 -> {
                PsyCastCalculatorView()
            }

            else -> {
                FilterChipRow(
                    options = listOf("Психические феномены (01–100)", "Угрозы Варпа (01–100)"),
                    selected = if (warpTableTab == 0) "Психические феномены (01–100)" else "Угрозы Варпа (01–100)",
                    onSelect = { warpTableTab = if (it.startsWith("Психические")) 0 else 1 }
                )
                Spacer(modifier = Modifier.height(8.dp))
                val tableEntries = if (warpTableTab == 0) compendium.phenomenaTable else compendium.perilsTable
                val isPerils = warpTableTab == 1
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = if (isPerils) {
                                "Угрозы Варпа (Perils of the Warp) — автоматически +1 Очко Порчи (CP)"
                            } else {
                                "Психические феномены (Psychic Phenomena) — при 75+ перейдите к Угрозам Варпа"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPerils) rtColors.crimson else rtColors.warpViolet
                        )
                    }
                    items(tableEntries, key = { "${warpTableTab}_${it.roll}" }) { entry ->
                        WarpTableCard(entry = entry, isPerils = isPerils)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TagPill(text = power.discipline, accent = accent)
                Spacer(modifier = Modifier.weight(1f))
                SourceBadge(sourceCode = power.source)
                BookmarkIconButton(isBookmarked = isBookmarked, onToggle = onToggleBookmark)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = power.nameRu,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${power.nameEn} • ${power.xpCost}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = accent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatBadge(label = "Действие", value = power.action)
                StatBadge(label = "Проверка", value = power.focusTest)
                StatBadge(label = "Дальность", value = power.range)
                StatBadge(label = "Поддержание", value = power.sustained)
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = rtColors.cardBorder)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Требования: ${power.prerequisites}",
                        style = MaterialTheme.typography.labelMedium,
                        color = rtColors.gold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = power.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (power.overbleedOrMastery.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = power.overbleedOrMastery,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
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
    var willpower by remember { mutableIntStateOf(40) }
    var sustained by remember { mutableIntStateOf(0) }
    var mode by remember { mutableStateOf(PsyCastMode.UNFETTERED) }
    var pushBonus by remember { mutableIntStateOf(3) }
    var testMod by remember { mutableIntStateOf(0) }

    val result = ReferenceCalculators.calculatePsyCast(
        basePsyRating = basePr,
        willpower = willpower,
        sustainedCount = sustained,
        mode = mode,
        pushBonus = pushBonus,
        powerTestMod = testMod
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Справочный расчёт режимов Fettered / Unfettered / Push",
            style = MaterialTheme.typography.titleMedium,
            color = rtColors.warpViolet
        )

        ImperialCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Режим сотворения", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChipRow(
                    options = PsyCastMode.entries.map { "${it.labelRu} (${it.labelEn})" },
                    selected = "${mode.labelRu} (${mode.labelEn})",
                    onSelect = { label ->
                        mode = PsyCastMode.entries.first { "${it.labelRu} (${it.labelEn})" == label }
                    }
                )

                StepperLine(
                    label = "Базовый Пси-рейтинг (PR)",
                    valueText = "$basePr",
                    onDecrement = { basePr = (basePr - 1).coerceAtLeast(1) },
                    onIncrement = { basePr = (basePr + 1).coerceAtMost(10) }
                )
                StepperLine(
                    label = "Сила Воли (Willpower)",
                    valueText = "$willpower",
                    onDecrement = { willpower = (willpower - 5).coerceAtLeast(10) },
                    onIncrement = { willpower = (willpower + 5).coerceAtMost(100) }
                )
                StepperLine(
                    label = "Поддерживаемых сил (−1 ПР за силу)",
                    valueText = "$sustained",
                    onDecrement = { sustained = (sustained - 1).coerceAtLeast(0) },
                    onIncrement = { sustained = (sustained + 1).coerceAtMost(5) }
                )
                StepperLine(
                    label = "Модификатор силы / Пси-фокус",
                    valueText = ShipEngine.formatSigned(testMod),
                    onDecrement = { testMod = (testMod - 10).coerceAtLeast(-40) },
                    onIncrement = { testMod = (testMod + 10).coerceAtMost(40) }
                )
                if (mode == PsyCastMode.PUSH) {
                    StepperLine(
                        label = "Усиление Форсажа (Push +1..+4)",
                        valueText = "+$pushBonus ПР",
                        onDecrement = { pushBonus = (pushBonus - 1).coerceAtLeast(1) },
                        onIncrement = { pushBonus = (pushBonus + 1).coerceAtMost(4) }
                    )
                }
            }
        }

        val riskColor = when {
            result.isSafe -> rtColors.emerald
            mode == PsyCastMode.PUSH -> rtColors.crimson
            else -> rtColors.gold
        }

        ImperialCard(accentBorder = riskColor.copy(alpha = 0.6f)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBadge(
                        label = "Эфф. ПР",
                        value = "${result.effectivePr}",
                        valueColor = rtColors.warpViolet,
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        label = "Бонус ПР",
                        value = "+${result.focusBonus}",
                        valueColor = rtColors.gold,
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        label = "Порог СВ",
                        value = "≤ ${result.targetNumber}",
                        valueColor = rtColors.emerald,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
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
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperLine(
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
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onDecrement,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) { Text("−") }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                color = rtColors.gold
            )
            FilledTonalButton(
                onClick = onIncrement,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) { Text("+") }
        }
    }
}

@Composable
private fun WarpTableCard(
    entry: WarpTableEntry,
    isPerils: Boolean
) {
    val rtColors = LocalRtColors.current
    val isExtreme = entry.roll.startsWith("75") || entry.roll == "100" || (isPerils && entry.roll.startsWith("8")) || (isPerils && entry.roll.startsWith("9"))
    val accent = when {
        isExtreme -> rtColors.crimson
        isPerils -> rtColors.gold
        else -> rtColors.warpViolet
    }
    ImperialCard(accentBorder = if (isExtreme) rtColors.crimson.copy(alpha = 0.6f) else null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = entry.roll,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${entry.nameRu} (${entry.nameEn})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.effect,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
