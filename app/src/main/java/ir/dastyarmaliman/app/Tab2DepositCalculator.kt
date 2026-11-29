package ir.dastyarmaliman.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun Tab2DepositCalculator() {
    var depositAmountRaw by remember { mutableStateOf("") }
    var interestRateRaw by remember { mutableStateOf("") }
    var selectedDaysOption by remember { mutableIntStateOf(30) } // 30, 31, 29, or 365/12 average
    var isLeapYear by remember { mutableStateOf(false) }

    val depositAmount = depositAmountRaw.toDoubleOrNull() ?: 0.0
    val annualRate = interestRateRaw.toDoubleOrNull() ?: 0.0

    val presetRates = listOf("10", "15", "18", "20.5", "22.5", "23")

    // Iranian Central Bank Deposit Formula (فرمول محاسبه سود سپرده بانکی ایران):
    // سود روزشمار ماهانه = (مبلغ سپرده × نرخ سود سالانه × تعداد روزهای ماه) ÷ (36500 یا 36600 در سال کبیسه)
    // سود میانگین ماهانه = (مبلغ سپرده × نرخ سود سالانه) ÷ 1200
    val daysInYear = if (isLeapYear) 366.0 else 365.0

    val monthlyProfit = remember(depositAmount, annualRate, selectedDaysOption, isLeapYear) {
        if (depositAmount > 0 && annualRate > 0) {
            if (selectedDaysOption == 0) {
                // میانگین ۱۲ ماهه
                (depositAmount * annualRate) / 1200.0
            } else {
                // فرمول دقیق روزشمار بانک مرکزی ایران
                (depositAmount * annualRate * selectedDaysOption) / (daysInYear * 100.0)
            }
        } else {
            null
        }
    }

    val dailyProfit = remember(depositAmount, annualRate, isLeapYear) {
        if (depositAmount > 0 && annualRate > 0) {
            (depositAmount * annualRate) / (daysInYear * 100.0)
        } else 0.0
    }

    val annualProfit = remember(depositAmount, annualRate) {
        if (depositAmount > 0 && annualRate > 0) {
            (depositAmount * annualRate) / 100.0
        } else 0.0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "محاسبه سود سپرده بانکی",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = depositAmountRaw,
                    onValueChange = { input ->
                        depositAmountRaw = FormatUtils.cleanDigits(input).take(15)
                    },
                    label = { Text("مبلغ سپرده (تومان)") },
                    placeholder = { Text("مثلاً: 200,000,000") },
                    visualTransformation = ThousandSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = interestRateRaw,
                    onValueChange = { input ->
                        interestRateRaw = FormatUtils.cleanDecimal(input).take(6)
                    },
                    label = { Text("نرخ سود سالانه سپرده (درصد)") },
                    placeholder = { Text("مثلاً: 22.5") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "انتخاب سریع نرخ‌های متداول بانکی:",
                    style = MaterialTheme.typography.labelMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetRates.forEach { rate ->
                        FilterChip(
                            selected = interestRateRaw == rate,
                            onClick = { interestRateRaw = rate },
                            label = { Text("$rate%", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "مبنای روزهای ماه (فرمول بانک مرکزی):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf(
                        30 to "۳۰ روزه",
                        31 to "۳۱ روزه",
                        29 to "۲۹ روزه",
                        0 to "میانگین (÷۱۲)"
                    )
                    options.forEach { (days, title) ->
                        FilterChip(
                            selected = selectedDaysOption == days,
                            onClick = { selectedDaysOption = days },
                            label = { Text(title, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "محاسبه بر اساس سال کبیسه (۳۶۶ روز)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.alignByBaseline()
                    )
                    Switch(
                        checked = isLeapYear,
                        onCheckedChange = { isLeapYear = it }
                    )
                }
            }
        }

        if (monthlyProfit != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "نتیجه سود سپرده",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.2f))

                    ResultRow(
                        label = "سود ماهیانه:",
                        value = "${FormatUtils.formatDoubleWithCommas(monthlyProfit)} تومان",
                        highlight = true,
                        valueColor = Color(0xFF146C2E)
                    )

                    ResultRow(
                        label = "سود روزانه:",
                        value = "${FormatUtils.formatDoubleWithCommas(dailyProfit)} تومان"
                    )

                    ResultRow(
                        label = "سود کل سالانه:",
                        value = "${FormatUtils.formatDoubleWithCommas(annualProfit)} تومان"
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "فرمول استاندارد سود سپرده بانکی:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "سود ماهیانه = (مبلغ سپرده × نرخ سود × تعداد روز ماه) ÷ (${if (isLeapYear) "۳۶۶۰۰" else "۳۶۵۰۰"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
