package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager

class AliumAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) {
            instance = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
    }

    fun lockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } catch (e: Exception) {
                Log.w(TAG, "Lock screen global action failed", e)
                false
            }
        } else {
            false
        }
    }

    fun expandNotifications(): Boolean {
        return try {
            performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        } catch (e: Exception) {
            Log.w(TAG, "Expand notifications global action failed", e)
            false
        }
    }

    companion object {
        private const val TAG = "AliumA11yService"

        @Volatile
        private var instance: AliumAccessibilityService? = null

        fun isServiceEnabled(context: Context): Boolean {
            try {
                val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                val enabledList = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                if (enabledList != null) {
                    val pkg = context.packageName
                    val cls = AliumAccessibilityService::class.java.name
                    val matched = enabledList.any { info ->
                        val si = info.resolveInfo?.serviceInfo
                        si != null && si.packageName == pkg && si.name == cls
                    }
                    if (matched) return true
                }
            } catch (e: Exception) {
                Log.w(TAG, "AccessibilityManager check failed", e)
            }

            return try {
                val expected = ComponentName(context, AliumAccessibilityService::class.java)
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                ) ?: return false
                val splitter = TextUtils.SimpleStringSplitter(':')
                splitter.setString(enabledServices)
                while (splitter.hasNext()) {
                    val raw = splitter.next()
                    val parsed = ComponentName.unflattenFromString(raw)
                    if (parsed == expected) return true
                }
                false
            } catch (e: Exception) {
                Log.w(TAG, "Secure settings accessibility check failed", e)
                false
            }
        }

        fun tryLockScreen(): Boolean {
            return instance?.lockScreen() ?: false
        }

        fun tryExpandNotifications(): Boolean {
            return instance?.expandNotifications() ?: false
        }

        fun openAccessibilitySettings(context: Context) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to open Accessibility settings", e)
            }
        }
    }
}
