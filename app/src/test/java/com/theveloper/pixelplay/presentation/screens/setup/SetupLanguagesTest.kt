package com.theveloper.pixelplay.presentation.screens.setup

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.theveloper.pixelplay.data.preferences.AppLanguage
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.jupiter.api.Test

class SetupLanguagesTest {

    private val resDir = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }

    private fun elements(
        valuesDir: String,
        tag: String,
        file: String = "strings_screens.xml"
    ) = DocumentBuilderFactory.newInstance()
        .newDocumentBuilder()
        .parse(File(resDir, "$valuesDir/$file"))
        .getElementsByTagName(tag)
        .let { nodes -> (0 until nodes.length).map { nodes.item(it) as org.w3c.dom.Element } }

    private fun array(name: String): List<String> {
        val items = elements("values", "string-array").single { it.getAttribute("name") == name }
            .getElementsByTagName("item")
        return (0 until items.length).map { items.item(it).textContent }
    }

    private val greetingTags = array("setup_greeting_languages")

    @Test
    fun `every greeting has its language and its welcome texts`() {
        assertThat(array("setup_greetings")).hasSize(greetingTags.size)

        greetingTags.filter { it != "en" }.forEach { tag ->
            val names = elements("values-" + tag.replace("-", "-r"), "string").map { it.getAttribute("name") }
            assertWithMessage(tag).that(names).containsAtLeast(
                "setup_intro_body",
                "setup_lets_go",
                "setup_language_title",
                "setup_language_description"
            )
        }
    }

    @Test
    fun `every language that can be chosen greets the user`() {
        assertThat(greetingTags)
            .containsAtLeastElementsIn(AppLanguage.entries.map { it.tag }.filter { it.isNotEmpty() })
    }

    @Test
    fun `languages keep their own name in every translation`() {
        val translated = resDir.listFiles { dir -> dir.name.startsWith("values-") }.orEmpty()
            .filter { File(it, "strings_settings.xml").exists() }
            .flatMap { dir -> elements(dir.name, "string", "strings_settings.xml") }
            .map { it.getAttribute("name") }
            .filter { it.startsWith("settings_language_") && it != "settings_language_system" }

        assertThat(translated).isEmpty()
    }

    @Test
    fun `greeting starts in the language of the app and falls back to English`() {
        fun greetingFor(tag: String) = greetingTags[greetingIndex(greetingTags, Locale.forLanguageTag(tag))]

        assertThat(greetingFor("vi-VN")).isEqualTo("vi")
        assertThat(greetingFor("zh-CN")).isEqualTo("zh-CN")
        assertThat(greetingFor("id-ID")).isEqualTo("in")
        assertThat(greetingFor("ja-JP")).isEqualTo("en")
    }

    @Test
    fun `the language is asked right after the welcome`() {
        assertThat(SetupPage.WELCOME.next).isEqualTo(SetupPage.LANGUAGE)
        assertThat(SetupPage.LANGUAGE.next).isEqualTo(SetupPage.PERMISSIONS)
    }
}
