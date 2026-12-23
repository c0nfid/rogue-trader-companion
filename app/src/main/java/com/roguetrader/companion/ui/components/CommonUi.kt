package com.roguetrader.companion.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roguetrader.companion.data.SourceBooks
import com.roguetrader.companion.data.StatPair
import com.roguetrader.companion.ui.theme.LocalRtColors

@Composable
fun ArtworkTile(
    @DrawableRes resId: Int,
    accent: Color,
    size: Dp = 50.dp,
    modifier: Modifier = Modifier
) {
    val rtColors = LocalRtColors.current
    val isRaster = ArtRegistry.isRasterIllustration(resId)
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(12.dp),
        color = rtColors.subtleSurface,
        border = BorderStroke(
            width = if (isRaster) 1.2.dp else 1.dp,
            color = if (isRaster) rtColors.gold.copy(alpha = 0.6f) else accent.copy(alpha = 0.35f)
        )
    ) {
        if (isRaster) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun CompactSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rtColors = LocalRtColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp),
        shape = RoundedCornerShape(12.dp),
        color = rtColors.subtleSurface,
        border = BorderStroke(1.dp, rtColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(180),
                    label = "seg_bg_$idx"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "seg_txt_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(9.dp))
                        .background(bgColor)
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.sp
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CompactSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    favoritesOnly: Boolean? = null,
    onToggleFavorites: (() -> Unit)? = null,
    showFilterToggle: Boolean = false,
    filterActive: Boolean = false,
    filterExpanded: Boolean = false,
    onToggleFilterPanel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val rtColors = LocalRtColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (query.isNotEmpty()) rtColors.gold.copy(alpha = 0.7f) else rtColors.cardBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Поиск",
                    tint = rtColors.gold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(rtColors.gold),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Очистить",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (favoritesOnly != null && onToggleFavorites != null) {
            val favBg by animateColorAsState(
                targetValue = if (favoritesOnly) rtColors.gold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                animationSpec = tween(160),
                label = "fav_bg"
            )
            Surface(
                modifier = Modifier.size(40.dp),
                onClick = onToggleFavorites,
                shape = RoundedCornerShape(12.dp),
                color = favBg,
                border = BorderStroke(1.dp, if (favoritesOnly) rtColors.gold else rtColors.cardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (favoritesOnly) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Только избранное",
                        tint = if (favoritesOnly) rtColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (showFilterToggle && onToggleFilterPanel != null) {
            val fltBg by animateColorAsState(
                targetValue = if (filterExpanded || filterActive) rtColors.gold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                animationSpec = tween(160),
                label = "flt_bg"
            )
            Surface(
                modifier = Modifier.size(40.dp),
                onClick = onToggleFilterPanel,
                shape = RoundedCornerShape(12.dp),
                color = fltBg,
                border = BorderStroke(
                    1.dp,
                    if (filterExpanded || filterActive) rtColors.gold else rtColors.cardBorder
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = "Фильтр по книгам",
                        tint = if (filterExpanded || filterActive) rtColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    if (filterActive) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(rtColors.crimson)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactChipRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    labelTransform: (String) -> String = { it },
    modifier: Modifier = Modifier
) {
    val rtColors = LocalRtColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { opt ->
            val isSelected = opt == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                animationSpec = tween(160),
                label = "chip_bg_$opt"
            )
            val txt by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(160),
                label = "chip_txt_$opt"
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) rtColors.gold.copy(alpha = 0.65f) else rtColors.cardBorder,
                animationSpec = tween(160),
                label = "chip_brd_$opt"
            )
            Surface(
                onClick = { onSelect(opt) },
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = BorderStroke(1.dp, border)
            ) {
                Text(
                    text = labelTransform(opt),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun CollapsibleSourceFilter(
    visible: Boolean,
    selectedSource: String,
    onSelectSource: (String) -> Unit,
    availableSources: List<String> = SourceBooks.codes
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)) + expandVertically(tween(180)),
        exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
    ) {
        Column(modifier = Modifier.padding(top = 6.dp)) {
            CompactChipRow(
                options = listOf(SourceBooks.ALL) + availableSources,
                selected = selectedSource,
                onSelect = onSelectSource,
                labelTransform = { code ->
                    if (code == SourceBooks.ALL) "Все книги" else SourceBooks.shortLabel(code)
                }
            )
        }
    }
}

@Composable
fun SourceBadge(
    sourceCode: String,
    compact: Boolean = true,
    modifier: Modifier = Modifier
) {
    val rtColors = LocalRtColors.current
    val tint = when (sourceCode) {
        "CRB" -> rtColors.gold
        "ItS" -> rtColors.voidBlue
        "BFK" -> rtColors.crimson
        "NP" -> rtColors.warpViolet
        "HA" -> Color(0xFFD97736)
        "FC" -> rtColors.emerald
        "SoI" -> Color(0xFF3FA6A6)
        "SR" -> Color(0xFFA855F7)
        else -> MaterialTheme.colorScheme.secondary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.38f))
    ) {
        Text(
            text = if (compact) SourceBooks.compactCode(sourceCode) else SourceBooks.shortLabel(sourceCode),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun TagPill(
    text: String,
    accent: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.13f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StatBadge(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val rtColors = LocalRtColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = rtColors.subtleSurface,
        border = BorderStroke(1.dp, rtColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                ),
                color = valueColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AlignedStatGrid(
    stats: List<StatPair>,
    columns: Int = 2,
    modifier: Modifier = Modifier
) {
    if (stats.isEmpty()) return
    val rows = stats.chunked(columns)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { st ->
                    StatBadge(
                        label = st.label,
                        value = st.value,
                        modifier = Modifier.weight(1f)
                    )
                }
                val emptySlots = columns - rowItems.size
                repeat(emptySlots) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun AlignedEntityHeader(
    @DrawableRes artRes: Int,
    accent: Color,
    titleRu: String,
    titleEn: String,
    categoryTag: String,
    sourceCode: String,
    extraMeta: String? = null,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    isExpanded: Boolean? = null
) {
    val rtColors = LocalRtColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        ArtworkTile(resId = artRes, accent = accent, size = 48.dp)

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleRu,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = titleEn,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SourceBadge(sourceCode = sourceCode, compact = true)
                TagPill(text = categoryTag, accent = accent, modifier = Modifier.weight(1f, fill = false))
                if (extraMeta != null) {
                    TagPill(text = extraMeta, accent = rtColors.gold)
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleBookmark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (isBookmarked) "Убрать из избранного" else "В избранное",
                    tint = if (isBookmarked) rtColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            if (isExpanded != null) {
                val rotation by animateFloatAsState(
                    targetValue = if (isExpanded) 180f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "chev_rot"
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation)
                )
            }
        }
    }
}

@Composable
fun ImperialCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    accentBorder: Color? = null,
    content: @Composable () -> Unit
) {
    val rtColors = LocalRtColors.current
    val borderColor = accentBorder ?: rtColors.cardBorder
    val animatedMod = modifier
        .fillMaxWidth()
        .animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )

    if (onClick != null) {
        Surface(
            modifier = animatedMod,
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp
        ) {
            content()
        }
    } else {
        Surface(
            modifier = animatedMod,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp
        ) {
            content()
        }
    }
}

@Composable
fun EmptySearchPlaceholder(
    message: String = "Ничего не найдено. Попробуйте другой запрос (на русском или английском) или сбросьте фильтры."
) {
    val rtColors = LocalRtColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
            .background(rtColors.subtleSurface, RoundedCornerShape(16.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = rtColors.gold,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
