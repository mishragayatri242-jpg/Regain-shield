package com.regainshield.app

import android.content.Context

/**
 * Persists user-selected blocked apps, Shorts/Reels toggles, and Strict Mode
 * locally on the phone so the user can block/unblock ANY installed app live.
 */
object ShieldPrefs {
    private const val PREF_NAME = "regain_shield_live_prefs"
    private const val KEY_INITIALIZED = "initialized"
    private const val KEY_BLOCKED_PKGS = "blocked_packages"
    private const val KEY_BLOCK_SHORTS = "block_shorts_reels"
    private const val KEY_STRICT_UNTIL = "strict_until_ms"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun ensureDefaults(context: Context) {
        val p = prefs(context)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            val defaultBlocked = ShieldConfig.RULES
                .filter { it.isLocked }
                .map { it.packageName }
                .toSet()
            p.edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putStringSet(KEY_BLOCKED_PKGS, defaultBlocked)
                .putBoolean(KEY_BLOCK_SHORTS, ShieldConfig.BLOCK_SHORTS_REELS)
                .putLong(KEY_STRICT_UNTIL, ShieldConfig.STRICT_MODE_UNTIL_MS)
                .apply()
        }
    }

    fun getBlockedPackages(context: Context): Set<String> {
        ensureDefaults(context)
        return prefs(context).getStringSet(KEY_BLOCKED_PKGS, emptySet())?.toSet() ?: emptySet()
    }

    fun setPackageBlocked(context: Context, packageName: String, blocked: Boolean) {
        val updated = getBlockedPackages(context).toMutableSet()
        if (blocked) updated.add(packageName) else updated.remove(packageName)
        prefs(context).edit().putStringSet(KEY_BLOCKED_PKGS, updated).apply()
    }

    fun isPackageBlocked(context: Context, packageName: String): Boolean {
        return getBlockedPackages(context).contains(packageName)
    }

    fun isBlockShortsReels(context: Context): Boolean {
        ensureDefaults(context)
        return prefs(context).getBoolean(KEY_BLOCK_SHORTS, ShieldConfig.BLOCK_SHORTS_REELS)
    }

    fun setBlockShortsReels(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BLOCK_SHORTS, enabled).apply()
    }

    fun getStrictUntil(context: Context): Long {
        ensureDefaults(context)
        return prefs(context).getLong(KEY_STRICT_UNTIL, 0L)
    }

    fun activateStrictModeMinutes(context: Context, minutes: Int) {
        val until = System.currentTimeMillis() + minutes * 60_000L
        prefs(context).edit().putLong(KEY_STRICT_UNTIL, until).apply()
    }
}
