package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CuratedTipsCatalog
import com.example.data.model.DailyTip
import com.example.data.model.PillarCategory
import com.example.data.model.TipUserState

private enum class TipsFilter(val labelAr: String, val category: PillarCategory? = null) {
    ALL("الكل"),
    SELF_DEV("التطوير الذاتي", PillarCategory.SELF_DEV),
    MENTAL("الصحة النفسية", PillarCategory.MENTAL),
    PHYSICAL("الصحة الجسدية", PillarCategory.PHYSICAL),
    STUDY("الدراسة", PillarCategory.STUDY),
    SAVED("المحفوظة")
}

@Composable
fun TipsScreen(
    tipStates: Map<String, TipUserState>,
    onToggleBookmark: (String, TipUserState?) -> Unit,
    onToggleCompleted: (String, TipUserState?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(TipsFilter.ALL) }

    val filteredTips = remember(selectedFilter, tipStates) {
        when (selectedFilter) {
            TipsFilter.ALL -> CuratedTipsCatalog.allTips
            TipsFilter.SAVED -> CuratedTipsCatalog.allTips.filter { tipStates[it.id]?.bookmarked == true }
            else -> CuratedTipsCatalog.allTips.filter { it.category == selectedFilter.category }
        }
    }

    val bannerDrawable = selectedFilter.category?.illustrationRes ?: R.drawable.img_physical_vitality
    val bannerTitle = when (selectedFilter) {
        TipsFilter.ALL -> "مكتبة النصائح اليومية الشاملة"
        TipsFilter.SAVED -> "نصائحك المحفوظة والمفضلة"
        else -> selectedFilter.category?.titleAr ?: ""
    }
    val bannerSubtitle = when (selectedFilter) {
        TipsFilter.ALL -> "24 نصيحة عملية لتطوير ذاتك وصحتك ودراستك"
        TipsFilter.SAVED -> "راجع النصائح التي حفظتها وطبّقها في يومك"
        else -> selectedFilter.category?.subtitleAr ?: ""
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = bannerDrawable),
                    contentDescription = bannerTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x550A0A0C), Color(0xEB0A0A0C))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = bannerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = bannerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        item {
            LazyRow(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TipsFilter.entries) { filter ->
                    val cat = filter.category
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.labelAr) },
                        colors = if (cat != null) {
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cat.softColor,
                                selectedLabelColor = cat.accentColor
                            )
                        } else {
                            FilterChipDefaults.filterChipColors()
                        },
                        modifier = Modifier.testTag("tips_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredTips.isEmpty()) {
            item {
                EmptySectionCard(
                    title = "لا توجد نصائح محفوظة حالياً",
                    subtitle = "اضغط على أيقونة الحفظ في أي نصيحة لإضافتها إلى قائمتك الخاصة."
                )
            }
        } else {
            items(filteredTips, key = { it.id }) { tip ->
                val state = tipStates[tip.id]
                TipLibraryCard(
                    tip = tip,
                    tipState = state,
                    onBookmark = { onToggleBookmark(tip.id, state) },
                    onComplete = { onToggleCompleted(tip.id, state) },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun TipLibraryCard(
    tip: DailyTip,
    tipState: TipUserState?,
    onBookmark: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val bookmarked = tipState?.bookmarked == true
    val completed = tipState?.completed == true

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = tip.category.softColor,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = tip.category.titleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = tip.category.accentColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${tip.durationMinutes} د",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBookmark,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bookmark_${tip.id}")
                    ) {
                        Icon(
                            imageVector = if (bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_bookmark_tip),
                            tint = if (bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = tip.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tip.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "خطوات التطبيق العملية:",
                        style = MaterialTheme.typography.labelLarge,
                        color = tip.category.accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    tip.actionSteps.forEachIndexed { idx, step ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(tip.category.softColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tip.category.accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        onClick = onComplete,
                        shape = RoundedCornerShape(50),
                        color = if (completed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("complete_${tip.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = stringResource(R.string.cd_complete_tip),
                                tint = if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (completed) "تم التطبيق" else "تم تطبيق النصيحة",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (completed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
