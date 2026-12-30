package com.reelguard.app.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.reelguard.app.data.usage.PermissionHelper

/**
 * Optional SYSTEM_ALERT_WINDOW overlay banner used as a lightweight interruption when
 * Android restricts background activity launch timing on certain OEM ROMs.
 */
class OverlayBlocker(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null

    fun show(title: String, message: String, onExitHome: () -> Unit) {
        if (!PermissionHelper.hasOverlayPermission(context)) return
        mainHandler.post {
            dismissInternal()

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(64, 72, 64, 72)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F50D1115"))
                    cornerRadius = 48f
                    setStroke(3, Color.parseColor("#D16B73"))
                }
            }

            val badge = TextView(context).apply {
                text = "PACEHOLD LIMIT"
                setTextColor(Color.parseColor("#D16B73"))
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                letterSpacing = 0.14f
                gravity = Gravity.CENTER
            }

            val titleView = TextView(context).apply {
                text = title
                setTextColor(Color.parseColor("#EBF0F2"))
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, 24, 0, 12)
            }

            val bodyView = TextView(context).apply {
                text = message
                setTextColor(Color.parseColor("#9AA7B2"))
                textSize = 15f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 40)
            }

            val homeBtn = Button(context).apply {
                text = "Return to Home Screen"
                setTextColor(Color.parseColor("#0D1115"))
                isAllCaps = false
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#6CC4AE"))
                    cornerRadius = 28f
                }
                setPadding(48, 24, 48, 24)
                setOnClickListener {
                    dismissInternal()
                    goHome()
                    onExitHome()
                }
            }

            val dismissBtn = TextView(context).apply {
                text = "Dismiss Banner"
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(0, 28, 0, 0)
                setOnClickListener { dismissInternal() }
            }

            card.addView(badge)
            card.addView(titleView)
            card.addView(bodyView)
            card.addView(homeBtn)
            card.addView(dismissBtn)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
            }

            try {
                windowManager.addView(card, params)
                overlayView = card
            } catch (_: Exception) {
                overlayView = null
            }
        }
    }

    fun dismiss() {
        mainHandler.post { dismissInternal() }
    }

    private fun dismissInternal() {
        overlayView?.let { v ->
            try {
                windowManager.removeView(v)
            } catch (_: Exception) {
            }
        }
        overlayView = null
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(homeIntent)
    }
}
