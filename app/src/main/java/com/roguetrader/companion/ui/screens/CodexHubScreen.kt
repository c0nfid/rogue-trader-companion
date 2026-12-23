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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roguetrader.companion.R
import com.roguetrader.companion.data.CareerEntry
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.RuleEntry
import com.roguetrader.companion.data.RuleTable
import com.roguetrader.companion.data.SourceBooks
import com.roguetrader.companion.ui.components.AlignedEntityHeader
import com.roguetrader.companion.ui.components.ArtRegistry
import com.roguetrader.companion.ui.components.ArtworkTile
import com.roguetrader.companion.ui.components.CollapsibleSourceFilter
import com.roguetrader.companion.ui.components.CompactChipRow
import com.roguetrader.companion.ui.components.CompactSearchBar
import com.roguetrader.companion.ui.components.CompactSegmentedBar
import com.roguetrader.companion.ui.components.EmptySearchPlaceholder
import com.roguetrader.companion.ui.components.ImperialCard
import com.roguetrader.companion.ui.components.SourceBadge
import com.roguetrader.companion.ui.components.TagPill
import com.roguetrader.companion.ui.theme.LocalRtColors

@Composable
fun CodexHubScreen(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Rules, 1=Classes, 2=Qualities, 3=Crits
    var rulesQuery by remember { mutableStateOf("") }
    var careersQuery by remember { mutableStateOf("") }
    var qualitiesQuery by remember { mutableStateOf("") }
    var expandedRuleIds by remember { mutableStateOf(setOf<String>()) }
    var selectedCareer by remember { mutableStateOf<CareerEntry?>(null) }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            when {
                externalSearchFocusId.startsWith("career_") -> {
                    subTab = 1
                    val found = compendium.careers.firstOrNull { it.id == externalSearchFocusId }
                    if (found != null) selectedCareer = found
                }
                externalSearchFocusId.startsWith("wq_") -> {
                    subTab = 2
                    val wq = compendium.weaponQualities.firstOrNull { it.id == externalSearchFocusId }
                    if (wq != null) qualitiesQuery = wq.nameRu
                }
                else -> {
                    subTab = 0
                    val rule = compendium.rules.firstOrNull { it.id == externalSearchFocusId }
                    if (rule != null) {
                        rulesQuery = rule.nameRu
                        expandedRuleIds = expandedRuleIds + rule.id
                    }
                }
            }
            onConsumeExternalFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        CompactSegmentedBar(
            options = listOf("Правила", "Классы", "Качества", "Криты"),
            selectedIndex = subTab,
            onSelect = { subTab = it }
        )
        Spacer(modifier = Modifier.height(6.dp))

        AnimatedContent(
            targetState = subTab,
            transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(110))) },
            label = "codex_subtab"
        ) { tab ->
            when (tab) {
                0 -> RulesListPane(
                    compendium = compendium,
                    query = rulesQuery,
                    onQueryChange = { rulesQuery = it },
                    bookmarks = bookmarks,
                    expandedRuleIds = expandedRuleIds,
                    onToggleExpand = { id ->
                        expandedRuleIds = if (id in expandedRuleIds) expandedRuleIds - id else expandedRuleIds + id
                    },
                    onToggleBookmark = onToggleBookmark
                )

                1 -> CareersListPane(
                    compendium = compendium,
                    query = careersQuery,
                    onQueryChange = { careersQuery = it },
                    bookmarks = bookmarks,
                    onToggleBookmark = onToggleBookmark,
                    onSelectCareer = { selectedCareer = it }
                )

                2 -> QualitiesListPane(
                    compendium = compendium,
                    query = qualitiesQuery,
                    onQueryChange = { qualitiesQuery = it },
                    bookmarks = bookmarks,
                    onToggleBookmark = onToggleBookmark
                )

                else -> CriticalTablesPane(compendium = compendium)
            }
        }
    }

    selectedCareer?.let { career ->
        CareerDetailSheet(
            career = career,
            onDismiss = { selectedCareer = null }
        )
    }
}

@Composable
private fun RulesListPane(
    compendium: CompendiumData,
    query: String,
    onQueryChange: (String) -> Unit,
    bookmarks: Set<String>,
    expandedRuleIds: Set<String>,
    onToggleExpand: (String) -> Unit,
    onToggleBookmark: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSourceFilter by remember { mutableStateOf(false) }

    val categories = remember(compendium) { listOf("Все") + compendium.rules.map { it.category }.distinct() }
    val filtered = remember(compendium, query, selectedCategory, selectedSource, favoritesOnly, bookmarks) {
        compendium.rules.filter { r ->
            (selectedCategory == "Все" || r.category == selectedCategory) &&
                (selectedSource == SourceBooks.ALL || r.source == selectedSource) &&
                (!favoritesOnly || r.id in bookmarks) &&
                CompendiumRepository.matchesQuery(query, r.nameRu, r.nameEn, r.category, r.summary, r.body)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "rules_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactSearchBar(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = "Поиск правил (RU / EN)...",
                    favoritesOnly = favoritesOnly,
                    onToggleFavorites = { favoritesOnly = !favoritesOnly },
                    showFilterToggle = true,
                    filterActive = selectedSource != SourceBooks.ALL,
                    filterExpanded = showSourceFilter,
                    onToggleFilterPanel = { showSourceFilter = !showSourceFilter }
                )
                CompactChipRow(
                    options = categories,
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it }
                )
                CollapsibleSourceFilter(
                    visible = showSourceFilter,
                    selectedSource = selectedSource,
                    onSelectSource = { selectedSource = it }
                )
            }
        }

        if (filtered.isEmpty()) {
            item { EmptySearchPlaceholder() }
        } else {
            items(filtered, key = { it.id }) { rule ->
                RuleCard(
                    rule = rule,
                    isExpanded = rule.id in expandedRuleIds,
                    isBookmarked = rule.id in bookmarks,
                    onToggleExpand = { onToggleExpand(rule.id) },
                    onToggleBookmark = { onToggleBookmark(rule.id) }
                )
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
        Column(modifier = Modifier.padding(12.dp)) {
            AlignedEntityHeader(
                artRes = ArtRegistry.drawableForRule(rule.category),
                accent = rtColors.gold,
                titleRu = rule.nameRu,
                titleEn = rule.nameEn,
                categoryTag = rule.category,
                sourceCode = rule.source,
                isBookmarked = isBookmarked,
                onToggleBookmark = onToggleBookmark,
                isExpanded = isExpanded
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = rule.summary,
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = rule.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (rule.table != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        EmbeddedRuleTable(table = rule.table)
                    }
                }
            }
        }
    }
}

@Composable
private fun CareersListPane(
    compendium: CompendiumData,
    query: String,
    onQueryChange: (String) -> Unit,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onSelectCareer: (CareerEntry) -> Unit
) {
    val rtColors = LocalRtColors.current
    var selectedType by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSourceFilter by remember { mutableStateOf(false) }

    val careerTypes = remember(compendium) { listOf("Все") + compendium.careers.map { it.careerType }.distinct() }
    val filtered = remember(compendium, query, selectedType, selectedSource, favoritesOnly, bookmarks) {
        compendium.careers.filter { c ->
            (selectedType == "Все" || c.careerType == selectedType) &&
                (selectedSource == SourceBooks.ALL || c.source == selectedSource) &&
                (!favoritesOnly || c.id in bookmarks) &&
                CompendiumRepository.matchesQuery(
                    query, c.nameRu, c.nameEn, c.careerType, c.shipRole, c.keyCharacteristics, c.specialAbility, c.description
                )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "careers_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactSearchBar(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = "Поиск класса: Навигатор, Astropath, Kroot...",
                    favoritesOnly = favoritesOnly,
                    onToggleFavorites = { favoritesOnly = !favoritesOnly },
                    showFilterToggle = true,
                    filterActive = selectedSource != SourceBooks.ALL,
                    filterExpanded = showSourceFilter,
                    onToggleFilterPanel = { showSourceFilter = !showSourceFilter }
                )
                CompactChipRow(
                    options = careerTypes,
                    selected = selectedType,
                    onSelect = { selectedType = it }
                )
                CollapsibleSourceFilter(
                    visible = showSourceFilter,
                    selectedSource = selectedSource,
                    onSelectSource = { selectedSource = it }
                )
            }
        }

        if (filtered.isEmpty()) {
            item { EmptySearchPlaceholder() }
        } else {
            items(filtered, key = { it.id }) { career ->
                val accent = when (career.careerType) {
                    "Карьера ксеноса" -> rtColors.emerald
                    "Альтернативный ранг" -> rtColors.voidBlue
                    else -> rtColors.gold
                }
                ImperialCard(onClick = { onSelectCareer(career) }) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        AlignedEntityHeader(
                            artRes = ArtRegistry.drawableFor(career.artKey),
                            accent = accent,
                            titleRu = career.nameRu,
                            titleEn = career.nameEn,
                            categoryTag = career.careerType,
                            sourceCode = career.source,
                            isBookmarked = career.id in bookmarks,
                            onToggleBookmark = { onToggleBookmark(career.id) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Роль на корабле: ${career.shipRole}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = career.specialAbility,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CareerDetailSheet(
    career: CareerEntry,
    onDismiss: () -> Unit
) {
    val rtColors = LocalRtColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = when (career.careerType) {
        "Карьера ксеноса" -> rtColors.emerald
        "Альтернативный ранг" -> rtColors.voidBlue
        else -> rtColors.gold
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkTile(resId = ArtRegistry.drawableFor(career.artKey), accent = accent, size = 60.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SourceBadge(sourceCode = career.source, compact = false)
                        TagPill(text = career.careerType, accent = accent)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(career.nameRu, style = MaterialTheme.typography.titleLarge)
                    Text(career.nameEn, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text(career.description, style = MaterialTheme.typography.bodyMedium)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Особая способность", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(career.specialAbility, style = MaterialTheme.typography.bodyMedium)
                }
            }

            CareerInfoBlock("Роль на корабле", career.shipRole)
            CareerInfoBlock("Ключевые характеристики", career.keyCharacteristics)
            CareerInfoBlock("Стартовые умения", career.startingSkills)
            CareerInfoBlock("Стартовые таланты", career.startingTalents)
            CareerInfoBlock("Стартовое снаряжение", career.startingGear)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = rtColors.subtleSurface,
                border = BorderStroke(1.dp, rtColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Путь рангов (Rank Path)", style = MaterialTheme.typography.labelMedium, color = rtColors.gold, fontWeight = FontWeight.Bold)
                    career.rankPath.forEach { rank ->
                        Text(rank, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerInfoBlock(label: String, value: String) {
    val rtColors = LocalRtColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = rtColors.subtleSurface,
        border = BorderStroke(1.dp, rtColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = rtColors.gold, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun QualitiesListPane(
    compendium: CompendiumData,
    query: String,
    onQueryChange: (String) -> Unit,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit
) {
    val rtColors = LocalRtColors.current
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSourceFilter by remember { mutableStateOf(false) }

    val filtered = remember(compendium, query, selectedSource, favoritesOnly, bookmarks) {
        compendium.weaponQualities.filter { wq ->
            (selectedSource == SourceBooks.ALL || wq.source == selectedSource) &&
                (!favoritesOnly || wq.id in bookmarks) &&
                CompendiumRepository.matchesQuery(query, wq.nameRu, wq.nameEn, wq.description)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "wq_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactSearchBar(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = "Качества: Tearing, Мельта, Blast...",
                    favoritesOnly = favoritesOnly,
                    onToggleFavorites = { favoritesOnly = !favoritesOnly },
                    showFilterToggle = true,
                    filterActive = selectedSource != SourceBooks.ALL,
                    filterExpanded = showSourceFilter,
                    onToggleFilterPanel = { showSourceFilter = !showSourceFilter }
                )
                CollapsibleSourceFilter(
                    visible = showSourceFilter,
                    selectedSource = selectedSource,
                    onSelectSource = { selectedSource = it },
                    availableSources = listOf("CRB", "ItS", "FC", "NP")
                )
            }
        }
        if (filtered.isEmpty()) {
            item { EmptySearchPlaceholder() }
        } else {
            items(filtered, key = { it.id }) { wq ->
                ImperialCard {
                    Column(modifier = Modifier.padding(12.dp)) {
                        AlignedEntityHeader(
                            artRes = R.drawable.art_upgrade_optic,
                            accent = rtColors.voidBlue,
                            titleRu = wq.nameRu,
                            titleEn = wq.nameEn,
                            categoryTag = "Качество",
                            sourceCode = wq.source,
                            isBookmarked = wq.id in bookmarks,
                            onToggleBookmark = { onToggleBookmark(wq.id) }
                        )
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

@Composable
private fun CriticalTablesPane(compendium: CompendiumData) {
    val rtColors = LocalRtColors.current
    var selectedTableIdx by remember { mutableIntStateOf(0) }
    var selectedZone by remember { mutableStateOf("Тело") }
    val tables = compendium.criticalTables
    val activeTable = tables.getOrElse(selectedTableIdx) { tables.first() }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "crit_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactChipRow(
                    options = tables.map { it.damageTypeRu },
                    selected = activeTable.damageTypeRu,
                    onSelect = { name ->
                        val idx = tables.indexOfFirst { it.damageTypeRu == name }
                        if (idx >= 0) selectedTableIdx = idx
                    }
                )
                CompactChipRow(
                    options = listOf("Голова", "Рука", "Тело", "Нога"),
                    selected = selectedZone,
                    onSelect = { selectedZone = it }
                )
            }
        }
        items(activeTable.entries) { tier ->
            val accent = when {
                tier.severity.startsWith("9") -> rtColors.crimson
                tier.severity.startsWith("7") -> rtColors.crimson.copy(alpha = 0.78f)
                tier.severity.startsWith("5") -> rtColors.gold
                else -> rtColors.voidBlue
            }
            val zoneText = when (selectedZone) {
                "Голова" -> tier.head
                "Рука" -> tier.arm
                "Нога" -> tier.leg
                else -> tier.body
            }
            ImperialCard(accentBorder = if (tier.severity.startsWith("9")) rtColors.crimson.copy(alpha = 0.55f) else null) {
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
                    .padding(horizontal = 10.dp, vertical = 7.dp),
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
                if (idx > 0) HorizontalDivider(color = rtColors.cardBorder.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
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
