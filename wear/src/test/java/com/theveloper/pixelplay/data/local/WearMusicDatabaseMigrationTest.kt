package com.theveloper.pixelplay.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.google.common.truth.Truth.assertThat
import com.theveloper.pixelplay.di.WearModule
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.Test

class WearMusicDatabaseMigrationTest {

    @Test
    fun wearModule_registersAllMigrationsFrom1To5() {
        val migrations = WearModule.MIGRATIONS.toList()

        assertThat(migrations).containsExactly(
            WearMusicDatabase.MIGRATION_1_2,
            WearMusicDatabase.MIGRATION_2_3,
            WearMusicDatabase.MIGRATION_3_4,
            WearMusicDatabase.MIGRATION_4_5,
        ).inOrder()
    }

    @Test
    fun migration1To2_addsPaletteSeedColumn() {
        val db = mockk<SupportSQLiteDatabase>()
        every { db.execSQL(any()) } just runs

        WearMusicDatabase.MIGRATION_1_2.migrate(db)

        verify(exactly = 1) {
            db.execSQL("ALTER TABLE local_songs ADD COLUMN paletteSeedArgb INTEGER")
        }
    }

    @Test
    fun migration2To3_addsArtworkPathColumn() {
        val db = mockk<SupportSQLiteDatabase>()
        every { db.execSQL(any()) } just runs

        WearMusicDatabase.MIGRATION_2_3.migrate(db)

        verify(exactly = 1) {
            db.execSQL("ALTER TABLE local_songs ADD COLUMN artworkPath TEXT")
        }
    }

    @Test
    fun migration3To4_addsThemePaletteJsonColumn() {
        val db = mockk<SupportSQLiteDatabase>()
        every { db.execSQL(any()) } just runs

        WearMusicDatabase.MIGRATION_3_4.migrate(db)

        verify(exactly = 1) {
            db.execSQL("ALTER TABLE local_songs ADD COLUMN themePaletteJson TEXT")
        }
    }

    @Test
    fun migration4To5_addsFavoriteColumnsWithDefaultZero() {
        val db = mockk<SupportSQLiteDatabase>()
        every { db.execSQL(any()) } just runs

        WearMusicDatabase.MIGRATION_4_5.migrate(db)

        verify(exactly = 1) {
            db.execSQL("ALTER TABLE local_songs ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE local_songs ADD COLUMN favoriteSyncPending INTEGER NOT NULL DEFAULT 0")
        }
    }
}
