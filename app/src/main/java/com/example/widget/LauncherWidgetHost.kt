package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.model.SystemWidgetProviderInfo

class LauncherWidgetHost(private val context: Context) {

    private val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    private val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)

    fun startListening() {
        try {
            appWidgetHost.startListening()
        } catch (_: Exception) {
        }
    }

    fun stopListening() {
        try {
            appWidgetHost.stopListening()
        } catch (_: Exception) {
        }
    }

    fun getInstalledWidgetProviders(): List<SystemWidgetProviderInfo> {
        return try {
            appWidgetManager.installedProviders.map { info ->
                val label = info.loadLabel(context.packageManager)
                    ?: info.provider.shortClassName
                SystemWidgetProviderInfo(
                    providerComponent = info.provider,
                    label = label,
                    packageName = info.provider.packageName,
                    minHeightDp = info.minHeight.coerceIn(96, 260),
                )
            }.sortedBy { it.label.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        try {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        } catch (_: Exception) {
        }
    }

    fun tryBindWidget(appWidgetId: Int, provider: ComponentName): Boolean {
        return try {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
        } catch (_: Exception) {
            false
        }
    }

    fun getConfigureComponent(appWidgetId: Int): ComponentName? {
        return try {
            appWidgetManager.getAppWidgetInfo(appWidgetId)?.configure
        } catch (_: Exception) {
            null
        }
    }

    fun startConfigureActivity(activity: Activity, appWidgetId: Int, requestCode: Int): Boolean {
        return try {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                requestCode,
                null,
            )
            true
        } catch (e: Exception) {
            Log.w("LauncherWidgetHost", "Failed launching widget configure activity for $appWidgetId", e)
            false
        }
    }

    fun createBindPermissionIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun createWidgetView(appWidgetId: Int): AppWidgetHostView? {
        return try {
            val info: AppWidgetProviderInfo = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val HOST_ID = 1024
    }
}
