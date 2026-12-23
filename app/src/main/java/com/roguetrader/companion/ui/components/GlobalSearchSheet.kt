package com.roguetrader.companion.ui.components

import androidx.annotation.DrawableRes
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
import com.roguetrader.companion.R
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
    val preview: String,
    @DrawableRes val artRes: Int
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
                    hits.add(GlobalSearchHit(r.id, "Правила", 0, r.nameRu, r.nameEn, r.source, r.summary, ArtRegistry.drawableForRule(r.category)))
                }
            }
            compendium.careers.forEach { c ->
                if (CompendiumRepository.matchesQuery(query, c.nameRu, c.nameEn, c.careerType, c.shipRole, c.specialAbility, c.description)) {
                    hits.add(GlobalSearchHit(c.id, "Классы • ${c.careerType}", 0, c.nameRu, c.nameEn, c.source, c.specialAbility, ArtRegistry.drawableFor(c.artKey)))
                }
            }
            compendium.weaponQualities.forEach { wq ->
                if (CompendiumRepository.matchesQuery(query, wq.nameRu, wq.nameEn, wq.description)) {
                    hits.add(GlobalSearchHit(wq.id, "Качество оружия", 0, wq.nameRu, wq.nameEn, wq.source, wq.description, R.drawable.art_upgrade_optic))
                }
            }
            compendium.items.forEach { item ->
                if (CompendiumRepository.matchesQuery(query, item.nameRu, item.nameEn, item.category, item.subCategory, item.description, item.qualities.joinToString(" "))) {
                    hits.add(GlobalSearchHit(item.id, "Предметы • ${item.category}", 1, item.nameRu, item.nameEn, item.source, item.description, ArtRegistry.drawableFor(item.artKey)))
                }
            }
            compendium.cybernetics.forEach { cyb ->
                if (CompendiumRepository.matchesQuery(query, cyb.nameRu, cyb.nameEn, cyb.category, cyb.description, cyb.surgeryDifficulty)) {
                    hits.add(GlobalSearchHit(cyb.id, "Кибернетика • ${cyb.category}", 1, cyb.nameRu, cyb.nameEn, cyb.source, cyb.description, ArtRegistry.drawableFor(cyb.artKey)))
                }
            }
            compendium.powers.forEach { p ->
                if (CompendiumRepository.matchesQuery(query, p.nameRu, p.nameEn, p.tradition, p.discipline, p.description)) {
                    hits.add(GlobalSearchHit(p.id, "Психосилы • ${p.discipline}", 2, p.nameRu, p.nameEn, p.source, p.description, ArtRegistry.drawableForPower(p.tradition, p.discipline)))
                }
            }
            compendium.actions.forEach { a ->
                if (CompendiumRepository.matchesQuery(query, a.nameRu, a.nameEn, a.mode, a.actionType, a.summary, a.effect)) {
                    hits.add(GlobalSearchHit(a.id, "Действия • ${a.mode}", 3, a.nameRu, a.nameEn, a.source, a.summary, ArtRegistry.drawableForAction(a.mode, a.actionType)))
                }
            }
            compendium.hulls.forEach { h ->
                if (CompendiumRepository.matchesQuery(query, h.nameRu, h.nameEn, h.hullClass, h.description)) {
                    hits.add(GlobalSearchHit(h.id, "Корабль • Корпус", 4, h.nameRu, h.nameEn, h.source, h.description, R.drawable.art_ship_void))
                }
            }
            compendium.components.forEach { c ->
                if (CompendiumRepository.matchesQuery(query, c.nameRu, c.nameEn, c.category, c.slotType, c.description)) {
                    hits.add(GlobalSearchHit(c.id, "Корабль • ${c.slotType}", 4, c.nameRu, c.nameEn, c.source, c.description, ArtRegistry.drawableForShipComponent(c.category, c.slotType)))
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
            Spacer(modifier = Modifier.height(10.dp))
            CompactSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Болтер, Навигатор, Мехадендрит, Lunar..."
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (query.trim().length < 2) {
                Text(
                    text = "Поиск по правилам, классам, предметам, кибернетике, психосилам, действиям и кораблям (RU / EN).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (results.isEmpty()) {
                EmptySearchPlaceholder()
            } else {
                Text(
                    text = "Найдено: ${results.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = rtColors.gold
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results, key = { "${it.tabIndex}_${it.id}" }) { hit ->
                        ImperialCard(onClick = { onNavigateToHit(hit) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                ArtworkTile(resId = hit.artRes, accent = rtColors.gold, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SourceBadge(sourceCode = hit.source, compact = true)
                                        TagPill(text = hit.sectionLabel, accent = rtColors.gold, modifier = Modifier.weight(1f, fill = false))
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${hit.titleRu} (${hit.titleEn})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
}
