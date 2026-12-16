package com.theveloper.pixelplay.utils

import android.content.Context
import android.os.storage.StorageVolume
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class StorageUtilsTest {

    @Test
    fun determineStorageType_passesNonNullContextToGetDescriptionAndClassifiesUsb() {
        val context = mockk<Context>(relaxed = true)
        val volume = mockk<StorageVolume> {
            every { isPrimary } returns false
            every { isRemovable } returns true
            every { getDescription(null) } throws NullPointerException("null context")
            every { getDescription(context) } returns "SanDisk USB OTG Drive"
        }

        val type = StorageUtils.determineStorageType(context, volume)

        assertThat(type).isEqualTo(StorageType.USB)
        verify(exactly = 1) { volume.getDescription(context) }
    }

    @Test
    fun determineStorageType_classifiesSdCardAndInternal() {
        val context = mockk<Context>(relaxed = true)
        val sdVolume = mockk<StorageVolume> {
            every { isPrimary } returns false
            every { isRemovable } returns true
            every { getDescription(context) } returns "SD Card"
        }
        val primaryVolume = mockk<StorageVolume> {
            every { isPrimary } returns true
            every { isRemovable } returns false
        }

        assertThat(StorageUtils.determineStorageType(context, sdVolume)).isEqualTo(StorageType.SD_CARD)
        assertThat(StorageUtils.determineStorageType(context, primaryVolume)).isEqualTo(StorageType.INTERNAL)
    }
}
