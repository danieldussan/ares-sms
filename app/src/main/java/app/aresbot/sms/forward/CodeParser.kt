package app.aresbot.sms.forward

// Six digits, maybe split in two by a space or a dash, that are not part of a longer number or of a
// word (the app hash WhatsApp appends has digits too).
private val CODE = Regex("""(?<![\p{L}\d]|\d[ \-‑–])(\d{3})[ \-‑–]?(\d{3})(?![\p{L}\d]|[ \-‑–]\d)""")

/** The WhatsApp code in an SMS. In doubt, null: the person can still type it by hand. */
fun parseCode(body: String): String? {
    if (!body.contains("whatsapp", ignoreCase = true)) return null
    return CODE.findAll(body).map { it.groupValues[1] + it.groupValues[2] }.distinct().singleOrNull()
}
