package com.lucasvinicius.musicwallpaper2

/** A lookup may still be running when the previous song's cover needs to go. */
internal data class ArtworkProgress(
    val hasCover: Boolean,
    val usingOnline: Boolean,
    val pendingVideo: Boolean,
    val searching: Boolean
) {
    val missingCover get() = !hasCover && !usingOnline && !pendingVideo
    val canSearch get() = !usingOnline && !pendingVideo && !searching
    val resumeAfterSuspension get() = searching || missingCover
}
