package com.example.services

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CapturedNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val sender: String,
    val text: String,
    val timestamp: Long,
    val canDirectReply: Boolean
)

class VirgoNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == packageName) return
        if (sbn.isOngoing) return

        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        val appName = runCatching {
            val appInfo = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(sbn.packageName.substringAfterLast('.'))

        val replyAction = findReplyAction(sbn.notification)
        if (replyAction != null) {
            replyActions[sbn.key] = replyAction
        }

        val entry = CapturedNotification(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            sender = title.ifBlank { appName },
            text = text,
            timestamp = sbn.postTime,
            canDirectReply = replyAction != null
        )

        val current = _notifications.value.toMutableList()
        current.removeAll { it.key == entry.key }
        current.add(0, entry)
        _notifications.value = current.take(40)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        replyActions.remove(sbn.key)
        _notifications.value = _notifications.value.filterNot { it.key == sbn.key }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        return notification.actions?.firstOrNull { action ->
            action.remoteInputs?.isNotEmpty() == true
        }
    }

    companion object {
        private val _notifications = MutableStateFlow<List<CapturedNotification>>(emptyList())
        val notifications: StateFlow<List<CapturedNotification>> = _notifications.asStateFlow()

        private val replyActions = mutableMapOf<String, Notification.Action>()

        fun sendDirectReply(key: String, replyText: String): ActionResult {
            val action = replyActions[key]
                ?: return ActionResult(false, "Direct reply isn't supported by this notification. You can copy and open the app instead.")
            val remoteInputs = action.remoteInputs
                ?: return ActionResult(false, "Reply field unavailable for this notification.")
            return runCatching {
                val intent = Intent()
                val bundle = Bundle()
                for (ri in remoteInputs) {
                    bundle.putCharSequence(ri.resultKey, replyText)
                }
                RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
                action.actionIntent.send(null, 0, intent)
                ActionResult(true, "Your approved reply was sent.")
            }.getOrElse {
                ActionResult(false, "Could not send reply: ${it.localizedMessage}")
            }
        }

        fun clearCachedNotifications() {
            replyActions.clear()
            _notifications.value = emptyList()
        }
    }
}
