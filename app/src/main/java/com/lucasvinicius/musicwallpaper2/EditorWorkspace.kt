package com.lucasvinicius.musicwallpaper2

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.PathParser
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
private const val VISITED = "editor_visited"
private fun Context.dp(n: Int) = (n * resources.displayMetrics.density + .5f).toInt()
private fun column(context: Context) = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

internal fun View.touchFeedback() {
    minimumHeight = maxOf(minimumHeight, context.dp(48))
    isFocusable = true
    val ink = if (resources.configuration.isNightModeActiveCompat()) 0x42ffffff else 0x26000000
    foreground = RippleDrawable(ColorStateList.valueOf(ink), null, GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = context.dp(16).toFloat()
    })
}

private fun android.content.res.Configuration.isNightModeActiveCompat() =
    uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES

/** Owns the back stack and layout only. Each settings view has a single instance, so
 * leaving setup or closing a tool never rebinds listeners or replays user choices. */
internal class EditorWorkspace(
    private val activity: AppCompatActivity,
    private val colors: AppPalette,
    private val stage: View,
    private val screens: LinearLayout,
    private val tools: List<LinearLayout>,
    private val players: LinearLayout,
    private val access: LinearLayout,
    private val gear: Drawable,
    private val options: () -> Unit,
    private val applyWallpaper: () -> Unit,
    alreadyActive: Boolean,
    state: Bundle?
) {
    private enum class Page { SETUP, EDITOR, TOOL, PREVIEW }
    private val config = activity.resources.configuration
    private val wide = EditorPolicy.split(config.screenWidthDp, config.screenHeightDp)
    private val largeText = config.fontScale > 1.35f
    private val prefs = activity.getSharedPreferences("wallpaper_prefs", Context.MODE_PRIVATE)
    private val root = column(activity).apply { setBackgroundColor(colors.bg) }
    private val pageScroll = IntArray(tools.size + 2)
    private var scroll: ScrollView? = null
    private var page = state?.getString("page")?.let { Page.valueOf(it) }
        ?: if (alreadyActive || prefs.getBoolean(VISITED, false)) Page.EDITOR else Page.SETUP
    private var tool = state?.getInt("tool", -1) ?: -1
    private val labels = listOf(R.string.editor_artwork, R.string.editor_screens,
        R.string.editor_playback, R.string.editor_system)
    private val icons = listOf(
        "M3 5Q3 3 5 3H19Q21 3 21 5V19Q21 21 19 21H5Q3 21 3 19Z M3 16L8 11L13 16L16 13L21 18 M15 8A1 1 0 1 0 17 8A1 1 0 1 0 15 8",
        "M7 2H17Q19 2 19 4V20Q19 22 17 22H7Q5 22 5 20V4Q5 2 7 2 M10 18H14",
        "M3 10V14 M7 6V18 M12 3V21 M17 7V17 M21 10V14",
        "M3 7H7 M11 7H21 M3 17H13 M17 17H21 M7 7A2 2 0 1 0 11 7A2 2 0 1 0 7 7 M13 17A2 2 0 1 0 17 17A2 2 0 1 0 13 17"
    )
    private val caption = label(14f).apply {
        gravity = Gravity.CENTER
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val nextStep = label(14f, false).apply { gravity = Gravity.CENTER }
    private val wallpaperButton = button(R.string.btn_configure_wallpaper, true, applyWallpaper)
    private val setupButton = button(R.string.setup, false) { navigate(Page.SETUP) }
    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() = goBack()
    }

    init {
        state?.getIntArray("offsets")?.copyInto(pageScroll)
        activity.onBackPressedDispatcher.addCallback(activity, back)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            val margin = ((v.resources.configuration.screenWidthDp - 1160) / 2).coerceAtLeast(0)
            v.setPadding(bars.left + dp(margin), bars.top, bars.right + dp(margin), bars.bottom)
            insets
        }
        activity.setContentView(root)
        show(false)
    }

    private fun dp(n: Int) = activity.dp(n)
    private fun text(id: Int) = activity.getString(id)
    private fun box(color: Int, radius: Int = 18) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
    private fun row() = LinearLayout(activity).apply { gravity = Gravity.CENTER_VERTICAL }
    private fun label(size: Float, bold: Boolean = true) = TextView(activity).apply {
        textSize = size
        setTextColor(if (bold) colors.primaryText else colors.secondaryText)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private fun button(id: Int, primary: Boolean = false, action: () -> Unit) = Button(activity).apply {
        setText(id)
        isAllCaps = false
        textSize = if (primary) 16f else 14f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(if (primary) colors.accentOnPrimary else colors.primaryText)
        background = box(if (primary) colors.accent else colors.cardBg, if (primary) 28 else 16)
        minWidth = dp(48)
        minimumWidth = dp(48)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        setOnClickListener { action() }
        touchFeedback()
        if (primary) minimumHeight = dp(54)
    }
    private fun icon(path: String): Drawable {
        val size = dp(24)
        val bmp = createBitmap(size, size)
        Canvas(bmp).apply {
            scale(size / 24f, size / 24f)
            drawPath(PathParser.createPathFromPathData(path), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.accent
                strokeWidth = 1.85f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.STROKE
            })
        }
        return bmp.toDrawable(activity.resources)
    }
    private fun iconButton(id: Int, image: Drawable, run: () -> Unit) = ImageButton(activity).apply {
        contentDescription = text(id)
        setImageDrawable(image)
        tooltipText = contentDescription
        background = box(colors.cardBg, 24)
        setOnClickListener { run() }
        touchFeedback()
    }
    private fun LinearLayout.put(view: View, top: Int = 0, width: Int = MATCH, height: Int = WRAP, weight: Float = 0f) {
        (view.parent as? ViewGroup)?.removeView(view)
        addView(view, LinearLayout.LayoutParams(width, height, weight).apply { topMargin = dp(top) })
    }
    private fun LinearLayout.heading(id: Int, size: Float = 23f) {
        put(label(size).apply {
            setText(id)
            isAccessibilityHeading = true
            setPadding(dp(4), dp(6), dp(4), dp(6))
        }, width = 0, weight = 1f)
    }
    private fun offsetIndex() = when (page) {
        Page.SETUP -> 0
        Page.TOOL -> tool + 2
        else -> 1
    }
    private fun recordScroll() { scroll?.let { pageScroll[offsetIndex()] = it.scrollY } }
    fun save(out: Bundle) {
        recordScroll()
        out.putString("page", page.name)
        out.putInt("tool", tool)
        out.putIntArray("offsets", pageScroll)
    }
    private fun goBack() {
        if (page == Page.SETUP) prefs.edit { putBoolean(VISITED, true) }
        if (page == Page.PREVIEW && tool >= 0) navigate(Page.TOOL, tool) else navigate(Page.EDITOR)
    }
    private fun navigate(destination: Page, index: Int = -1) {
        recordScroll()
        page = destination
        tool = index
        show(true)
    }

    fun update(active: Boolean, granted: Boolean, emptySelection: Boolean) {
        if (active && !prefs.getBoolean(VISITED, false)) prefs.edit { putBoolean(VISITED, true) }
        wallpaperButton.setText(if (active) R.string.service_status_active else R.string.btn_configure_wallpaper)
        nextStep.text = text(when {
            emptySelection -> R.string.editor_blocked
            !granted -> R.string.editor_connect
            else -> R.string.editor_wait
        })
    }

    fun describe(source: Int, home: Boolean, canSwitch: Boolean, standby: Boolean, switch: () -> Unit) {
        val screen = text(if (home) R.string.preview_tab_home else R.string.preview_tab_lockscreen)
        caption.text = text(source)
        if (canSwitch) {
            caption.touchFeedback()
            caption.setTextColor(colors.accent)
            val action = if (standby) R.string.preview_show_art else R.string.preview_show_standby
            caption.contentDescription = text(source) + ". " + text(action)
            caption.text = activity.getString(R.string.preview_switch, text(source), text(action))
            caption.setOnClickListener { switch() }
        } else {
            caption.setTextColor(colors.primaryText)
            caption.setOnClickListener(null)
            caption.isClickable = false
            caption.isFocusable = false
            caption.minimumHeight = 0
            caption.contentDescription = null
            caption.foreground = null
        }
        stage.contentDescription = "$screen · ${text(source)}"
        nextStep.isVisible = source != R.string.editor_live
    }

    private fun show(animate: Boolean) {
        back.isEnabled = page != Page.EDITOR
        scroll = null
        root.removeAllViews()
        root.accessibilityPaneTitle = text(when (page) {
            Page.SETUP -> R.string.setup
            Page.TOOL -> labels[tool]
            Page.EDITOR -> R.string.editor_title
            Page.PREVIEW -> R.string.preview_section_label
        })
        when (page) {
            Page.SETUP -> setup()
            Page.PREVIEW -> {
                root.put(row().apply {
                    put(iconButton(R.string.editor_collapse, icon("M6 6L18 18 M18 6L6 18"), ::goBack), width = dp(48))
                    put(caption, width = 0, weight = 1f)
                })
                root.put(stage, 8, height = 0, weight = 1f)
            }
            else -> editor()
        }
        if (animate && EditorPolicy.motion(ValueAnimator.areAnimatorsEnabled(), prefs.getBoolean(EditorPolicy.REDUCE_MOTION, false))) {
            root.getChildAt(0).apply {
                alpha = .72f
                translationY = dp(8).toFloat()
                animate().alpha(1f).translationY(0f).setDuration(180).start()
            }
        }
    }

    private fun scrolling(content: LinearLayout) = ScrollView(activity).apply {
        isFillViewport = true
        addView(content)
        scroll = this
        val offset = pageScroll[offsetIndex()]
        if (offset > 0) post { scrollTo(0, offset) }
    }

    private fun setup() {
        val body = column(activity).apply {
            val side = dp(maxOf(18, (config.screenWidthDp.coerceAtMost(1160) - 560) / 2))
            setPadding(side, dp(10), side, dp(24))
            put(row().apply {
                if (!largeText) heading(R.string.setup)
                put(button(R.string.setup_skip, action = ::goBack), width = if (largeText) MATCH else WRAP)
            })
            put(ImageView(activity).apply {
                setImageBitmap(SampleArtwork.banner())
                adjustViewBounds = true
                background = box(colors.cardBg, 24)
                clipToOutline = true
                scaleType = ImageView.ScaleType.CENTER_CROP
            }, 12)
            put(label(26f).apply { setText(R.string.setup_title) }, 16)
            put(label(16f, false).apply { setText(R.string.setup_intro) }, 5)
            fun step(number: Int, title: Int) {
                put(row().apply {
                    put(label(15f).apply {
                        text = java.text.NumberFormat.getIntegerInstance().format(number)
                        gravity = Gravity.CENTER
                        background = box(colors.accent, 22)
                        setTextColor(colors.accentOnPrimary)
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }, width = dp(36), height = dp(36))
                    addView(Space(activity), dp(6), 1)
                    heading(title, 18f)
                }, 20)
            }
            step(1, R.string.setup_players)
            put(players, 8)
            step(2, R.string.setup_access)
            put(access, 8)
            step(3, R.string.setup_apply)
            put(label(15f, false).apply { setText(R.string.setup_picker) }, 8)
            put(wallpaperButton, 12)
            put(button(R.string.setup_open, action = ::goBack), 10)
        }
        root.put(scrolling(body), height = MATCH)
    }

    private fun editor() {
        val editing = page == Page.TOOL
        val body = LinearLayout(activity).apply {
            orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            setPadding(dp(16), dp(6), dp(16), dp(8))
        }
        root.put(body, height = MATCH)
        val controls = column(activity)
        val canvas = if (wide) column(activity) else if (editing) body else controls
        val bar = row().apply {
            if (editing) {
                put(iconButton(R.string.editor_back, icon("M20 12H4 M11 5L4 12L11 19"), ::goBack), width = dp(48))
                heading(labels[tool], 20f)
            } else {
                if (!largeText) heading(R.string.editor_title)
                if (largeText) put(setupButton, width = 0, weight = 1f) else put(setupButton, width = WRAP)
                addView(Space(activity), dp(8), 1)
            }
            put(iconButton(R.string.menu_settings_title, gear, options), width = dp(48))
        }
        if (!editing && largeText) controls.put(row().apply { heading(R.string.editor_title, 20f) })
        if (editing && !wide && config.screenHeightDp >= 440 && !largeText) body.put(bar)
        else controls.put(bar)
        if (wide) {
            body.put(canvas, width = 0, height = MATCH, weight = 1f)
            body.addView(Space(activity), dp(18), 1)
        }
        val compactTool = editing && !wide
        val canPin = config.screenHeightDp >= 520 && !largeText
        val previewParent = if (compactTool && !canPin) controls else canvas
        val expand = iconButton(R.string.editor_expand,
            icon("M9 4H4V9 M15 4H20V9 M9 20H4V15 M15 20H20V15")) { navigate(Page.PREVIEW, tool) }
        val frame = FrameLayout(activity).apply {
            (stage.parent as? ViewGroup)?.removeView(stage)
            addView(stage, MATCH, MATCH)
            addView(expand, FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP or Gravity.END).apply {
                topMargin = dp(8)
                marginEnd = dp(8)
            })
            minimumHeight = dp(if (editing) 120 else 232)
        }
        val shortWide = wide && (largeText || config.screenHeightDp < 400)
        if (wide && largeText) controls.put(screens, 8)
        else if (!compactTool) previewParent.put(screens, 10)
        if (compactTool) {
            previewParent.put(frame, 8, height = dp((config.screenHeightDp / 4).coerceIn(130, 240)))
        } else {
            previewParent.put(frame, 12, height = if (wide) 0 else WRAP, weight = 1f)
        }
        if (shortWide) controls.put(caption, 4)
        else previewParent.put(caption, 6)
        if (editing) {
            controls.put(tools[tool], 10)
            if (tool == 2) controls.put(players, 12)
            if (tool == 3) controls.put(access, 12)
        } else {
            controls.put(nextStep, if (shortWide) 0 else 3)
            val columns = if (largeText || config.screenWidthDp < 350 || wide || config.locales[0].language != "en") 2 else 4
            for (group in labels.indices.chunked(columns)) {
                controls.put(row().apply {
                    for (index in group) {
                        if (index != group.first()) addView(Space(activity), dp(8), 1)
                        put(button(labels[index]) { navigate(Page.TOOL, index) }.apply {
                            val pad = if (shortWide) dp(6) else dp(12)
                            setPadding(dp(2), pad, dp(2), pad)
                            compoundDrawablePadding = dp(6)
                            setCompoundDrawablesRelativeWithIntrinsicBounds(null, icon(icons[index]), null, null)
                        }, width = 0, weight = 1f)
                    }
                }, if (shortWide) 6 else 10)
            }
            controls.put(wallpaperButton, if (shortWide) 8 else 14)
        }
        controls.setPadding(0, 0, 0, if (shortWide) 0 else dp(8))
        if (wide) body.put(scrolling(controls), width = 0, height = MATCH, weight = 1f)
        else body.put(scrolling(controls), height = 0, weight = 1f)
    }
}
