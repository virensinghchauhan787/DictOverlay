package com.dictoverlay.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.appcompat.app.AppCompatActivity
import com.dictoverlay.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnOverlayPerm.setOnClickListener {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"))
            )
        }

        binding.btnAccessibilityPerm.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnStart.setOnClickListener {
            startForegroundService(
                Intent(this, DictionaryOverlayService::class.java).apply {
                    action = DictionaryOverlayService.ACTION_START
                })
        }

        binding.btnStop.setOnClickListener {
            startService(Intent(this, DictionaryOverlayService::class.java).apply {
                action = DictionaryOverlayService.ACTION_STOP
            })
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasAccess = isAccessibilityEnabled()

        binding.tvOverlayStatus.text =
            if (hasOverlay) "\u2713  Overlay permission granted" else "\u2717  Overlay permission needed"
        binding.tvAccessibilityStatus.text =
            if (hasAccess) "\u2713  Accessibility enabled" else "\u2717  Accessibility service needed"

        binding.tvOverlayStatus.setTextColor(
            getColor(if (hasOverlay) android.R.color.holo_green_light else android.R.color.holo_red_light))
        binding.tvAccessibilityStatus.setTextColor(
            getColor(if (hasAccess) android.R.color.holo_green_light else android.R.color.holo_red_light))

        binding.btnStart.isEnabled = hasOverlay && hasAccess
    }

    private fun isAccessibilityEnabled(): Boolean {
        val am = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName }
    }
}
