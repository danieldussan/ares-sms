package app.aresbot.sms.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager

private const val TIGO_OWN_NUMBER = "*255*4#"

/** The code is known for Tigo Colombia only; other operators use their own. */
val Sim.canDetectNumber: Boolean
    get() = country.equals("co", ignoreCase = true) && operator.contains("tigo", ignoreCase = true)

/** Asks the operator through this SIM. [onResult] gets null when no number could be read. */
fun detectNumber(context: Context, subscriptionId: Int, onResult: (String?) -> Unit) {
    // Lint only accepts the direct check, not the hasPermission helper.
    if (context.checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
        return onResult(null)
    }
    val telephony = context.getSystemService(TelephonyManager::class.java)
        ?.createForSubscriptionId(subscriptionId) ?: return onResult(null)
    val callback = object : TelephonyManager.UssdResponseCallback() {
        override fun onReceiveUssdResponse(manager: TelephonyManager, request: String, response: CharSequence) =
            onResult(numberFromReply(response.toString()))

        override fun onReceiveUssdResponseFailed(manager: TelephonyManager, request: String, failureCode: Int) =
            onResult(null)
    }
    try {
        telephony.sendUssdRequest(TIGO_OWN_NUMBER, callback, Handler(Looper.getMainLooper()))
    } catch (_: RuntimeException) {
        // Makers differ in what they throw here; typing the number always works.
        onResult(null)
    }
}
