package app.aresbot.sms.forward

/** What happened to a WhatsApp code, by the id of its SMS. It never holds the code. */
enum class Status { PENDING, SENT, FAILED, OFF, NO_NUMBER, UNKNOWN_SIM, EXPIRED }

/** The server drops a code this long after its SMS arrived. */
const val MAX_AGE_MS = 5 * 60_000L

private const val MAX_NUMBERS = 4

data class PhoneState(val forwarding: Boolean, val numbers: List<String>)

/** Null when the SIM is not one in the phone, or no number was saved for it. */
fun numberFor(subscriptionId: Int, activeIds: List<Int>, savedNumber: (Int) -> String?): String? =
    if (subscriptionId in activeIds) savedNumber(subscriptionId) else null

fun statusAtArrival(
    forwarding: Boolean,
    subscriptionId: Int,
    activeIds: List<Int>,
    savedNumber: (Int) -> String?,
): Status = when {
    !forwarding -> Status.OFF
    subscriptionId !in activeIds -> Status.UNKNOWN_SIM
    savedNumber(subscriptionId) == null -> Status.NO_NUMBER
    else -> Status.PENDING
}

fun phoneState(forwarding: Boolean, activeIds: List<Int>, savedNumber: (Int) -> String?) =
    PhoneState(forwarding, activeIds.mapNotNull(savedNumber).distinct().take(MAX_NUMBERS))

/** The ids to forget so that only the [keep] newest remain. */
fun oldestIds(ids: List<Long>, keep: Int): List<Long> = ids.sorted().dropLast(keep)

private const val LINK_CODE_LENGTH = 8

/** What the link code field keeps of typed or pasted text. */
fun linkCodeInput(text: String): String =
    text.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' || it == '-' }.take(LINK_CODE_LENGTH + 1)

fun linkCode(input: String): String? =
    linkCodeInput(input).replace("-", "").takeIf { it.length == LINK_CODE_LENGTH }
