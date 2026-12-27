package com.theveloper.pixelplay.presentation.viewmodel

import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.MainCoroutineExtension
import com.theveloper.pixelplay.data.model.SearchResultItem
import com.theveloper.pixelplay.data.repository.MusicRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainCoroutineExtension::class)
class SearchStateHolderTest {

    @Test
    fun `nothing found is only reported once the search is done`() = runTest {
        val holder = createHolder(results = emptyList())

        holder.performSearch("abc")
        advanceTimeBy(100)
        runCurrent()
        assertThat(holder.searchFoundNothing.value).isFalse()

        advanceTimeBy(400)
        runCurrent()
        assertThat(holder.searchFoundNothing.value).isTrue()
    }

    @Test
    fun `clearing the query takes back nothing found`() = runTest {
        val holder = createHolder(results = emptyList())
        holder.performSearch("abc")
        advanceTimeBy(500)
        runCurrent()

        holder.performSearch("")

        assertThat(holder.searchFoundNothing.value).isFalse()
    }

    @Test
    fun `a search with matches never reports nothing found`() = runTest {
        val holder = createHolder(results = listOf(mockk<SearchResultItem.SongItem>()))

        holder.performSearch("abc")
        advanceTimeBy(500)
        runCurrent()

        assertThat(holder.searchResults.value).hasSize(1)
        assertThat(holder.searchFoundNothing.value).isFalse()
    }

    private fun TestScope.createHolder(results: List<SearchResultItem>): SearchStateHolder {
        val repository = mockk<MusicRepository>()
        every { repository.searchAll(any(), any()) } returns flowOf(results)
        return SearchStateHolder(repository).apply {
            initialize(backgroundScope)
            runCurrent()
        }
    }
}
