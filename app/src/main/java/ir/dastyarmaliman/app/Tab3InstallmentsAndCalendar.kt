package ir.dastyarmaliman.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

@Composable
fun Tab3InstallmentsAndCalendar() {
    val context = LocalContext.current
    val today = remember { JalaliCalendarUtil.getTodayJalali() }

    var installments by remember { mutableStateOf(InstallmentStorage.getInstallments(context)) }
    var selectedYear by remember { mutableIntStateOf(today.year) }
    var selectedMonth by remember { mutableIntStateOf(today.month) }
    var selectedDayFilter by remember { mutableStateOf<Int?>(null) }

    var showDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InstallmentItem?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    fun refreshList() {
        installments = InstallmentStorage.getInstallments(context)
    }

    // Filter installments for current selected month (or specific clicked day)
    val monthInstallments = remember(installments, selectedYear, selectedMonth) {
        installments.filter { it.year == selectedYear && it.month == selectedMonth }
            .sortedBy { it.day }
    }

    val displayedInstallments = remember(monthInstallments, selectedDayFilter) {
        if (selectedDayFilter != null) {
            monthInstallments.filter { it.day == selectedDayFilter }
        } else {
            monthInstallments
        }
    }

    val totalMonthAmount = remember(monthInstallments) {
        monthInstallments.sumOf { it.amount }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    editingItem = null
                    showDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = "افزودن قسط") },
                text = { Text("ثبت قسط جدید") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp)
        ) {
            // 1-Year Jalali Calendar Card
            item {
                JalaliOneYearCalendarCard(
                    today = today,
                    selectedYear = selectedYear,
                    selectedMonth = selectedMonth,
                    selectedDay = selectedDayFilter,
                    monthInstallments = monthInstallments,
                    onYearChange = { newYear ->
                        selectedYear = newYear
                        selectedDayFilter = null
                    },
                    onMonthChange = { newMonth ->
                        selectedMonth = newMonth
                        selectedDayFilter = null
                    },
                    onDayClick = { day ->
                        selectedDayFilter = if (selectedDayFilter == day) null else day
                    }
                )
            }

            // Summary Header for Selected Month / Day
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val titleText = if (selectedDayFilter != null) {
                                "اقساط روز $selectedDayFilter ${JalaliCalendarUtil.monthNames[selectedMonth - 1]} $selectedYear"
                            } else {
                                "جمع اقساط ${JalaliCalendarUtil.monthNames[selectedMonth - 1]} $selectedYear"
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (selectedDayFilter != null) {
                                Text(
                                    text = "نمایش همه روزهای ماه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { selectedDayFilter = null }
                                )
                            }
                        }
                        Text(
                            text = "${FormatUtils.formatNumberWithCommas(totalMonthAmount)} تومان",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (displayedInstallments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "هیچ قسطی برای این بازه ثبت نشده است.
برای ثبت روی دکمه «ثبت قسط جدید» بزنید.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(displayedInstallments, key = { it.id }) { item ->
                    InstallmentCardItem(
                        item = item,
                        onEdit = {
                            editingItem = item
                            showDialog = true
                        },
                        onDelete = {
                            InstallmentStorage.deleteInstallment(context, item)
                            refreshList()
                        },
                        onToggleReminder = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            val updated = item.copy(reminderEnabled = enabled)
                            InstallmentStorage.addOrUpdateInstallment(context, updated)
                            refreshList()
                        }
                    )
                }
            }
        }
    }

    if (showDialog) {
        AddOrEditInstallmentDialog(
            initialItem = editingItem,
            defaultYear = selectedYear,
            defaultMonth = selectedMonth,
            defaultDay = selectedDayFilter ?: today.day,
            onDismiss = { showDialog = false },
            onSave = { savedItem ->
                InstallmentStorage.addOrUpdateInstallment(context, savedItem)
                selectedYear = savedItem.year
                selectedMonth = savedItem.month
                refreshList()
                showDialog = false
            }
        )
    }
}

@Composable
fun JalaliOneYearCalendarCard(
    today: JalaliDate,
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int?,
    monthInstallments: List<InstallmentItem>,
    onYearChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
    onDayClick: (Int) -> Unit
) {
    val daysInMonth = JalaliCalendarUtil.getDaysInJalaliMonth(selectedYear, selectedMonth)
    val firstDayOfWeek = JalaliCalendarUtil.getDayOfWeekJalali(selectedYear, selectedMonth, 1)

    val installmentsByDay = remember(monthInstallments) {
        monthInstallments.groupBy { it.day }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Year and Month Navigation Header (1-Year Jalali Navigation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (selectedMonth == 1) {
                        onYearChange(selectedYear - 1)
                        onMonthChange(12)
                    } else {
                        onMonthChange(selectedMonth - 1)
                    }
                }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "ماه قبل")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${JalaliCalendarUtil.monthNames[selectedMonth - 1]} $selectedYear",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تقویم شمسی یک‌ساله (کلیک روی روز برای فیلتر)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = {
                    if (selectedMonth == 12) {
                        onYearChange(selectedYear + 1)
                        onMonthChange(1)
                    } else {
                        onMonthChange(selectedMonth + 1)
                    }
                }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "ماه بعد")
                }
            }

            // Quick Month Selector Pills for the 12 Months of the Year
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        onYearChange(today.year)
                        onMonthChange(today.month)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("امروز: ${today.format()}", style = MaterialTheme.typography.labelSmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = { onYearChange(selectedYear - 1) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("سال قبل", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onYearChange(selectedYear + 1) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("سال بعد", fontSize = 11.sp)
                    }
                }
            }

            // Weekday Headers
            Row(modifier = Modifier.fillMaxWidth()) {
                JalaliCalendarUtil.weekDayNamesShort.forEachIndexed { index, dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (index == 6) Color(0xFFB3261E) else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Calendar Grid Cells showing day number + payer name(s) on due dates
            val totalCells = firstDayOfWeek + daysInMonth
            val rows = (totalCells + 6) / 7

            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - firstDayOfWeek + 1

                        if (dayNum in 1..daysInMonth) {
                            val dayItems = installmentsByDay[dayNum].orEmpty()
                            val hasInstallment = dayItems.isNotEmpty()
                            val isToday = (selectedYear == today.year && selectedMonth == today.month && dayNum == today.day)
                            val isSelected = (selectedDay == dayNum)

                            val bgColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                hasInstallment -> Color(0xFFFFE0B2)
                                isToday -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }

                            val textColor = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                hasInstallment -> Color(0xFF5D2E00)
                                col == 6 -> Color(0xFFB3261E)
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bgColor)
                                    .border(
                                        width = if (isToday) 1.5.dp else 0.5.dp,
                                        color = if (isToday) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onDayClick(dayNum) }
                                    .padding(2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = if (hasInstallment || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = textColor
                                )

                                if (hasInstallment) {
                                    val firstPerson = dayItems.first().personName
                                    val label = if (dayItems.size > 1) "$firstPerson +${dayItems.size - 1}" else firstPerson
                                    Text(
                                        text = label,
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color(0xFFB3261E)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(54.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InstallmentCardItem(
    item: InstallmentItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleReminder: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.day.toString(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "پرداخت به: ${item.personName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تاریخ پرداخت: ${item.getJalaliDate().format()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "ویرایش",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "حذف",
                            tint = Color(0xFFB3261E)
                        )
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "مبلغ قسط:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${FormatUtils.formatNumberWithCommas(item.amount)} تومان",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF146C2E)
                )
            }

            if (item.cardNumber.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "شماره کارت مقصد:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = FormatUtils.formatCardNumber(item.cardNumber),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (item.reminderEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = if (item.reminderEnabled) MaterialTheme.colorScheme.primary else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "یادآور گوشی (یک روز قبل ساعت ۹ صبح)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = item.reminderEnabled,
                    onCheckedChange = onToggleReminder
                )
            }
        }
    }
}

@Composable
fun AddOrEditInstallmentDialog(
    initialItem: InstallmentItem?,
    defaultYear: Int,
    defaultMonth: Int,
    defaultDay: Int,
    onDismiss: () -> Unit,
    onSave: (InstallmentItem) -> Unit
) {
    var personName by remember { mutableStateOf(initialItem?.personName ?: "") }
    var amountRaw by remember { mutableStateOf(initialItem?.amount?.toString() ?: "") }
    var cardNumberRaw by remember { mutableStateOf(initialItem?.cardNumber ?: "") }
    var yearStr by remember { mutableStateOf((initialItem?.year ?: defaultYear).toString()) }
    var monthStr by remember { mutableStateOf((initialItem?.month ?: defaultMonth).toString()) }
    var dayStr by remember { mutableStateOf((initialItem?.day ?: defaultDay).toString()) }
    var reminderEnabled by remember { mutableStateOf(initialItem?.reminderEnabled ?: true) }
    var repeatFor12Months by remember { mutableStateOf(false) }

    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialItem == null) "ثبت قسط ماهیانه جدید" else "ویرایش اطلاعات قسط",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text("نام شخص / گیرنده قسط") },
                    placeholder = { Text("مثلاً: بانک ملی / علی رضایی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountRaw,
                    onValueChange = { amountRaw = FormatUtils.cleanDigits(it).take(15) },
                    label = { Text("مبلغ قسط ماهیانه (تومان)") },
                    visualTransformation = ThousandSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = cardNumberRaw,
                    onValueChange = { cardNumberRaw = FormatUtils.cleanDigits(it).take(16) },
                    label = { Text("شماره کارت جهت پرداخت (۱۶ رقم)") },
                    placeholder = { Text("603799...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "تاریخ پرداخت (شمسی):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = dayStr,
                        onValueChange = { dayStr = FormatUtils.cleanDigits(it).take(2) },
                        label = { Text("روز") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = monthStr,
                        onValueChange = { monthStr = FormatUtils.cleanDigits(it).take(2) },
                        label = { Text("ماه") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { yearStr = FormatUtils.cleanDigits(it).take(4) },
                        label = { Text("سال") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "فعال‌سازی یادآور یک روز قبل",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it }
                    )
                }

                if (initialItem == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ثبت خودکار برای ۱۲ ماه آینده (یک سال)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Switch(
                            checked = repeatFor12Months,
                            onCheckedChange = { repeatFor12Months = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountRaw.toLongOrNull() ?: 0L
                    val y = yearStr.toIntOrNull() ?: defaultYear
                    val m = (monthStr.toIntOrNull() ?: defaultMonth).coerceIn(1, 12)
                    val maxD = JalaliCalendarUtil.getDaysInJalaliMonth(y, m)
                    val d = (dayStr.toIntOrNull() ?: defaultDay).coerceIn(1, maxD)

                    if (personName.isNotBlank() && amount > 0) {
                        if (initialItem == null && repeatFor12Months) {
                            var curY = y
                            var curM = m
                            for (i in 0 until 12) {
                                val validDay = d.coerceAtMost(JalaliCalendarUtil.getDaysInJalaliMonth(curY, curM))
                                val newItem = InstallmentItem(
                                    personName = personName.trim(),
                                    amount = amount,
                                    cardNumber = cardNumberRaw,
                                    year = curY,
                                    month = curM,
                                    day = validDay,
                                    reminderEnabled = reminderEnabled
                                )
                                InstallmentStorage.addOrUpdateInstallment(context, newItem)
                                curM++
                                if (curM > 12) {
                                    curM = 1
                                    curY++
                                }
                            }
                            onSave(
                                InstallmentItem(
                                    id = "batch_done",
                                    personName = personName.trim(),
                                    amount = amount,
                                    cardNumber = cardNumberRaw,
                                    year = y,
                                    month = m,
                                    day = d,
                                    reminderEnabled = reminderEnabled
                                )
                            )
                            // Remove dummy id if added
                            val cleaned = InstallmentStorage.getInstallments(context).filter { it.id != "batch_done" }
                            InstallmentStorage.saveInstallments(context, cleaned)
                        } else {
                            val item = InstallmentItem(
                                id = initialItem?.id ?: java.util.UUID.randomUUID().toString(),
                                personName = personName.trim(),
                                amount = amount,
                                cardNumber = cardNumberRaw,
                                year = y,
                                month = m,
                                day = d,
                                reminderEnabled = reminderEnabled
                            )
                            onSave(item)
                        }
                    }
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
