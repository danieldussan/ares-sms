package app.aresbot.sms.sms

private val SEPARATORS = Regex("""[\s\-()\[\]{}]""")
private val E164 = Regex("""^\+[1-9]\d{6,14}$""")

/** The number without separators, or null when it is not a full international number. */
fun normalizeNumber(input: String): String? = input.replace(SEPARATORS, "").takeIf(E164::matches)

private val CO_MOBILE = Regex("""(?<!\d)(?:\+?57 ?)?(3\d{9})(?!\d)""")

/** The Colombian mobile number in an operator's reply, or null when there is none or more than one. */
fun numberFromReply(reply: String): String? =
    CO_MOBILE.findAll(reply).map { "+57" + it.groupValues[1] }.distinct().singleOrNull()
