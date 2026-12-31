package com.smokingtracker

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LocalizationResourcesTest {

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/src/main/res").isDirectory) cwd else cwd.parentFile
    }

    private fun parseXml(file: File) = DocumentBuilderFactory.newInstance()
        .apply { isNamespaceAware = false }
        .newDocumentBuilder()
        .parse(file)
        .apply { documentElement.normalize() }

    private fun extractPlaceholders(text: String): List<String> {
        val regex = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]")
        return regex.findAll(text)
            .map { it.value }
            .filter { it != "%%" }
            .sorted()
            .toList()
    }

    private fun expectedPluralQuantities(locale: String): Set<String> = when (locale) {
        "en", "de", "tr" -> setOf("one", "other")
        "es", "fr", "it", "pt" -> setOf("one", "many", "other")
        "ru", "uk" -> setOf("one", "few", "many", "other")
        "zh" -> setOf("other")
        else -> error("Unexpected locale: $locale")
    }

    private fun parseStrings(file: File): Triple<Map<String, String>, Set<String>, List<String>> {
        val doc = parseXml(file)
        val strings = linkedMapOf<String, String>()
        val nonTranslatable = linkedSetOf<String>()
        val duplicates = mutableListOf<String>()
        val nodes = doc.getElementsByTagName("string")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            val name = el.getAttribute("name")
            if (strings.containsKey(name)) {
                duplicates.add(name)
            }
            strings[name] = el.textContent.orEmpty()
            if (el.getAttribute("translatable") == "false") {
                nonTranslatable.add(name)
            }
        }
        return Triple(strings, nonTranslatable, duplicates)
    }

    private fun parsePlurals(file: File): Pair<Map<String, Map<String, String>>, List<String>> {
        val doc = parseXml(file)
        val plurals = linkedMapOf<String, Map<String, String>>()
        val duplicates = mutableListOf<String>()
        val nodes = doc.getElementsByTagName("plurals")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            val name = el.getAttribute("name")
            if (plurals.containsKey(name)) {
                duplicates.add(name)
            }
            val items = linkedMapOf<String, String>()
            val itemNodes = el.getElementsByTagName("item")
            for (j in 0 until itemNodes.length) {
                val item = itemNodes.item(j) as Element
                items[item.getAttribute("quantity")] = item.textContent.orEmpty()
            }
            plurals[name] = items
        }
        return plurals to duplicates
    }

    @Test
    fun `locale config, resource directories, and fastlane metadata stay in parity`() {
        val root = resolveProjectRoot()
        val resDir = File(root, "app/src/main/res")
        val localesConfigDoc = parseXml(File(resDir, "xml/locales_config.xml"))
        val configLocales = mutableSetOf<String>()
        val nodes = localesConfigDoc.getElementsByTagName("locale")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            configLocales.add(el.getAttribute("android:name").substringBefore('-'))
        }

        val valueLocales = resDir.listFiles()
            ?.filter { it.isDirectory && Regex("^values-[a-z]{2}$").matches(it.name) }
            ?.map { it.name.removePrefix("values-") }
            ?.toSet()
            .orEmpty()

        val fastlaneLocales = File(root, "fastlane/metadata/android").listFiles()
            ?.filter { it.isDirectory }
            ?.map { it.name.substringBefore('-') }
            ?.toSet()
            .orEmpty()

        assertEquals(configLocales - "en", valueLocales, "values-* directories must match locales_config.xml (excluding en)")
        assertEquals(configLocales, fastlaneLocales, "fastlane metadata languages must match locales_config.xml")
    }

    @Test
    fun `all strings xml files have parity, no duplicates, no plurals, valid placeholders, and escaped apostrophes`() {
        val root = resolveProjectRoot()
        val resDir = File(root, "app/src/main/res")
        val baseFile = File(resDir, "values/strings.xml")
        val (baseStrings, nonTranslatable, baseDups) = parseStrings(baseFile)
        val (basePluralsInStrings, _) = parsePlurals(baseFile)

        assertTrue(baseDups.isEmpty(), "Duplicate strings in values/strings.xml: $baseDups")
        assertTrue(basePluralsInStrings.isEmpty(), "Plurals must live in plurals.xml, not values/strings.xml: ${basePluralsInStrings.keys}")
        assertTrue(nonTranslatable.isNotEmpty(), "Expected translatable=false entries in values/strings.xml")

        val expectedTranslatableKeys = baseStrings.keys - nonTranslatable
        val unescapedApostrophe = Regex("(?<!\\\\)'")

        for ((key, value) in baseStrings) {
            val trimmed = value.trim()
            if (!(trimmed.startsWith('"') && trimmed.endsWith('"'))) {
                assertTrue(
                    !unescapedApostrophe.containsMatchIn(value),
                    "Unescaped apostrophe in values/strings.xml key=$key: $value",
                )
            }
        }

        val localeDirs = resDir.listFiles()
            ?.filter { it.isDirectory && Regex("^values-[a-z]{2}$").matches(it.name) }
            ?.sortedBy { it.name }
            .orEmpty()

        assertTrue(localeDirs.isNotEmpty(), "Expected translated values-* directories")

        for (dir in localeDirs) {
            val file = File(dir, "strings.xml")
            assertTrue(file.isFile, "Missing $file")
            val (locStrings, _, locDups) = parseStrings(file)
            val (locPluralsInStrings, _) = parsePlurals(file)

            assertTrue(locDups.isEmpty(), "Duplicate strings in ${dir.name}/strings.xml: $locDups")
            assertTrue(locPluralsInStrings.isEmpty(), "Plurals must live in plurals.xml, not ${dir.name}/strings.xml: ${locPluralsInStrings.keys}")

            val missing = (expectedTranslatableKeys - locStrings.keys).sorted()
            val extra = (locStrings.keys - expectedTranslatableKeys).sorted()
            assertTrue(missing.isEmpty(), "Missing keys in ${dir.name}/strings.xml: $missing")
            assertTrue(extra.isEmpty(), "Extra or non-translatable duplicate keys in ${dir.name}/strings.xml: $extra")

            for ((key, value) in locStrings) {
                val basePh = extractPlaceholders(baseStrings.getValue(key))
                val locPh = extractPlaceholders(value)
                assertEquals(basePh, locPh, "Placeholder mismatch in ${dir.name}/strings.xml key=$key")

                val trimmed = value.trim()
                if (!(trimmed.startsWith('"') && trimmed.endsWith('"'))) {
                    assertTrue(
                        !unescapedApostrophe.containsMatchIn(value),
                        "Unescaped apostrophe in ${dir.name}/strings.xml key=$key: $value",
                    )
                }
            }
        }
    }

    @Test
    fun `all plurals xml files have parity, CLDR quantities, and matching placeholders`() {
        val root = resolveProjectRoot()
        val resDir = File(root, "app/src/main/res")
        val (basePlurals, baseDups) = parsePlurals(File(resDir, "values/plurals.xml"))
        assertTrue(baseDups.isEmpty(), "Duplicate plurals in values/plurals.xml: $baseDups")
        assertTrue(basePlurals.isNotEmpty(), "Expected plurals in values/plurals.xml")

        for ((name, items) in basePlurals) {
            assertEquals(expectedPluralQuantities("en"), items.keys, "CLDR quantities mismatch in values/plurals.xml name=$name")
        }

        val localeDirs = resDir.listFiles()
            ?.filter { it.isDirectory && Regex("^values-[a-z]{2}$").matches(it.name) }
            ?.sortedBy { it.name }
            .orEmpty()

        val unescapedApostrophe = Regex("(?<!\\\\)'")

        for (dir in localeDirs) {
            val code = dir.name.removePrefix("values-")
            val file = File(dir, "plurals.xml")
            assertTrue(file.isFile, "Missing $file")
            val (locPlurals, locDups) = parsePlurals(file)
            assertTrue(locDups.isEmpty(), "Duplicate plurals in ${dir.name}/plurals.xml: $locDups")

            val missing = (basePlurals.keys - locPlurals.keys).sorted()
            val extra = (locPlurals.keys - basePlurals.keys).sorted()
            assertTrue(missing.isEmpty(), "Missing plurals in ${dir.name}/plurals.xml: $missing")
            assertTrue(extra.isEmpty(), "Extra plurals in ${dir.name}/plurals.xml: $extra")

            val expectedQty = expectedPluralQuantities(code)
            for ((name, items) in locPlurals) {
                assertEquals(expectedQty, items.keys, "CLDR quantities mismatch in ${dir.name}/plurals.xml name=$name")
                val basePh = extractPlaceholders(basePlurals.getValue(name).getValue("other"))
                for ((qty, text) in items) {
                    val locPh = extractPlaceholders(text)
                    assertEquals(basePh, locPh, "Placeholder mismatch in ${dir.name}/plurals.xml $name[$qty]")
                    val trimmed = text.trim()
                    if (!(trimmed.startsWith('"') && trimmed.endsWith('"'))) {
                        assertTrue(
                            !unescapedApostrophe.containsMatchIn(text),
                            "Unescaped apostrophe in ${dir.name}/plurals.xml $name[$qty]: $text",
                        )
                    }
                }
            }
        }
    }
}
