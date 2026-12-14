package com.regainshield.app

import java.security.MessageDigest
import java.util.Calendar

data class BlockedAppRule(
    val packageName: String,
    val appName: String,
    val isLocked: Boolean,
    val dailyLimitMinutes: Int,
    val mindfulPauseSeconds: Int,
    val blockShortForm: Boolean
)

data class BlockingSchedule(
    val name: String,
    val startTime: String,
    val endTime: String,
    val days: Set<String>,
    val strictLocked: Boolean,
    val enabled: Boolean
)

object ShieldConfig {
    const val PIN_SHA256_HASH = "2255d2f57979cd4a6262b09a4ccec2a28f2928943bb41c5083e24a5f0bb1a2fa"
    const val YOUTUBE_STUDY_MODE = false
    const val BLOCK_SHORTS_REELS = false
    const val STRICT_MODE_UNTIL_MS = 0L

    val RULES: List<BlockedAppRule> = listOf(
        BlockedAppRule("com.google.android.youtube", "YouTube", isLocked = true, dailyLimitMinutes = 45, mindfulPauseSeconds = 6, blockShortForm = true),
        BlockedAppRule("com.instagram.android", "Instagram", isLocked = true, dailyLimitMinutes = 20, mindfulPauseSeconds = 8, blockShortForm = true),
        BlockedAppRule("com.whatsapp", "WhatsApp Web", isLocked = true, dailyLimitMinutes = 40, mindfulPauseSeconds = 5, blockShortForm = false),
        BlockedAppRule("com.twitter.android", "X (Twitter)", isLocked = false, dailyLimitMinutes = 20, mindfulPauseSeconds = 8, blockShortForm = false),
        BlockedAppRule("com.zhiliaoapp.musically", "TikTok", isLocked = true, dailyLimitMinutes = 15, mindfulPauseSeconds = 10, blockShortForm = true),
        BlockedAppRule("com.google.android.apps.photos", "Private Media Vault", isLocked = true, dailyLimitMinutes = 0, mindfulPauseSeconds = 0, blockShortForm = false)
    )

    val SCHEDULES: List<BlockingSchedule> = listOf(
        BlockingSchedule("Deep Study Window", "09:00", "12:30", setOf("Mon", "Tue", "Wed", "Thu", "Fri"), strictLocked = true, enabled = true),
        BlockingSchedule("Bedtime Wind-Down", "22:30", "06:30", setOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), strictLocked = true, enabled = true)
    )

    fun verifyPin(plainPin: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("regain_shield_v1:" + plainPin.trim()).toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return hex == PIN_SHA256_HASH
    }

    fun getActiveScheduleNow(): BlockingSchedule? {
        val cal = Calendar.getInstance()
        val dayLabels = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val today = dayLabels[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        return SCHEDULES.firstOrNull { sched ->
            if (!sched.enabled || !sched.days.contains(today)) return@firstOrNull false
            val start = parseMinutes(sched.startTime)
            val end = parseMinutes(sched.endTime)
            if (start <= end) {
                nowMins in start until end
            } else {
                nowMins >= start || nowMins < end
            }
        }
    }

    private fun parseMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }
}
