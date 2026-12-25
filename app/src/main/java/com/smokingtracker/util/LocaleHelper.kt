package com.smokingtracker.util

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import com.smokingtracker.MainActivity
import com.smokingtracker.ui.theme.findActivity
import java.util.Locale

object LocaleHelper {
    fun getSelectedLanguageTag(context: Context): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (locales == null || locales.isEmpty) return null
            return locales[0]?.language?.trim()?.takeIf { it.isNotEmpty() }
        }
        val prefs = context.getSharedPreferences(MainActivity.LOCALE_PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(MainActivity.KEY_LANGUAGE_TAG, null)?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun currentLocale(context: Context): Locale {
        val locales = context.resources.configuration.locales
        return if (!locales.isEmpty) locales[0] else Locale.getDefault()
    }

    fun wrapAttachBaseContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val prefs = base.getSharedPreferences(MainActivity.LOCALE_PREFS_NAME, Context.MODE_PRIVATE)
        val savedLanguageTag = prefs.getString(MainActivity.KEY_LANGUAGE_TAG, null)
        if (!savedLanguageTag.isNullOrBlank()) {
            Locale.setDefault(Locale.forLanguageTag(savedLanguageTag))
        }
        return localizedContext(base)
    }

    fun localizedContext(context: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return context
        val prefs = context.getSharedPreferences(MainActivity.LOCALE_PREFS_NAME, Context.MODE_PRIVATE)
        val savedLanguageTag = prefs.getString(MainActivity.KEY_LANGUAGE_TAG, null)
        if (savedLanguageTag.isNullOrBlank()) return context
        val locale = Locale.forLanguageTag(savedLanguageTag)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    fun changeLanguage(context: Context, languageTag: String) {
        val cleanTag = languageTag.trim()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeList = if (cleanTag.isEmpty()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(cleanTag)
            }
            context.getSystemService(LocaleManager::class.java)?.applicationLocales = localeList
        } else {
            context.applicationContext
                .getSharedPreferences(MainActivity.LOCALE_PREFS_NAME, Context.MODE_PRIVATE)
                .edit {
                    if (cleanTag.isEmpty()) {
                        remove(MainActivity.KEY_LANGUAGE_TAG)
                    } else {
                        putString(MainActivity.KEY_LANGUAGE_TAG, cleanTag)
                    }
                }
            val locale = if (cleanTag.isEmpty()) {
                val systemLocales = Resources.getSystem().configuration.locales
                if (!systemLocales.isEmpty) systemLocales[0] else Locale.getDefault()
            } else {
                Locale.forLanguageTag(cleanTag)
            }
            Locale.setDefault(locale)
            val config = Configuration(context.resources.configuration)
            config.setLocale(locale)
            @Suppress("DEPRECATION")
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
            val appCtx = context.applicationContext
            if (appCtx != null && appCtx !== context) {
                val appConfig = Configuration(appCtx.resources.configuration)
                appConfig.setLocale(locale)
                @Suppress("DEPRECATION")
                appCtx.resources.updateConfiguration(appConfig, appCtx.resources.displayMetrics)
            }
            context.findActivity()?.recreate()
        }
    }
}
