package com.venice.ffpanel

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class PanelService : Service() {

    private lateinit var wm: WindowManager
    private var panel: View? = null
    private var cross: View? = null
    private lateinit var p: WindowManager.LayoutParams
    private lateinit var cp: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        notifyForeground()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        addPanel()
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int) = START_STICKY
    override fun onBind(i: Intent?): IBinder? = null

    override fun onDestroy() {
        panel?.let { runCatching { wm.removeView(it) } }
        cross?.let { runCatching { wm.removeView(it) } }
        super.onDestroy()
    }

    private fun overlayType() =
        if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun notifyForeground() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel("p", "Panel", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, "p")
            .setContentTitle("FF Panel")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else
            startForeground(1, n)
    }

    private fun addPanel() {
        p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 32; y = 240
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(0xF01A1A1A.toInt())
                setStroke(dp(1), 0xFF00E676.toInt())
            }
        }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "FF PANEL"
            setTextColor(0xFF00E676.toInt())
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.15f
        }
        val close = TextView(this).apply {
            text = "  ×  "
            setTextColor(Color.WHITE)
            textSize = 16f
            setOnClickListener { stopSelf() }
        }
        bar.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(close)
        bar.setOnTouchListener(DragListener())

        root.addView(bar, LinearLayout.LayoutParams(dp(155), LinearLayout.LayoutParams.WRAP_CONTENT))

        val esp = Switch(this).apply {
            text = "ESP"
            setTextColor(Color.WHITE)
            textSize = 13f
            setOnCheckedChangeListener { _, on -> setEsp(on) }
        }
        val aim = Switch(this).apply {
            text = "AimDrag 100%"
            setTextColor(Color.WHITE)
            textSize = 13f
            setOnCheckedChangeListener { _, on -> if (on) showCross() else hideCross() }
        }

        root.addView(esp)
        root.addView(aim)

        panel = root
        wm.addView(root, p)
    }

    private inner class DragListener : View.OnTouchListener {
        private var dx = 0f
        private var dy = 0f
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX - p.x; dy = e.rawY - p.y }
                MotionEvent.ACTION_MOVE -> {
                    p.x = (e.rawX - dx).toInt()
                    p.y = (e.rawY - dy).toInt()
                    runCatching { wm.updateViewLayout(panel, p) }
                }
            }
            return true
        }
    }

    private fun showCross() {
        if (cross != null) return
        cp = WindowManager.LayoutParams(
            dp(60), dp(280),
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 420
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val dot = TextView(this).apply {
            text = "+"
            setTextColor(0xFF00E676.toInt())
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
        }
        val line = View(this).apply { setBackgroundColor(0x6600E676) }
        box.addView(dot)
        box.addView(line, LinearLayout.LayoutParams(dp(2), dp(220)))
        cross = box
        wm.addView(box, cp)
    }

    private fun hideCross() {
        cross?.let { runCatching { wm.removeView(it) } }
        cross = null
    }

    private fun setEsp(on: Boolean) {
        if (!on) {
            Thread {
                runCatching { Runtime.getRuntime().exec(arrayOf("su", "-c", "pkill -f esp.sh")) }
            }.start()
            toast("ESP OFF")
            return
        }
        Thread {
            val rooted = runCatching {
                Runtime.getRuntime().exec(arrayOf("su", "-c", "id")).waitFor() == 0
            }.getOrDefault(false)
            if (!rooted) { toast("Root ma kaynch"); return@Thread }

            val ok = runCatching {
                Runtime.getRuntime()
                    .exec(arrayOf("su", "-c", "sh /sdcard/FFPanel/esp.sh"))
                    .waitFor() == 0
            }.getOrDefault(false)
            toast(if (ok) "ESP ON" else "esp.sh ma mawjoudch")
        }.start()
    }
}
