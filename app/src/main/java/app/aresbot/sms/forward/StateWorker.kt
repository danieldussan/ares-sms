package app.aresbot.sms.forward

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Unique work, the last one wins; the state is read when it runs. */
fun sendState(context: Context) {
    if (Link(context).token == null) return
    val request = OneTimeWorkRequestBuilder<StateWorker>()
        .setConstraints(ONLINE)
        .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork("state", ExistingWorkPolicy.REPLACE, request)
}

// ponytail: a SIM swapped while the app stays closed is noticed the next time it is opened (the
// server answers 422 for a new number anyway). Add a subscription listener if that is too late.
fun sendStateIfChanged(context: Context) {
    val link = Link(context)
    if (link.token != null && link.sentState != currentState(context).toString()) sendState(context)
}

class StateWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result {
        val link = Link(applicationContext)
        val token = link.token ?: return Result.success()
        val state = currentState(applicationContext)
        return when (api().state(token, state)) {
            Reply.OK -> Result.success().also { link.sentState = state.toString() }
            Reply.UNAUTHORIZED -> Result.success().also { link.revoke(token) }
            Reply.RETRY -> Result.retry()
            Reply.UNKNOWN_NUMBER, Reply.FAILED -> Result.failure()
        }
    }
}
