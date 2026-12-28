package app.aresbot.sms.sms

private val SEPARATORS = Regex("""[\s\-()\[\]{}]""")
private val E164 = Regex("""^\+[1-9]\d{6,14}$""")

/** The number without separators, or null when it is not a full international number. */
fun normalizeNumber(input: String): String? = input.replace(SEPARATORS, "").takeIf(E164::matches)
