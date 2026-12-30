package com.theveloper.pixelplay.presentation.components

import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.data.model.Song
import org.junit.jupiter.api.Test

class QueueReorderKeysTest {

    private val tracker = CommittedKeyTracker()

    private fun songs(vararg ids: String) = ids.map { Song.emptySong().copy(id = it) }

    private fun keys(
        songs: List<Song>,
        offset: Int = 0,
        expectedIds: List<String>? = null,
        previewKeys: List<Long>? = null
    ) = computeCommittedKeys(tracker, songs, offset, expectedIds, previewKeys)

    @Test
    fun `the same song twice gets two keys`() {
        assertThat(keys(songs("a", "b", "a"))).containsNoDuplicates()
    }

    @Test
    fun `rows keep the keys of the preview after a drop`() {
        val before = keys(songs("a", "b", "c", "b"))
        val preview = listOf(before[0], before[3], before[1], before[2])

        val after = keys(songs("a", "b", "b", "c"), expectedIds = listOf("a", "b", "b", "c"), previewKeys = preview)

        assertThat(after).isEqualTo(preview)
    }

    @Test
    fun `removing a song leaves the keys of the other rows alone`() {
        val before = keys(songs("a", "b", "c"))

        assertThat(keys(songs("a", "c"))).containsExactly(before[0], before[2]).inOrder()
    }

    @Test
    fun `a new song gets a key no row has used`() {
        val before = keys(songs("a", "b"))
        val after = keys(songs("a", "x", "b"))

        assertThat(after[0]).isEqualTo(before[0])
        assertThat(after[2]).isEqualTo(before[1])
        assertThat(before).doesNotContain(after[1])
    }
}
