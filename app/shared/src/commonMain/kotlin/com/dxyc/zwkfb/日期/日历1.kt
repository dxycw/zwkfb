package com.dxyc.zwkfb.日期

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tyme.solar.SolarDay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** 日历显示模式：年 / 月 / 周 */
enum class CalendarViewMode(val label: String) {
    YEAR("年"),
    MONTH("月"),
    WEEK("周")
}

private val WeekDayLabelsFull =
    listOf("星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日")
private val WeekDayLabelsShort =
    listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

/** 按一周起始重新排序（sundayFirst = true 时把“日”排到最前） */
private fun <T> orderByWeekStart(list: List<T>, sundayFirst: Boolean): List<T> =
    if (sundayFirst) listOf(list.last()) + list.dropLast(1) else list

/** 计算某天所在周的第一天 */
private fun weekStartOf(date: LocalDate, sundayFirst: Boolean): LocalDate {
    val iso = date.dayOfWeek.isoDayNumber // 1=Mon ... 7=Sun
    val offset = if (sundayFirst) iso % 7 else iso - 1
    return date.plus(-offset, DateTimeUnit.DAY)
}

/** 周视图标题，如 “2024年3月4-10日” */
private fun weekTitle(start: LocalDate): String {
    val end = start.plus(6, DateTimeUnit.DAY)
    return when {
        start.year != end.year ->
            "${start.year}年${start.month.number}月${start.dayOfMonth}日 - " +
                    "${end.year}年${end.month.number}月${end.dayOfMonth}日"
        start.month == end.month ->
            "${start.year}年${start.month.number}月${start.dayOfMonth}-${end.dayOfMonth}日"
        else ->
            "${start.year}年${start.month.number}月${start.dayOfMonth}日-" +
                    "${end.month.number}月${end.dayOfMonth}日"
    }
}

private data class DayInfo(val text: String, val isFestival: Boolean)

/** 农历 / 节日文案：优先农历节日 → 公历节日 → 初一显示月份 → 否则农历日名 */
private fun dayInfoOf(date: LocalDate): DayInfo {
    val solarDay = SolarDay.fromYmd(date.year, date.month.number, date.dayOfMonth)
    val lunarDay = solarDay.getLunarDay()
    val lunarFestival = lunarDay.getFestival()?.getName()
    val solarFestival = solarDay.getFestival()?.getName()
    val text = lunarFestival
        ?: solarFestival
        ?: if (lunarDay.day == 1) "${lunarDay.month}月" else lunarDay.getName()
    return DayInfo(text, lunarFestival != null || solarFestival != null)
}

@Composable
fun SimpleMonthCalendar1(
    initialYearMonth: YearMonth = Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date.let { YearMonth(it.year, it.month) }
) {
    // 当前视图模式
    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    // 当前展示的年月（月视图 / 年视图共用）
    var yearMonth by remember { mutableStateOf(initialYearMonth) }
    // 是否显示年月选择器
    var showPicker by remember { mutableStateOf(false) }
    // 一周起始：false = 周一在前，true = 周日在前
    var sundayFirst by remember { mutableStateOf(false) }

    val today = remember {
        Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
    }
    var selectedDate by remember { mutableStateOf<LocalDate?>(today) }

    // 周视图锚点：代表当前展示的那一周中的某一天
    var weekAnchor by remember { mutableStateOf(today) }
    val weekStart = remember(weekAnchor, sundayFirst) {
        weekStartOf(weekAnchor, sundayFirst)
    }

    val title = when (viewMode) {
        CalendarViewMode.YEAR -> "${yearMonth.year}年"
        CalendarViewMode.MONTH -> "${yearMonth.year}年 ${yearMonth.month.number}月"
        CalendarViewMode.WEEK -> weekTitle(weekStart)
    }

    // 统一的“选择某天”逻辑
    val selectDate: (LocalDate) -> Unit = { date ->
        selectedDate = date
        weekAnchor = date
        yearMonth = YearMonth(date.year, date.month)
    }

    Column(modifier = Modifier.fillMaxWidth()) {

        // ===== 顶部：上一页 / 标题 / 下一页 =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                when (viewMode) {
                    CalendarViewMode.YEAR ->
                        yearMonth = YearMonth(yearMonth.year - 1, yearMonth.month)
                    CalendarViewMode.MONTH ->
                        yearMonth = yearMonth.minus(1, DateTimeUnit.MONTH)
                    CalendarViewMode.WEEK ->
                        weekAnchor = weekAnchor.plus(-7, DateTimeUnit.DAY)
                }
            }) {
                Text("‹", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { showPicker = true }) {
                Text(
                    text = title,
                    maxLines = 1,
                    style = if (viewMode == CalendarViewMode.WEEK)
                        MaterialTheme.typography.titleSmall
                    else MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                when (viewMode) {
                    CalendarViewMode.YEAR ->
                        yearMonth = YearMonth(yearMonth.year + 1, yearMonth.month)
                    CalendarViewMode.MONTH ->
                        yearMonth = yearMonth.plus(1, DateTimeUnit.MONTH)
                    CalendarViewMode.WEEK ->
                        weekAnchor = weekAnchor.plus(7, DateTimeUnit.DAY)
                }
            }) {
                Text("›", style = MaterialTheme.typography.titleLarge)
            }
        }

        // ===== 顶部：视图切换 / 一周起始 / 今日 =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ViewModeSelector(
                mode = viewMode,
                onModeChange = { newMode ->
                    // 从周视图切回月/年视图时，让年月跟随当前展示的周
                    if (viewMode == CalendarViewMode.WEEK &&
                        newMode != CalendarViewMode.WEEK
                    ) {
                        yearMonth = YearMonth(weekAnchor.year, weekAnchor.month)
                    }
                    viewMode = newMode
                }
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { sundayFirst = !sundayFirst }) {
                Text(
                    text = if (sundayFirst) "周日始" else "周一始",
                    style = MaterialTheme.typography.labelMedium
                )
            }
            TextButton(onClick = {
                yearMonth = YearMonth(today.year, today.month)
                selectedDate = today
                weekAnchor = today
            }) {
                Text("今日", style = MaterialTheme.typography.labelMedium)
            }
        }

        // ===== 主体：按模式切换 =====
        when (viewMode) {
            CalendarViewMode.MONTH -> MonthGrid(
                yearMonth = yearMonth,
                today = today,
                selectedDate = selectedDate,
                sundayFirst = sundayFirst,
                onSelect = selectDate
            )

            CalendarViewMode.WEEK -> WeekGrid(
                weekStart = weekStart,
                today = today,
                selectedDate = selectedDate,
                sundayFirst = sundayFirst,
                onSelect = selectDate
            )

            CalendarViewMode.YEAR -> YearGrid(
                year = yearMonth.year,
                today = today,
                selectedDate = selectedDate,
                sundayFirst = sundayFirst,
                onDayClick = { date ->
                    selectDate(date)
                    viewMode = CalendarViewMode.MONTH
                },
                onOpenMonth = { month ->
                    yearMonth = YearMonth(yearMonth.year, month)
                    viewMode = CalendarViewMode.MONTH
                }
            )
        }
    }

    // ===== 年月选择对话框 =====
    if (showPicker) {
        YearMonthPickerDialog(
            current = yearMonth,
            onDismiss = { showPicker = false },
            onConfirm = { picked ->
                yearMonth = picked
                if (viewMode == CalendarViewMode.WEEK) {
                    weekAnchor = LocalDate(picked.year, picked.month, 1)
                }
                showPicker = false
            }
        )
    }
}

// ======================================================================
// 视图切换控件
// ======================================================================

@Composable
private fun ViewModeSelector(
    mode: CalendarViewMode,
    onModeChange: (CalendarViewMode) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(2.dp)
    ) {
        CalendarViewMode.entries.forEach { m ->
            val selected = m == mode
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .clickable { onModeChange(m) }
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = m.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ======================================================================
// 月视图
// ======================================================================

@Composable
private fun MonthGrid(
    yearMonth: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    sundayFirst: Boolean,
    onSelect: (LocalDate) -> Unit
) {
    val firstDayOfMonth = LocalDate(yearMonth.year, yearMonth.month, 1)
    val daysInMonth = firstDayOfMonth.daysUntil(firstDayOfMonth.plus(1, DateTimeUnit.MONTH))
    val firstDayOfWeek = firstDayOfMonth.dayOfWeek.isoDayNumber
    val emptyCellsBefore = if (sundayFirst) firstDayOfWeek % 7 else firstDayOfWeek - 1

    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(8.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            WeekHeaderRow(sundayFirst)
        }

        items(emptyCellsBefore) {
            Spacer(modifier = Modifier)
        }

        items(daysInMonth) { index ->
            val date = LocalDate(yearMonth.year, yearMonth.month, index + 1)
            DayCell(
                date = date,
                isToday = date == today,
                isSelected = date == selectedDate,
                onClick = { onSelect(date) }
            )
        }
    }
}

@Composable
private fun WeekHeaderRow(sundayFirst: Boolean) {
    val labels = orderByWeekStart(WeekDayLabelsFull, sundayFirst)
    Row(modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, label ->
            val isWeekend = if (sundayFirst) index == 0 || index == 6 else index >= 5
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isWeekend) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val info = remember(date) { dayInfoOf(date) }
    Box(
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (isToday && !isSelected) 1.dp else 0.dp,
                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary
                else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.dayOfMonth.toString(),
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isToday -> MaterialTheme.colorScheme.primary
                    info.isFestival -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = info.text,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    info.isFestival -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

// ======================================================================
// 周视图
// ======================================================================

@Composable
private fun WeekGrid(
    weekStart: LocalDate,
    today: LocalDate,
    selectedDate: LocalDate?,
    sundayFirst: Boolean,
    onSelect: (LocalDate) -> Unit
) {
    val labels = orderByWeekStart(WeekDayLabelsShort, sundayFirst)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            repeat(7) { i ->
                val date = weekStart.plus(i, DateTimeUnit.DAY)
                WeekDayCell(
                    date = date,
                    label = labels[i],
                    isToday = date == today,
                    isSelected = date == selectedDate,
                    onClick = { onSelect(date) }
                )
            }
        }
    }
}

@Composable
private fun RowScope.WeekDayCell(
    date: LocalDate,
    label: String,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val info = remember(date) { dayInfoOf(date) }
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
            )
            .border(
                width = if (isToday && !isSelected) 1.dp else 0.dp,
                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary
                else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.primary
                info.isFestival -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = info.text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                info.isFestival -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

// ======================================================================
// 年视图（12 个迷你月历）
// ======================================================================

@Composable
private fun YearGrid(
    year: Int,
    today: LocalDate,
    selectedDate: LocalDate?,
    sundayFirst: Boolean,
    onDayClick: (LocalDate) -> Unit,
    onOpenMonth: (Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(8.dp)
    ) {
        items(12) { index ->
            val month = index + 1
            MiniMonth(
                year = year,
                month = month,
                today = today,
                selectedDate = selectedDate,
                sundayFirst = sundayFirst,
                onDayClick = onDayClick,
                onTitleClick = { onOpenMonth(month) }
            )
        }
    }
}

@Composable
private fun MiniMonth(
    year: Int,
    month: Int,
    today: LocalDate,
    selectedDate: LocalDate?,
    sundayFirst: Boolean,
    onDayClick: (LocalDate) -> Unit,
    onTitleClick: () -> Unit
) {
    val firstDay = LocalDate(year, month, 1)
    val days = firstDay.daysUntil(firstDay.plus(1, DateTimeUnit.MONTH))
    val firstDow = firstDay.dayOfWeek.isoDayNumber
    val emptyBefore = if (sundayFirst) firstDow % 7 else firstDow - 1
    val isCurrentMonth = today.year == year && today.month.number == month

    val cells = remember(year, month, sundayFirst) {
        buildList<LocalDate?> {
            repeat(emptyBefore) { add(null) }
            for (d in 1..days) add(LocalDate(year, month, d))
            while (size % 7 != 0) add(null)
        }
    }

    Column(
        modifier = Modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(vertical = 6.dp, horizontal = 4.dp)
    ) {
        Text(
            text = "${month}月",
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onTitleClick)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isCurrentMonth) FontWeight.Bold else FontWeight.Normal,
            color = if (isCurrentMonth) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(2.dp))
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    MiniDayCell(
                        date = date,
                        isToday = date == today,
                        isSelected = date != null && date == selectedDate,
                        onDayClick = onDayClick
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.MiniDayCell(
    date: LocalDate?,
    isToday: Boolean,
    isSelected: Boolean,
    onDayClick: (LocalDate) -> Unit
) {
    val d = date
    Box(
        modifier = Modifier
            .weight(1f)
            .height(17.dp)
            .padding(1.dp)
            .clip(CircleShape)
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    else -> Color.Transparent
                }
            )
            .then(
                if (d != null) Modifier.clickable { onDayClick(d) } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (d != null) {
            Text(
                text = d.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isToday -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

// ======================================================================
// 年月选择弹窗（保持原实现）
// ======================================================================

@Composable
private fun YearMonthPickerDialog(
    current: YearMonth,
    onDismiss: () -> Unit,
    onConfirm: (YearMonth) -> Unit
) {
    var pickedYear by remember { mutableIntStateOf(current.year) }
    var pickedMonth by remember { mutableIntStateOf(current.month.number) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择年月") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(onClick = { pickedYear-- }) { Text("‹") }
                    Text(
                        text = "$pickedYear 年",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    IconButton(onClick = { pickedYear++ }) { Text("›") }
                }
                Spacer(Modifier.height(12.dp))
                (1..12).chunked(4).forEach { rowMonths ->
                    Row(Modifier.fillMaxWidth()) {
                        rowMonths.forEach { m ->
                            MonthCell(
                                month = m,
                                selected = m == pickedMonth,
                                modifier = Modifier.weight(1f)
                            ) { pickedMonth = m }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(YearMonth(pickedYear, pickedMonth)) }) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun MonthCell(
    month: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.padding(4.dp)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${month}月",
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}