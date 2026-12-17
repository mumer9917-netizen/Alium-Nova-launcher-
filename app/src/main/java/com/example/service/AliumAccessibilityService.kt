package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import com.example.MainActivity
import com.example.data.LauncherPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

object AppLockGuard {
    enum class LockAction {
        ALLOW,
        PROMPT_UNLOCK,
    }

    private const val PROMPT_DEBOUNCE_MS = 850L

    @Volatile private var protectedPackages: Set<String> = emptySet()
    @Volatile private var knownLaunchablePackages: Set<String> = emptySet()
    @Volatile private var temporarilyUnlockedPackage: String? = null
    @Volatile private var lastPromptPackage: String? = null
    @Volatile private var lastPromptElapsedMs: Long = 0L

    @Synchronized
    fun updateConfig(lockedPackages: Set<String>, hasVaultSecret: Boolean) {
        protectedPackages = if (hasVaultSecret) lockedPackages else emptySet()
        if (temporarilyUnlockedPackage != null && temporarilyUnlockedPackage !in protectedPackages) {
            temporarilyUnlockedPackage = null
        }
    }

    @Synchronized
    fun updateKnownPackages(packages: Set<String>) {
        knownLaunchablePackages = packages
    }

    @Synchronized
    fun grantTemporaryUnlock(packageName: String) {
        temporarilyUnlockedPackage = packageName
        lastPromptPackage = null
    }

    @Synchronized
    fun clearTemporaryUnlock() {
        temporarilyUnlockedPackage = null
        lastPromptPackage = null
    }

    @Synchronized
    fun onWindowStateChanged(
        pkg: String,
        ownPackageName: String,
        nowElapsedMs: Long,
    ): LockAction {
        if (pkg.isBlank() || pkg == ownPackageName) return LockAction.ALLOW

        // Re-lock previous session once user switches into a different real installed app
        if (temporarilyUnlockedPackage != null &&
            pkg != temporarilyUnlockedPackage &&
            pkg in knownLaunchablePackages
        ) {
            temporarilyUnlockedPackage = null
        }

        if (pkg !in protectedPackages) return LockAction.ALLOW
        if (pkg == temporarilyUnlockedPackage) return LockAction.ALLOW

        val recentlyPrompted = lastPromptPackage == pkg &&
            (nowElapsedMs - lastPromptElapsedMs) in 0L..PROMPT_DEBOUNCE_MS
        if (recentlyPrompted) return LockAction.ALLOW

        lastPromptPackage = pkg
        lastPromptElapsedMs = nowElapsedMs
        return LockAction.PROMPT_UNLOCK
    }
}

class AliumAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var settingsJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        settingsJob?.cancel()
        val prefsRepo = LauncherPreferencesRepository(applicationContext)
        settingsJob = serviceScope.launch {
            prefsRepo.settingsFlow.collectLatest { settings ->
                val hasSecret = settings.vaultPinHash != null || settings.vaultPatternHash != null
                AppLockGuard.updateConfig(settings.lockedPackages, hasSecret)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        val action = AppLockGuard.onWindowStateChanged(
            pkg = pkg,
            ownPackageName = packageName,
            nowElapsedMs = SystemClock.elapsedRealtime(),
        )
        if (action == AppLockGuard.LockAction.PROMPT_UNLOCK) {
            try {
                val gateIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP,
                    )
                    putExtra(EXTRA_LOCKED_PACKAGE, pkg)
                }
                startActivity(gateIntent)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to launch app lock prompt for $pkg", e)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        settingsJob?.cancel()
        if (instance === this) {
            instance = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        settingsJob?.cancel()
        serviceScope.cancel()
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
        const val EXTRA_LOCKED_PACKAGE = "com.example.extra.LOCKED_APP_PACKAGE"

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
