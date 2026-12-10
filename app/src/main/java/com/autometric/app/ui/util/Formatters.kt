package com.autometric.app.ui.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val ruLocale = Locale("ru", "RU")
    private val symbols = DecimalFormatSymbols(ruLocale).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    private val intFormat = DecimalFormat("#,##0", symbols)
    private val decimal1Format = DecimalFormat("#,##0.0", symbols)
    private val decimal2Format = DecimalFormat("#,##0.00", symbols)
    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", ruLocale)
    private val dateTimeFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", ruLocale)

    fun formatKm(km: Int): String = "${intFormat.format(km)} км"

    fun formatLiters(liters: Double): String = "${decimal1Format.format(liters)} л"

    fun formatConsumption(lPer100Km: Double?): String =
        if (lPer100Km == null) "—" else "${decimal1Format.format(lPer100Km)} л/100 км"

    fun formatCurrency(amount: Double, currencySymbol: String): String =
        "${decimal0Or2(amount)} $currencySymbol"

    fun formatCostPerKm(costPerKm: Double?, currencySymbol: String): String =
        if (costPerKm == null) "—" else "${decimal2Format.format(costPerKm)} $currencySymbol/км"

    fun formatDate(epochMs: Long): String = dateFormat.format(Date(epochMs))

    fun formatDateTime(epochMs: Long): String = dateTimeFormat.format(Date(epochMs))

    private fun decimal0Or2(amount: Double): String {
        val rounded = kotlin.math.abs(amount - amount.toLong())
        return if (rounded < 0.005) {
            intFormat.format(amount)
        } else {
            decimal2Format.format(amount)
        }
    }
}
