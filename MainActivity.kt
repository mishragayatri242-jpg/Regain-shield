package com.regainshield.app

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Complete User-Driven Native Android Control Center:
 * - Step 1: Live 4-Permission Onboarding (Overlay, Usage Access, Accessibility, Battery)
 * - Step 2: Live Controls for Shorts/Reels Blocker & Strict Mode
 * - Step 3: Real Installed Apps List from PackageManager so users block ANY app on their phone
 */
class MainActivity : AppCompatActivity() {

    private lateinit var permissionSummary: TextView
    private lateinit var btnOverlay: Button
    private lateinit var btnUsage: Button
    private lateinit var btnAccessibility: Button
    private lateinit var btnBattery: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShieldPrefs.ensureDefaults(this)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#080C12"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 56, 44, 80)
        }

        val header = TextView(this).apply {
            text = "Regain Shield"
            textSize = 26f
            setTextColor(Color.WHITE)
        }

        val sub = TextView(this).apply {
            text = "Grant Android permissions below, then toggle any installed app on your phone to block it instantly."
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 8, 0, 24)
        }

        permissionSummary = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#34D399"))
            setPadding(0, 0, 0, 16)
        }

        btnOverlay = makePermButton {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        btnUsage = makePermButton {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        btnAccessibility = makePermButton {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        btnBattery = makePermButton {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                )
            )
        }

        root.addView(header)
        root.addView(sub)
        root.addView(permissionSummary)
        root.addView(btnOverlay)
        root.addView(btnUsage)
        root.addView(btnAccessibility)
        root.addView(btnBattery)

        // Real Reels/Shorts & Strict Mode Controls
        val shieldHeading = TextView(this).apply {
            text = "Focus Shields"
            textSize = 17f
            setTextColor(Color.WHITE)
            setPadding(0, 36, 0, 12)
        }
        root.addView(shieldHeading)

        val shortsSwitch = Switch(this).apply {
            text = "Block YouTube Shorts & Instagram Reels"
            setTextColor(Color.parseColor("#E2E8F0"))
            isChecked = ShieldPrefs.isBlockShortsReels(this@MainActivity)
            setPadding(0, 12, 0, 16)
            setOnCheckedChangeListener { _, checked ->
                ShieldPrefs.setBlockShortsReels(this@MainActivity, checked)
            }
        }
        root.addView(shortsSwitch)

        val strictBtn = Button(this).apply {
            text = "Activate 1-Hour Strict Mode Lock"
            setBackgroundColor(Color.parseColor("#7F1D1D"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                ShieldPrefs.activateStrictModeMinutes(this@MainActivity, 60)
                Toast.makeText(this@MainActivity, "Strict Mode locked for 60 minutes!", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(strictBtn)

        // Real Installed Apps Picker
        val appsHeading = TextView(this).apply {
            text = "Choose Apps on Your Phone to Block"
            textSize = 17f
            setTextColor(Color.WHITE)
            setPadding(0, 40, 0, 8)
        }
        val appsDesc = TextView(this).apply {
            text = "Every launchable app installed on your phone is listed below. Flip any switch ON to lock it immediately."
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 0, 0, 16)
        }
        root.addView(appsHeading)
        root.addView(appsDesc)

        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val installedApps = packageManager.queryIntentActivities(launcherIntent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .distinctBy { it.first }
            .filter { it.first != packageName }
            .sortedBy { it.second.lowercase() }

        val blockedSet = ShieldPrefs.getBlockedPackages(this)
        for ((pkg, label) in installedApps) {
            val row = Switch(this).apply {
                text = "$label\n$pkg"
                textSize = 13f
                setTextColor(Color.parseColor("#F1F5F9"))
                isChecked = blockedSet.contains(pkg)
                setPadding(12, 18, 12, 18)
                setOnCheckedChangeListener { _, isChecked ->
                    ShieldPrefs.setPackageBlocked(this@MainActivity, pkg, isChecked)
                }
            }
            root.addView(row)
        }

        scroll.addView(root)
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStatus()
    }

    private fun refreshPermissionStatus() {
        val overlayOk = Settings.canDrawOverlays(this)
        val usageOk = UsageStatsHelper.hasUsageAccessPermission(this)
        val accessOk = isAccessibilityServiceEnabled()
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        val batteryOk = pm.isIgnoringBatteryOptimizations(packageName)

        val count = listOf(overlayOk, usageOk, accessOk, batteryOk).count { it }
        permissionSummary.text = "Android Permissions Active: $count / 4"

        updatePermButton(btnOverlay, "1. Display Over Other Apps", overlayOk)
        updatePermButton(btnUsage, "2. Usage Access (Screen Time)", usageOk)
        updatePermButton(btnAccessibility, "3. Accessibility Blocker Service", accessOk)
        updatePermButton(btnBattery, "4. Battery Optimization Bypass", batteryOk)
    }

    private fun updatePermButton(btn: Button, label: String, granted: Boolean) {
        btn.text = if (granted) "$label — GRANTED" else "$label — Tap to Allow"
        btn.setBackgroundColor(
            if (granted) Color.parseColor("#064E3B") else Color.parseColor("#1E293B")
        )
        btn.setTextColor(
            if (granted) Color.parseColor("#6EE7B7") else Color.WHITE
        )
    }

    private fun makePermButton(onClick: () -> Unit): Button {
        return Button(this).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            isAllCaps = false
            textSize = 13f
            setPadding(32, 24, 32, 24)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 0, 0, 14)
            layoutParams = lp
            setOnClickListener { onClick() }
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains(packageName)
    }
}
