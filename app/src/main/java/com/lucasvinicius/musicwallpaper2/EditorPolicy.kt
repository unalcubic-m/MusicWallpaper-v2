package com.lucasvinicius.musicwallpaper2

internal enum class HomeMode {
    ARTWORK, DIFFUSION, CUSTOM;

    companion object {
        fun resolve(original: Boolean, lockOnly: Boolean, blur: Boolean) = when {
            lockOnly -> CUSTOM
            !original && blur -> DIFFUSION
            else -> ARTWORK
        }
    }
}

internal object EditorPolicy {
    const val REDUCE_MOTION = "reduce_motion"
    fun motion(systemEnabled: Boolean, reduce: Boolean) = systemEnabled && !reduce
    fun neutralHome(custom: Boolean, alpha: Float, photo: Boolean, video: Boolean) =
        custom && alpha >= .999f && !photo && !video

    fun split(widthDp: Int, heightDp: Int) = widthDp >= 720 || (widthDp >= 580 && widthDp > heightDp)
}

internal fun android.view.View.motionAllowed() = EditorPolicy.motion(
    android.animation.ValueAnimator.areAnimatorsEnabled(),
    context.getSharedPreferences("wallpaper_prefs", android.content.Context.MODE_PRIVATE)
        .getBoolean(EditorPolicy.REDUCE_MOTION, false)
)
