package app.aresbot.sms.forward

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.aresbot.sms.R
import app.aresbot.sms.sms.savedNumber
import app.aresbot.sms.sms.storedMessage
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SMS_ID = "sms_id"
private const val CHANNEL = "forwarding"
private const val NOTIFICATION_ID = 1

val ONLINE = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

/** The input is only the id: WorkManager writes its input to disk, so the code must not be in it. */
fun enqueueUpload(context: Context, smsId: Long) {
    val request = OneTimeWorkRequestBuilder<UploadWorker>()
        .setInputData(workDataOf(SMS_ID to smsId))
        .setConstraints(ONLINE)
        .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork("code-$smsId", ExistingWorkPolicy.REPLACE, request)
}

class UploadWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val smsId = inputData.getLong(SMS_ID, -1)
        val status = upload(smsId) ?: return@withContext Result.retry()
        Results(applicationContext)[smsId] = status
        Result.success()
    }

    /** Null to try again later. */
    private fun upload(smsId: Long): Status? {
        val context = applicationContext
        val link = Link(context)
        val token = link.token ?: return Status.FAILED
        val sms = runCatching { storedMessage(context, smsId) }.getOrNull() ?: return Status.FAILED
        val age = (System.currentTimeMillis() - sms.receivedAt).coerceAtLeast(0)
        if (age >= MAX_AGE_MS) return Status.EXPIRED
        val code = parseCode(sms.body) ?: return Status.FAILED

        val activeIds = activeIds(context)
        val status = statusAtArrival(link.forwarding, sms.subscriptionId, activeIds) { savedNumber(context, it) }
        if (status != Status.PENDING) return status
        val number = numberFor(sms.subscriptionId, activeIds) { savedNumber(context, it) } ?: return Status.NO_NUMBER

        return when (uploadCode(api(), token, number, code, age, currentState(context))) {
            Reply.OK -> Status.SENT.also { link.uploaded(System.currentTimeMillis()) }
            Reply.UNAUTHORIZED -> Status.FAILED.also { link.revoke(token) }
            Reply.RETRY -> null
            Reply.UNKNOWN_NUMBER, Reply.FAILED -> Status.FAILED
        }
    }

    // Below Android 12 expedited work runs as a foreground service, which needs a notification.
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val context = applicationContext
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_forwarding), NotificationManager.IMPORTANCE_LOW),
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_message)
            .setContentTitle(context.getString(R.string.notification_sending))
            .build()
        return ForegroundInfo(NOTIFICATION_ID, notification)
    }
}
