package com.lucasvinicius.musicwallpaper2

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Local demonstration sleeve. Never persisted as a wallpaper or passed to the service. */
internal object SampleArtwork {
    val sleeve by lazy {
        createBitmap(512, 512).also {
            val c = Canvas(it)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.shader = LinearGradient(0f, 0f, 120f, 520f,
                intArrayOf(0xff292657.toInt(), 0xff765ea1.toInt(), 0xffff8d78.toInt(), 0xffffd489.toInt()),
                floatArrayOf(0f, .33f, .58f, .75f), Shader.TileMode.CLAMP)
            c.drawPaint(p)
            p.shader = null
            val random = Random(73)
            repeat(140) {
                p.color = Color.argb(random.nextInt(80, 225), 255, 237, 221)
                c.drawCircle(random.nextFloat() * 512, random.nextFloat() * 215, random.nextFloat() * 1.6f, p)
            }
            p.color = Color.rgb(255, 231, 175)
            c.drawCircle(307f, 240f, 104f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.25f
            repeat(4) { c.drawCircle(307f, 240f, 119f + it * 10, p) }
            p.style = Paint.Style.FILL
            // Successive ridges, with the last two forming a valley.
            val colors = listOf("#C85E71", "#9C4B76", "#673C70", "#433261", "#282650", "#151D38")
            colors.forEachIndexed { layer, color ->
                val path = Path().apply { moveTo(0f, 512f) }
                var roughness = 0f
                for (x in 0..512) {
                    roughness = roughness * .93f + random.nextFloat() * 4 - 2
                    val h = 252 + 34 * layer + 49 * sin(.011 * x + 2.1 * layer) +
                        17 * cos(.023 * x + layer) + 7 * sin(.068 * x + layer) + roughness
                    path.lineTo(x.toFloat(), h.toFloat())
                }
                path.lineTo(512f, 512f)
                path.close()
                p.color = color.toColorInt()
                c.drawPath(path, p)
            }
            repeat(36000) {
                p.color = if (random.nextBoolean()) 0x18000000 else 0x18ffffff
                c.drawPoint(random.nextFloat() * 512, random.nextFloat() * 512, p)
            }
        }
    }

    fun banner(): Bitmap {
        val bitmap = createBitmap(900, 370)
        val c = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        p.shader = LinearGradient(30f, 300f, 900f, 0f,
            intArrayOf(0xff262042.toInt(), 0xff7564a8.toInt(), 0xffffa990.toInt()), null, Shader.TileMode.CLAMP)
        c.drawPaint(p)
        p.shader = null
        p.strokeWidth = 2f
        p.style = Paint.Style.STROKE
        p.color = 0x35ffffff
        repeat(16) { c.drawCircle(555f, 184f, 190f + it * 18f, p) }
        p.style = Paint.Style.FILL
        p.color = Color.rgb(21, 22, 38)
        c.drawCircle(544f, 185f, 143f, p)
        p.style = Paint.Style.STROKE
        p.color = 0x35ffffff
        repeat(15) { c.drawCircle(544f, 185f, 61f + it * 5f, p) }
        p.style = Paint.Style.FILL
        p.color = Color.rgb(255, 153, 114)
        c.drawCircle(544f, 185f, 52f, p)
        p.color = Color.rgb(30, 21, 48)
        c.drawCircle(544f, 185f, 9f, p)
        c.rotate(-6f, 376f, 185f)
        c.drawBitmap(sleeve, null, android.graphics.Rect(229, 38, 523, 332), p)
        return bitmap
    }
}
