package com.dxyc.zwkfb.日期

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.*
import kotlin.math.abs

/**
 * 通用滚轮选择器
 * @param items 选项列表
 * @param selectedIndex 当前选中索引
 * @param onSelected 选中回调
 * @param modifier 修饰符
 * @param itemHeight 每一项高度
 * @param visibleItemsCount 可视区域显示几项（建议奇数）
 */
@Composable
fun WheelPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 44.dp,
    visibleItemsCount: Int = 5,
) {
    val halfVisible = visibleItemsCount / 2
    // 防止越界
    val safeIndex = remember(items, selectedIndex) {
        if (items.isEmpty()) 0 else selectedIndex.coerceIn(0, items.lastIndex)
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    // 计算当前滚动到中心的是哪一项
    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = layoutInfo.viewportStartOffset + layoutInfo.viewportSize.height / 2
            layoutInfo.visibleItemsInfo.minByOrNull {
                abs((it.offset + it.size / 2) - viewportCenter)
            }?.index ?: safeIndex
        }
    }

    // 中心项变化时通知外部
    LaunchedEffect(centerIndex) {
        if (centerIndex in items.indices) {
            onSelected(centerIndex)
        }
    }

    // 外部传入的 selectedIndex 变化时，自动滚动到对应位置
    LaunchedEffect(safeIndex) {
        if (safeIndex != centerIndex && safeIndex in items.indices) {
            listState.animateScrollToItem(safeIndex)
        }
    }

    Box(modifier = modifier.height(itemHeight * visibleItemsCount)) {
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(vertical = itemHeight * halfVisible),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(items) { index, item ->
                val distance = abs(index - centerIndex)
                // 距离中心越远，透明度和缩放越小，营造 3D 滚轮感
                val alpha = (1f - distance / (halfVisible + 1f)).coerceIn(0.3f, 1f)
                val scale = (1f - distance / (halfVisible + 1f) * 0.2f).coerceIn(0.8f, 1f)

                Box(
                    modifier = Modifier
                        .height(itemHeight)
                        .fillMaxWidth()
                        .alpha(alpha)
                        .scale(scale),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item,
                        style = if (index == centerIndex)
                            MaterialTheme.typography.titleMedium
                        else
                            MaterialTheme.typography.bodyMedium,
                        color = if (index == centerIndex)
                            MaterialTheme.colorScheme.primary
                        else
                            LocalContentColor.current.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 中间选中区域的上下分隔线
        val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .offset(y = itemHeight * halfVisible)
                .background(lineColor)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .offset(y = itemHeight * (halfVisible + 1))
                .background(lineColor)
                .align(Alignment.TopCenter)
        )

        // 顶部渐变遮罩（淡出效果）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight * halfVisible)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            Color.Transparent
                        )
                    )
                )
        )
        // 底部渐变遮罩
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight * halfVisible)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )
    }
}

/**
 * 辅助方法：获取某年某月有多少天
 */
private fun getDaysInMonth(year: Int, month: Int): Int {
    // 利用下个月的第一天减去一天，即可得到当前月的最后一天（天数）
    val nextMonth = if (month == 12) 1 else month + 1
    val nextYear = if (month == 12) year + 1 else year
    return LocalDate(nextYear, nextMonth, 1).minus(1, DateTimeUnit.DAY).dayOfMonth
}

/**
 * 日期滚轮选择器（年月日）
 * @param modifier 修饰符
 * @param startDate 初始日期
 * @param onDateSelected 日期选中回调
 * @param yearRange 年份范围
 */
@Composable
private fun DateWheelPicker(
    modifier: Modifier = Modifier,
    // 使用 kotlin.time 获取当前日期
    startDate: LocalDate = kotlin.time.Clock.System.todayIn(TimeZone.currentSystemDefault()),
    onDateSelected: (LocalDate) -> Unit,
    yearRange: IntRange = 1900..2100,
) {
    var selectedDate by remember { mutableStateOf(startDate) }

    val years = remember(yearRange) { yearRange.map { "${it}年" } }
    val months = remember { (1..12).map { "${it}月" } }

    // 动态计算当月天数
    val daysInMonth = remember(selectedDate.year, selectedDate.monthNumber) {
        getDaysInMonth(selectedDate.year, selectedDate.monthNumber)
    }
    val days = remember(daysInMonth) { (1..daysInMonth).map { "${it}日" } }

    val yearIndex = selectedDate.year - yearRange.first
    val monthIndex = selectedDate.monthNumber - 1
    val dayIndex = (selectedDate.dayOfMonth - 1).coerceIn(0, days.lastIndex.coerceAtLeast(0))

    // 当月份变化导致日期越界时（如 1月31日 切到 2月），自动修正日期
    LaunchedEffect(daysInMonth) {
        if (selectedDate.dayOfMonth > daysInMonth) {
            val adjusted = LocalDate(selectedDate.year, selectedDate.monthNumber, daysInMonth)
            selectedDate = adjusted
            onDateSelected(adjusted)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // 年
        WheelPicker(
            items = years,
            selectedIndex = yearIndex,
            onSelected = {
                val newYear = yearRange.first + it
                // 切换年份时，防止日期越界（比如闰年切平年）
                val maxDays = getDaysInMonth(newYear, selectedDate.monthNumber)
                val newDate = LocalDate(newYear, selectedDate.monthNumber, selectedDate.dayOfMonth.coerceAtMost(maxDays))
                selectedDate = newDate
                onDateSelected(newDate)
            },
            modifier = Modifier.weight(1f)
        )
        // 月
        WheelPicker(
            items = months,
            selectedIndex = monthIndex,
            onSelected = {
                val newMonth = it + 1
                // 切换月份时，防止日期越界（如 1月31日 -> 2月）
                val maxDays = getDaysInMonth(selectedDate.year, newMonth)
                val newDate = LocalDate(selectedDate.year, newMonth, selectedDate.dayOfMonth.coerceAtMost(maxDays))
                selectedDate = newDate
                onDateSelected(newDate)
            },
            modifier = Modifier.weight(1f)
        )
        // 日
        WheelPicker(
            items = days,
            selectedIndex = dayIndex,
            onSelected = {
                val newDate = LocalDate(selectedDate.year, selectedDate.monthNumber, it + 1)
                selectedDate = newDate
                onDateSelected(newDate)
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Preview
@Composable
fun DateWheelPickerPreview() {
    MaterialTheme {
        Surface {
            // 使用 kotlin.time 获取当前时间
            var date by remember { mutableStateOf(kotlin.time.Clock.System.todayIn(TimeZone.currentSystemDefault())) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DateWheelPicker(
                    onDateSelected = { date = it }
                )
                // 手动格式化字符串，替代 DateTimeFormatter
                val formattedDate = "${date.year}年${date.monthNumber.toString().padStart(2, '0')}月${date.dayOfMonth.toString().padStart(2, '0')}日"
                Text(
                    text = "选中: $formattedDate",
                    modifier = Modifier.padding(5.dp),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}