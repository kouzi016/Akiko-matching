package koji.akiko_matching.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import koji.akiko_matching.MainActivity
import koji.akiko_matching.R
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.model.ChatMessage
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.MatchEvent

/** iOS の UNUserNotificationCenter によるローカル通知の移植 */
object Notifier {
    private const val CHANNEL_EVENTS = "events"
    private const val CHANNEL_CHAT = "chat"
    const val EXTRA_THREAD_ID = "threadId"
    const val KEY_REPLY = "REPLY_ACTION"

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
        val manager = appContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_EVENTS, "募集のお知らせ", NotificationManager.IMPORTANCE_HIGH)
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_CHAT, "チャット", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    private fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return true
    }

    fun showEvent(event: MatchEvent, body: String) {
        if (!canNotify()) return
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(appContext, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (event.isGuerrilla) "🔥 ゲリラ募集" else "📅 新しい募集")
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        // 重複通知を防ぐため event.id を識別子に
        try {
            NotificationManagerCompat.from(appContext).notify("event_${event.id}", 0, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showChatMessage(thread: ChatThread, message: ChatMessage) {
        if (!canNotify()) return
        val requestCode = thread.id.hashCode()

        // タップで対象チャットを開く
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_THREAD_ID, thread.id)
        }
        val openPending = PendingIntent.getActivity(
            appContext, requestCode, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // クイックリプライ
        val remoteInput = RemoteInput.Builder(KEY_REPLY).setLabel("メッセージを入力...").build()
        val replyIntent = Intent(appContext, ReplyReceiver::class.java).apply {
            putExtra(EXTRA_THREAD_ID, thread.id)
            putExtra("notificationTag", message.id)
        }
        val replyPending = PendingIntent.getBroadcast(
            appContext, requestCode, replyIntent, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val replyAction = NotificationCompat.Action.Builder(R.drawable.ic_notification, "返信する", replyPending)
            .addRemoteInput(remoteInput)
            .build()

        val notification = NotificationCompat.Builder(appContext, CHANNEL_CHAT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(thread.displayTitle)
            .setContentText("${message.senderName}: ${message.text}")
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(replyAction)
            .build()
        // message ID を識別子にして重複通知を防ぐ
        try {
            NotificationManagerCompat.from(appContext).notify(message.id, 0, notification)
        } catch (_: SecurityException) {
        }
    }
}

/** 通知からのクイックリプライを受け取ってメッセージを送信する */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val threadId = intent.getStringExtra(Notifier.EXTRA_THREAD_ID) ?: return
        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(Notifier.KEY_REPLY)?.toString() ?: return
        if (text.isNotBlank()) {
            AppStore.sendMessage(threadId, text)
        }
        intent.getStringExtra("notificationTag")?.let {
            NotificationManagerCompat.from(context).cancel(it, 0)
        }
    }
}
