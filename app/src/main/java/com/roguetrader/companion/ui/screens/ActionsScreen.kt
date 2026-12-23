package com.roguetrader.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roguetrader.companion.data.ActionEntry
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.SourceBooks
import com.roguetrader.companion.data.StatPair
import com.roguetrader.companion.ui.components.AlignedEntityHeader
import com.roguetrader.companion.ui.components.AlignedStatGrid
import com.roguetrader.companion.ui.components.ArtRegistry
import com.roguetrader.companion.ui.components.CollapsibleSourceFilter
import com.roguetrader.companion.ui.components.CompactChipRow
import com.roguetrader.companion.ui.components.CompactSearchBar
import com.roguetrader.companion.ui.components.CompactSegmentedBar
import com.roguetrader.companion.ui.components.EmptySearchPlaceholder
import com.roguetrader.companion.ui.components.ImperialCard
import com.roguetrader.companion.ui.components.TagPill
import com.roguetrader.companion.ui.theme.LocalRtColors

@Composable
fun ActionsScreen(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    var modeIdx by remember { mutableIntStateOf(0) } // 0=Personal, 1=Starship
    val selectedMode = if (modeIdx == 0) "Личный бой" else "Космический бой"

    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSourceFilter by remember { mutableStateOf(false) }
    var expandedIds by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            val found = compendium.actions.firstOrNull { it.id == externalSearchFocusId }
            if (found != null) {
                modeIdx = if (found.mode == "Личный бой") 0 else 1
                selectedType = "Все"
                selectedSource = SourceBooks.ALL
                favoritesOnly = false
                query = found.nameRu
                expandedIds = expandedIds + found.id
            }
            onConsumeExternalFocus()
        }
    }

    val actionTypes = remember(compendium, selectedMode) {
        listOf("Все") + compendium.actions.filter { it.mode == selectedMode }.map { it.actionType }.distinct()
    }

    val filtered = remember(compendium, selectedMode, query, selectedType, selectedSource, favoritesOnly, bookmarks) {
        compendium.actions.filter { a ->
            a.mode == selectedMode &&
                (selectedType == "Все" || a.actionType == selectedType) &&
                (selectedSource == SourceBooks.ALL || a.source == selectedSource) &&
                (!favoritesOnly || a.id in bookmarks) &&
                CompendiumRepository.matchesQuery(
                    query, a.nameRu, a.nameEn, a.actionType, a.role, a.skillTest, a.summary, a.effect, a.subtypes.joinToString(" ")
                )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        CompactSegmentedBar(
            options = listOf("Личный бой", "Космический бой"),
            selectedIndex = modeIdx,
            onSelect = {
                modeIdx = it
                selectedType = "Все"
            }
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "actions_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompactSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = if (modeIdx == 0) "Натиск, Charge, Уклонение..." else "Захват цели, Lock on, Манёвр...",
                        favoritesOnly = favoritesOnly,
                        onToggleFavorites = { favoritesOnly = !favoritesOnly },
                        showFilterToggle = true,
                        filterActive = selectedSource != SourceBooks.ALL,
                        filterExpanded = showSourceFilter,
                        onToggleFilterPanel = { showSourceFilter = !showSourceFilter }
                    )
                    CompactChipRow(
                        options = actionTypes,
                        selected = selectedType,
                        onSelect = { selectedType = it }
                    )
                    CollapsibleSourceFilter(
                        visible = showSourceFilter,
                        selectedSource = selectedSource,
                        onSelectSource = { selectedSource = it },
                        availableSources = listOf("CRB", "ItS", "BFK", "NP")
                    )
                }
            }

            if (filtered.isEmpty()) {
                item { EmptySearchPlaceholder() }
            } else {
                items(filtered, key = { it.id }) { action ->
                    val isExpanded = action.id in expandedIds
                    ActionCard(
                        action = action,
                        isExpanded = isExpanded,
                        isBookmarked = action.id in bookmarks,
                        onToggleExpand = {
                            expandedIds = if (isExpanded) expandedIds - action.id else expandedIds + action.id
                        },
                        onToggleBookmark = { onToggleBookmark(action.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionCard(
    action: ActionEntry,
    isExpanded: Boolean,
    isBookmarked: Boolean,
    onToggleExpand: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val rtColors = LocalRtColors.current
    val typeAccent = when (action.actionType) {
        "Полудействие", "Манёвр" -> rtColors.emerald
        "Полное действие", "Стрельба" -> rtColors.crimson
        "Реакция", "Абордаж и МКА" -> rtColors.warpViolet
        "Расширенное действие" -> rtColors.voidBlue
        else -> rtColors.gold
    }

    ImperialCard(onClick = onToggleExpand) {
        Column(modifier = Modifier.padding(12.dp)) {
            AlignedEntityHeader(
                artRes = ArtRegistry.drawableForAction(action.mode, action.actionType),
                accent = typeAccent,
                titleRu = action.nameRu,
                titleEn = action.nameEn,
                categoryTag = action.actionType,
                sourceCode = action.source,
                isBookmarked = isBookmarked,
                onToggleBookmark = onToggleBookmark,
                isExpanded = isExpanded
            )
            Spacer(modifier = Modifier.height(8.dp))
            val stats = buildList {
                add(StatPair("Проверка", action.skillTest))
                if (action.role != "Любой") add(StatPair("Роль", action.role))
            }
            AlignedStatGrid(stats = stats, columns = if (stats.size > 1) 2 else 1)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = action.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
            ) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = rtColors.cardBorder)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (action.subtypes.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            action.subtypes.forEach { st ->
                                TagPill(text = st, accent = rtColors.gold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(action.effect, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
