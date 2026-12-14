package com.regainshield.app

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class AppLockOverlayManager(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: LinearLayout? = null

    fun showShield(
        appLabel: String,
        reason: String,
        strictLocked: Boolean,
        onUnlocked: () -> Unit,
        onExitToHome: () -> Unit
    ) {
        if (overlayView != null) return
        if (!Settings.canDrawOverlays(context)) {
            onExitToHome()
            return
        }

        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#FA080C12"))
            setPadding(64, 64, 64, 64)
        }

        val badge = TextView(context).apply {
            text = "REGAIN SHIELD ACTIVE"
            textSize = 12f
            setTextColor(Color.parseColor("#34D399"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 14)
        }

        val title = TextView(context).apply {
            text = "$appLabel — $reason"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(context).apply {
            text = if (strictLocked) {
                "Strict Mode is locked. Return home and stay focused."
            } else {
                "Take a deep breath. Enter your Regain Shield PIN to unlock a 5-minute window, or exit now."
            }
            textSize = 14f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 32)
        }

        val exitBtn = Button(context).apply {
            text = "Close App & Stay Focused"
            setBackgroundColor(Color.parseColor("#10B981"))
            setTextColor(Color.parseColor("#04140F"))
            setOnClickListener {
                dismiss()
                onExitToHome()
            }
        }

        layout.addView(badge)
        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(exitBtn)

        if (!strictLocked) {
            val pinField = EditText(context).apply {
                hint = "Enter Vault PIN"
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                setTextColor(Color.WHITE)
                setHintTextColor(Color.parseColor("#64748B"))
                gravity = Gravity.CENTER
                setPadding(0, 36, 0, 12)
            }

            val errorLabel = TextView(context).apply {
                text = ""
                setTextColor(Color.parseColor("#F87171"))
                gravity = Gravity.CENTER
                setPadding(0, 8, 0, 16)
            }

            val unlockBtn = Button(context).apply {
                text = "Verify PIN & Unlock 5m"
                setBackgroundColor(Color.parseColor("#1E293B"))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    if (ShieldConfig.verifyPin(pinField.text.toString())) {
                        dismiss()
                        onUnlocked()
                    } else {
                        errorLabel.text = "Incorrect PIN. Shield remains locked."
                        pinField.setText("")
                    }
                }
            }

            layout.addView(pinField)
            layout.addView(errorLabel)
            layout.addView(unlockBtn)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        overlayView = layout
        windowManager.addView(layout, params)
    }

    fun dismiss() {
        overlayView?.let {
            runCatching { windowManager.removeView(it) }
            overlayView = null
        }
    }
}
