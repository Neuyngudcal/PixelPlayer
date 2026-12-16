package com.theveloper.pixelplay.utils

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class LyricsUtilsKugouBomTest {

    @Test
    fun parseLyrics_parsesKugouLyricsStartingWithUtf8Bom() {
        val kugouWithBom = "\uFEFF[1500,2000]<0,500,0>Hello <500,500,0>world\n" +
            "[4000,1500]<0,600,0>Next <600,600,0>line"

        val parsed = LyricsUtils.parseLyrics(kugouWithBom)

        val synced = requireNotNull(parsed.synced)
        assertThat(synced).hasSize(2)
        assertThat(synced[0].time).isEqualTo(1_500)
        assertThat(synced[0].line).isEqualTo("Hello world")
        assertThat(synced[0].words?.map { it.word }).containsExactly("Hello", "world").inOrder()
        assertThat(synced[1].time).isEqualTo(4_000)
    }

    @Test
    fun parseLyrics_appliesOffsetHeaderWhenLrcStartsWithUtf8Bom() {
        val lrcWithBomAndOffset = "\uFEFF[offset:+500]\n[00:01.00]Line one"

        val parsed = LyricsUtils.parseLyrics(lrcWithBomAndOffset)

        val synced = requireNotNull(parsed.synced)
        assertThat(synced).hasSize(1)
        assertThat(synced[0].time).isEqualTo(1_500)
        assertThat(synced[0].line).isEqualTo("Line one")
    }
}
