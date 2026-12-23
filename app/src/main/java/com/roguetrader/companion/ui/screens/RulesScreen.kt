package com.roguetrader.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import com.roguetrader.companion.data.RuleEntry
import com.roguetrader.companion.data.RuleTable
import com.roguetrader.companion.data.SourceBooks
import com.roguetrader.companion.ui.components.BookmarkIconButton
import com.roguetrader.companion.ui.components.EmptySearchPlaceholder
import com.roguetrader.companion.ui.components.FilterChipRow
import com.roguetrader.companion.ui.components.ImperialCard
import com.roguetrader.companion.ui.components.SearchInputBar
import com.roguetrader.companion.ui.components.SourceBadge
import com.roguetrader.companion.ui.components.SourceBookFilterRow
import com.roguetrader.companion.ui.components.TagPill
import com.roguetrader.companion.ui.theme.LocalRtColors

@Composable
fun RulesScreen(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    val rtColors = LocalRtColors.current
    var subTab by remember { mutableIntStateOf(0) } // 0=Rules, 1=Weapon Qualities, 2=Critical Tables
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var expandedRuleIds by remember { mutableStateOf(setOf<String>()) }

    var selectedCritTableIdx by remember { mutableIntStateOf(0) }
    var selectedCritZone by remember { mutableStateOf("Тело") }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            if (externalSearchFocusId.startsWith("wq_")) {
                subTab = 1
                val wq = compendium.weaponQualities.firstOrNull { it.id == externalSearchFocusId }
                if (wq != null) query = wq.nameRu
            } else {
                subTab = 0
                val rule = compendium.rules.firstOrNull { it.id == externalSearchFocusId }
                if (rule != null) {
                    selectedCategory = "Все"
                    selectedSource = SourceBooks.ALL
                    favoritesOnly = false
                    query = rule.nameRu
                    expandedRuleIds = expandedRuleIds + rule.id
                }
            }
            onConsumeExternalFocus()
        }
    }

    val ruleCategories = remember(compendium) {
        listOf("Все") + compendium.rules.map { it.category }.distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        FilterChipRow(
            options = listOf("Правила", "Качества оружия", "Критический урон"),
            selected = when (subTab) {
                0 -> "Правила"
                1 -> "Качества оружия"
                else -> "Критический урон"
            },
            onSelect = { label ->
                subTab = when (label) {
                    "Правила" -> 0
                    "Качества оружия" -> 1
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
                    placeholder = "Поиск правил (RU / EN)..."
                )
                Spacer(modifier = Modifier.height(8.dp))
                FilterChipRow(
                    options = ruleCategories,
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it },
                    showFavoritesToggle = true,
                    favoritesOnly = favoritesOnly,
                    onToggleFavorites = { favoritesOnly = !favoritesOnly }
                )
                Spacer(modifier = Modifier.height(6.dp))
                SourceBookFilterRow(
                    selectedSource = selectedSource,
                    onSelectSource = { selectedSource = it }
                )
                Spacer(modifier = Modifier.height(8.dp))

                val filtered = remember(compendium, query, selectedCategory, selectedSource, favoritesOnly, bookmarks) {
                    compendium.rules.filter { r ->
                        (selectedCategory == "Все" || r.category == selectedCategory) &&
                            (selectedSource == SourceBooks.ALL || r.source == selectedSource) &&
                            (!favoritesOnly || r.id in bookmarks) &&
                            CompendiumRepository.matchesQuery(query, r.nameRu, r.nameEn, r.category, r.summary, r.body)
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item { EmptySearchPlaceholder() }
                    } else {
                        items(filtered, key = { it.id }) { rule ->
                            val isExpanded = rule.id in expandedRuleIds
                            RuleCard(
                                rule = rule,
                                isExpanded = isExpanded,
                                isBookmarked = rule.id in bookmarks,
                                onToggleExpand = {
                                    expandedRuleIds = if (isExpanded) {
                                        expandedRuleIds - rule.id
                                    } else {
                                        expandedRuleIds + rule.id
                                    }
                                },
                                onToggleBookmark = { onToggleBookmark(rule.id) }
                            )
                        }
                    }
                }
            }

            1 -> {
                SearchInputBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Поиск качества: Tearing, Мельта, Blast..."
                )
                Spacer(modifier = Modifier.height(8.dp))
                FilterChipRow(
                    options = listOf(SourceBooks.ALL, "CRB", "ItS", "FC", "NP"),
                    selected = selectedSource,
                    onSelect = { selectedSource = it },
                    labelTransform = { if (it == SourceBooks.ALL) "Все книги" else SourceBooks.shortLabel(it) },
                    showFavoritesToggle = true,
                    favoritesOnly = favoritesOnly,
                    onToggleFavorites = { favoritesOnly = !favoritesOnly }
                )
                Spacer(modifier = Modifier.height(8.dp))

                val filteredQualities = remember(compendium, query, selectedSource, favoritesOnly, bookmarks) {
                    compendium.weaponQualities.filter { wq ->
                        (selectedSource == SourceBooks.ALL || wq.source == selectedSource) &&
                            (!favoritesOnly || wq.id in bookmarks) &&
                            CompendiumRepository.matchesQuery(query, wq.nameRu, wq.nameEn, wq.description)
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredQualities.isEmpty()) {
                        item { EmptySearchPlaceholder() }
                    } else {
                        items(filteredQualities, key = { it.id }) { wq ->
                            ImperialCard {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${wq.nameRu} (${wq.nameEn})",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        SourceBadge(sourceCode = wq.source)
                                        BookmarkIconButton(
                                            isBookmarked = wq.id in bookmarks,
                                            onToggle = { onToggleBookmark(wq.id) }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = wq.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val tables = compendium.criticalTables
                val activeTable = tables.getOrElse(selectedCritTableIdx) { tables.first() }

                FilterChipRow(
                    options = tables.map { it.damageTypeRu },
                    selected = activeTable.damageTypeRu,
                    onSelect = { name ->
                        val idx = tables.indexOfFirst { it.damageTypeRu == name }
                        if (idx >= 0) selectedCritTableIdx = idx
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                FilterChipRow(
                    options = listOf("Голова", "Рука", "Тело", "Нога"),
                    selected = selectedCritZone,
                    onSelect = { selectedCritZone = it }
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Справочная таблица: ${activeTable.damageTypeRu} • Зона: $selectedCritZone",
                            style = MaterialTheme.typography.labelMedium,
                            color = rtColors.gold
                        )
                    }
                    items(activeTable.entries) { tier ->
                        val isLethal = tier.severity.startsWith("9") || tier.severity.startsWith("7")
                        val accent = when {
                            tier.severity.startsWith("9") -> rtColors.crimson
                            tier.severity.startsWith("7") -> rtColors.crimson.copy(alpha = 0.75f)
                            tier.severity.startsWith("5") -> rtColors.gold
                            else -> rtColors.voidBlue
                        }
                        val zoneText = when (selectedCritZone) {
                            "Голова" -> tier.head
                            "Рука" -> tier.arm
                            "Нога" -> tier.leg
                            else -> tier.body
                        }
                        ImperialCard(accentBorder = if (isLethal) accent.copy(alpha = 0.55f) else null) {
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
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = tier.severity,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Text(
                                    text = zoneText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleCard(
    rule: RuleEntry,
    isExpanded: Boolean,
    isBookmarked: Boolean,
    onToggleExpand: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val rtColors = LocalRtColors.current
    ImperialCard(onClick = onToggleExpand) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TagPill(text = rule.category, accent = rtColors.gold)
                Spacer(modifier = Modifier.weight(1f))
                SourceBadge(sourceCode = rule.source)
                BookmarkIconButton(isBookmarked = isBookmarked, onToggle = onToggleBookmark)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.nameRu,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = rule.nameEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = rtColors.gold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = rule.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = rtColors.cardBorder)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = rule.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (rule.table != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        EmbeddedRuleTable(table = rule.table)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbeddedRuleTable(table: RuleTable) {
    val rtColors = LocalRtColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = rtColors.subtleSurface,
        border = BorderStroke(1.dp, rtColors.cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(rtColors.gold.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                table.headers.forEach { header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = rtColors.gold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            table.rows.forEachIndexed { idx, row ->
                if (idx > 0) {
                    HorizontalDivider(color = rtColors.cardBorder.copy(alpha = 0.6f))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEachIndexed { colIdx, cell ->
                        Text(
                            text = cell,
                            style = if (colIdx == 1 && cell.length <= 10) {
                                MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
