package app.glose.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import app.glose.data.db.GloseDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class DatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), GloseDatabase::class.java)

    @Test
    fun schemasAreTestAssets() {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        for (v in 1..2) {
            try {
                assets.open("app.glose.data.db.GloseDatabase/$v.json").use { }
            } catch (e: IOException) {
                fail("Room schema $v.json is not an asset; check the debug assets source set in app/build.gradle.kts")
            }
        }
    }

    @Test
    fun migrates1To2KeepingRecordings() {
        val name = "migration-test"
        helper.createDatabase(name, 1).apply {
            execSQL(
                "INSERT INTO recording (id, createdAt, durationMs, audioPath, context, modeId, vocabulary, status, " +
                    "progress, transcribedUntilMs, failureReason, speakerStatus) " +
                    "VALUES (1, 5, 6, 'recordings/1.m4a', NULL, 1, '', 'READY', 100, 6, NULL, 'NONE')",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 2, true)
        db.query("SELECT durationMs FROM recording WHERE id = 1").use {
            assertTrue(it.moveToFirst())
            assertEquals(6L, it.getLong(0))
        }
        db.query("SELECT count(*) FROM speaker").use {
            assertTrue(it.moveToFirst())
            assertEquals(0, it.getInt(0))
        }
    }
}
