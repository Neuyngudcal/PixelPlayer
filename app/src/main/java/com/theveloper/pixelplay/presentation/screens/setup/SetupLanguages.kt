package com.theveloper.pixelplay.presentation.screens.setup

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.core.app.LocaleManagerCompat
import androidx.core.os.LocaleListCompat
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.preferences.AppLanguage
import java.util.Locale

/** The texts of the welcome page in one of the languages of the app. */
internal data class SetupGreeting(
    val languageTag: String,
    val hello: String,
    val body: String,
    val buttonLabel: String
)

@Composable
internal fun rememberSetupGreetings(): List<SetupGreeting> {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val languages = stringArrayResource(R.array.setup_greeting_languages)
    val hellos = stringArrayResource(R.array.setup_greetings)
    return remember(context, configuration) {
        languages.mapIndexed { index, languageTag ->
            val localized = context.createConfigurationContext(
                Configuration(configuration).apply { setLocale(Locale.forLanguageTag(languageTag)) }
            )
            SetupGreeting(
                languageTag = languageTag,
                hello = hellos[index],
                body = localized.getString(R.string.setup_intro_body),
                buttonLabel = localized.getString(R.string.setup_lets_go)
            )
        }
    }
}

/** Where to start greeting: the language of [locale], or the first one when the app does not have it. */
internal fun greetingIndex(languageTags: List<String>, locale: Locale): Int = languageTags
    .indexOfFirst { Locale.forLanguageTag(it).language == locale.language }
    .coerceAtLeast(0)

/** The name, in its own language, of the language the app takes when it follows the device. */
internal fun systemLanguageName(context: Context): String {
    val appLocales = context.resources.getStringArray(R.array.setup_greeting_languages)
        .map(Locale::forLanguageTag)
    val systemLocales = LocaleManagerCompat.getSystemLocales(context)
    val match = (0 until systemLocales.size())
        .mapNotNull { systemLocales[it] }
        .firstOrNull { system -> appLocales.any { LocaleListCompat.matchesLanguageAndScript(it, system) } }
        ?: Locale.ENGLISH
    return match.getDisplayLanguage(match).replaceFirstChar { it.titlecase(match) }
}

/** Following the device comes first, so the list starts with what is already selected. */
internal fun setupLanguageOptions(context: Context): List<Pair<String, String>> =
    AppLanguage.getLanguageOptions(context).toList()
