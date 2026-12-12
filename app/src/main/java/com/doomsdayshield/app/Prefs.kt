package com.doomsdayshield.app

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

object Prefs {
    const val NAME = "shield"
    const val KEY_ENABLED = "enabled"
    const val KEY_LEVEL = "level"
    const val KEY_WORDS = "words"
    const val KEY_APPS = "apps"
    const val KEY_PAUSE_UNTIL = "pause_until"
    const val KEY_BLOCKED = "blocked_total"

    const val REPO_URL = "https://github.com/Alxthms2/Doomsday_shield"
    const val SITE_URL = "https://alxthms2.github.io/Doomsday_shield/"
    const val PRIVACY_URL = "https://alxthms2.github.io/Doomsday_shield/privacy.html"

    /** Apps the shield can watch (package → label). */
    val APPS: LinkedHashMap<String, String> = linkedMapOf(
        "com.instagram.android" to "Instagram (feed, Reels, Stories)",
        "com.twitter.android" to "X / Twitter",
        "com.google.android.youtube" to "YouTube (incl. Shorts)",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok (Asia)",
        "com.facebook.katana" to "Facebook",
        "com.instagram.barcelona" to "Threads",
        "com.reddit.frontpage" to "Reddit",
        "com.google.android.googlequicksearchbox" to "Google app / Discover",
        "com.android.chrome" to "Chrome",
        "com.snapchat.android" to "Snapchat",
        "com.whatsapp" to "WhatsApp (status & chats)",
        "org.telegram.messenger" to "Telegram"
    )

    /** Messaging apps are opt-in; everything else is on by default. */
    val DEFAULT_APPS: Set<String> = APPS.keys - setOf("com.whatsapp", "org.telegram.messenger", "com.snapchat.android")

    fun get(c: Context): SharedPreferences = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun enabled(p: SharedPreferences) = p.getBoolean(KEY_ENABLED, true)
    fun pausedUntil(p: SharedPreferences) = p.getLong(KEY_PAUSE_UNTIL, 0L)
    fun isPaused(p: SharedPreferences) = pausedUntil(p) > System.currentTimeMillis()
    /** Enabled and not temporarily paused. */
    fun active(p: SharedPreferences) = enabled(p) && !isPaused(p)
    fun blocked(p: SharedPreferences) = p.getLong(KEY_BLOCKED, 0L)
    fun level(p: SharedPreferences) = p.getString(KEY_LEVEL, "balanced") ?: "balanced"
    fun apps(p: SharedPreferences): Set<String> = p.getStringSet(KEY_APPS, null)?.toSet() ?: DEFAULT_APPS
    fun words(p: SharedPreferences): List<String> =
        (p.getString(KEY_WORDS, "") ?: "").split("\n").map { it.trim() }.filter { it.isNotEmpty() }

    fun setWords(p: SharedPreferences, words: List<String>) {
        p.edit().putString(KEY_WORDS, words.joinToString("\n")).apply()
    }

    /** Release day, local midnight. */
    fun releaseMillis(): Long = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 18, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
