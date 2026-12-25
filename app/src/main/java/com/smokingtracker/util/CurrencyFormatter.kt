package com.smokingtracker.util

import android.icu.text.CompactDecimalFormat
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object CurrencyFormatter {

    val AVAILABLE_CURRENCIES: List<String> = listOf(
        "RUB",
        "USD",
        "EUR",
        "KZT",
        "TRY",
        "UAH",
        "GBP",
        "BYN",
        "CNY",
        "BRL",
        "CHF",
    )

    private val ALWAYS_PREFIX_SYMBOLS = setOf("$", "£", "¥", "R$")

    fun currencySymbol(code: String): String = when (code) {
        "RUB" -> "₽"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "TRY" -> "₺"
        "KZT" -> "₸"
        "UAH" -> "₴"
        "BYN" -> "Br"
        "CNY" -> "¥"
        "BRL" -> "R$"
        "CHF" -> "CHF"
        else -> code
    }

    fun detectDefaultCurrency(locale: Locale): String {
        return when (locale.country.uppercase(Locale.US)) {
            "RU" -> "RUB"
            "KZ" -> "KZT"
            "TR" -> "TRY"
            "UA" -> "UAH"
            "BY" -> "BYN"
            "GB", "UK" -> "GBP"
            "CN" -> "CNY"
            "BR" -> "BRL"
            "CH" -> "CHF"
            "DE", "ES", "FR", "IT", "PT", "NL", "BE", "AT", "FI", "IE", "GR" -> "EUR"
            else -> when (locale.language.lowercase(Locale.US)) {
                "ru" -> "RUB"
                "uk" -> "UAH"
                "tr" -> "TRY"
                "zh" -> "CNY"
                "de", "es", "fr", "it", "pt" -> "EUR"
                else -> "USD"
            }
        }
    }

    fun isPrefixSymbol(symbol: String, locale: Locale): Boolean =
        symbol in ALWAYS_PREFIX_SYMBOLS ||
            (symbol == "€" && locale.language.equals("en", ignoreCase = true))

    fun attachSymbol(formattedNumber: String, symbol: String, locale: Locale): String {
        val cleanSymbol = symbol.trim()
        if (cleanSymbol.isEmpty()) return formattedNumber
        return if (isPrefixSymbol(cleanSymbol, locale)) {
            if (formattedNumber.startsWith("-") || formattedNumber.startsWith("−")) {
                val sign = formattedNumber.substring(0, 1)
                val body = formattedNumber.substring(1)
                "$sign$cleanSymbol$body"
            } else {
                "$cleanSymbol$formattedNumber"
            }
        } else {
            "$formattedNumber $cleanSymbol"
        }
    }

    fun formatMoney(
        amount: Double,
        symbol: String,
        locale: Locale,
        decimals: Int = 2,
        grouping: Boolean = false,
        trimZeroDecimals: Boolean = false,
    ): String {
        val safe = if (amount.isFinite()) amount.coerceAtLeast(0.0) else 0.0
        val effectiveDecimals = if (trimZeroDecimals && abs(safe - round(safe)) < 0.005) {
            0
        } else {
            decimals.coerceAtLeast(0)
        }
        val pattern = if (grouping) "%,.${effectiveDecimals}f" else "%.${effectiveDecimals}f"
        val number = String.format(locale, pattern, safe)
        return attachSymbol(number, symbol, locale)
    }

    fun formatMoney(
        amount: Float,
        symbol: String,
        locale: Locale,
        decimals: Int = 2,
        grouping: Boolean = false,
        trimZeroDecimals: Boolean = false,
    ): String = formatMoney(
        amount = amount.toDouble(),
        symbol = symbol,
        locale = locale,
        decimals = decimals,
        grouping = grouping,
        trimZeroDecimals = trimZeroDecimals,
    )

    fun formatCompactMoney(
        amount: Double,
        symbol: String,
        locale: Locale,
    ): String {
        val safe = if (amount.isFinite()) amount.coerceAtLeast(0.0) else 0.0
        if (safe < 10_000.0) {
            return formatMoney(safe, symbol, locale, decimals = 0)
        }
        val compactNumber = try {
            val df = CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT)
            df.maximumFractionDigits = 1
            df.format(safe)
        } catch (_: Throwable) {
            formatCompactJvmFallback(safe, locale)
        }
        return attachSymbol(compactNumber, symbol, locale)
    }

    private fun formatCompactJvmFallback(value: Double, locale: Locale): String = try {
        val styleClass = Class.forName("java.text.NumberFormat\$Style")
        val shortStyle = java.lang.Enum.valueOf(styleClass.asSubclass(Enum::class.java), "SHORT")
        val method = NumberFormat::class.java.getMethod(
            "getCompactNumberInstance",
            Locale::class.java,
            styleClass,
        )
        val nf = method.invoke(null, locale, shortStyle) as NumberFormat
        nf.maximumFractionDigits = 1
        nf.format(value)
    } catch (_: Throwable) {
        String.format(locale, "%,.0f", value)
    }

    fun formatCompactMoney(
        amount: Float,
        symbol: String,
        locale: Locale,
    ): String = formatCompactMoney(amount.toDouble(), symbol, locale)
}
