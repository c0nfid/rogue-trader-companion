package com.roguetrader.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roguetrader.companion.data.ActionEntry
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.SourceBooks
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
fun ActionsScreen(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    val rtColors = LocalRtColors.current
    var selectedMode by remember { mutableStateOf("Личный бой") }
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var expandedIds by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            val found = compendium.actions.firstOrNull { it.id == externalSearchFocusId }
            if (found != null) {
                selectedMode = found.mode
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
        listOf("Все") + compendium.actions
            .filter { it.mode == selectedMode }
            .map { it.actionType }
            .distinct()
    }

    val filtered = remember(compendium, selectedMode, query, selectedType, selectedSource, favoritesOnly, bookmarks) {
        compendium.actions.filter { a ->
            a.mode == selectedMode &&
                (selectedType == "Все" || a.actionType == selectedType) &&
                (selectedSource == SourceBooks.ALL || a.source == selectedSource) &&
                (!favoritesOnly || a.id in bookmarks) &&
                CompendiumRepository.matchesQuery(
                    query,
                    a.nameRu,
                    a.nameEn,
                    a.actionType,
                    a.role,
                    a.skillTest,
                    a.summary,
                    a.effect,
                    a.subtypes.joinToString(" ")
                )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        FilterChipRow(
            options = listOf("Личный бой", "Космический бой"),
            selected = selectedMode,
            onSelect = {
                selectedMode = it
                selectedType = "Все"
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        SearchInputBar(
            query = query,
            onQueryChange = { query = it },
            placeholder = if (selectedMode == "Личный бой") {
                "Поиск: Натиск, Charge, Dodge, Парирование..."
            } else {
                "Поиск: Захват цели, Lock on, Ремонт, Манёвр..."
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        FilterChipRow(
            options = actionTypes,
            selected = selectedType,
            onSelect = { selectedType = it },
            showFavoritesToggle = true,
            favoritesOnly = favoritesOnly,
            onToggleFavorites = { favoritesOnly = !favoritesOnly }
        )
        Spacer(modifier = Modifier.height(6.dp))
        FilterChipRow(
            options = listOf(SourceBooks.ALL, "CRB", "ItS", "BFK", "NP"),
            selected = selectedSource,
            onSelect = { selectedSource = it },
            labelTransform = { if (it == SourceBooks.ALL) "Все книги" else SourceBooks.shortLabel(it) }
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TagPill(text = action.actionType, accent = typeAccent)
                Spacer(modifier = Modifier.weight(1f))
                SourceBadge(sourceCode = action.source)
                BookmarkIconButton(isBookmarked = isBookmarked, onToggle = onToggleBookmark)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = action.nameRu,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = action.nameEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = typeAccent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatBadge(label = "Проверка", value = action.skillTest)
                if (action.role != "Любой") {
                    StatBadge(label = "Роль", value = action.role)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = action.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = isExpanded) {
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
                    Text(
                        text = action.effect,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
