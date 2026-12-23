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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.CyberneticEntry
import com.roguetrader.companion.data.ItemEntry
import com.roguetrader.companion.data.ReferenceCalculators
import com.roguetrader.companion.data.ShipEngine
import com.roguetrader.companion.data.SourceBooks
import com.roguetrader.companion.data.StatPair
import com.roguetrader.companion.ui.components.AlignedEntityHeader
import com.roguetrader.companion.ui.components.AlignedStatGrid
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
fun ArmoryHubScreen(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Items, 1=Cybernetics
    var selectedItem by remember { mutableStateOf<ItemEntry?>(null) }
    var selectedCyber by remember { mutableStateOf<CyberneticEntry?>(null) }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            if (externalSearchFocusId.startsWith("cyb_")) {
                subTab = 1
                selectedCyber = compendium.cybernetics.firstOrNull { it.id == externalSearchFocusId }
            } else {
                subTab = 0
                selectedItem = compendium.items.firstOrNull { it.id == externalSearchFocusId }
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
            options = listOf("Предметы (${compendium.items.size})", "Кибернетика (${compendium.cybernetics.size})"),
            selectedIndex = subTab,
            onSelect = { subTab = it }
        )
        Spacer(modifier = Modifier.height(6.dp))

        AnimatedContent(
            targetState = subTab,
            transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(110))) },
            label = "armory_subtab"
        ) { tab ->
            if (tab == 0) {
                ItemsPane(
                    compendium = compendium,
                    bookmarks = bookmarks,
                    onToggleBookmark = onToggleBookmark,
                    onSelectItem = { selectedItem = it }
                )
            } else {
                CyberneticsPane(
                    compendium = compendium,
                    bookmarks = bookmarks,
                    onToggleBookmark = onToggleBookmark,
                    onSelectCyber = { selectedCyber = it }
                )
            }
        }
    }

    selectedItem?.let { item ->
        ItemDetailSheet(
            item = item,
            onDismiss = { selectedItem = null }
        )
    }

    selectedCyber?.let { cyb ->
        CyberneticDetailSheet(
            cyber = cyb,
            onDismiss = { selectedCyber = null }
        )
    }
}

@Composable
private fun ItemsPane(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onSelectItem: (ItemEntry) -> Unit
) {
    val rtColors = LocalRtColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSourceFilter by remember { mutableStateOf(false) }

    val categories = remember(compendium) { listOf("Все") + compendium.items.map { it.category }.distinct() }
    val filtered = remember(compendium, query, selectedCategory, selectedSource, favoritesOnly, bookmarks) {
        compendium.items.filter { item ->
            (selectedCategory == "Все" || item.category == selectedCategory) &&
                (selectedSource == SourceBooks.ALL || item.source == selectedSource) &&
                (!favoritesOnly || item.id in bookmarks) &&
                CompendiumRepository.matchesQuery(
                    query, item.nameRu, item.nameEn, item.category, item.subCategory, item.availability, item.description, item.qualities.joinToString(" ")
                )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "items_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Болтер, Bolter, Power Armour, Guncutter...",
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
            items(filtered, key = { it.id }) { item ->
                val accent = when (item.category) {
                    "Ближний бой" -> rtColors.crimson
                    "Стрелковое" -> rtColors.gold
                    "Броня и поля" -> rtColors.voidBlue
                    "Транспорт" -> rtColors.emerald
                    else -> rtColors.warpViolet
                }
                ImperialCard(onClick = { onSelectItem(item) }) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        AlignedEntityHeader(
                            artRes = ArtRegistry.drawableFor(item.artKey),
                            accent = accent,
                            titleRu = item.nameRu,
                            titleEn = item.nameEn,
                            categoryTag = item.subCategory,
                            sourceCode = item.source,
                            extraMeta = ShipEngine.formatSigned(item.availabilityMod),
                            isBookmarked = item.id in bookmarks,
                            onToggleBookmark = { onToggleBookmark(item.id) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AlignedStatGrid(stats = item.stats.take(4), columns = 2)
                        if (item.qualities.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.qualities.joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = rtColors.voidBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CyberneticsPane(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onSelectCyber: (CyberneticEntry) -> Unit
) {
    val rtColors = LocalRtColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSourceFilter by remember { mutableStateOf(false) }
    var showQualityGuide by remember { mutableStateOf(false) }

    val categories = remember(compendium) { listOf("Все") + compendium.cybernetics.map { it.category }.distinct() }
    val filtered = remember(compendium, query, selectedCategory, selectedSource, favoritesOnly, bookmarks) {
        compendium.cybernetics.filter { cyb ->
            (selectedCategory == "Все" || cyb.category == selectedCategory) &&
                (selectedSource == SourceBooks.ALL || cyb.source == selectedSource) &&
                (!favoritesOnly || cyb.id in bookmarks) &&
                CompendiumRepository.matchesQuery(
                    query, cyb.nameRu, cyb.nameEn, cyb.category, cyb.availability, cyb.surgeryDifficulty, cyb.description
                )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "cyber_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "МИИ, Мехадендрит, Subskin, Бионика...",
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

        // Compact expandable craftsmanship rules guide
        item(key = "cyber_craft_guide") {
            ImperialCard(
                onClick = { showQualityGuide = !showQualityGuide },
                accentBorder = rtColors.voidBlue.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(11.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Справка: Качество имплантов (Poor / Good / Best)",
                            style = MaterialTheme.typography.labelMedium,
                            color = rtColors.voidBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (showQualityGuide) "Скрыть" else "Открыть",
                            style = MaterialTheme.typography.labelMedium,
                            color = rtColors.gold
                        )
                    }
                    AnimatedVisibility(
                        visible = showQualityGuide,
                        enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(color = rtColors.cardBorder)
                            compendium.cyberCraftsmanshipGuide.forEach { tier ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TagPill(text = "${tier.tier} ${tier.mod}", accent = rtColors.gold)
                                    Text(
                                        text = tier.effect,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item { EmptySearchPlaceholder() }
        } else {
            items(filtered, key = { it.id }) { cyb ->
                val accent = when (cyb.category) {
                    "Бионика" -> rtColors.voidBlue
                    "Броня и бой" -> rtColors.crimson
                    "Нейроимпланты" -> rtColors.warpViolet
                    "Механикус" -> rtColors.gold
                    else -> rtColors.emerald
                }
                ImperialCard(onClick = { onSelectCyber(cyb) }) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        AlignedEntityHeader(
                            artRes = ArtRegistry.drawableFor(cyb.artKey),
                            accent = accent,
                            titleRu = cyb.nameRu,
                            titleEn = cyb.nameEn,
                            categoryTag = cyb.category,
                            sourceCode = cyb.source,
                            extraMeta = ShipEngine.formatSigned(cyb.availabilityMod),
                            isBookmarked = cyb.id in bookmarks,
                            onToggleBookmark = { onToggleBookmark(cyb.id) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AlignedStatGrid(stats = cyb.stats.take(2), columns = 2)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Установка: ${cyb.surgeryDifficulty}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ItemDetailSheet(
    item: ItemEntry,
    onDismiss: () -> Unit
) {
    val rtColors = LocalRtColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                ArtworkTile(resId = ArtRegistry.drawableFor(item.artKey), accent = rtColors.gold, size = 60.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SourceBadge(sourceCode = item.source, compact = false)
                        TagPill(text = item.subCategory, accent = rtColors.gold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(item.nameRu, style = MaterialTheme.typography.titleLarge)
                    Text("${item.nameEn} • Вес: ${item.weight}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            AlignedStatGrid(
                stats = item.stats + StatPair("Доступность", "${item.availability} (${ShipEngine.formatSigned(item.availabilityMod)})"),
                columns = 2
            )

            if (item.qualities.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.qualities.forEach { q ->
                        TagPill(text = q, accent = rtColors.voidBlue)
                    }
                }
            }

            Text(item.description, style = MaterialTheme.typography.bodyMedium)

            HorizontalDivider(color = rtColors.cardBorder)
            AcquisitionReferenceCalculator(
                keyId = item.id,
                availabilityMod = item.availabilityMod
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CyberneticDetailSheet(
    cyber: CyberneticEntry,
    onDismiss: () -> Unit
) {
    val rtColors = LocalRtColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                ArtworkTile(resId = ArtRegistry.drawableFor(cyber.artKey), accent = rtColors.voidBlue, size = 60.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SourceBadge(sourceCode = cyber.source, compact = false)
                        TagPill(text = cyber.category, accent = rtColors.voidBlue)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(cyber.nameRu, style = MaterialTheme.typography.titleLarge)
                    Text(cyber.nameEn, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            AlignedStatGrid(
                stats = listOf(
                    StatPair("Доступность", "${cyber.availability} (${ShipEngine.formatSigned(cyber.availabilityMod)})"),
                    StatPair("Операция установки", cyber.surgeryDifficulty)
                ),
                columns = 2
            )

            cyber.stats.forEach { st ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = rtColors.subtleSurface,
                    border = BorderStroke(1.dp, rtColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Text(st.label, style = MaterialTheme.typography.labelMedium, color = rtColors.gold, fontWeight = FontWeight.SemiBold)
                        Text(st.value, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Text(cyber.description, style = MaterialTheme.typography.bodyMedium)

            HorizontalDivider(color = rtColors.cardBorder)
            AcquisitionReferenceCalculator(
                keyId = cyber.id,
                availabilityMod = cyber.availabilityMod
            )
        }
    }
}

@Composable
private fun AcquisitionReferenceCalculator(
    keyId: String,
    availabilityMod: Int
) {
    val rtColors = LocalRtColors.current
    var profitFactor by remember(keyId) { mutableIntStateOf(40) }
    var selectedScaleIdx by remember(keyId) { mutableIntStateOf(0) }
    var selectedCraftIdx by remember(keyId) { mutableIntStateOf(1) }

    val scaleOpt = ReferenceCalculators.scaleOptions[selectedScaleIdx]
    val craftOpt = ReferenceCalculators.craftsmanshipOptions[selectedCraftIdx]
    val calc = ReferenceCalculators.calculateAcquisition(
        profitFactor = profitFactor,
        availabilityMod = availabilityMod,
        scaleMod = scaleOpt.modifier,
        craftsmanshipMod = craftOpt.modifier
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Калькулятор приобретения (Profit Factor)",
            style = MaterialTheme.typography.titleMedium,
            color = rtColors.gold
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = rtColors.subtleSurface,
            border = BorderStroke(1.dp, rtColors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Фактор Прибыли (PF)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "$profitFactor",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                            color = rtColors.gold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        FilledTonalButton(onClick = { profitFactor = (profitFactor - 5).coerceAtLeast(1) }, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp)) { Text("−5") }
                        FilledTonalButton(onClick = { profitFactor = (profitFactor - 1).coerceAtLeast(1) }, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp)) { Text("−1") }
                        FilledTonalButton(onClick = { profitFactor = (profitFactor + 1).coerceAtMost(150) }, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp)) { Text("+1") }
                        FilledTonalButton(onClick = { profitFactor = (profitFactor + 5).coerceAtMost(150) }, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp)) { Text("+5") }
                    }
                }

                CompactChipRow(
                    options = ReferenceCalculators.scaleOptions.map { it.label },
                    selected = scaleOpt.label,
                    onSelect = { label ->
                        val idx = ReferenceCalculators.scaleOptions.indexOfFirst { it.label == label }
                        if (idx >= 0) selectedScaleIdx = idx
                    }
                )

                CompactChipRow(
                    options = ReferenceCalculators.craftsmanshipOptions.map { it.label },
                    selected = craftOpt.label,
                    onSelect = { label ->
                        val idx = ReferenceCalculators.craftsmanshipOptions.indexOfFirst { it.label == label }
                        if (idx >= 0) selectedCraftIdx = idx
                    }
                )

                HorizontalDivider(color = rtColors.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Модификатор: ${ShipEngine.formatSigned(calc.totalModifier)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = calc.summaryLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (calc.targetNumber >= 30) rtColors.emerald else rtColors.crimson
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = rtColors.gold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, rtColors.gold.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Порог d100", style = MaterialTheme.typography.labelMedium, color = rtColors.gold)
                            Text(
                                text = "≤ ${calc.targetNumber}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                color = rtColors.gold
                            )
                        }
                    }
                }
            }
        }
    }
}
