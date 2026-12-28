package app.aresbot.sms.forward

import android.content.Context
import app.aresbot.sms.sms.activeSims
import app.aresbot.sms.sms.savedNumber

fun activeIds(context: Context): List<Int> = activeSims(context).map { it.subscriptionId }

fun currentState(context: Context): PhoneState =
    phoneState(Link(context).forwarding, activeIds(context)) { savedNumber(context, it) }

/** Called for every stored SMS; anything that is not a WhatsApp code stays on the phone. */
fun forwardIfCode(context: Context, smsId: Long, body: String, subscriptionId: Int) {
    val link = Link(context)
    if (link.token == null || parseCode(body) == null) return
    val status = statusAtArrival(link.forwarding, subscriptionId, activeIds(context)) { savedNumber(context, it) }
    Results(context)[smsId] = status
    if (status == Status.PENDING) enqueueUpload(context, smsId)
}
