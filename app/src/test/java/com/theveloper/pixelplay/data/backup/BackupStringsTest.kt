package com.theveloper.pixelplay.data.backup

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BackupStringsTest {

    private val placeholder = Regex("""%\d\$[ds]""")

    @Test
    fun `every language translates all backup texts with the same placeholders`() {
        val english = BackupStringResources.read("values").filterKeys { it.startsWith("backup_") }
        val languages = BackupStringResources.resDir
            .listFiles { file -> file.name.startsWith("values-") && file.resolve("strings_settings.xml").exists() }
            .orEmpty()

        assertEquals(12, languages.size)
        assertEquals(66, english.size)
        languages.forEach { language ->
            val translated = BackupStringResources.read(language.name)
            english.forEach { (name, text) ->
                val translation = translated[name]
                assertTrue(!translation.isNullOrBlank(), "$name is missing in ${language.name}")
                assertEquals(
                    placeholder.findAll(text).map { it.value }.sorted().toList(),
                    placeholder.findAll(translation!!).map { it.value }.sorted().toList(),
                    "$name has other placeholders in ${language.name}"
                )
            }
        }
    }
}
