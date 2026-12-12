package com.doomsdayshield.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import java.text.DateFormat
import java.text.NumberFormat

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            updateCountdown()
            handler.postDelayed(this, 30_000)
        }
    }

    private val green = 0xFF16A34A.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs.get(this)
        bind()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
    }

    private fun serviceOn(): Boolean {
        val list = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = "$packageName/${ShieldService::class.java.name}"
        val short = "$packageName/.ShieldService"
        return list.split(':').any { it.equals(me, true) || it.equals(short, true) }
    }

    private fun bind() {
        findViewById<Button>(R.id.btnService).setOnClickListener {
            if (serviceOn()) openAccessibilitySettings() else showDisclosure()
        }

        findViewById<Switch>(R.id.swEnabled).setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean(Prefs.KEY_ENABLED, checked).apply()
            refresh()
        }

        val rg = findViewById<RadioGroup>(R.id.rgLevel)
        rg.check(
            when (Prefs.level(prefs)) {
                "light" -> R.id.rbLight
                "strict" -> R.id.rbStrict
                else -> R.id.rbBalanced
            }
        )
        rg.setOnCheckedChangeListener { _, id ->
            val level = when (id) {
                R.id.rbLight -> "light"
                R.id.rbStrict -> "strict"
                else -> "balanced"
            }
            prefs.edit().putString(Prefs.KEY_LEVEL, level).apply()
            updateLevelHint()
        }
        updateLevelHint()

        val appsBox = findViewById<LinearLayout>(R.id.appsContainer)
        val chosen = Prefs.apps(prefs)
        for ((pkg, label) in Prefs.APPS) {
            val cb = CheckBox(this).apply {
                text = label
                isChecked = pkg in chosen
                setTextColor(0xFFE6F4EA.toInt())
                textSize = 15f
                buttonTintList = ColorStateList.valueOf(green)
                setOnCheckedChangeListener { _, on ->
                    val set = Prefs.apps(prefs).toMutableSet()
                    if (on) set.add(pkg) else set.remove(pkg)
                    prefs.edit().putStringSet(Prefs.KEY_APPS, set).apply()
                }
            }
            appsBox.addView(cb)
        }

        val et = findViewById<EditText>(R.id.etWord)
        findViewById<Button>(R.id.btnAdd).setOnClickListener {
            val w = et.text.toString().trim().lowercase()
            et.setText("")
            if (w.isEmpty()) return@setOnClickListener
            val words = Prefs.words(prefs)
            if (w !in words) Prefs.setWords(prefs, (words + w).take(100))
            renderWords()
        }
        renderWords()

        findViewById<Button>(R.id.btnShare).setOnClickListener {
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text, Prefs.SITE_URL))
            startActivity(Intent.createChooser(send, getString(R.string.share_chooser)))
        }

        findViewById<Button>(R.id.btnPause).setOnClickListener {
            val until = if (Prefs.isPaused(prefs)) 0L else System.currentTimeMillis() + 3_600_000L
            prefs.edit().putLong(Prefs.KEY_PAUSE_UNTIL, until).putBoolean(Prefs.KEY_ENABLED, true).apply()
            refresh()
        }

        findViewById<Button>(R.id.btnPrivacy).setOnClickListener { openUrl(Prefs.PRIVACY_URL) }
        findViewById<Button>(R.id.btnSource).setOnClickListener { openUrl(Prefs.REPO_URL) }

        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (_: Exception) { "" }
        findViewById<TextView>(R.id.tvVersion).text = getString(R.string.version_fmt, version)

        findViewById<Button>(R.id.btnWatched).setOnClickListener {
            prefs.edit().putBoolean(Prefs.KEY_ENABLED, false).apply()
            refresh()
            (it as Button).text = getString(R.string.enjoy)
        }
    }

    private fun showDisclosure() {
        AlertDialog.Builder(this)
            .setTitle(R.string.disclosure_title)
            .setMessage(R.string.disclosure_body)
            .setPositiveButton(R.string.disclosure_agree) { _, _ -> openAccessibilitySettings() }
            .setNegativeButton(R.string.disclosure_decline, null)
            .show()
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun refresh() {
        val svc = serviceOn()
        val enabled = Prefs.enabled(prefs)
        val sw = findViewById<Switch>(R.id.swEnabled)
        if (sw.isChecked != enabled) sw.isChecked = enabled

        val status = findViewById<TextView>(R.id.tvStatus)
        when {
            !svc -> { status.text = getString(R.string.status_needs_setup); status.setTextColor(0xFFFBBF24.toInt()) }
            !enabled -> { status.text = getString(R.string.status_off); status.setTextColor(0xFFF87171.toInt()) }
            Prefs.isPaused(prefs) -> {
                val t = DateFormat.getTimeInstance(DateFormat.SHORT).format(java.util.Date(Prefs.pausedUntil(prefs)))
                status.text = getString(R.string.paused_until, t)
                status.setTextColor(0xFFFBBF24.toInt())
            }
            else -> { status.text = getString(R.string.status_on); status.setTextColor(0xFF4ADE80.toInt()) }
        }
        findViewById<Button>(R.id.btnService).text =
            getString(if (svc) R.string.btn_service_manage else R.string.btn_service_enable)
        findViewById<View>(R.id.setupCard).visibility = if (svc) View.GONE else View.VISIBLE
        findViewById<TextView>(R.id.tvBlocked).text = NumberFormat.getIntegerInstance().format(Prefs.blocked(prefs))
        findViewById<Button>(R.id.btnPause).text =
            getString(if (Prefs.isPaused(prefs)) R.string.resume else R.string.pause_1h)
    }

    private fun updateLevelHint() {
        findViewById<TextView>(R.id.tvLevelHint).setText(
            when (Prefs.level(prefs)) {
                "light" -> R.string.hint_light
                "strict" -> R.string.hint_strict
                else -> R.string.hint_balanced
            }
        )
    }

    private fun updateCountdown() {
        val ms = Prefs.releaseMillis() - System.currentTimeMillis()
        val tv = findViewById<TextView>(R.id.tvCountdown)
        val label = findViewById<TextView>(R.id.tvCountdownLabel)
        if (ms <= 0) {
            label.text = getString(R.string.cd_out)
            tv.text = getString(R.string.cd_days_out, -ms / 86_400_000L)
        } else {
            label.text = getString(R.string.cd_label)
            val d = ms / 86_400_000L
            val h = (ms % 86_400_000L) / 3_600_000L
            val m = (ms % 3_600_000L) / 60_000L
            tv.text = getString(R.string.cd_value, d, h, m)
        }
    }

    private fun renderWords() {
        val box = findViewById<LinearLayout>(R.id.wordsContainer)
        box.removeAllViews()
        val words = Prefs.words(prefs)
        if (words.isEmpty()) {
            box.addView(TextView(this).apply {
                text = getString(R.string.no_words)
                setTextColor(0xFF8AA596.toInt())
            })
            return
        }
        for (w in words) {
            box.addView(TextView(this).apply {
                text = getString(R.string.word_row, w)
                setTextColor(0xFFE6F4EA.toInt())
                textSize = 15f
                setPadding(0, 12, 0, 12)
                setOnClickListener {
                    Prefs.setWords(prefs, Prefs.words(prefs).filter { it != w })
                    renderWords()
                }
            })
        }
    }
}
