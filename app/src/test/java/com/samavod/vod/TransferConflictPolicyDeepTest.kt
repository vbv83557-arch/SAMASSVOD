package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/**
 * Item 15 gap 51: deep edges of [TransferConflictPolicy] and
 * [TransferRenamePlanner] beyond the happy paths in
 * TransferConflictPolicyTest. Quirks are pinned as-is, not fixed here.
 */
class TransferConflictPolicyDeepTest {

    private fun resolve(
        current: String,
        action: TransferConflictAction,
        newName: String? = null,
        confirmed: Boolean = false,
        destination: Set<String> = setOf("movie.mkv")
    ): TransferConflictResolution = TransferConflictPolicy.resolve(
        current,
        TransferConflictDecision(action, newName, confirmed),
        destination
    )

    @Test
    fun skipAndCancelIgnoreEveryOtherField() {
        // Confirmation, a proposed name, an empty destination listing, and
        // even an unsafe current name never change SKIP/CANCEL: they are
        // explicit non-mutating outcomes decided before any validation.
        assertEquals(
            TransferConflictResolution.Skip,
            resolve("../unsafe", TransferConflictAction.SKIP, newName = "x.mkv", confirmed = true, destination = emptySet())
        )
        assertEquals(
            TransferConflictResolution.Cancel,
            resolve("", TransferConflictAction.CANCEL, newName = null, confirmed = true, destination = emptySet())
        )
    }

    @Test
    fun replaceProceedsWithCurrentNameVerbatim() {
        // The confirmed REPLACE target is the current spelling exactly as
        // listed (padding and case kept), the proposed name is ignored, and
        // an empty destination listing does not block it.
        assertEquals(
            TransferConflictResolution.Proceed(" Movie.MKV ", replaceExisting = true),
            resolve(
                " Movie.MKV ", TransferConflictAction.REPLACE,
                newName = "other.mkv", confirmed = true, destination = emptySet()
            )
        )
    }

    @Test
    fun unconfirmedReplaceRejectsEvenWhenDestinationListingIsEmpty() {
        // Replacement is never inferred from an empty/stale listing.
        assertEquals(
            TransferConflictResolution.Reject("Replacing an existing destination requires explicit confirmation"),
            resolve("movie.mkv", TransferConflictAction.REPLACE, destination = emptySet())
        )
    }

    @Test
    fun renameWithMissingOrBlankNameIsInvalid() {
        listOf<String?>(null, "", "   ", "\t").forEach { name ->
            assertEquals(
                "newName=$name",
                TransferConflictResolution.Reject("The replacement name is invalid"),
                resolve("movie.mkv", TransferConflictAction.RENAME, newName = name)
            )
        }
        // Decision defaults: no name, unconfirmed.
        assertEquals(
            TransferConflictResolution.Reject("The replacement name is invalid"),
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.RENAME),
                setOf("movie.mkv")
            )
        )
    }

    @Test
    fun renameTrimsCandidateAndIgnoresConfirmationFlag() {
        assertEquals(
            TransferConflictResolution.Proceed("movie-copy.mkv", replaceExisting = false),
            resolve("movie.mkv", TransferConflictAction.RENAME, newName = "  movie-copy.mkv  ")
        )
        assertEquals(
            TransferConflictResolution.Proceed("movie-copy.mkv", replaceExisting = false),
            resolve("movie.mkv", TransferConflictAction.RENAME, newName = "movie-copy.mkv", confirmed = true)
        )
    }

    @Test
    fun renameToSameNameBeatsDestinationExists() {
        // Same-name (case/padding only) is reported before the destination
        // check, even when the destination listing contains the candidate.
        assertEquals(
            TransferConflictResolution.Reject("Choose a name different from the conflicting destination"),
            resolve(
                "movie.mkv", TransferConflictAction.RENAME,
                newName = " MOVIE.mkv ", destination = setOf("movie.mkv", "MOVIE.mkv")
            )
        )
    }

    @Test
    fun invalidRenameBeatsSameNameAndExists() {
        // Validation runs first: a separator/reserved/percent-encoded twin
        // of the current name is "invalid", not "choose a different name".
        listOf("movie.mkv/", "movie%2Fcopy.mkv", "CON.mkv", "movie.mkv.", "...").forEach { name ->
            assertEquals(
                name,
                TransferConflictResolution.Reject("The replacement name is invalid"),
                resolve("movie.mkv", TransferConflictAction.RENAME, newName = name)
            )
        }
    }

    @Test
    fun renameIdentityFoldsOnlyTrimAndCase() {
        // No Arabic teh-marbuta/heh folding and no ß/ss folding in nameKey:
        // both candidates are distinct destinations and proceed. Pinned.
        assertEquals(
            TransferConflictResolution.Proceed("مدرسه.mkv", replaceExisting = false),
            resolve("movie.mkv", TransferConflictAction.RENAME, newName = "مدرسه.mkv", destination = setOf("مدرسة.mkv"))
        )
        assertEquals(
            TransferConflictResolution.Proceed("straße.mkv", replaceExisting = false),
            resolve("movie.mkv", TransferConflictAction.RENAME, newName = "straße.mkv", destination = setOf("strasse.mkv"))
        )
        // Inner spacing is identity too.
        assertEquals(
            TransferConflictResolution.Proceed("movie  copy.mkv", replaceExisting = false),
            resolve("movie.mkv", TransferConflictAction.RENAME, newName = "movie  copy.mkv", destination = setOf("movie copy.mkv"))
        )
    }

    @Test
    fun nameKeyTrimsAndLowercasesOnly() {
        assertEquals("movie copy.mkv", TransferConflictPolicy.nameKey("  Movie Copy.MKV "))
        assertEquals("", TransferConflictPolicy.nameKey("   "))
        assertEquals("مدرسة.mkv", TransferConflictPolicy.nameKey(" مدرسة.mkv "))
    }

    @Test
    fun renameByteLimitIsUtf8BytesNotCharacters() {
        // 251 ASCII + ".mkv" = 255 bytes exactly: allowed.
        val atLimit = "a".repeat(251) + ".mkv"
        assertEquals(
            TransferConflictResolution.Proceed(atLimit, replaceExisting = false),
            resolve("movie.mkv", TransferConflictAction.RENAME, newName = atLimit)
        )
        // 252 ASCII + ".mkv" = 256 bytes: invalid.
        assertEquals(
            TransferConflictResolution.Reject("The replacement name is invalid"),
            resolve("movie.mkv", TransferConflictAction.RENAME, newName = "a".repeat(252) + ".mkv")
        )
        // Arabic letters are 2 UTF-8 bytes: 126 of them + ".mkv" = 256.
        assertEquals(
            TransferConflictResolution.Reject("The replacement name is invalid"),
            resolve("movie.mkv", TransferConflictAction.RENAME, newName = "م".repeat(126) + ".mkv")
        )
    }

    @Test
    fun plannerReturnsTrimmedFreeNameAndHandlesDotfileExtension() {
        assertEquals("new.mkv", TransferRenamePlanner.suggestAvailableName("  new.mkv  ", emptySet()))
        // ".mkv" has its dot at index 0, so there is no extension split:
        // the suffix lands after the whole name. Pinned.
        assertEquals(".mkv (1)", TransferRenamePlanner.suggestAvailableName(".mkv", setOf(".mkv")))
        // A name that is only an extension-like suffix with a stem splits.
        assertEquals("a (1).mkv", TransferRenamePlanner.suggestAvailableName("a.mkv", setOf("A.MKV")))
    }

    @Test
    fun plannerRejectsUnsafeCurrentNames() {
        listOf("", "   ", "folder/movie.mkv", "movie.mkv.", "..", "CON.txt", "a".repeat(256)).forEach { name ->
            try {
                TransferRenamePlanner.suggestAvailableName(name, emptySet())
                fail("expected IllegalArgumentException for '$name'")
            } catch (expected: IllegalArgumentException) {
                assertEquals("Unsafe name", expected.message)
            }
        }
    }

    @Test
    fun plannerFillsLowestGapNumerically() {
        // (1)..(9) taken in mixed case/padding: the next is (10), and a
        // free (2) is filled before any higher number is considered.
        val taken = mutableSetOf("movie.mkv")
        for (n in 1..9) taken += if (n % 2 == 0) " MOVIE ($n).MKV " else "movie ($n).mkv"
        assertEquals("movie (10).mkv", TransferRenamePlanner.suggestAvailableName("movie.mkv", taken))
        assertEquals(
            "movie (2).mkv",
            TransferRenamePlanner.suggestAvailableName(
                "movie.mkv", setOf("movie.mkv", "movie (1).mkv", "movie (3).mkv")
            )
        )
    }

    @Test
    fun batchPlanningReservesPlannedNamesAgainstLaterOriginals() {
        // Empty batch plans nothing; order is preserved; a free first name
        // is kept and its case-twin renamed; and a planned name blocks a
        // later original that literally asks for it. Pinned.
        assertEquals(emptyList<String>(), TransferRenamePlanner.planBatchNames(emptyList(), setOf("a.txt")))
        assertEquals(
            listOf("a.txt", "A (1).txt", "b.txt"),
            TransferRenamePlanner.planBatchNames(listOf("a.txt", "A.txt", "b.txt"), emptySet())
        )
        assertEquals(
            listOf("a (1).txt", "a (1) (1).txt"),
            TransferRenamePlanner.planBatchNames(listOf("a.txt", "a (1).txt"), setOf("a.txt"))
        )
    }

    @Test
    fun batchPlanningFailsWholeBatchOnUnsafeName() {
        // No partial plan is returned: an unsafe later name throws even
        // though earlier names planned fine.
        try {
            TransferRenamePlanner.planBatchNames(listOf("a.txt", "folder/b.txt"), emptySet())
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertEquals("Unsafe name", expected.message)
        }
    }
}
