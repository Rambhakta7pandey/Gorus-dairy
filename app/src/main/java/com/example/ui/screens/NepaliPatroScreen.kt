package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.AppLanguage
import com.example.model.PatroCustomEvent
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.BsDate
import com.example.util.DairyFormat
import com.example.util.NepaliPatro
import com.example.util.PatroDayCell
import com.example.util.PatroEventCategory
import com.example.util.VoiceMicButton
import com.example.viewmodel.DairyAppState
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun NepaliPatroScreen(
    state: DairyAppState,
    onSavePatroEvent: (PatroCustomEvent) -> Unit,
    onDeletePatroEvent: (String) -> Unit
) {
    val strings = LocalStrings.current
    val isNe = state.language == AppLanguage.NEPALI
    val todayBs = remember { NepaliPatro.todayBs() }

    var viewYear by remember { mutableIntStateOf(todayBs.year.coerceIn(NepaliPatro.MIN_BS_YEAR, NepaliPatro.MAX_BS_YEAR)) }
    var viewMonth by remember { mutableIntStateOf(todayBs.month) }
    var selectedDay by remember { mutableIntStateOf(todayBs.day) }
    var liveTime by remember { mutableStateOf(NepaliPatro.formattedLiveTime()) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var showConverterDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            liveTime = NepaliPatro.formattedLiveTime()
            delay(1000L)
        }
    }

    val monthCells = remember(viewYear, viewMonth) {
        NepaliPatro.buildMonthGrid(viewYear, viewMonth)
    }
    val selectedCell = monthCells.getOrElse((selectedDay - 1).coerceIn(0, monthCells.lastIndex)) {
        monthCells.first()
    }
    val leadingEmptySlots = remember(monthCells) {
        ((monthCells.firstOrNull()?.dayOfWeek ?: Calendar.SUNDAY) - Calendar.SUNDAY).coerceIn(0, 6)
    }
    val customEventsByDay = remember(state.patroEvents, viewYear, viewMonth) {
        state.patroEvents
            .filter { it.bsYear == viewYear && it.bsMonth == viewMonth }
            .groupBy { it.bsDay }
    }
    val selectedCustomEvents = customEventsByDay[selectedCell.bsDate.day].orEmpty()
    val selectedAdDeliveries = remember(state.deliveries, selectedCell.adDateStr) {
        state.deliveries.filter { it.deliveryDate == selectedCell.adDateStr }
    }
    val monthHighlights = remember(viewYear, viewMonth) {
        NepaliPatro.monthHighlights(viewYear, viewMonth)
    }

    val shiftMonth: (Int) -> Unit = { delta ->
        var nextY = viewYear
        var nextM = viewMonth + delta
        if (nextM < 1) {
            nextM = 12
            nextY = (viewYear - 1).coerceAtLeast(NepaliPatro.MIN_BS_YEAR)
        } else if (nextM > 12) {
            nextM = 1
            nextY = (viewYear + 1).coerceAtMost(NepaliPatro.MAX_BS_YEAR)
        }
        viewYear = nextY
        viewMonth = nextM
        selectedDay = selectedDay.coerceAtMost(NepaliPatro.daysInBsMonth(nextY, nextM))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Nepal Time & Today Header Banner
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = todayBs.format(isNe),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "${strings.patroAdLabel}: ${NepaliPatro.bsToAdDateString(todayBs)} • ${NepaliPatro.tithiForAd(NepaliPatro.nepalCalendarNow(), isNe)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = strings.patroLiveTime,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = liveTime,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("patro_live_time")
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .clickable {
                                    viewYear = todayBs.year
                                    viewMonth = todayBs.month
                                    selectedDay = todayBs.day
                                }
                                .testTag("patro_today_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Today, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(strings.patroTodayBtn, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .clickable { showConverterDialog = true }
                                .testTag("patro_converter_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(strings.patroConverterBtn, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Month Navigator & Dual BS/AD Calendar Grid
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { shiftMonth(-1) }, modifier = Modifier.testTag("patro_prev_month")) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous")
                        }
                        val bsTitle = if (isNe) {
                            "${NepaliPatro.monthName(viewMonth, true)} ${NepaliPatro.toDevanagariDigits(viewYear.toString())}"
                        } else {
                            "${NepaliPatro.monthName(viewMonth, false)} $viewYear"
                        }
                        val firstAd = monthCells.firstOrNull()?.adMonthShort.orEmpty()
                        val lastAd = monthCells.lastOrNull()?.adMonthShort.orEmpty()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(bsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (firstAd == lastAd) firstAd else "$firstAd / $lastAd",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { shiftMonth(1) }, modifier = Modifier.testTag("patro_next_month")) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next")
                        }
                    }

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        NepaliPatro.weekdayLabelsShort(isNe).forEachIndexed { idx, wd ->
                            Text(
                                text = wd,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = if (idx == 6) ExpenseRose else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Calendar grid rows
                    val totalSlots = leadingEmptySlots + monthCells.size
                    val rowCount = (totalSlots + 6) / 7
                    for (r in 0 until rowCount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (c in 0..6) {
                                val slot = r * 7 + c - leadingEmptySlots
                                if (slot in monthCells.indices) {
                                    val cell = monthCells[slot]
                                    val hasCustom = !customEventsByDay[cell.bsDate.day].isNullOrEmpty()
                                    PatroCellBox(
                                        cell = cell,
                                        isNe = isNe,
                                        isSelected = cell.bsDate.day == selectedDay,
                                        hasCustomEvent = hasCustom,
                                        onClick = { selectedDay = cell.bsDate.day },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(0.95f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Inspector
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedCell.bsDate.format(isNe),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${selectedCell.adDateStr} • ${NepaliPatro.weekdayFull(selectedCell.dayOfWeek, isNe)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${strings.patroTithiLabel}: ${if (isNe) selectedCell.tithiLabelNe else selectedCell.tithiLabelEn}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddEventDialog = true },
                            modifier = Modifier.testTag("patro_add_event_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.patroAddEvent, maxLines = 1)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (selectedCell.events.isEmpty() && selectedCustomEvents.isEmpty()) {
                        Text(
                            text = strings.patroNoEvents,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        selectedCell.events.forEach { ev ->
                            val badgeColor = when {
                                ev.isPublicHoliday -> ExpenseRose
                                ev.category == PatroEventCategory.DAIRY_CULTURAL -> IncomeEmerald
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor)
                                )
                                Text(
                                    text = if (isNe) ev.titleNe else ev.titleEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (ev.isPublicHoliday) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (ev.isPublicHoliday) ExpenseRose else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        selectedCustomEvents.forEach { cev ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Column {
                                        Text(cev.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        if (cev.notes.isNotBlank()) {
                                            Text(cev.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                IconButton(onClick = { onDeletePatroEvent(cev.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = ExpenseRose)
                                }
                            }
                        }
                    }

                    if (selectedAdDeliveries.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${selectedAdDeliveries.size} ${strings.deliveriesCompleted} • ${
                                        DairyFormat.formatLitres(selectedAdDeliveries.sumOf { it.quantityLitres }, strings.litresShort)
                                    }",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Month Festivals & Dairy Holidays List
        if (monthHighlights.isNotEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.patroEventsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        monthHighlights.forEach { (bs, info) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedDay = bs.day }
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (info.isPublicHoliday) ExpenseRose.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = if (isNe) NepaliPatro.toDevanagariDigits(bs.day.toString()) else bs.day.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (info.isPublicHoliday) ExpenseRose else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = if (isNe) info.titleNe else info.titleEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (info.isPublicHoliday) ExpenseRose else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEventDialog) {
        AddPatroEventDialog(
            bsDate = selectedCell.bsDate,
            adDate = selectedCell.adDateStr,
            language = state.language,
            onDismiss = { showAddEventDialog = false },
            onSave = { ev ->
                onSavePatroEvent(ev)
                showAddEventDialog = false
            }
        )
    }

    if (showConverterDialog) {
        BsAdConverterDialog(
            initialBs = selectedCell.bsDate,
            isNe = isNe,
            onJumpToDate = { bs ->
                viewYear = bs.year.coerceIn(NepaliPatro.MIN_BS_YEAR, NepaliPatro.MAX_BS_YEAR)
                viewMonth = bs.month
                selectedDay = bs.day
                showConverterDialog = false
            },
            onDismiss = { showConverterDialog = false }
        )
    }
}

@Composable
private fun PatroCellBox(
    cell: PatroDayCell,
    isNe: Boolean,
    isSelected: Boolean,
    hasCustomEvent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHoliday = cell.dayOfWeek == Calendar.SATURDAY || cell.events.any { it.isPublicHoliday }
    val hasEventDot = hasCustomEvent || cell.events.any { it.titleEn != "Saturday Weekly Holiday" }

    val bg = when {
        isSelected -> MaterialTheme.colorScheme.primary
        cell.isToday -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val fg = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isHoliday -> ExpenseRose
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = bg,
        border = if (cell.isToday && !isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .aspectRatio(0.95f)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("patro_day_${cell.bsDate.day}")
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isNe) NepaliPatro.toDevanagariDigits(cell.bsDate.day.toString()) else cell.bsDate.day.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1
                )
                Text(
                    text = cell.adDayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (hasEventDot) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                        .align(Alignment.TopEnd)
                )
            }
        }
    }
}

@Composable
private fun AddPatroEventDialog(
    bsDate: BsDate,
    adDate: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (PatroCustomEvent) -> Unit
) {
    val strings = LocalStrings.current
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.patroAddEvent, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${bsDate.format(language == AppLanguage.NEPALI)} ($adDate)", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; err = null },
                    label = { Text(strings.patroEventTitleHint) },
                    isError = err != null,
                    supportingText = err?.let { { Text(it) } },
                    trailingIcon = {
                        VoiceMicButton(
                            language = language,
                            contentDescription = strings.patroEventTitleHint,
                            testTag = "patro_event_title_voice",
                            onResult = { title = it; err = null }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("patro_event_title_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesOptional) },
                    trailingIcon = {
                        VoiceMicButton(
                            language = language,
                            contentDescription = strings.notesOptional,
                            testTag = "patro_event_notes_voice",
                            onResult = { notes = it }
                        )
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isEmpty()) {
                        err = strings.errRequiredField
                    } else {
                        onSave(
                            PatroCustomEvent(
                                bsYear = bsDate.year,
                                bsMonth = bsDate.month,
                                bsDay = bsDate.day,
                                adDate = adDate,
                                title = clean,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("patro_save_event_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun BsAdConverterDialog(
    initialBs: BsDate,
    isNe: Boolean,
    onJumpToDate: (BsDate) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var bsMode by remember { mutableStateOf(true) }
    var yText by remember { mutableStateOf(initialBs.year.toString()) }
    var mText by remember { mutableStateOf(initialBs.month.toString()) }
    var dText by remember { mutableStateOf(initialBs.day.toString()) }

    val convertedResult = remember(bsMode, yText, mText, dText, isNe) {
        val y = yText.toIntOrNull()
        val m = mText.toIntOrNull()
        val d = dText.toIntOrNull()
        if (y == null || m == null || d == null) {
            null
        } else if (bsMode) {
            val clamped = BsDate(
                year = y.coerceIn(NepaliPatro.MIN_BS_YEAR, NepaliPatro.MAX_BS_YEAR),
                month = m.coerceIn(1, 12),
                day = d.coerceIn(1, NepaliPatro.daysInBsMonth(y.coerceIn(NepaliPatro.MIN_BS_YEAR, NepaliPatro.MAX_BS_YEAR), m.coerceIn(1, 12)))
            )
            clamped to NepaliPatro.bsToAdDateString(clamped)
        } else {
            val bs = NepaliPatro.adToBs(y.coerceIn(2018, 2034), m.coerceIn(1, 12), d.coerceIn(1, 31))
            bs to bs.format(isNe)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.patroConverterBtn, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = bsMode,
                        onClick = { bsMode = true },
                        label = { Text("${strings.patroBsLabel} -> ${strings.patroAdLabel}") }
                    )
                    FilterChip(
                        selected = !bsMode,
                        onClick = { bsMode = false },
                        label = { Text("${strings.patroAdLabel} -> ${strings.patroBsLabel}") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yText,
                        onValueChange = { yText = it },
                        label = { Text("YYYY") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = mText,
                        onValueChange = { mText = it },
                        label = { Text("MM") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dText,
                        onValueChange = { dText = it },
                        label = { Text("DD") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                convertedResult?.let { (_, formatted) ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = convertedResult != null,
                onClick = { convertedResult?.first?.let(onJumpToDate) }
            ) {
                Text(strings.confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
