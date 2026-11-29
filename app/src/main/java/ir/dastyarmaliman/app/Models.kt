package ir.dastyarmaliman.app

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.UUID

data class InstallmentItem(
    val id: String = UUID.randomUUID().toString(),
    val personName: String,
    val amount: Long,
    val cardNumber: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val reminderEnabled: Boolean = true,
    val notes: String = ""
) {
    fun getJalaliDate(): JalaliDate = JalaliDate(year, month, day)
}

object FormatUtils {
    fun formatNumberWithCommas(number: Long): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        symbols.groupingSeparator = ','
        val formatter = DecimalFormat("#,###", symbols)
        return formatter.format(number)
    }

    fun formatDoubleWithCommas(number: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        symbols.groupingSeparator = ','
        val formatter = DecimalFormat("#,###", symbols)
        return formatter.format(Math.round(number))
    }

    fun cleanDigits(input: String): String {
        return input
            .replace('۰', '0').replace('۱', '1').replace('۲', '2')
            .replace('۳', '3').replace('۴', '4').replace('۵', '5')
            .replace('۶', '6').replace('۷', '7').replace('۸', '8')
            .replace('۹', '9')
            .replace('٠', '0').replace('١', '1').replace('٢', '2')
            .replace('٣', '3').replace('٤', '4').replace('٥', '5')
            .replace('٦', '6').replace('٧', '7').replace('٨', '8')
            .replace('٩', '9')
            .filter { it.isDigit() }
    }

    fun cleanDecimal(input: String): String {
        val normalized = input
            .replace('۰', '0').replace('۱', '1').replace('۲', '2')
            .replace('۳', '3').replace('۴', '4').replace('۵', '5')
            .replace('۶', '6').replace('۷', '7').replace('۸', '8')
            .replace('۹', '9')
            .replace('٫', '.')
            .replace(',', '.')
        val sb = StringBuilder()
        var hasDot = false
        for (c in normalized) {
            if (c.isDigit()) {
                sb.append(c)
            } else if (c == '.' && !hasDot) {
                sb.append(c)
                hasDot = true
            }
        }
        return sb.toString()
    }

    fun formatCardNumber(raw: String): String {
        val digits = cleanDigits(raw).take(16)
        return digits.chunked(4).joinToString("-")
    }
}
