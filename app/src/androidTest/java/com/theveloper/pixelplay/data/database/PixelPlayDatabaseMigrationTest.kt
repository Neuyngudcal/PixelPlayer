package com.theveloper.pixelplay.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PixelPlayDatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PixelPlayDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @After
    fun tearDown() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (version in 25..43) {
            context.deleteDatabase(databaseNameFor(version))
        }
        context.deleteDatabase(DB_NAME_33_TO_34)
        context.deleteDatabase(DB_NAME_23_TO_24_DRIFTED)
        context.deleteDatabase(DB_NAME_35_TO_36)
        context.deleteDatabase(DB_NAME_39_TO_40)
        context.deleteDatabase(DB_NAME_42_TO_43)
        context.deleteDatabase(DB_NAME_43_TO_44)
    }

    @Test
    fun migrateEveryExportedSchemaToLatest() {
        for (startVersion in 25..43) {
            helper.createDatabase(databaseNameFor(startVersion), startVersion).close()

            helper.runMigrationsAndValidate(
                databaseNameFor(startVersion),
                PixelPlayDatabaseVersion.LATEST,
                true,
                *ALL_MIGRATIONS
            ).close()
        }
    }

    @Test
    fun migration33To34AddsArtistsJsonColumnToSongs() {
        helper.createDatabase(DB_NAME_33_TO_34, 33).close()

        helper.runMigrationsAndValidate(
            DB_NAME_33_TO_34,
            34,
            true,
            PixelPlayDatabase.MIGRATION_33_34
        ).let { db ->
            val cursor = db.query("PRAGMA table_info(`songs`)")
            try {
                val nameIndex = cursor.getColumnIndex("name")
                val defaultValueIndex = cursor.getColumnIndex("dflt_value")
                var foundArtistsJson = false
                var defaultValue: String? = null

                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIndex) == "artists_json") {
                        foundArtistsJson = true
                        defaultValue = cursor.getString(defaultValueIndex)
                        break
                    }
                }

                assertTrue(foundArtistsJson)
                assertEquals("NULL", defaultValue)
            } finally {
                cursor.close()
                db.close()
            }
        }
    }

    @Test
    fun migration23To24RepairsSongsWithoutDateAddedBeforeCreatingIndexes() {
        val openHelper = createDriftedVersion23Database(DB_NAME_23_TO_24_DRIFTED)
        val db = openHelper.writableDatabase

        try {
            PixelPlayDatabase.MIGRATION_23_24.migrate(db)

            val columns = db.tableColumns("songs")
            assertTrue("date_added" in columns)

            db.query("SELECT date_added FROM songs WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0L, cursor.getLong(0))
            }

            db.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_songs_date_added'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("index_songs_date_added", cursor.getString(0))
            }
        } finally {
            db.close()
            openHelper.close()
        }
    }

    @Test
    fun migration35To36AddsSongsFtsTable() {
        helper.createDatabase(DB_NAME_35_TO_36, 35).close()

        helper.runMigrationsAndValidate(
            DB_NAME_35_TO_36,
            36,
            true,
            PixelPlayDatabase.MIGRATION_35_36
        ).let { db ->
            val cursor = db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'songs_fts'")
            try {
                assertTrue(cursor.moveToFirst())
                assertEquals("songs_fts", cursor.getString(0))
            } finally {
                cursor.close()
                db.close()
            }
        }
    }

    @Test
    fun migration39To40AddsCompositeSongIndexes() {
        helper.createDatabase(DB_NAME_39_TO_40, 39).close()

        helper.runMigrationsAndValidate(
            DB_NAME_39_TO_40,
            40,
            true,
            PixelPlayDatabase.MIGRATION_39_40
        ).let { db ->
            try {
                val indexes = db.tableIndexes("songs")
                assertTrue("index_songs_parent_directory_path_source_type_album_id" in indexes)
                assertTrue("index_songs_parent_directory_path_source_type_id" in indexes)
            } finally {
                db.close()
            }
        }
    }

    private fun databaseNameFor(startVersion: Int): String = "migration-test-$startVersion"

    private fun createDriftedVersion23Database(
        databaseName: String
    ): SupportSQLiteOpenHelper {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(databaseName)

        val callback = object : SupportSQLiteOpenHelper.Callback(23) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS songs (
                            id INTEGER NOT NULL PRIMARY KEY,
                            title TEXT NOT NULL,
                            artist_name TEXT NOT NULL,
                            artist_id INTEGER NOT NULL,
                            album_artist TEXT,
                            album_name TEXT NOT NULL,
                            album_id INTEGER NOT NULL,
                            content_uri_string TEXT NOT NULL,
                            album_art_uri_string TEXT,
                            duration INTEGER NOT NULL,
                            genre TEXT,
                            file_path TEXT NOT NULL,
                            parent_directory_path TEXT NOT NULL,
                            is_favorite INTEGER NOT NULL DEFAULT 0,
                            lyrics TEXT DEFAULT null,
                            track_number INTEGER NOT NULL DEFAULT 0,
                            year INTEGER NOT NULL DEFAULT 0,
                            mime_type TEXT,
                            bitrate INTEGER,
                            sample_rate INTEGER,
                            telegram_chat_id INTEGER,
                            telegram_file_id INTEGER
                        )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                        INSERT INTO songs (
                            id,
                            title,
                            artist_name,
                            artist_id,
                            album_artist,
                            album_name,
                            album_id,
                            content_uri_string,
                            album_art_uri_string,
                            duration,
                            genre,
                            file_path,
                            parent_directory_path,
                            is_favorite,
                            lyrics,
                            track_number,
                            year,
                            mime_type,
                            bitrate,
                            sample_rate,
                            telegram_chat_id,
                            telegram_file_id
                        ) VALUES (
                            1,
                            'Song',
                            'Artist',
                            10,
                            NULL,
                            'Album',
                            20,
                            'content://song/1',
                            NULL,
                            180000,
                            NULL,
                            '/music/song.mp3',
                            '/music',
                            0,
                            NULL,
                            1,
                            2024,
                            'audio/mpeg',
                            320000,
                            44100,
                            NULL,
                            NULL
                        )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS favorites (
                            songId INTEGER NOT NULL PRIMARY KEY,
                            isFavorite INTEGER NOT NULL,
                            timestamp INTEGER NOT NULL
                        )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS song_engagements (
                            song_id TEXT NOT NULL PRIMARY KEY,
                            play_count INTEGER NOT NULL DEFAULT 0,
                            total_play_duration_ms INTEGER NOT NULL DEFAULT 0,
                            last_played_timestamp INTEGER NOT NULL DEFAULT 0
                        )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(
                db: SupportSQLiteDatabase,
                oldVersion: Int,
                newVersion: Int
            ) = Unit
        }

        return FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(databaseName)
                .callback(callback)
                .build()
        )
    }

    private fun SupportSQLiteDatabase.tableColumns(tableName: String): Set<String> {
        val columns = mutableSetOf<String>()
        query("PRAGMA table_info(`$tableName`)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                columns += cursor.getString(nameIndex)
            }
        }
        return columns
    }

    private fun SupportSQLiteDatabase.tableIndexes(tableName: String): Set<String> {
        val indexes = mutableSetOf<String>()
        query("PRAGMA index_list(`$tableName`)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                indexes += cursor.getString(nameIndex)
            }
        }
        return indexes
    }

    @Test
    fun migration42To43ReplacesThemeTableWithSeedCache() {
        helper.createDatabase(DB_NAME_42_TO_43, 42).close()

        helper.runMigrationsAndValidate(
            DB_NAME_42_TO_43,
            43,
            true,
            PixelPlayDatabase.MIGRATION_42_43
        ).use { db ->
            val columns = db.tableColumns("album_art_themes")
            assertEquals(setOf("albumArtUriString", "seedColorArgb", "algorithmVersion"), columns)
        }
    }

    @Test
    fun migration43To44ShiftsGDriveIdsWithoutBreakingQqMusic() {
        val gdriveArtistPrimaryOld = -8_000_000_001_000L
        val gdriveArtistSecondaryOld = -8_000_000_002_000L
        val gdriveAlbumOld = -7_000_000_001_000L
        val gdriveSongOld = -6_000_000_001_000L

        val gdriveArtistPrimaryNew = -17_000_000_001_000L
        val gdriveArtistSecondaryNew = -17_000_000_002_000L
        val gdriveAlbumNew = -16_000_000_001_000L
        val gdriveSongNew = -15_000_000_001_000L

        val qqArtistId = -8_000_000_009_000L
        val qqAlbumId = -7_000_000_009_000L
        val qqSongId = -6_000_000_009_000L

        helper.createDatabase(DB_NAME_43_TO_44, 43).apply {
            PixelPlayDatabase.installFavoriteSyncTriggers(this)
            PixelPlayDatabase.installSongsSearchSyncTriggers(this)

            execSQL("INSERT INTO artists (id, name, track_count) VALUES ($gdriveArtistPrimaryOld, 'GDrive Primary', 1)")
            execSQL("INSERT INTO artists (id, name, track_count) VALUES ($gdriveArtistSecondaryOld, 'GDrive Guest', 1)")
            execSQL("INSERT INTO artists (id, name, track_count) VALUES ($qqArtistId, 'QQ Artist', 1)")

            execSQL(
                "INSERT INTO albums (id, title, artist_name, artist_id, song_count, date_added, year) " +
                    "VALUES ($gdriveAlbumOld, 'GDrive Album', 'GDrive Primary', $gdriveArtistPrimaryOld, 1, 1000, 2024)"
            )
            execSQL(
                "INSERT INTO albums (id, title, artist_name, artist_id, song_count, date_added, year) " +
                    "VALUES ($qqAlbumId, 'QQ Album', 'QQ Artist', $qqArtistId, 1, 1000, 2024)"
            )

            execSQL(
                """
                    INSERT INTO songs (
                        id, title, artist_name, artist_id, album_name, album_id, content_uri_string,
                        duration, file_path, parent_directory_path, is_favorite, source_type
                    ) VALUES (
                        $gdriveSongOld, 'GDrive Track', 'GDrive Primary', $gdriveArtistPrimaryOld, 'GDrive Album',
                        $gdriveAlbumOld, 'gdrive://file1', 180000, '', '/Cloud/GoogleDrive', 1, 3
                    )
                """.trimIndent()
            )
            execSQL(
                """
                    INSERT INTO songs (
                        id, title, artist_name, artist_id, album_name, album_id, content_uri_string,
                        duration, file_path, parent_directory_path, is_favorite, source_type
                    ) VALUES (
                        $qqSongId, 'QQ Track', 'QQ Artist', $qqArtistId, 'QQ Album',
                        $qqAlbumId, 'qqmusic://mid9', 200000, '', '/Cloud/QQMusic', 1, 4
                    )
                """.trimIndent()
            )

            execSQL("INSERT INTO song_artist_cross_ref (song_id, artist_id, is_primary) VALUES ($gdriveSongOld, $gdriveArtistPrimaryOld, 1)")
            execSQL("INSERT INTO song_artist_cross_ref (song_id, artist_id, is_primary) VALUES ($gdriveSongOld, $gdriveArtistSecondaryOld, 0)")
            execSQL("INSERT INTO song_artist_cross_ref (song_id, artist_id, is_primary) VALUES ($qqSongId, $qqArtistId, 1)")

            execSQL("INSERT INTO favorites (songId, isFavorite, timestamp) VALUES ($gdriveSongOld, 1, 12345)")
            execSQL("INSERT INTO favorites (songId, isFavorite, timestamp) VALUES ($qqSongId, 1, 12345)")
            execSQL("INSERT INTO lyrics (songId, content, isSynced, source) VALUES ($gdriveSongOld, '[00:01.00]Hello', 1, 'manual')")
            execSQL("INSERT INTO playlists (id, name, created_at, last_modified, is_ai_generated, is_queue_generated, source) VALUES ('pl_1', 'Mix', 100, 100, 0, 0, 'LOCAL')")
            execSQL("INSERT INTO playlist_songs (playlist_id, song_id, sort_order) VALUES ('pl_1', '$gdriveSongOld', 0)")
            execSQL("INSERT INTO playlist_songs (playlist_id, song_id, sort_order) VALUES ('pl_1', '$qqSongId', 1)")
            execSQL("INSERT INTO song_engagements (song_id, play_count, total_play_duration_ms, last_played_timestamp) VALUES ('$gdriveSongOld', 7, 50000, 999)")
            execSQL("INSERT INTO song_engagements (song_id, play_count, total_play_duration_ms, last_played_timestamp) VALUES ('$qqSongId', 3, 20000, 888)")
            execSQL(
                "INSERT INTO transition_rules (playlistId, fromTrackId, toTrackId, mode, durationMs, curveIn, curveOut) " +
                    "VALUES ('pl_1', '$gdriveSongOld', '$qqSongId', 'OVERLAP', 3000, 'LINEAR', 'LINEAR')"
            )
            close()
        }

        helper.runMigrationsAndValidate(
            DB_NAME_43_TO_44,
            44,
            true,
            PixelPlayDatabase.MIGRATION_43_44
        ).use { db ->
            db.query("SELECT id, artist_id, album_id, is_favorite FROM songs WHERE source_type = 3").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(gdriveSongNew, c.getLong(0))
                assertEquals(gdriveArtistPrimaryNew, c.getLong(1))
                assertEquals(gdriveAlbumNew, c.getLong(2))
                assertEquals(1, c.getInt(3))
            }
            db.query("SELECT COUNT(*) FROM songs WHERE id = $gdriveSongOld").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
            db.query("SELECT id, artist_id FROM albums WHERE id = $gdriveAlbumNew").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(gdriveArtistPrimaryNew, c.getLong(1))
            }
            db.query("SELECT COUNT(*) FROM song_artist_cross_ref WHERE song_id = $gdriveSongNew AND artist_id IN ($gdriveArtistPrimaryNew, $gdriveArtistSecondaryNew)").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(2, c.getInt(0))
            }
            db.query("SELECT isFavorite FROM favorites WHERE songId = $gdriveSongNew").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT content FROM lyrics WHERE songId = $gdriveSongNew").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("[00:01.00]Hello", c.getString(0))
            }
            db.query("SELECT song_id FROM playlist_songs WHERE playlist_id = 'pl_1' ORDER BY sort_order ASC").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(gdriveSongNew.toString(), c.getString(0))
                assertTrue(c.moveToNext())
                assertEquals(qqSongId.toString(), c.getString(0))
            }
            db.query("SELECT play_count FROM song_engagements WHERE song_id = '$gdriveSongNew'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(7, c.getInt(0))
            }
            db.query("SELECT fromTrackId, toTrackId FROM transition_rules WHERE playlistId = 'pl_1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(gdriveSongNew.toString(), c.getString(0))
                assertEquals(qqSongId.toString(), c.getString(1))
            }
            // Verify QQ Music rows remain intact on 6T/7T/8T.
            db.query("SELECT id, artist_id, album_id, is_favorite FROM songs WHERE source_type = 4").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(qqSongId, c.getLong(0))
                assertEquals(qqArtistId, c.getLong(1))
                assertEquals(qqAlbumId, c.getLong(2))
                assertEquals(1, c.getInt(3))
            }
        }
    }

    @Test
    fun migration44To45DropsCloudTablesAndPreservesLocalSongs() {
        helper.createDatabase(DB_NAME_44_TO_45, 44).apply {
            PixelPlayDatabase.installFavoriteSyncTriggers(this)
            PixelPlayDatabase.installSongsSearchSyncTriggers(this)

            execSQL("INSERT INTO artists (id, name, track_count) VALUES (1, 'Local Artist', 1)")
            execSQL("INSERT INTO artists (id, name, track_count) VALUES (-8000000001000, 'QQ Artist', 1)")
            execSQL(
                "INSERT INTO albums (id, title, artist_name, artist_id, song_count, date_added, year) " +
                    "VALUES (10, 'Local Album', 'Local Artist', 1, 1, 1000, 2024)"
            )
            execSQL(
                "INSERT INTO albums (id, title, artist_name, artist_id, song_count, date_added, year) " +
                    "VALUES (-7000000001000, 'QQ Album', 'QQ Artist', -8000000001000, 1, 1000, 2024)"
            )
            execSQL(
                """
                    INSERT INTO songs (
                        id, title, artist_name, artist_id, album_name, album_id, content_uri_string,
                        duration, file_path, parent_directory_path, is_favorite, source_type
                    ) VALUES (
                        100, 'Local Track', 'Local Artist', 1, 'Local Album',
                        10, 'content://media/external/audio/media/100', 180000, '/music/local.mp3', '/music', 1, 0
                    )
                """.trimIndent()
            )
            execSQL(
                """
                    INSERT INTO songs (
                        id, title, artist_name, artist_id, album_name, album_id, content_uri_string,
                        duration, file_path, parent_directory_path, is_favorite, source_type
                    ) VALUES (
                        -6000000001000, 'QQ Track', 'QQ Artist', -8000000001000, 'QQ Album',
                        -7000000001000, 'qqmusic://mid1', 200000, '', '/Cloud/QQMusic', 1, 4
                    )
                """.trimIndent()
            )
            execSQL("INSERT INTO favorites (songId, isFavorite, timestamp) VALUES (100, 1, 1234)")
            execSQL("INSERT INTO favorites (songId, isFavorite, timestamp) VALUES (-6000000001000, 1, 1234)")
            close()
        }

        helper.runMigrationsAndValidate(DB_NAME_44_TO_45, 45, true, *ALL_MIGRATIONS).use { db ->
            val cloudTables = listOf(
                "telegram_songs", "telegram_channels", "telegram_topics",
                "netease_songs", "netease_playlists",
                "gdrive_songs", "gdrive_folders",
                "qqmusic_songs", "qqmusic_playlists",
                "navidrome_songs", "navidrome_playlists",
                "jellyfin_songs", "jellyfin_playlists"
            )
            cloudTables.forEach { table ->
                db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { c ->
                    assertEquals(0, c.count)
                }
            }
            db.query("SELECT id FROM songs").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(100L, c.getLong(0))
                assertEquals(1, c.count)
            }
            db.query("SELECT songId FROM favorites").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(100L, c.getLong(0))
                assertEquals(1, c.count)
            }
        }
    }

    private object PixelPlayDatabaseVersion {
        const val LATEST = 45
    }

    companion object {
        private const val DB_NAME_23_TO_24_DRIFTED = "migration-test-23-to-24-drifted"
        private const val DB_NAME_33_TO_34 = "migration-test-33-to-34"
        private const val DB_NAME_35_TO_36 = "migration-test-35-to-36"
        private const val DB_NAME_39_TO_40 = "migration-test-39-to-40"
        private const val DB_NAME_42_TO_43 = "migration-test-42-to-43"
        private const val DB_NAME_43_TO_44 = "migration-test-43-to-44"
        private const val DB_NAME_44_TO_45 = "migration-test-44-to-45"

        private val ALL_MIGRATIONS = arrayOf(
            PixelPlayDatabase.MIGRATION_25_26,
            PixelPlayDatabase.MIGRATION_26_27,
            PixelPlayDatabase.MIGRATION_27_28,
            PixelPlayDatabase.MIGRATION_28_29,
            PixelPlayDatabase.MIGRATION_29_30,
            PixelPlayDatabase.MIGRATION_30_31,
            PixelPlayDatabase.MIGRATION_31_32,
            PixelPlayDatabase.MIGRATION_32_33,
            PixelPlayDatabase.MIGRATION_33_34,
            PixelPlayDatabase.MIGRATION_34_35,
            PixelPlayDatabase.MIGRATION_35_36,
            PixelPlayDatabase.MIGRATION_36_37,
            PixelPlayDatabase.MIGRATION_37_38,
            PixelPlayDatabase.MIGRATION_38_39,
            PixelPlayDatabase.MIGRATION_39_40,
            PixelPlayDatabase.MIGRATION_40_41,
            PixelPlayDatabase.MIGRATION_41_42,
            PixelPlayDatabase.MIGRATION_42_43,
            PixelPlayDatabase.MIGRATION_43_44,
            PixelPlayDatabase.MIGRATION_44_45
        )
    }
}
