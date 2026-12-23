package com.roguetrader.companion.ui.screens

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
import com.roguetrader.companion.data.ItemEntry
import com.roguetrader.companion.data.ReferenceCalculators
import com.roguetrader.companion.data.ShipEngine
import com.roguetrader.companion.data.SourceBooks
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemsScreen(
    compendium: CompendiumData,
    bookmarks: Set<String>,
    onToggleBookmark: (String) -> Unit,
    externalSearchFocusId: String?,
    onConsumeExternalFocus: () -> Unit
) {
    val rtColors = LocalRtColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Все") }
    var selectedSource by remember { mutableStateOf(SourceBooks.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<ItemEntry?>(null) }

    LaunchedEffect(externalSearchFocusId) {
        if (externalSearchFocusId != null) {
            val found = compendium.items.firstOrNull { it.id == externalSearchFocusId }
            if (found != null) {
                selectedItem = found
            }
            onConsumeExternalFocus()
        }
    }

    val categories = remember(compendium) {
        listOf("Все") + compendium.items.map { it.category }.distinct()
    }

    val filteredItems = remember(compendium, query, selectedCategory, selectedSource, favoritesOnly, bookmarks) {
        compendium.items.filter { item ->
            (selectedCategory == "Все" || item.category == selectedCategory) &&
                (selectedSource == SourceBooks.ALL || item.source == selectedSource) &&
                (!favoritesOnly || item.id in bookmarks) &&
                CompendiumRepository.matchesQuery(
                    query,
                    item.nameRu,
                    item.nameEn,
                    item.category,
                    item.subCategory,
                    item.availability,
                    item.description,
                    item.qualities.joinToString(" ")
                )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        SearchInputBar(
            query = query,
            onQueryChange = { query = it },
            placeholder = "Болтер, Bolter, Power Armour, Guncutter..."
        )
        Spacer(modifier = Modifier.height(8.dp))
        FilterChipRow(
            options = categories,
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

        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredItems.isEmpty()) {
                item { EmptySearchPlaceholder() }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    ImperialCard(onClick = { selectedItem = item }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TagPill(text = "${item.category} • ${item.subCategory}", accent = rtColors.gold)
                                Spacer(modifier = Modifier.weight(1f))
                                SourceBadge(sourceCode = item.source)
                                BookmarkIconButton(
                                    isBookmarked = item.id in bookmarks,
                                    onToggle = { onToggleBookmark(item.id) }
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.nameRu,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${item.nameEn} • ${item.availability} (${ShipEngine.formatSigned(item.availabilityMod)}) • ${item.weight}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.stats.take(4).forEach { st ->
                                    StatBadge(label = st.label, value = st.value)
                                }
                            }
                            if (item.qualities.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Качества: ${item.qualities.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = rtColors.voidBlue,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        ItemDetailSheet(
            item = item,
            isBookmarked = item.id in bookmarks,
            onToggleBookmark = { onToggleBookmark(item.id) },
            onDismiss = { selectedItem = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ItemDetailSheet(
    item: ItemEntry,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onDismiss: () -> Unit
) {
    val rtColors = LocalRtColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var profitFactor by remember(item.id) { mutableIntStateOf(40) }
    var selectedScaleIdx by remember(item.id) { mutableIntStateOf(0) }
    var selectedCraftIdx by remember(item.id) { mutableIntStateOf(1) }

    val scaleOpt = ReferenceCalculators.scaleOptions[selectedScaleIdx]
    val craftOpt = ReferenceCalculators.craftsmanshipOptions[selectedCraftIdx]
    val calc = ReferenceCalculators.calculateAcquisition(
        profitFactor = profitFactor,
        availabilityMod = item.availabilityMod,
        scaleMod = scaleOpt.modifier,
        craftsmanshipMod = craftOpt.modifier
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TagPill(text = "${item.category} • ${item.subCategory}", accent = rtColors.gold)
                Spacer(modifier = Modifier.weight(1f))
                SourceBadge(sourceCode = item.source)
                BookmarkIconButton(isBookmarked = isBookmarked, onToggle = onToggleBookmark)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.nameRu,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${item.nameEn} • Вес: ${item.weight}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item.stats.forEach { st ->
                    StatBadge(label = st.label, value = st.value)
                }
                StatBadge(
                    label = "Доступность",
                    value = "${item.availability} (${ShipEngine.formatSigned(item.availabilityMod)})",
                    valueColor = rtColors.gold
                )
            }

            if (item.qualities.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Особые качества",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.qualities.forEach { q ->
                        TagPill(text = q, accent = rtColors.voidBlue)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = rtColors.cardBorder)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Справочный калькулятор приобретения (Profit Factor)",
                style = MaterialTheme.typography.titleMedium,
                color = rtColors.gold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = rtColors.subtleSurface,
                border = BorderStroke(1.dp, rtColors.cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Фактор Прибыли (PF)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$profitFactor",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = rtColors.gold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = { profitFactor = (profitFactor - 5).coerceAtLeast(1) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("−5") }
                            FilledTonalButton(
                                onClick = { profitFactor = (profitFactor - 1).coerceAtLeast(1) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("−1") }
                            FilledTonalButton(
                                onClick = { profitFactor = (profitFactor + 1).coerceAtMost(150) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("+1") }
                            FilledTonalButton(
                                onClick = { profitFactor = (profitFactor + 5).coerceAtMost(150) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("+5") }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Количество (Scale)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FilterChipRow(
                        options = ReferenceCalculators.scaleOptions.map { it.label },
                        selected = scaleOpt.label,
                        onSelect = { label ->
                            val idx = ReferenceCalculators.scaleOptions.indexOfFirst { it.label == label }
                            if (idx >= 0) selectedScaleIdx = idx
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Качество (Craftsmanship)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FilterChipRow(
                        options = ReferenceCalculators.craftsmanshipOptions.map { it.label },
                        selected = craftOpt.label,
                        onSelect = { label ->
                            val idx = ReferenceCalculators.craftsmanshipOptions.indexOfFirst { it.label == label }
                            if (idx >= 0) selectedCraftIdx = idx
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = rtColors.cardBorder)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Суммарный мод.: ${ShipEngine.formatSigned(calc.totalModifier)}",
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
                            shape = RoundedCornerShape(12.dp),
                            color = rtColors.gold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, rtColors.gold.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Порог d100",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = rtColors.gold
                                )
                                Text(
                                    text = "≤ ${calc.targetNumber}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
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
