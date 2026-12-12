package com.doomsdayshield.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * Reads the text that the chosen apps put on screen (via the accessibility tree, in memory only),
 * and draws a cover over any post / video / reel that looks like an Avengers: Doomsday spoiler.
 *  - Tap a cover to reveal that one item.
 *  - Swipe on a cover and the swipe is passed through to the app, so scrolling keeps working.
 *
 * Privacy guarantees enforced in code:
 *  - Android only delivers events from the apps the user ticked (serviceInfo.packageNames).
 *  - Text fields and password fields are never read.
 *  - Nothing is written anywhere except a single "spoilers blocked" counter.
 *  - The app has no INTERNET permission, so nothing can leave the phone.
 */
class ShieldService : AccessibilityService(), SharedPreferences.OnSharedPreferenceChangeListener {

    private data class Config(
        val enabled: Boolean,
        val level: String,
        val apps: Set<String>,
        val customRegex: Regex?
    )

    private data class Hit(val rect: Rect, val term: String, val key: String, val fullScreen: Boolean)

    private inner class Cover(val root: LinearLayout, val title: TextView, val sub: TextView, val lp: WindowManager.LayoutParams) {
        var key: String = ""
        var attached = false
    }

    private lateinit var wm: WindowManager
    private lateinit var prefs: SharedPreferences
    private var cfg = Config(true, "balanced", Prefs.DEFAULT_APPS, null)

    private val handler = Handler(Looper.getMainLooper())
    private val covers = mutableListOf<Cover>()
    private val revealed = LinkedHashSet<String>()
    private var scanPending = false
    private var forwarding = false
    private var currentPkg: String? = null
    private var screenW = 0
    private var screenH = 0
    private val scanRunnable = Runnable { scanPending = false; scan() }

    // "Spoilers blocked" counter: only a number is stored, never what was blocked.
    private val counted = LinkedHashSet<String>()
    private var unsavedBlocks = 0L
    private val flushRunnable = Runnable { flushCounter() }
    private val resumeRunnable = Runnable { loadConfig(); schedule(10) }

    // Android only sends us events from the chosen apps, so we don't hear about the user leaving
    // for the home screen. While covers are visible, check twice a second who is in front.
    private val watchdog = object : Runnable {
        override fun run() {
            if (covers.none { it.attached }) return
            val pkg = try { rootInActiveWindow?.packageName?.toString() } catch (_: Exception) { null }
            if (pkg != null && pkg !in cfg.apps) hideAll()
            if (covers.any { it.attached }) handler.postDelayed(this, 500)
        }
    }

    // ---------------------------------------------------------------- lifecycle

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = Prefs.get(this)
        prefs.registerOnSharedPreferenceChangeListener(this)
        loadConfig()
    }

    /** Ask Android to send us events ONLY from the apps the user picked. */
    private fun applyPackageFilter() {
        val info: AccessibilityServiceInfo = serviceInfo ?: return
        // An empty list would mean "every app", so fall back to our own package (= nothing).
        val pkgs = if (cfg.apps.isEmpty()) arrayOf(packageName) else cfg.apps.toTypedArray()
        info.packageNames = pkgs
        serviceInfo = info
    }

    private fun flushCounter() {
        if (unsavedBlocks <= 0) return
        val total = Prefs.blocked(prefs) + unsavedBlocks
        unsavedBlocks = 0
        prefs.edit().putLong(Prefs.KEY_BLOCKED, total).apply()
    }

    override fun onDestroy() {
        if (::prefs.isInitialized) {
            flushCounter()
            prefs.unregisterOnSharedPreferenceChangeListener(this)
        }
        handler.removeCallbacksAndMessages(null)
        removeAllCovers()
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onSharedPreferenceChanged(p: SharedPreferences?, key: String?) {
        if (key == Prefs.KEY_BLOCKED) return
        loadConfig()
        revealed.clear()
        hideAll()
        schedule(50)
    }

    private fun loadConfig() {
        val words = Prefs.words(prefs)
        cfg = Config(
            enabled = Prefs.active(prefs),
            level = Prefs.level(prefs),
            apps = Prefs.apps(prefs),
            customRegex = if (words.isEmpty()) null else Terms.makeRegex(words)
        )
        applyPackageFilter()
        // If paused for a while, wake up automatically when the pause ends.
        handler.removeCallbacks(resumeRunnable)
        val until = Prefs.pausedUntil(prefs)
        val wait = until - System.currentTimeMillis()
        if (Prefs.enabled(prefs) && wait > 0) handler.postDelayed(resumeRunnable, wait + 500)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName) return
        schedule(if (e.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) 30L else 90L)
    }

    private fun schedule(delay: Long) {
        if (scanPending) return
        scanPending = true
        handler.postDelayed(scanRunnable, delay)
    }

    // ---------------------------------------------------------------- scanning

    private fun scan() {
        if (forwarding) return
        if (!cfg.enabled) { hideAll(); return }

        val root = try { rootInActiveWindow } catch (_: Exception) { null } ?: return
        val pkg = root.packageName?.toString()
        if (pkg == null) return
        if (pkg == packageName) { hideAll(); return }
        if (pkg !in cfg.apps) { hideAll(); currentPkg = pkg; return }
        if (pkg != currentPkg) { revealed.clear(); currentPkg = pkg }

        updateScreenSize()
        val hits = mutableListOf<Hit>()
        try {
            walk(root, parentIsList = false, insideItem = false, depth = 0, out = hits)
        } catch (_: Exception) {
            // Nodes can go stale mid-walk while the app updates; the next event rescans.
        }
        val shown = dedupe(hits)
        countNew(shown)
        render(shown)
    }

    private fun countNew(hits: List<Hit>) {
        var added = 0
        for (h in hits) if (counted.add(h.key)) added++
        while (counted.size > 500) counted.remove(counted.first())
        if (added > 0) {
            unsavedBlocks += added
            handler.removeCallbacks(flushRunnable)
            handler.postDelayed(flushRunnable, 4000)
        }
    }

    @Suppress("DEPRECATION")
    private fun updateScreenSize() {
        val dm = DisplayMetrics()
        wm.defaultDisplay.getRealMetrics(dm)
        screenW = dm.widthPixels
        screenH = dm.heightPixels
    }

    private fun isListLike(n: AccessibilityNodeInfo): Boolean {
        if (n.isScrollable) return true
        val c = n.className?.toString() ?: return false
        return c.endsWith("RecyclerView") || c.endsWith("ListView") || c.endsWith("ViewPager") ||
            c.endsWith("ViewPager2") || c.endsWith("GridView") || c.endsWith("ScrollView")
    }

    /**
     * Post-order walk. A direct child of a scrolling list is treated as an "item" (a tweet, a video
     * card, a reel). The innermost item that contains a match gets covered, so a pager page that
     * holds a whole feed is never covered just because one post inside it matched.
     * Returns true when this subtree is already handled (covered or deliberately revealed).
     */
    private fun walk(node: AccessibilityNodeInfo, parentIsList: Boolean, insideItem: Boolean, depth: Int, out: MutableList<Hit>): Boolean {
        if (depth > 80 || !node.isVisibleToUser) return false
        val isList = isListLike(node)
        val isItem = parentIsList

        var handled = false
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (walk(child, isList, insideItem || isItem, depth + 1, out)) handled = true
        }
        if (handled) return true

        if (isItem) {
            val sb = StringBuilder()
            collectText(node, sb, 0)
            val txt = sb.toString()
            val term = Terms.classify(txt, cfg.level, cfg.customRegex) ?: return false
            addHit(node, term, txt, out)
            if (currentPkg == "com.instagram.android") coverPreviousRows(node, term, txt, out)
            return true
        }

        if (!insideItem) {
            val own = ownText(node) ?: return false
            val term = Terms.classify(own, cfg.level, cfg.customRegex) ?: return false
            addHit(node, term, own, out)
            return true
        }
        return false
    }

    /** Instagram splits one post into rows (header, media, caption). Cover the 2 rows above a matching caption. */
    private fun coverPreviousRows(node: AccessibilityNodeInfo, term: String, txt: String, out: MutableList<Hit>) {
        val parent = node.parent ?: return
        var idx = -1
        for (i in 0 until parent.childCount) {
            if (parent.getChild(i) == node) { idx = i; break }
        }
        for (j in (idx - 2).coerceAtLeast(0) until idx) {
            val sib = parent.getChild(j) ?: continue
            if (sib.isVisibleToUser) addHit(sib, term, txt + "#row$j", out)
        }
    }

    private fun ownText(n: AccessibilityNodeInfo): String? {
        if (n.isEditable || n.isPassword) return null // never read typing boxes or passwords
        val parts = listOfNotNull(n.text?.toString(), n.contentDescription?.toString())
        return if (parts.isEmpty()) null else parts.joinToString(" ")
    }

    private fun collectText(n: AccessibilityNodeInfo, sb: StringBuilder, depth: Int) {
        if (depth > 40 || sb.length > 4000) return
        ownText(n)?.let { sb.append(it).append(' ') }
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            collectText(c, sb, depth + 1)
        }
    }

    private fun addHit(node: AccessibilityNodeInfo, term: String, txt: String, out: MutableList<Hit>) {
        val key = term + "|" + txt.take(200).hashCode()
        if (key in revealed) return
        val r = Rect()
        node.getBoundsInScreen(r)
        if (!r.intersect(0, 0, screenW, screenH) || r.width() < 8 || r.height() < 8) return
        val full = r.width().toLong() * r.height() >= (screenW.toLong() * screenH * 0.6).toLong()
        out.add(Hit(r, term, key, full))
    }

    private fun dedupe(hits: List<Hit>): List<Hit> {
        val sorted = hits.sortedByDescending { it.rect.width().toLong() * it.rect.height() }
        val kept = mutableListOf<Hit>()
        for (h in sorted) {
            if (kept.none { it.rect.contains(h.rect) }) kept.add(h)
            if (kept.size >= 12) break
        }
        return kept
    }

    // ---------------------------------------------------------------- covers

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun render(hits: List<Hit>) {
        while (covers.size < hits.size) covers.add(makeCover())
        hits.forEachIndexed { i, h ->
            val c = covers[i]
            c.key = h.key
            c.lp.x = h.rect.left
            c.lp.y = h.rect.top
            c.lp.width = h.rect.width()
            c.lp.height = h.rect.height()
            val compact = h.rect.height() < dp(64)
            c.title.text = if (h.fullScreen) "🛡  SPOILER VIDEO SHIELDED" else "🛡  DOOMSDAY SPOILER SHIELDED"
            c.title.textSize = if (h.fullScreen) 18f else if (compact) 11f else 13f
            c.sub.visibility = if (compact) View.GONE else View.VISIBLE
            c.sub.text = if (h.fullScreen)
                "Matched “${h.term}”\n\nSwipe up to skip  ·  tap to watch anyway"
            else
                "Matched “${h.term}”  ·  tap to reveal"
            try {
                if (c.attached) wm.updateViewLayout(c.root, c.lp)
                else { wm.addView(c.root, c.lp); c.attached = true }
            } catch (_: Exception) { c.attached = false }
        }
        for (i in hits.size until covers.size) detach(covers[i])
        handler.removeCallbacks(watchdog)
        if (hits.isNotEmpty()) handler.postDelayed(watchdog, 500)
    }

    private fun detach(c: Cover) {
        if (!c.attached) return
        try { wm.removeView(c.root) } catch (_: Exception) {}
        c.attached = false
    }

    private fun hideAll() = covers.forEach { detach(it) }

    private fun removeAllCovers() {
        hideAll()
        covers.clear()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun makeCover(): Cover {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                setColor(0xF70B140F.toInt())
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0xAA4ADE80.toInt())
            }
        }
        val title = TextView(this).apply {
            setTextColor(0xFF86EFAC.toInt())
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.06f
            gravity = Gravity.CENTER
        }
        val sub = TextView(this).apply {
            setTextColor(0xCCE6F4EA.toInt())
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        }
        box.addView(title)
        box.addView(sub)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val cover = Cover(box, title, sub, lp)
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var downTime = 0L
        var moved = false
        val path = Path()

        box.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX; downY = ev.rawY; downTime = ev.eventTime; moved = false
                    path.reset(); path.moveTo(downX.coerceAtLeast(0f), downY.coerceAtLeast(0f))
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(ev.rawX - downX) > slop || abs(ev.rawY - downY) > slop) moved = true
                    if (moved) path.lineTo(ev.rawX.coerceAtLeast(0f), ev.rawY.coerceAtLeast(0f))
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) reveal(cover)
                    else forwardSwipe(Path(path), (ev.eventTime - downTime).coerceIn(40L, 800L))
                }
            }
            true
        }
        return cover
    }

    private fun reveal(c: Cover) {
        revealed.add(c.key)
        if (revealed.size > 300) revealed.remove(revealed.first())
        detach(c)
    }

    /** Make covers click-through for a moment and replay the user's swipe on the app underneath. */
    private fun forwardSwipe(path: Path, duration: Long) {
        forwarding = true
        setCoversTouchable(false)
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration))
            .build()
        val done = object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) = finishForward()
            override fun onCancelled(gestureDescription: GestureDescription?) = finishForward()
        }
        val ok = try { dispatchGesture(gesture, done, null) } catch (_: Exception) { false }
        if (!ok) finishForward()
    }

    private fun finishForward() {
        handler.post {
            forwarding = false
            setCoversTouchable(true)
            schedule(60)
        }
    }

    private fun setCoversTouchable(touchable: Boolean) {
        for (c in covers) {
            c.lp.flags = if (touchable) c.lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            else c.lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            if (c.attached) try { wm.updateViewLayout(c.root, c.lp) } catch (_: Exception) {}
        }
    }
}
