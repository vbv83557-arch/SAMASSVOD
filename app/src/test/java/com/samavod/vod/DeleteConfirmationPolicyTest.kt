package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteConfirmationPolicyTest {

    @Test fun ordinaryDeletionsFollowTheSetting() {
        for (kind in listOf(
            DeleteKind.REMOTE_FILES, DeleteKind.LOCAL_FILES, DeleteKind.SAVED_ITEM
        )) {
            assertTrue(DeleteConfirmationPolicy.requiresConfirmation(true, kind))
            assertFalse(DeleteConfirmationPolicy.requiresConfirmation(false, kind))
        }
    }

    @Test fun safetyReviewsAlwaysAskEvenWhenSettingIsOff() {
        for (kind in listOf(
            DeleteKind.DUPLICATE_REVIEW,
            DeleteKind.COMPLETED_ACCOUNT,
            DeleteKind.LOCAL_INDEX
        )) {
            assertTrue(DeleteConfirmationPolicy.requiresConfirmation(true, kind))
            assertTrue(DeleteConfirmationPolicy.requiresConfirmation(false, kind))
        }
    }
}
