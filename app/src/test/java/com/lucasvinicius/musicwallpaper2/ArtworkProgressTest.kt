package com.lucasvinicius.musicwallpaper2

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkProgressTest {
    @Test fun slowLookupCanReachStandbyWithoutStartingAnotherSearch() {
        val slow = ArtworkProgress(hasCover = false, usingOnline = false, pendingVideo = false, searching = true)
        assertTrue(slow.missingCover)
        assertFalse(slow.canSearch)
        assertTrue(slow.resumeAfterSuspension)
    }

    @Test fun missingArtworkResumesEvenBetweenRetriesOrWhenOffline() {
        val waiting = ArtworkProgress(hasCover = false, usingOnline = false, pendingVideo = false, searching = false)
        assertTrue(waiting.missingCover)
        assertTrue(waiting.canSearch)
        assertTrue(waiting.resumeAfterSuspension)
    }

    @Test fun preservePlayerCoverWhileResumingInterruptedUpgrade() {
        val upgrading = ArtworkProgress(hasCover = true, usingOnline = false, pendingVideo = false, searching = true)
        assertFalse(upgrading.missingCover)
        assertTrue(upgrading.resumeAfterSuspension)
        val ready = upgrading.copy(searching = false)
        assertFalse(ready.missingCover)
        assertFalse(ready.resumeAfterSuspension)
    }

    @Test fun selectedOnlineArtAndDeferredVideoSurviveTimeoutAndWake() {
        val video = ArtworkProgress(hasCover = false, usingOnline = false, pendingVideo = true, searching = false)
        val selected = video.copy(pendingVideo = false, usingOnline = true)
        for (state in listOf(video, selected)) {
            assertFalse(state.missingCover)
            assertFalse(state.canSearch)
            assertFalse(state.resumeAfterSuspension)
        }
    }
}
