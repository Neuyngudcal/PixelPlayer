package com.theveloper.pixelplay.data.backup

import android.content.Context
import androidx.annotation.StringRes
import com.theveloper.pixelplay.utils.AppLocaleManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Texts the backup code hands to the UI, in the language chosen in the app.
 */
@Singleton
class BackupStrings @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private data class LocalizedContext(val languageTag: String, val context: Context)

    @Volatile
    private var localized: LocalizedContext? = null

    fun get(@StringRes id: Int, vararg args: Any): String =
        if (args.isEmpty()) localizedContext().getString(id) else localizedContext().getString(id, *args)

    /** Kept between calls: a broken file can ask for thousands of messages in a row. */
    private fun localizedContext(): Context {
        val languageTag = AppLocaleManager.currentLanguageTag(context)
        if (languageTag.isBlank()) return context
        localized?.takeIf { it.languageTag == languageTag }?.let { return it.context }
        return AppLocaleManager.wrapContext(context).also {
            localized = LocalizedContext(languageTag, it)
        }
    }
}

/**
 * A backup problem whose [message] is written for the user. Any other exception carries a technical
 * English text, which belongs in the log and not on the screen.
 */
class BackupException(
    override val message: String,
    cause: Throwable? = null
) : IllegalArgumentException(message, cause)
