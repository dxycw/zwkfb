package com.dxyc.zwkfb

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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

@Composable
fun SimpleMonthCalendar(
    initialYearMonth: YearMonth = Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date.let { YearMonth(it.year, it.month) }
) {
    // 当前展示的年月（内部状态）
    var yearMonth by remember { mutableStateOf(initialYearMonth) }
    // 是否显示年月选择器
    var showPicker by remember { mutableStateOf(false) }
    // 一周起始：false = 周一在前，true = 周日在前（"日"排在前面）
    var sundayFirst by remember { mutableStateOf(false) }

    val today = remember {
        Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
    }
    var selectedDate by remember { mutableStateOf<LocalDate?>(today) }

    val firstDayOfMonth = LocalDate(yearMonth.year, yearMonth.month, 1)
    val daysInMonth = firstDayOfMonth.daysUntil(firstDayOfMonth.plus(1, DateTimeUnit.MONTH))
    val firstDayOfWeek = firstDayOfMonth.dayOfWeek.isoDayNumber // 1=Mon, 7=Sun
    // 周一在前：周一空 0 格 … 周日空 6 格
    // 周日在前：周日空 0 格，周一空 1 格 …
    val emptyCellsBefore = if (sundayFirst) firstDayOfWeek % 7 else firstDayOfWeek - 1

    val monFirstLabels =
        listOf("星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日")
    val weekDayLabels =
        if (sundayFirst) listOf(monFirstLabels.last()) + monFirstLabels.dropLast(1)
        else monFirstLabels

    Column(modifier = Modifier.fillMaxWidth()) {

        // ===== 顶部月份切换栏 =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { yearMonth = yearMonth.minus(1, DateTimeUnit.MONTH) }) {
                Text("‹", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { showPicker = true }) {
                Text(
                    text = "${yearMonth.year}年 ${yearMonth.month.number}月",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.weight(1f))

            // 一周起始切换按钮：周一在前 / 周日在前
            TextButton(onClick = { sundayFirst = !sundayFirst }) {
                Text(
                    text = if (sundayFirst) "周日始" else "周一始",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            // 回到今天按钮
            TextButton(
                onClick = {
                    yearMonth = YearMonth(today.year, today.month)
                    selectedDate = today
                }
            ) {
                Text("今日", style = MaterialTheme.typography.labelMedium)
            }

            IconButton(onClick = { yearMonth = yearMonth.plus(1, DateTimeUnit.MONTH) }) {
                Text("›", style = MaterialTheme.typography.titleLarge)
            }
        }

        // ===== 日历网格 =====
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(8.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekDayLabels.forEachIndexed { index, label ->
                        // 周末高亮：随一周起始一起变化
                        val isWeekend =
                            if (sundayFirst) index == 0 || index == 6 else index >= 5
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

            items(emptyCellsBefore) {
                Spacer(
                    modifier = Modifier
                )
            }

            items(daysInMonth) { index ->
                val dayNumber = index + 1
                val date = LocalDate(yearMonth.year, yearMonth.month, dayNumber)
                val isSelected = date == selectedDate
                val isToday = date == today

                // 1. 将 kotlinx LocalDate 转为 tyme4kt 的 SolarDay
                val solarDay = remember(date) {
                    SolarDay.fromYmd(date.year, date.month.number, date.dayOfMonth)
                }

                // 2. 获取农历日对象
                val lunarDay = remember(solarDay) { solarDay.getLunarDay() }
                // 3. 优先取节日（农历节日 + 公历节日），取不到则显示农历
                val festivalOrLunarText = remember(lunarDay) {
                    lunarDay.getFestival()?.getName()
                        ?: solarDay.getFestival()?.getName()
                        ?: if (lunarDay.day == 1) "${lunarDay.month}月" else lunarDay.getName()
                }
                val isFestival = lunarDay.getFestival() != null || solarDay.getFestival() != null
                Box(
                    modifier = Modifier
//                        .aspectRatio(1f)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(8.dp)) // CircleShape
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
                            shape = RoundedCornerShape(8.dp) // CircleShape
                        )
                        .clickable { selectedDate = date },
                    contentAlignment = Alignment.Center
                ) {
                    // 改为 Column，上方公历日，下方农历/节日
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = dayNumber.toString(),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isToday -> MaterialTheme.colorScheme.primary
                                isFestival -> MaterialTheme.colorScheme.error // 节日用红色
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = if (isSelected || isToday) FontWeight.Bold
                            else FontWeight.Normal
                        )
                        Text(
                            text = festivalOrLunarText,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                isFestival -> MaterialTheme.colorScheme.error // 节日用红色
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // ===== 年月选择对话框 =====
        if (showPicker) {
            YearMonthPickerDialog(
                current = yearMonth,
                onDismiss = { showPicker = false },
                onConfirm = { picked ->
                    yearMonth = picked
                    showPicker = false
                }
            )
        }

    }
}

/** 年月选择弹窗：年份可 ±1 切换，月份 4 列网格 */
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
                // 年份行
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
                // 月份网格（每行 4 个）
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