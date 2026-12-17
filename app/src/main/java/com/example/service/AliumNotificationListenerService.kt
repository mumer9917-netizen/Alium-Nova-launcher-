package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.model.NotificationDigestItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationSnapshotEntry(
    val packageName: String,
    val groupKey: String,
    val isOngoing: Boolean,
    val isGroupSummary: Boolean,
    val number: Int,
    val messagesCount: Int,
    val textLinesCount: Int,
    val title: String,
    val text: String,
    val postTime: Long,
)

class AliumNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        recomputeCounts()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        clearSnapshot()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                requestRebind(ComponentName(this, AliumNotificationListenerService::class.java))
            } catch (e: Exception) {
                Log.w(TAG, "Failed to request notification listener rebind", e)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _isConnected.value = false
        clearSnapshot()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        recomputeCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        recomputeCounts()
    }

    private fun recomputeCounts() {
        if (!_isConnected.value) {
            clearSnapshot()
            return
        }
        val active = try {
            activeNotifications ?: emptyArray()
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading active notifications", e)
            clearSnapshot()
            return
        }

        val entries = active.mapNotNull { sbn ->
            val pkg = sbn.packageName ?: return@mapNotNull null
            val notification = sbn.notification ?: return@mapNotNull null
            val extras = notification.extras
            val isSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            val messagesCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                extras?.getParcelableArray(Notification.EXTRA_MESSAGES)?.size ?: 0
            } else {
                0
            }
            val textLinesCount = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.size ?: 0
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = (
                extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
                )?.toString()?.trim().orEmpty()

            NotificationSnapshotEntry(
                packageName = pkg,
                groupKey = sbn.groupKey ?: "${sbn.id}_${sbn.tag.orEmpty()}",
                isOngoing = sbn.isOngoing,
                isGroupSummary = isSummary,
                number = notification.number,
                messagesCount = messagesCount,
                textLinesCount = textLinesCount,
                title = title,
                text = text,
                postTime = sbn.postTime,
            )
        }

        val (counts, digest) = aggregateNotifications(entries)
        _unreadCounts.value = counts
        _digestItems.value = digest
    }

    companion object {
        private const val TAG = "AliumNotifListener"

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _unreadCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val unreadCounts: StateFlow<Map<String, Int>> = _unreadCounts.asStateFlow()

        private val _digestItems = MutableStateFlow<List<NotificationDigestItem>>(emptyList())
        val digestItems: StateFlow<List<NotificationDigestItem>> = _digestItems.asStateFlow()

        fun clearSnapshot() {
            _unreadCounts.value = emptyMap()
            _digestItems.value = emptyList()
        }

        /**
         * Aggregates unread notification counts accurately across Android notification groups.
         * Solves the common Android issue where bundled apps (WhatsApp, Telegram, Gmail)
         * appear as only 1-2 StatusBarNotification objects while carrying 10+ messages in
         * Notification.number, EXTRA_MESSAGES, or EXTRA_TEXT_LINES.
         */
        fun aggregateNotifications(
            entries: List<NotificationSnapshotEntry>,
        ): Pair<Map<String, Int>, List<NotificationDigestItem>> {
            val activeNonOngoing = entries.filter { !it.isOngoing }
            val byPackage = activeNonOngoing.groupBy { it.packageName }
            val counts = mutableMapOf<String, Int>()
            val digest = mutableListOf<NotificationDigestItem>()

            for ((pkg, pkgEntries) in byPackage) {
                val byGroup = pkgEntries.groupBy { it.groupKey }
                var pkgTotal = 0

                for ((_, groupEntries) in byGroup) {
                    val children = groupEntries.filter { !it.isGroupSummary }
                    val summaries = groupEntries.filter { it.isGroupSummary }

                    val childrenCount = children.sumOf { child ->
                        maxOf(
                            1,
                            child.number,
                            child.messagesCount,
                            child.textLinesCount,
                        )
                    }
                    val summaryCount = summaries.maxOfOrNull { summary ->
                        maxOf(
                            1,
                            summary.number,
                            summary.messagesCount,
                            summary.textLinesCount,
                        )
                    } ?: 0

                    pkgTotal += maxOf(childrenCount, summaryCount)
                }

                if (pkgTotal > 0) {
                    counts[pkg] = pkgTotal
                    val latest = pkgEntries
                        .filter { it.title.isNotBlank() || it.text.isNotBlank() }
                        .sortedWith(
                            compareBy<NotificationSnapshotEntry> { it.isGroupSummary }
                                .thenByDescending { it.postTime },
                        )
                        .firstOrNull()
                    if (latest != null) {
                        digest.add(
                            NotificationDigestItem(
                                packageName = pkg,
                                title = latest.title.ifBlank { pkg.substringAfterLast('.') },
                                text = latest.text.ifBlank { "$pkgTotal unread notifications" },
                                count = pkgTotal,
                            ),
                        )
                    }
                }
            }

            return counts to digest.sortedByDescending { it.count }.take(6)
        }

        fun isPermissionGranted(context: Context): Boolean {
            return NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }

        fun openNotificationListenerSettings(context: Context) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            } catch (_: Exception) {
            }
        }
    }
}
