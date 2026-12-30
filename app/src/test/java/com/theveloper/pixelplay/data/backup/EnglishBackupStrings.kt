package com.theveloper.pixelplay.data.backup

import android.content.Context
import com.theveloper.pixelplay.R
import io.mockk.every
import io.mockk.mockk
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** String resources read straight from the XML files, because unit tests have no Android resources. */
internal object BackupStringResources {
    val resDir: File = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }

    fun read(valuesDir: String): Map<String, String> =
        File(resDir, valuesDir).listFiles { file -> file.name.startsWith("strings") }.orEmpty()
            .flatMap { file ->
                val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(file).getElementsByTagName("string")
                (0 until nodes.length).map { index ->
                    val node = nodes.item(index)
                    node.attributes.getNamedItem("name").nodeValue to
                        node.textContent.replace("\\'", "'").replace("\\\"", "\"")
                }
            }
            .toMap()

    val nameById: Map<Int, String> by lazy {
        R.string::class.java.fields.associate { it.getInt(null) to it.name }
    }
}

/** The real [BackupStrings] with the English texts of the app. */
internal fun englishBackupStrings(): BackupStrings {
    val texts = BackupStringResources.read("values")
    fun text(id: Int): String = texts.getValue(BackupStringResources.nameById.getValue(id))

    val context: Context = mockk(relaxed = true)
    every { context.getString(any()) } answers { text(firstArg()) }
    every { context.getString(any(), *anyVararg()) } answers {
        @Suppress("UNCHECKED_CAST")
        text(firstArg()).format(*(secondArg<Any>() as Array<Any?>))
    }
    return BackupStrings(context)
}
