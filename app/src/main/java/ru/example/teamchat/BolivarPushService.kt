package ru.example.teamchat

import android.content.Context
import androidx.work.*
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.android.gms.tasks.Tasks
import java.util.concurrent.TimeUnit

// Enable only in a build paired with a compatible Mattermost push proxy.
internal fun pushConfigured(context:Context) =
    FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME }

internal fun registerPush(context:Context) {
    if(!pushConfigured(context)) return
    val job=OneTimeWorkRequestBuilder<RegisterPushWorker>()
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork("bolivar-fcm",ExistingWorkPolicy.REPLACE,job)
}

class RegisterPushWorker(context:Context,params:WorkerParameters):Worker(context,params) {
    override fun doWork():Result {
        val session=MattermostSessionStore(applicationContext)
        val token=session.readToken() ?: return Result.success()
        val server=session.serverUrl
        if(!pushConfigured(applicationContext)) return Result.success()
        return try {
            val device=Tasks.await(FirebaseMessaging.getInstance().token,30,TimeUnit.SECONDS)
            if(!isStopped && session.readToken()==token && session.serverUrl==server) {
                MattermostApi(server).attachPush(token,device)
            }
            Result.success()
        } catch(e:Exception) {
            if(runAttemptCount < 5) Result.retry() else Result.failure()
        }
    }
}

class BolivarPushService:FirebaseMessagingService() {
    override fun onNewToken(token:String) { registerPush(this) }

    override fun onMessageReceived(message:RemoteMessage) {
        if(!pushConfigured(this)) return
        val channel=message.data["channel_id"] ?: return
        if(!channel.matches(Regex("[a-z0-9]{26}"))) return
        // Never show text supplied by an unverified push payload. Recheck the
        // current account's unread count and reuse WebSocket deduplication.
        val job=OneTimeWorkRequestBuilder<InboxWorker>()
            .setInputData(workDataOf("pushChannel" to channel))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .apply { if(android.os.Build.VERSION.SDK_INT>=31) setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST) }
            .build()
        WorkManager.getInstance(this).enqueueUniqueWork("bolivar-push-$channel",ExistingWorkPolicy.REPLACE,job)
    }
}
