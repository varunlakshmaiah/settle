package dev.oneos.launcher

import dev.oneos.launcher.domain.Calculator
import dev.oneos.launcher.domain.Codes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorTest {

    private fun calc(text: String) = Calculator.evaluate(text)

    @Test fun plainSums() {
        assertEquals("84", calc("12*7"))
        assertEquals("84", calc("12 × 7"))
        assertEquals("3.75", calc("(3 + 4.5) / 2"))
        assertEquals("14", calc("2+3*4"))
        assertEquals("20", calc("(2+3)*4"))
        assertEquals("-5", calc("-8+3"))
        assertEquals("1024", calc("2^10"))
        assertEquals("0.5", calc("2^-1"))
        assertEquals("1500", calc("1,000 + 500"))
    }

    @Test fun percentIsAHundredth() {
        assertEquals("36", calc("240*15%"))
        assertEquals("0.2", calc("20%"))
    }

    @Test fun decimalsAreRoundedSensibly() {
        assertEquals("0.333333333333", calc("1/3"))
        assertEquals("0.3", calc("0.1+0.2"))
        assertEquals("2.5", calc("5/2"))
    }

    @Test fun thingsThatAreNotSumsAreLeftAlone() {
        assertNull(calc("42"))
        assertNull(calc("calculator"))
        assertNull(calc("alarm 6:30"))
        assertNull(calc("3+"))
        assertNull(calc("(3+4"))
        assertNull(calc("5/0"))
        assertNull(calc("2^9999"))
        assertNull(calc("+"))
        assertNull(calc(""))
    }

    // Made-up messages.
    @Test fun findsAOneTimeCode() {
        assertEquals("482913", Codes.find("482913 is your OTP for login. Do not share it."))
        assertEquals("482913", Codes.find("Your verification code is 482 913"))
        assertEquals("7741", Codes.find("Use code 7741 to sign in. Valid for 10 minutes."))
        assertEquals("903311", Codes.find("Rs 2,500 debited. OTP 903311 for the next step."))
    }

    @Test fun ignoresNumbersThatAreNotCodes() {
        assertNull(Codes.find("Your parcel 482913 is out for delivery"))
        assertNull(Codes.find("Your code will arrive soon"))
        assertNull(Codes.find("Call 9000000001 about your password"))
        assertNull(Codes.find("Pay Rs 4500 with your PIN"))
        assertNull(Codes.find("See you at 5"))
        assertNull(Codes.find("New login to your account on 11 Nov 2026"))
    }
}
