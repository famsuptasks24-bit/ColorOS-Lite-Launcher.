package com.coloros.lite

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.camera2.CameraManager
import android.net.wifi.WifiManager
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.*

class ShadeService : Service() {
    private lateinit var wm: WindowManager
    private var triggerView: View? = null
    private var shadeView: View? = null
    private var torchOn = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        addTopTrigger()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "OPEN_SHADE") openShade()
        return START_STICKY
    }

    private fun addTopTrigger() {
        if (triggerView != null) return
        val bar = View(this).apply { setBackgroundColor(0x01000000) }
        var startY = 0f
        bar.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startY = event.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    if (event.rawY - startY > 45) openShade()
                    true
                }
                else -> false
            }
        }
        val params = WindowManager.LayoutParams(
            260, 32,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END }
        wm.addView(bar, params)
        triggerView = bar
    }

    private fun openShade() {
        if (shadeView != null) return
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_shade, null)

        view.findViewById<TextView>(R.id.btnCloseShade).setOnClickListener { closeShade() }

        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        view.findViewById<Button>(R.id.tileWifi).setOnClickListener {
            @Suppress("DEPRECATION")
            wifi.isWifiEnabled = !wifi.isWifiEnabled
            Toast.makeText(this, "Wi-Fi Toggled", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<Button>(R.id.tileData).setOnClickListener {
            closeShade()
            startActivity(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        view.findViewById<Button>(R.id.tileTorch).setOnClickListener {
            try {
                val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                torchOn = !torchOn
                cm.setTorchMode(cm.cameraIdList[0], torchOn)
            } catch (_: Exception) {}
        }

        val seek = view.findViewById<SeekBar>(R.id.seekBrightness)
        seek.progress = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser && Settings.System.canWrite(this@ShadeService)) {
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, p)
                }
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        view.findViewById<TextView>(R.id.btnNotifPerm).setOnClickListener {
            closeShade()
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        val list = view.findViewById<ListView>(R.id.notifList)
        val items = NotifListener.activeNotes.ifEmpty { listOf("No active notifications (Tap 'Grant Access' above)") }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(view, params)
        shadeView = view
    }

    private fun closeShade() {
        shadeView?.let { wm.removeView(it); shadeView = null }
    }

    override fun onDestroy() {
        closeShade()
        triggerView?.let { wm.removeView(it); triggerView = null }
        super.onDestroy()
    }
}
