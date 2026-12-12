package com.lucasvinicius.musicwallpaper2

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class EditorPolicyTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun homeChoiceHonorsPrivateHomeAndOriginalCover() {
        assertEquals(HomeMode.CUSTOM, HomeMode.resolve(original = true, lockOnly = true, blur = true))
        assertEquals(HomeMode.ARTWORK, HomeMode.resolve(original = true, lockOnly = false, blur = true))
        assertEquals(HomeMode.DIFFUSION, HomeMode.resolve(original = false, lockOnly = false, blur = true))
        assertEquals(HomeMode.ARTWORK, HomeMode.resolve(original = false, lockOnly = false, blur = false))
    }

    @Test fun motionRequiresSystemAndAppConsent() {
        for (system in listOf(false, true)) for (reduce in listOf(false, true)) {
            assertEquals(system && !reduce, EditorPolicy.motion(system, reduce))
        }
    }

    @Test fun landscapeAndTabletUseIndependentPanes() {
        assertTrue(EditorPolicy.split(760, 360))
        assertTrue(EditorPolicy.split(1280, 900))
        assertFalse(EditorPolicy.split(360, 760))
        assertFalse(EditorPolicy.split(500, 320))
    }

    @Test fun failedSecondMoveRestoresBothFiles() {
        val thumb = folder.newFile("thumb").apply { writeText("old thumb") }
        val video = folder.newFile("video").apply { writeText("old video") }
        val newThumb = folder.newFile("thumb.tmp").apply { writeText("new thumb") }
        val newVideo = folder.newFile("video.tmp").apply { writeText("new video") }
        assertThrows(IOException::class.java) {
            MediaReplacement.install(newThumb to thumb, newVideo to video) { source, target ->
                if (source == newVideo) throw IOException("No space")
                MediaReplacement.move(source, target)
            }
        }
        assertEquals("old thumb", thumb.readText())
        assertEquals("old video", video.readText())
    }

    @Test fun emptyFileCannotReplacePhoto() {
        val original = folder.newFile("cover.png").apply { writeText("old") }
        val temp = folder.newFile("cover.tmp")
        assertThrows(IOException::class.java) { MediaReplacement.install(temp to original) }
        assertEquals("old", original.readText())
        temp.writeText("new")
        MediaReplacement.install(temp to original)
        assertEquals("new", original.readText())
        assertFalse(temp.exists())
    }

    @Test fun customHomeNeverUsesThePlayersStaticTextureAsFallback() {
        assertTrue(EditorPolicy.neutralHome(custom = true, alpha = 1f, photo = false, video = false))
        assertFalse(EditorPolicy.neutralHome(true, 0f, false, false))
        assertFalse(EditorPolicy.neutralHome(true, 1f, true, false))
        assertFalse(EditorPolicy.neutralHome(true, 1f, false, true))
        assertFalse(EditorPolicy.neutralHome(false, 1f, false, false))
    }

    @Test fun publishingHoldsTheLockThroughSelectionAndCleanup() {
        val png = folder.newFile("cover.png").apply { writeText("prior") }
        val temp = folder.newFile("clip.tmp").apply { writeText("new") }
        val clip = folder.root.resolve("clip.mp4")
        var selected = false
        MediaReplacement.publish(temp to clip, obsolete = listOf(png)) {
            assertTrue(Thread.holdsLock(MediaReplacement))
            assertEquals("new", clip.readText())
            assertTrue(png.exists())
            selected = true
        }
        assertTrue(selected)
        assertFalse(png.exists())
    }
}
