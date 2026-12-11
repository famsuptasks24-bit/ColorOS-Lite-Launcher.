package com.coloros.lite

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

data class AppItem(val label: String, val pkg: String, val icon: Drawable)

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } else {
            startService(Intent(this, ShadeService::class.java))
        }

        val grid = findViewById<RecyclerView>(R.id.appGrid)
        grid.layoutManager = GridLayoutManager(this, 5)
        grid.adapter = AppAdapter(loadApps())

        findViewById<TextView>(R.id.btnShade).setOnClickListener {
            startService(Intent(this, ShadeService::class.java).apply { action = "OPEN_SHADE" })
        }
        findViewById<TextView>(R.id.dockPhone).setOnClickListener {
            startActivity(Intent(Intent.ACTION_DIAL))
        }
        findViewById<TextView>(R.id.dockMsgs).setOnClickListener {
            packageManager.getLaunchIntentForPackage("com.google.android.apps.messaging")?.let { startActivity(it) }
                ?: startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING))
        }
        findViewById<TextView>(R.id.dockBrowser).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com")))
        }
        findViewById<TextView>(R.id.dockSettings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    override fun onBackPressed() { /* Keep home screen active */ }

    private fun loadApps(): List<AppItem> {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .map {
                AppItem(
                    it.loadLabel(packageManager).toString(),
                    it.activityInfo.packageName,
                    it.loadIcon(packageManager)
                )
            }
            .filter { it.pkg != packageName }
            .sortedBy { it.label.lowercase() }
    }

    inner class AppAdapter(private val apps: List<AppItem>) : RecyclerView.Adapter<AppAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val icon: ImageView = v.findViewById(R.id.appIcon)
            val label: TextView = v.findViewById(R.id.appLabel)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false))

        override fun getItemCount() = apps.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val app = apps[position]
            holder.label.text = app.label
            holder.icon.setImageDrawable(app.icon)
            holder.itemView.setOnClickListener {
                packageManager.getLaunchIntentForPackage(app.pkg)?.let { startActivity(it) }
            }
        }
    }
}
