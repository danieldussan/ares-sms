package app.aresbot.sms

import app.aresbot.sms.forward.parseCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Wording seen on the owner's phone (Colombia); the digits are made up.
class CodeParserTest {
    private fun finds(body: String) = assertEquals(body, "123456", parseCode(body))

    private fun ignores(body: String) = assertNull(body, parseCode(body))

    @Test
    fun `finds the code of WhatsApp`() {
        finds("Your WhatsApp code: 123-456\nDon't share this code with others")
        finds("<#> Your WhatsApp code: 123-456\n4sgLq1p5sV6")
        finds("Tu código de WhatsApp es 123456.")
        finds("Tu codigo de WhatsApp: 123 456. No lo compartas.")
        finds("123-456 es tu código de verificación de WhatsApp")
        finds("WHATSAPP code 123‑456")
    }

    @Test
    fun `finds the code of WhatsApp Business`() {
        finds("Your WhatsApp Business code: 123-456\nDon't share it")
        finds("<#> Código de WhatsApp Business: 123456\nrJbA/XP1K+V")
    }

    @Test
    fun `the three formats that reach the owner`() {
        finds("Codigo de WhatsApp Business: 123-456\nNo compartas este codigo con nadie")
        finds(
            "Tu cuenta de WhatsApp Business esta siendo registrada en un dispositivo nuevo\n\n" +
                "No compartas el codigo\nCodigo de WhatsApp Business: 123-456",
        )
        finds("<#> Codigo de WhatsApp Business: 123-456\nNo compartas este codigo con nadie\nrJbA/XP1K+V")
    }

    @Test
    fun `the same code repeated in a link is one code`() {
        finds("Your WhatsApp code: 123-456\nOr tap: v.whatsapp.com/123456")
    }

    @Test
    fun `other messages give nothing`() {
        ignores("Bancolombia: tu clave dinamica es 123456. No la compartas.")
        ignores("Escríbeme por WhatsApp cuando llegues")
        ignores("Escríbeme por WhatsApp al 300 123 4567")
        ignores("Escríbeme por WhatsApp al +57 3001234567")
        ignores("WhatsApp: pedido 1234567")
        ignores("WhatsApp: ref AB123456CD")
        ignores("WhatsApp code 123-456, not 654-321")
        ignores("")
    }
}
