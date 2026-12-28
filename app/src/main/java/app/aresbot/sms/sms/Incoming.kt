// SIM extra names adapted from android_income_sms_gateway_webhook (MIT), see THIRD_PARTY.md.
package app.aresbot.sms.sms

const val UNKNOWN_SUBSCRIPTION = -1

data class Part(val sender: String?, val body: String?)

data class Incoming(val sender: String?, val body: String)

fun join(parts: List<Part>) = Incoming(
    sender = parts.firstNotNullOfOrNull { it.sender },
    body = parts.joinToString("") { it.body.orEmpty() },
)

private val SUBSCRIPTION_KEYS = listOf("android.telephony.extra.SUBSCRIPTION_INDEX", "subscription")

private val SLOT_KEYS = listOf(
    "android.telephony.extra.SLOT_INDEX",
    "slot", "phone", "simSlot", "simId", "slot_id", "slotId", "slotIdx", "simnum",
)

/** Never guesses: anything that cannot be read from the intent is [UNKNOWN_SUBSCRIPTION]. */
fun subscriptionIdOf(extra: (String) -> Any?, slotToSubscription: Map<Int, Int>): Int {
    fun number(key: String) = extra(key)?.toString()?.toIntOrNull()?.takeIf { it >= 0 }

    return SUBSCRIPTION_KEYS.firstNotNullOfOrNull(::number)
        ?: SLOT_KEYS.firstNotNullOfOrNull(::number)?.let(slotToSubscription::get)
        ?: UNKNOWN_SUBSCRIPTION
}
