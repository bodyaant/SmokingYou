package com.smokingtracker.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale

class CurrencyFormatterTest {

    @Test
    fun `currencySymbol resolves all supported currencies and falls back to code`() {
        assertEquals("₽", CurrencyFormatter.currencySymbol("RUB"))
        assertEquals("$", CurrencyFormatter.currencySymbol("USD"))
        assertEquals("€", CurrencyFormatter.currencySymbol("EUR"))
        assertEquals("£", CurrencyFormatter.currencySymbol("GBP"))
        assertEquals("₺", CurrencyFormatter.currencySymbol("TRY"))
        assertEquals("₸", CurrencyFormatter.currencySymbol("KZT"))
        assertEquals("₴", CurrencyFormatter.currencySymbol("UAH"))
        assertEquals("Br", CurrencyFormatter.currencySymbol("BYN"))
        assertEquals("¥", CurrencyFormatter.currencySymbol("CNY"))
        assertEquals("R$", CurrencyFormatter.currencySymbol("BRL"))
        assertEquals("CHF", CurrencyFormatter.currencySymbol("CHF"))
        assertEquals("JPY", CurrencyFormatter.currencySymbol("JPY"))
    }

    @Test
    fun `detectDefaultCurrency maps countries and language fallbacks`() {
        assertEquals("RUB", CurrencyFormatter.detectDefaultCurrency(Locale.Builder().setLanguage("ru").setRegion("RU").build()))
        assertEquals("KZT", CurrencyFormatter.detectDefaultCurrency(Locale.Builder().setLanguage("kk").setRegion("KZ").build()))
        assertEquals("TRY", CurrencyFormatter.detectDefaultCurrency(Locale.Builder().setLanguage("tr").setRegion("TR").build()))
        assertEquals("UAH", CurrencyFormatter.detectDefaultCurrency(Locale.Builder().setLanguage("uk").setRegion("UA").build()))
        assertEquals("BYN", CurrencyFormatter.detectDefaultCurrency(Locale.Builder().setLanguage("be").setRegion("BY").build()))
        assertEquals("GBP", CurrencyFormatter.detectDefaultCurrency(Locale.UK))
        assertEquals("CNY", CurrencyFormatter.detectDefaultCurrency(Locale.CHINA))
        assertEquals("BRL", CurrencyFormatter.detectDefaultCurrency(Locale.Builder().setLanguage("pt").setRegion("BR").build()))
        assertEquals("CHF", CurrencyFormatter.detectDefaultCurrency(Locale.Builder().setLanguage("de").setRegion("CH").build()))
        assertEquals("EUR", CurrencyFormatter.detectDefaultCurrency(Locale.GERMANY))
        assertEquals("USD", CurrencyFormatter.detectDefaultCurrency(Locale.US))

        assertEquals("CNY", CurrencyFormatter.detectDefaultCurrency(Locale.forLanguageTag("zh")))
        assertEquals("RUB", CurrencyFormatter.detectDefaultCurrency(Locale.forLanguageTag("ru")))
        assertEquals("UAH", CurrencyFormatter.detectDefaultCurrency(Locale.forLanguageTag("uk")))
        assertEquals("TRY", CurrencyFormatter.detectDefaultCurrency(Locale.forLanguageTag("tr")))
        assertEquals("EUR", CurrencyFormatter.detectDefaultCurrency(Locale.forLanguageTag("de")))
        assertEquals("EUR", CurrencyFormatter.detectDefaultCurrency(Locale.forLanguageTag("pt")))
        assertEquals("USD", CurrencyFormatter.detectDefaultCurrency(Locale.forLanguageTag("en")))
    }

    @Test
    fun `formatMoney applies unified prefix and suffix symbol placement`() {
        val en = Locale.US
        val de = Locale.GERMANY
        val ru = Locale.forLanguageTag("ru-RU")

        assertEquals("$12.50", CurrencyFormatter.formatMoney(12.5, "$", en, decimals = 2))
        assertEquals("£12.50", CurrencyFormatter.formatMoney(12.5, "£", en, decimals = 2))
        assertEquals("¥18.5", CurrencyFormatter.formatMoney(18.5, "¥", Locale.SIMPLIFIED_CHINESE, decimals = 1))
        assertEquals("R$12,50", CurrencyFormatter.formatMoney(12.5, "R$", Locale.forLanguageTag("pt-BR"), decimals = 2))

        assertEquals("€12.50", CurrencyFormatter.formatMoney(12.5, "€", en, decimals = 2))
        assertEquals("12,50 €", CurrencyFormatter.formatMoney(12.5, "€", de, decimals = 2))
        assertEquals("12,50 €", CurrencyFormatter.formatMoney(12.5, "€", ru, decimals = 2))

        assertEquals("12,50 ₽", CurrencyFormatter.formatMoney(12.5, "₽", ru, decimals = 2))
        assertEquals("12,50 CHF", CurrencyFormatter.formatMoney(12.5, "CHF", de, decimals = 2))
        assertEquals("$12", CurrencyFormatter.formatMoney(12.0, "$", en, decimals = 2, trimZeroDecimals = true))
        assertEquals("$1,250", CurrencyFormatter.formatMoney(1250.0, "$", en, decimals = 0, grouping = true))
        assertEquals("$0.00", CurrencyFormatter.formatMoney(Double.NaN, "$", en, decimals = 2))
        assertEquals("$0.00", CurrencyFormatter.formatMoney(-5.0, "$", en, decimals = 2))
    }

    @Test
    fun `formatCompactMoney uses locale compact suffixes for large values`() {
        val small = CurrencyFormatter.formatCompactMoney(950.0, "$", Locale.US)
        assertEquals("$950", small)

        val enLarge = CurrencyFormatter.formatCompactMoney(1_500_000.0, "$", Locale.US)
        assertTrue(enLarge.startsWith("$") && enLarge.contains("M"), "Expected prefix $ and M suffix in '$enLarge'")

        val zhLarge = CurrencyFormatter.formatCompactMoney(15_000.0, "¥", Locale.SIMPLIFIED_CHINESE)
        assertTrue(zhLarge.startsWith("¥") && zhLarge.contains("万"), "Expected prefix ¥ and 万 in '$zhLarge'")

        val ruLarge = CurrencyFormatter.formatCompactMoney(1_500_000.0, "₽", Locale.forLanguageTag("ru-RU"))
        assertTrue(ruLarge.endsWith("₽") && ruLarge.contains("млн"), "Expected ₽ suffix and млн in '$ruLarge'")
    }
}
