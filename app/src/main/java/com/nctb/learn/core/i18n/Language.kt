package com.nctb.learn.core.i18n

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Language and appearance, stored on the device.
 *
 * The interface language only changes the screens — question content always
 * follows the student's medium, which is a server field on the profile.
 */
val LocalAppLanguage = compositionLocalOf { "en" }

private val Context.dataStore by preferencesDataStore("shikkha_settings")

@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {

    private object Keys {
        val language = stringPreferencesKey("language")
        val darkMode = booleanPreferencesKey("dark_mode")
    }

    /** "en" or "bn". */
    val language: Flow<String> = context.dataStore.data.map { it[Keys.language] ?: "en" }

    /** null means "follow the system setting", like the reference demo. */
    val darkMode: Flow<Boolean?> = context.dataStore.data.map { prefs ->
        // DataStore cannot store null, so absence is recorded as a separate key.
        prefs[Keys.darkMode]
    }

    val hasExplicitTheme: Flow<Boolean> = context.dataStore.data.map {
        it.contains(Keys.darkMode)
    }

    suspend fun setLanguage(tag: String) {
        context.dataStore.edit { it[Keys.language] = if (tag == "bn") "bn" else "en" }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.dataStore.edit { it[Keys.darkMode] = dark }
    }

    suspend fun followSystemTheme() {
        context.dataStore.edit { it.remove(Keys.darkMode) }
    }
}

/**
 * Keeps the original context (the Activity) as the base, so code that walks
 * ContextWrapper.getBaseContext(), such as hiltViewModel()'s findActivity(),
 * still finds the Activity. Only the resources are the localised ones.
 *
 * createConfigurationContext() alone returns a plain ContextImpl and breaks
 * that walk: the Social tab crashed with "Expected an activity context for
 * creating a HiltViewModelFactory but instead found: android.app.ContextImpl".
 */
private class LocalizedContext(
    base: Context,
    private val localized: Context
) : android.content.ContextWrapper(base) {
    override fun getResources(): android.content.res.Resources = localized.resources
    override fun getAssets(): android.content.res.AssetManager = localized.assets
}

/**
 * A context whose resources resolve to [tag].
 *
 * stringResource() reads LocalContext/LocalConfiguration, so providing this
 * context high in the tree switches every screen at once.
 */
fun Context.withLanguage(tag: String): Context {
    val locale = Locale.forLanguageTag(if (tag == "bn") "bn" else "en")
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    config.setLocales(LocaleList(locale))
    config.setLayoutDirection(locale)
    return LocalizedContext(this, createConfigurationContext(config))
}

private val BANGLA_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

/**
 * Numbers on a Bangla screen use Bangla numerals (০১২৩), as the demo does.
 * Digits inside an English screen stay Western.
 */
fun String.forLanguage(language: String): String {
    if (language != "bn") return this
    return map { char ->
        if (char in '0'..'9') BANGLA_DIGITS[char - '0'] else char
    }.joinToString("")
}

fun Long.forLanguage(language: String, grouped: Boolean = true): String {
    val raw = if (grouped) "%,d".format(this) else toString()
    return raw.forLanguage(language)
}
