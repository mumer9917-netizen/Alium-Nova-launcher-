package com.example.data

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.model.AppStorageInfo
import com.example.model.ContactEntry
import com.example.model.InstalledAppInfo
import com.example.model.SystemSettingShortcut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ContactsAndStorageHelper {

    val systemSettingShortcuts = listOf(
        SystemSettingShortcut("Wi-Fi Settings", "wifi wireless internet network", Settings.ACTION_WIFI_SETTINGS),
        SystemSettingShortcut("Bluetooth Settings", "bluetooth pair audio headphones", Settings.ACTION_BLUETOOTH_SETTINGS),
        SystemSettingShortcut("Display & Brightness", "display screen brightness dark mode", Settings.ACTION_DISPLAY_SETTINGS),
        SystemSettingShortcut("Sound & Vibration", "sound volume ringtone audio", Settings.ACTION_SOUND_SETTINGS),
        SystemSettingShortcut("Battery & Power", "battery power saver charging", Intent.ACTION_POWER_USAGE_SUMMARY),
        SystemSettingShortcut("Storage & Space", "storage memory disk cache", Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
        SystemSettingShortcut("Apps & Notifications", "apps uninstall permissions", Settings.ACTION_APPLICATION_SETTINGS),
        SystemSettingShortcut("Location & GPS", "location gps maps", Settings.ACTION_LOCATION_SOURCE_SETTINGS),
        SystemSettingShortcut("Security & Lock Screen", "security fingerprint pin lock", Settings.ACTION_SECURITY_SETTINGS),
        SystemSettingShortcut("Default Apps", "default launcher home browser", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        SystemSettingShortcut("Accessibility", "accessibility lock screen", Settings.ACTION_ACCESSIBILITY_SETTINGS),
        SystemSettingShortcut("Date & Time", "date time clock timezone", Settings.ACTION_DATE_SETTINGS),
        SystemSettingShortcut("Language & Input", "language keyboard urdu english", Settings.ACTION_LOCALE_SETTINGS),
        SystemSettingShortcut("Mobile Network / SIM", "sim data mobile network", Settings.ACTION_DATA_ROAMING_SETTINGS),
    )

    fun hasContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun searchContacts(context: Context, query: String): List<ContactEntry> =
        withContext(Dispatchers.IO) {
            if (query.isBlank() || !hasContactsPermission(context)) return@withContext emptyList()
            val results = mutableListOf<ContactEntry>()
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            )
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("%${query.trim()}%")
            try {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    selection,
                    args,
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                    val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val seen = HashSet<String>()
                    while (cursor.moveToNext() && results.size < 8) {
                        val name = cursor.getString(nameCol) ?: continue
                        val num = cursor.getString(numCol) ?: continue
                        val key = "$name:$num"
                        if (seen.add(key)) {
                            results.add(ContactEntry(cursor.getString(idCol), name, num))
                        }
                    }
                }
            } catch (_: Exception) {
            }
            results
        }

    fun dialContact(context: Context, phoneNumber: String) {
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun smsContact(context: Context, phoneNumber: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageStatsSettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        } catch (_: Exception) {
        }
    }

    fun openSystemStorageSettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            } catch (_: Exception) {
            }
        }
    }

    suspend fun inspectInstalledAppsStorage(
        context: Context,
        apps: List<InstalledAppInfo>,
    ): List<AppStorageInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val canUseStats = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasUsageStatsPermission(context)
        val statsManager = if (canUseStats) {
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        } else {
            null
        }
        val userHandle = Process.myUserHandle()

        apps.distinctBy { it.packageName }.mapNotNull { app ->
            try {
                val appInfo = pm.getApplicationInfo(app.packageName, 0)
                if (canUseStats && statsManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val stats = statsManager.queryStatsForPackage(
                        StorageManager.UUID_DEFAULT,
                        app.packageName,
                        userHandle,
                    )
                    val total = stats.appBytes + stats.dataBytes + stats.cacheBytes
                    AppStorageInfo(
                        packageName = app.packageName,
                        label = app.label,
                        totalBytes = total,
                        appBytes = stats.appBytes,
                        dataBytes = stats.dataBytes,
                        cacheBytes = stats.cacheBytes,
                        activityName = app.activityName,
                        isSystemApp = app.isSystemApp,
                    )
                } else {
                    var apkBytes = File(appInfo.sourceDir).length()
                    appInfo.splitSourceDirs?.forEach { splitPath ->
                        apkBytes += File(splitPath).length()
                    }
                    AppStorageInfo(
                        packageName = app.packageName,
                        label = app.label,
                        totalBytes = apkBytes,
                        appBytes = apkBytes,
                        dataBytes = 0L,
                        cacheBytes = 0L,
                        activityName = app.activityName,
                        isSystemApp = app.isSystemApp,
                    )
                }
            } catch (_: Exception) {
                null
            }
        }.sortedByDescending { it.totalBytes }
    }
}
