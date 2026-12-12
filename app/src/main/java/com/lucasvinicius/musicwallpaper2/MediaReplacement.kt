package com.lucasvinicius.musicwallpaper2

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/** Stage media alongside its destination. Replace the large file last, so only the
 * small thumbnail needs a backup if the final atomic move fails. */
internal object MediaReplacement {
    fun move(source: File, target: File) {
        Files.move(source.toPath(), target.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    }

    /** Keep selection and retirement in the same critical section as the file swap.
     * Otherwise a competing save of the other media type can retire both files. */
    @Synchronized
    fun publish(first: Pair<File, File>, video: Pair<File, File>? = null, obsolete: List<File>, select: () -> Unit) {
        install(first, video)
        select()
        obsolete.forEach { it.delete() }
    }

    fun install(first: Pair<File, File>, video: Pair<File, File>? = null,
                replace: (File, File) -> Unit = ::move) {
        val (temp, target) = first
        if (temp.length() == 0L || video?.first?.length() == 0L) throw IOException("Incomplete media")
        if (video == null) return replace(temp, target)

        val backup = if (target.exists()) File.createTempFile("thumb", ".bak", target.parentFile) else null
        try {
            if (backup != null) target.copyTo(backup, overwrite = true)
            replace(temp, target)
            try {
                replace(video.first, video.second)
            } catch (error: Exception) {
                if (backup == null) target.delete() else move(backup, target)
                throw error
            }
        } finally {
            backup?.delete()
        }
    }
}
