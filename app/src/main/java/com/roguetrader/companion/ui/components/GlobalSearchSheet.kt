package com.roguetrader.companion.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.ui.theme.LocalRtColors

data class GlobalSearchHit(
    val id: String,
    val sectionLabel: String,
    val tabIndex: Int,
    val titleRu: String,
    val titleEn: String,
    val source: String,
    val preview: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    compendium: CompendiumData,
    onNavigateToHit: (GlobalSearchHit) -> Unit,
    onDismiss: () -> Unit
) {
    val rtColors = LocalRtColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val results = remember(query, compendium) {
        if (query.trim().length < 2) {
            emptyList()
        } else {
            val hits = mutableListOf<GlobalSearchHit>()
            compendium.rules.forEach { r ->
                if (CompendiumRepository.matchesQuery(query, r.nameRu, r.nameEn, r.category, r.summary, r.body)) {
                    hits.add(GlobalSearchHit(r.id, "Правила", 0, r.nameRu, r.nameEn, r.source, r.summary))
                }
            }
            compendium.weaponQualities.forEach { wq ->
                if (CompendiumRepository.matchesQuery(query, wq.nameRu, wq.nameEn, wq.description)) {
                    hits.add(GlobalSearchHit(wq.id, "Качество оружия", 0, wq.nameRu, wq.nameEn, wq.source, wq.description))
                }
            }
            compendium.items.forEach { item ->
                if (CompendiumRepository.matchesQuery(query, item.nameRu, item.nameEn, item.category, item.subCategory, item.description, item.qualities.joinToString(" "))) {
                    hits.add(GlobalSearchHit(item.id, "Предметы • ${item.category}", 1, item.nameRu, item.nameEn, item.source, item.description))
                }
            }
            compendium.powers.forEach { p ->
                if (CompendiumRepository.matchesQuery(query, p.nameRu, p.nameEn, p.tradition, p.discipline, p.description)) {
                    hits.add(GlobalSearchHit(p.id, "Психосилы • ${p.discipline}", 2, p.nameRu, p.nameEn, p.source, p.description))
                }
            }
            compendium.actions.forEach { a ->
                if (CompendiumRepository.matchesQuery(query, a.nameRu, a.nameEn, a.mode, a.actionType, a.summary, a.effect)) {
                    hits.add(GlobalSearchHit(a.id, "Действия • ${a.mode}", 3, a.nameRu, a.nameEn, a.source, a.summary))
                }
            }
            compendium.hulls.forEach { h ->
                if (CompendiumRepository.matchesQuery(query, h.nameRu, h.nameEn, h.hullClass, h.description)) {
                    hits.add(GlobalSearchHit(h.id, "Корабль • Корпус", 4, h.nameRu, h.nameEn, h.source, h.description))
                }
            }
            compendium.components.forEach { c ->
                if (CompendiumRepository.matchesQuery(query, c.nameRu, c.nameEn, c.category, c.slotType, c.description)) {
                    hits.add(GlobalSearchHit(c.id, "Корабль • ${c.slotType}", 4, c.nameRu, c.nameEn, c.source, c.description))
                }
            }
            hits.take(60)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Глобальный поиск по справочнику",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            SearchInputBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Например: болтер, Bolter, Lidless Stare, Lunar..."
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (query.trim().length < 2) {
                Text(
                    text = "Введите минимум 2 символа — поиск работает одновременно на русском и английском по правилам, предметам, психосилам, действиям и корабельным модулям.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (results.isEmpty()) {
                EmptySearchPlaceholder()
            } else {
                Text(
                    text = "Найдено совпадений: ${results.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = rtColors.gold
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(results, key = { "${it.tabIndex}_${it.id}" }) { hit ->
                        ImperialCard(onClick = { onNavigateToHit(hit) }) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TagPill(text = hit.sectionLabel, accent = rtColors.gold)
                                    SourceBadge(sourceCode = hit.source)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${hit.titleRu} (${hit.titleEn})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = hit.preview,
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
    }
}
