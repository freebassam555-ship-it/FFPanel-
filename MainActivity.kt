package com.venice.ffpanel

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }

        box.addView(TextView(this).apply {
            text = "FF PANEL"
            textSize = 24f
        })

        box.addView(Button(this).apply {
            text = "1. 3ti permission overlay"
            setOnClickListener {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        })

        box.addView(Button(this).apply {
            text = "2. Chal panel"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "3ti permission lwel", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                ContextCompat.startForegroundService(
                    this@MainActivity,
                    Intent(this@MainActivity, PanelService::class.java)
                )
                finish()
            }
        })

        box.addView(Button(this).apply {
            text = "3. Wqef"
            setOnClickListener {
                stopService(Intent(this@MainActivity, PanelService::class.java))
            }
        })

        setContentView(box)
    }
}
