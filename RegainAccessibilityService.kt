package com.regainshield.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * REAL Android OS-level AccessibilityService:
 * 1. Dynamically blocks ANY app toggled ON by the user in MainActivity (ShieldPrefs).
 * 2. Auto-exits YouTube Shorts & Instagram Reels in real time via GLOBAL_ACTION_BACK.
 * 3. Enforces real wall-clock blocking schedules & UsageStatsManager daily limits.
 */
class RegainAccessibilityService : AccessibilityService() {

    private lateinit var overlayManager: AppLockOverlayManager
    private val unlockedPasses = mutableMapOf<String, Long>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        ShieldPrefs.ensureDefaults(this)
        overlayManager = AppLockOverlayManager(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        val rule = ShieldConfig.RULES.find { it.packageName == pkg }
        val userBlocked = ShieldPrefs.isPackageBlocked(this, pkg)
        val blockShorts = ShieldPrefs.isBlockShortsReels(this) || (rule?.blockShortForm == true)

        // 1. Real-time YouTube Shorts & Instagram Reels blocker
        if (blockShorts) {
            val rootNode = rootInActiveWindow
            if (rootNode != null && isViewingShortFormFeed(pkg, rootNode)) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                return
            }
        }

        // Skip if neither user-blocked nor governed by a rule
        if (!userBlocked && rule == null) return

        // 2. Active 5-minute unlocked pass check (bypassed if strict mode is active)
        val strictActive = System.currentTimeMillis() < ShieldPrefs.getStrictUntil(this)
        val activeSchedule = ShieldConfig.getActiveScheduleNow()
        val passExpiry = unlockedPasses[pkg] ?: 0L
        if (!strictActive && System.currentTimeMillis() < passExpiry) return

        // 3. Real daily usage limit via UsageStatsManager
        val usedMins = UsageStatsHelper.getUsedMinutesToday(this, pkg)
        val limit = rule?.dailyLimitMinutes ?: 0
        val overLimit = limit > 0 && usedMins >= limit

        if (userBlocked || overLimit || strictActive || activeSchedule != null) {
            val label = rule?.appName ?: runCatching {
                val info = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(info).toString()
            }.getOrDefault(pkg)

            val reason = when {
                strictActive -> "Strict Mode Locked"
                activeSchedule != null -> "Schedule: ${activeSchedule.name}"
                overLimit -> "Daily Limit (${usedMins}m/${limit}m)"
                else -> "Blocked by User"
            }

            overlayManager.showShield(
                appLabel = label,
                reason = reason,
                strictLocked = strictActive || (activeSchedule?.strictLocked == true),
                onUnlocked = {
                    unlockedPasses[pkg] = System.currentTimeMillis() + 5 * 60_000L
                },
                onExitToHome = {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }
            )
        }
    }

    private fun isViewingShortFormFeed(pkg: String, root: AccessibilityNodeInfo): Boolean {
        if (pkg == "com.google.android.youtube") {
            val shortsNodes = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/reel_recycler")
            if (!shortsNodes.isNullOrEmpty()) return true
        }
        if (pkg == "com.instagram.android") {
            val reelsNodes = root.findAccessibilityNodeInfosByViewId("com.instagram.android:id/clips_viewer_view_pager")
            if (!reelsNodes.isNullOrEmpty()) return true
        }
        return false
    }

    override fun onInterrupt() {
        overlayManager.dismiss()
    }
}
