package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 49: deep edges of [ManualTransferRenamePolicy] beyond the
 * happy-path accept/reject coverage in [ManualTransferRenamePolicyTest].
 * The padded-taken, unreserved-suggestion and 255-byte suggestion quirks
 * first pinned here are fixed; the tests below pin the corrected
 * behaviour, and the remaining quirks are documented inline as-is.
 */
class ManualTransferRenamePolicyDeepTest {

    private fun conflict(
        name: String,
        reason: BulkTransferConflictReason =
            BulkTransferConflictReason.DESTINATION_EXISTS
    ) = BulkTransferConflict(
        RemoteEntry(name, "/dest/$name", false, 1L, ""),
        reason
    )

    private fun request(
        name: String,
        proposed: String?,
        reason: BulkTransferConflictReason =
            BulkTransferConflictReason.DESTINATION_EXISTS
    ) = ManualRenameRequest(conflict(name, reason), proposed)

    @Test
    fun emptyPlanIsVacuouslyAllAccepted() {
        val plan = ManualTransferRenamePolicy.plan(emptyList(), setOf("a.mkv"))
        assertTrue(plan.entries.isEmpty())
        assertTrue(plan.allAccepted)
        assertTrue(plan.rejected.isEmpty())
    }

    @Test
    fun nullProposalIsBlankAndSuggestionFallsBackToFreeOriginal() {
        // Quirk: the suggestion is derived from the original name, not the
        // rejected proposal, so a blank proposal for a name that is not
        // actually taken suggests keeping the original as-is.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(request("a.mkv", null)),
            destinationNames = emptySet()
        )
        assertEquals(ManualRenameRejection.BLANK, plan.entries[0].rejection)
        assertEquals("a.mkv", plan.entries[0].suggestedName)
        assertFalse(plan.entries[0].accepted)
    }

    @Test
    fun paddedDestinationOrAllowedNamesBlock() {
        // Taken names are trimmed before lowercasing, like the preflight
        // name identity: a destination or allowed name listed padded
        // blocks its trimmed spelling exactly as the unpadded one does.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request("a.mkv", "movie.mkv"),
                request("b.mkv", "allowed.mkv")
            ),
            destinationNames = setOf(" movie.mkv "),
            allowedNames = setOf(" allowed.mkv ")
        )
        assertEquals(
            ManualRenameRejection.NAME_ALREADY_EXISTS,
            plan.entries[0].rejection
        )
        assertEquals(
            ManualRenameRejection.NAME_ALREADY_EXISTS,
            plan.entries[1].rejection
        )
        assertFalse(plan.allAccepted)
    }

    @Test
    fun paddedProposalIsTrimmedBeforeSafetyAndReservation() {
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request("a.mkv", "\t Free.mkv \n"),
                request("b.mkv", "free.mkv")
            ),
            destinationNames = setOf("a.mkv", "b.mkv")
        )
        assertEquals("Free.mkv", plan.entries[0].acceptedName)
        assertEquals(
            ManualRenameRejection.DUPLICATE_PROPOSED_NAME,
            plan.entries[1].rejection
        )
    }

    @Test
    fun keepingOriginalIsAcceptedWhenDestinationListIsStale() {
        // SAME_AS_EXISTING_DESTINATION needs the name to actually be in the
        // taken set; a DESTINATION_EXISTS conflict whose name is absent
        // from the destination listing may keep its original name.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(request("movie.mkv", "MOVIE.mkv")),
            destinationNames = setOf("other.mkv")
        )
        assertEquals("MOVIE.mkv", plan.entries[0].acceptedName)
        assertNull(plan.entries[0].rejection)
    }

    @Test
    fun duplicateSelectionKeepingTakenNameIsNameAlreadyExists() {
        // The SAME_AS_EXISTING_DESTINATION label is reserved for
        // DESTINATION_EXISTS; the identical spelling under
        // DUPLICATE_SELECTION is reported as a plain collision.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request(
                    "movie.mkv", "movie.mkv",
                    BulkTransferConflictReason.DUPLICATE_SELECTION
                )
            ),
            destinationNames = setOf("movie.mkv")
        )
        assertEquals(
            ManualRenameRejection.NAME_ALREADY_EXISTS,
            plan.entries[0].rejection
        )
        assertEquals("movie (1).mkv", plan.entries[0].suggestedName)
    }

    @Test
    fun allowedNameCollisionWithOriginalIsLabelledSameAsExisting() {
        // Quirk: the taken set unions destination and allowed names, so a
        // name blocked only by an allowed item still earns the
        // SAME_AS_EXISTING_DESTINATION label when it equals the original.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(request("movie.mkv", "movie.mkv")),
            destinationNames = emptySet(),
            allowedNames = setOf("MOVIE.mkv")
        )
        assertEquals(
            ManualRenameRejection.SAME_AS_EXISTING_DESTINATION,
            plan.entries[0].rejection
        )
    }

    @Test
    fun arabicFoldVariantsAreNotFoldedForCollision() {
        // Collision identity is lowercase only: ة/ه twins that the search
        // normaliser folds are distinct manual targets here.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(request("a.mkv", "مدرسه.mkv")),
            destinationNames = setOf("مدرسة.mkv")
        )
        assertEquals("مدرسه.mkv", plan.entries[0].acceptedName)
    }

    @Test
    fun unsafeSpellingsAreRejectedWithOriginalSuggestion() {
        val unsafe = listOf(
            "CON.mkv",          // reserved device stem
            "movie.",           // trailing dot
            "...",              // dots only
            "a%2Fb.mkv",        // percent-encoded separator
            "a\\b.mkv",         // backslash separator
            "a/b.mkv"           // slash separator
        )
        for (name in unsafe) {
            val plan = ManualTransferRenamePolicy.plan(
                listOf(request("orig.mkv", name)),
                destinationNames = setOf("orig.mkv")
            )
            assertEquals(name, ManualRenameRejection.UNSAFE_NAME, plan.entries[0].rejection)
            assertEquals(name, "orig (1).mkv", plan.entries[0].suggestedName)
        }
    }

    @Test
    fun dotfileAndDoubleDotNamesAreSafeSegments() {
        // Only an all-dots name is unsafe; a leading-dot name with a stem
        // after the dot is an ordinary safe segment.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request("a.mkv", ".mkv"),
                request("b.mkv", "..mkv")
            ),
            destinationNames = setOf("a.mkv", "b.mkv")
        )
        assertEquals(".mkv", plan.entries[0].acceptedName)
        assertEquals("..mkv", plan.entries[1].acceptedName)
    }

    @Test
    fun segmentByteLimitIsExactly255Utf8Bytes() {
        val atLimit = "a".repeat(251) + ".mkv"   // 255 bytes
        val overLimit = "a".repeat(252) + ".mkv" // 256 bytes
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request("a.mkv", atLimit),
                request("b.mkv", overLimit)
            ),
            destinationNames = setOf("a.mkv", "b.mkv")
        )
        assertEquals(atLimit, plan.entries[0].acceptedName)
        assertEquals(
            ManualRenameRejection.UNSAFE_NAME,
            plan.entries[1].rejection
        )
    }

    @Test
    fun suggestionSkipsEarlierAcceptedNames() {
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request("x.mkv", "a (1).mkv"),
                request("a.mkv", "taken.mkv")
            ),
            destinationNames = setOf("a.mkv", "taken.mkv", "x.mkv")
        )
        assertEquals("a (1).mkv", plan.entries[0].acceptedName)
        assertEquals(
            ManualRenameRejection.NAME_ALREADY_EXISTS,
            plan.entries[1].rejection
        )
        // The accepted "a (1).mkv" is in the taken set, so the fallback
        // for the rejected entry jumps straight to (2).
        assertEquals("a (2).mkv", plan.entries[1].suggestedName)
    }

    @Test
    fun suggestionsAreReservedAndNeverRepeat() {
        // A suggestion is reserved the moment it is minted: two rejected
        // entries for the same original offer different fallbacks, and a
        // later manual proposal cannot claim an offered name.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request("a.mkv", ""),
                request("a.mkv", "a.mkv"),
                request("b.mkv", "a (1).mkv")
            ),
            destinationNames = setOf("a.mkv", "b.mkv")
        )
        assertEquals("a (1).mkv", plan.entries[0].suggestedName)
        assertEquals("a (2).mkv", plan.entries[1].suggestedName)
        assertEquals(
            ManualRenameRejection.NAME_ALREADY_EXISTS,
            plan.entries[2].rejection
        )
        assertEquals("b (1).mkv", plan.entries[2].suggestedName)
        assertEquals(3, plan.rejected.size)
    }

    @Test
    fun takenNameAtSegmentLimitStillSuggestsWithinLimit() {
        // A taken original at the 255-byte limit used to spin forever:
        // every " (n)" candidate was over the limit and unsafe. The base
        // is now truncated so suffix + extension fit exactly, multi-byte
        // characters are never split, and an extension that alone leaves
        // no room yields no suggestion instead of hanging.
        val atLimit = "a".repeat(251) + ".mkv"          // 255 bytes
        val arabic = "م".repeat(125) + ".mkv"           // 254 bytes
        val hugeExt = "a." + "b".repeat(253)            // 255 bytes
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request(atLimit, ""),
                request(arabic, ""),
                request(hugeExt, "")
            ),
            destinationNames = setOf(atLimit, arabic, hugeExt)
        )
        assertEquals("a".repeat(247) + " (1).mkv", plan.entries[0].suggestedName)
        assertEquals(
            255,
            plan.entries[0].suggestedName!!.toByteArray(Charsets.UTF_8).size
        )
        assertEquals("م".repeat(123) + " (1).mkv", plan.entries[1].suggestedName)
        assertTrue(
            plan.entries[1].suggestedName!!.toByteArray(Charsets.UTF_8).size <= 255
        )
        assertNull(plan.entries[2].suggestedName)
    }

    @Test
    fun unsafeOriginalYieldsNoSuggestion() {
        // The fallback planner refuses an unsafe original and the policy
        // swallows that into a null suggestion instead of failing.
        for (original in listOf("../evil.mkv", "CON.mkv", "movie.", "   ")) {
            val plan = ManualTransferRenamePolicy.plan(
                listOf(request(original, "")),
                destinationNames = emptySet()
            )
            assertEquals(original, ManualRenameRejection.BLANK, plan.entries[0].rejection)
            assertNull(original, plan.entries[0].suggestedName)
        }
    }

    @Test
    fun suggestionShapeForDotfileAndExtensionlessOriginals() {
        // A leading dot is not an extension separator for the planner
        // (dot must be past index 0), so the suffix lands after the whole
        // dotfile name; an extensionless name gets the suffix at the end.
        val plan = ManualTransferRenamePolicy.plan(
            listOf(
                request(".mkv", ""),
                request("movie", "")
            ),
            destinationNames = setOf(".mkv", "movie")
        )
        assertEquals(".mkv (1)", plan.entries[0].suggestedName)
        assertEquals("movie (1)", plan.entries[1].suggestedName)
    }
}
