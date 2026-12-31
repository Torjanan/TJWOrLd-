package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.auth.EmailAuthValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EmailAuthValidationUnitTest {
    @Test fun emailCheck() {
        assertNull(EmailAuthValidation.emailError("ali@example.com"))
        assertNotNull(EmailAuthValidation.emailError("ali@"))
        assertNotNull(EmailAuthValidation.emailError("ali example.com"))
    }
    @Test fun passwordMazboot() {
        assertNull(EmailAuthValidation.passwordError("rose1234"))
        assertNotNull(EmailAuthValidation.passwordError("rose12"))
        assertNotNull(EmailAuthValidation.passwordError("12345678"))
        assertNotNull(EmailAuthValidation.passwordError("abcdefgh"))
    }
    @Test fun resetJawabEkJaisa() {
        assertEquals(
            "Agar is email par account hai to reset link bhej diya gaya hai. Inbox check karo.",
            EmailAuthValidation.RESET_SENT_MESSAGE
        )
    }
    @Test fun ghalatPasswordMehfoozError() {
        assertEquals(
            "Email ya password ghalat hai.",
            EmailAuthValidation.friendlyError(Exception("INVALID_LOGIN_CREDENTIALS"))
        )
        assertEquals(
            "Bohat zyada koshish ho gayi. Thori dair baad dobara try karo.",
            EmailAuthValidation.friendlyError(Exception("TOO_MANY_ATTEMPTS_TRY_LATER"))
        )
    }
}
