package com.languesy.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

/**
 * Modern touch-scrollable drum/wheel time picker built with LazyColumn + snap fling behavior.
 * Supports 00-23 hours and 00-59 minutes with center glass highlight and subtle haptics.
 */
@Composable
fun WheelTimePicker(
    hour: Int,
    minute: Int,
    hourLabel: String,
    minuteLabel: String,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLanguesyColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = hourLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                WheelDrumColumn(
                    items = (0..23).toList(),
                    selectedValue = hour.coerceIn(0, 23),
                    onValueSelected = onHourChange,
                    modifier = Modifier.width(88.dp)
                )
            }

            Text(
                text = ":",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = colors.accentBrass,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp)
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = minuteLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                WheelDrumColumn(
                    items = (0..59).toList(),
                    selectedValue = minute.coerceIn(0, 59),
                    onValueSelected = onMinuteChange,
                    modifier = Modifier.width(88.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelDrumColumn(
    items: List<Int>,
    selectedValue: Int,
    onValueSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLanguesyColors.current
    val haptic = LocalHapticFeedback.current
    val itemHeight = 46.dp
    val visibleCount = 3
    val initialIndex = items.indexOf(selectedValue).coerceAtLeast(0)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index ?: initialIndex
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .collect { idx ->
                val value = items.getOrNull(idx)
                if (value != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueSelected(value)
                }
            }
    }

    Box(
        modifier = modifier
            .height(itemHeight * visibleCount)
            .background(
                color = colors.backgroundBottom.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = colors.glassBorder,
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        // Center selection highlight bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .padding(horizontal = 6.dp)
                .background(
                    color = colors.accentBrass.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(
                    width = 1.dp,
                    color = colors.accentBrass.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp)
                )
        )

        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                count = items.size,
                key = { items[it] }
            ) { index ->
                val value = items[index]
                val distance = abs(index - centerIndex)
                val isSelected = distance == 0
                val rowAlpha = when (distance) {
                    0 -> 1f
                    1 -> 0.52f
                    else -> 0.25f
                }
                val rowScale = when (distance) {
                    0 -> 1.12f
                    1 -> 0.94f
                    else -> 0.84f
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .alpha(rowAlpha)
                        .scale(rowScale),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format("%02d", value),
                        fontSize = if (isSelected) 24.sp else 19.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.accentBrass else colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Subtle top/bottom fade masks for depth
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(28.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(colors.backgroundBottom.copy(alpha = 0.65f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(28.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, colors.backgroundBottom.copy(alpha = 0.65f))
                    ),
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                )
        )
    }
}
