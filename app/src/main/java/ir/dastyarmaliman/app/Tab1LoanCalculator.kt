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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.pow

class ThousandSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val originalText = text.text
        if (originalText.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val sb = StringBuilder()
        val origToTrans = IntArray(originalText.length + 1)
        val transToOrig = mutableListOf<Int>()

        var count = 0
        val reversedFormatted = StringBuilder()
        for (i in originalText.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) {
                reversedFormatted.append(',')
            }
            reversedFormatted.append(originalText[i])
            count++
        }
        val formatted = reversedFormatted.reverse().toString()

        var origIdx = 0
        for (transIdx in formatted.indices) {
            transToOrig.add(origIdx)
            if (formatted[transIdx] != ',') {
                origToTrans[origIdx] = transIdx
                origIdx++
            }
        }
        origToTrans[originalText.length] = formatted.length
        transToOrig.add(originalText.length)

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, originalText.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, formatted.length)]
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@Composable
fun Tab1LoanCalculator() {
    var loanAmountRaw by remember { mutableStateOf("") }
    var installmentsRaw by remember { mutableStateOf("") }
    var annualRateRaw by remember { mutableStateOf("") }

    val principal = loanAmountRaw.toDoubleOrNull() ?: 0.0
    val months = installmentsRaw.toIntOrNull() ?: 0
    val annualRate = annualRateRaw.toDoubleOrNull() ?: 0.0

    // Standard Iranian Banking Amortization Formula (فرمول اقساط مساوی بانکی / سیستم مرکزی):
    // Monthly Rate r = (annualRate / 100) / 12
    // Monthly Installment = P * [ r * (1 + r)^n ] / [ (1 + r)^n - 1 ]
    // Total Interest = (Monthly Installment * n) - P
    val calculationResult = remember(principal, months, annualRate) {
        if (principal > 0 && months > 0) {
            if (annualRate == 0.0) {
                val monthly = principal / months
                Triple(monthly, principal, 0.0)
            } else {
                val monthlyRate = (annualRate / 100.0) / 12.0
                val factor = (1.0 + monthlyRate).pow(months.toDouble())
                val monthlyInstallment = principal * (monthlyRate * factor) / (factor - 1.0)
                val totalRepayment = monthlyInstallment * months
                val totalInterest = totalRepayment - principal
                Triple(monthlyInstallment, totalRepayment, totalInterest)
            }
        } else {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "محاسبه سود و اقساط وام بانکی",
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
                    value = loanAmountRaw,
                    onValueChange = { input ->
                        loanAmountRaw = FormatUtils.cleanDigits(input).take(15)
                    },
                    label = { Text("مبلغ وام (تومان)") },
                    placeholder = { Text("مثلاً: 100,000,000") },
                    visualTransformation = ThousandSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = installmentsRaw,
                    onValueChange = { input ->
                        installmentsRaw = FormatUtils.cleanDigits(input).take(4)
                    },
                    label = { Text("تعداد اقساط (ماه)") },
                    placeholder = { Text("مثلاً: 36") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = annualRateRaw,
                    onValueChange = { input ->
                        annualRateRaw = FormatUtils.cleanDecimal(input).take(6)
                    },
                    label = { Text("نرخ بهره سالانه بانک (درصد)") },
                    placeholder = { Text("مثلاً: 23") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (calculationResult != null) {
            val (monthlyInstallment, totalRepayment, totalInterest) = calculationResult

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "نتیجه محاسبه وام",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))

                    ResultRow(
                        label = "مبلغ هر قسط ماهیانه:",
                        value = "${FormatUtils.formatDoubleWithCommas(monthlyInstallment)} تومان",
                        highlight = true
                    )

                    ResultRow(
                        label = "کل سود وام:",
                        value = "${FormatUtils.formatDoubleWithCommas(totalInterest)} تومان",
                        valueColor = Color(0xFFB3261E)
                    )

                    ResultRow(
                        label = "کل بازپرداخت (اصل + سود):",
                        value = "${FormatUtils.formatDoubleWithCommas(totalRepayment)} تومان"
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
                        text = "فرمول استاندارد بانکی (اقساط مساوی):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "سود کل = [مبلغ وام × نرخ ماهانه × (۱ + نرخ ماهانه)^تعداد اقساط] ÷ [(۱ + نرخ ماهانه)^تعداد اقساط - ۱] × تعداد اقساط - مبلغ وام",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ResultRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    valueColor: Color = Color.Unspecified
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            fontSize = if (highlight) 17.sp else 15.sp
        )
    }
}
