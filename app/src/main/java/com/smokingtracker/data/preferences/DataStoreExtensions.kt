package com.smokingtracker.data.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retryWhen
import java.io.IOException
import java.lang.reflect.Type

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "smoking_tracker_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val DataStore<Preferences>.safeData: Flow<Preferences>
    get() = data
        .retryWhen { cause, attempt ->
            if (cause is IOException && attempt < 3L) {
                delay(100L * (attempt + 1L))
                true
            } else {
                false
            }
        }
        .catch { exception ->
            if (exception is IOException) {
                Log.e("DataStoreSafeData", "Failed to read DataStore preferences after retries", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

internal fun <T> Gson.fromJsonOrNull(json: String?, type: Type): T? {
    if (json.isNullOrBlank()) return null
    return try {
        fromJson<T>(json, type)
    } catch (_: JsonParseException) {
        null
    } catch (_: IllegalStateException) {
        null
    } catch (_: NumberFormatException) {
        null
    } catch (_: Exception) {
        null
    }
}
