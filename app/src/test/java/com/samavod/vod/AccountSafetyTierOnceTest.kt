package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Guards tierFor with a caller-computed completed flag: same tier, one regex less. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccountSafetyTierOnceTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test fun knownNamesKeepTheirTier() {
        assertEquals("FULL", AccountSafety.tierFor("SAMA SA 09", "TEMP", completed = true))
        assertEquals("TEMP", AccountSafety.tierFor("SAMASA34", "FULL", completed = false))
        assertEquals("FULL", AccountSafety.tierFor("Other", "FULL", completed = false))
        assertEquals("TEMP", AccountSafety.tierFor("Other", "TEMP", completed = false))
        // A name matching both patterns is completed first, exactly as before.
        assertEquals(
            AccountSafety.tierFor("SAMA SA 09 SAMASA34", "TEMP"),
            AccountSafety.tierFor(
                "SAMA SA 09 SAMASA34", "TEMP",
                AccountSafety.isCompleted("SAMA SA 09 SAMASA34")
            )
        )
    }

    @Test fun matchesTwoArgumentTierForOnRandomNames() {
        val random = Random(62)
        val parts = listOf(
            "SAMA", "sama", "SA", "sa", "SAMASA", "samasa", "09", "34", "7",
            "backup", "Personal", "", " ", "  ", "SAMA SA", "x"
        )
        val fallbacks = listOf("FULL", "TEMP", "OTHER", "")
        repeat(2_000) {
            val name = List(random.nextInt(0, 5)) { parts[random.nextInt(parts.size)] }
                .joinToString(if (random.nextBoolean()) " " else "")
            val fallback = fallbacks[random.nextInt(fallbacks.size)]
            assertEquals(
                AccountSafety.tierFor(name, fallback),
                AccountSafety.tierFor(name, fallback, AccountSafety.isCompleted(name))
            )
        }
    }

    // accounts() inlines SourceAccountPolicy.canonicalTier so the
    // completed flag is computed once; the listed tier/protection must
    // stay exactly what canonicalTier + isCompleted produced.
    @Test fun accountsListKeepsCanonicalTierAndProtection() {
        val db = ScanDatabase(context).also { database = it }
        db.saveSource("https://done.example", "")
        db.setAccount("https://done.example", "SAMA SA 09", "TEMP", false)
        db.saveSource("https://temp.example", "")
        db.setAccount("https://temp.example", "SAMASA34", "FULL", false)
        db.saveSource("https://plain.example", "")
        db.setAccount("https://plain.example", "Other", " temp ", false)

        val byName = db.accounts().associateBy { it.name }
        assertEquals("FULL", byName.getValue("SAMA SA 09").tier)
        assertTrue(byName.getValue("SAMA SA 09").protected)
        assertEquals("TEMP", byName.getValue("SAMASA34").tier)
        assertEquals("TEMP", byName.getValue("Other").tier)
    }
}
