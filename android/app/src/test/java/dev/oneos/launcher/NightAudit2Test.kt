package dev.oneos.launcher

import dev.oneos.launcher.domain.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** Faults a third audit found on the night of 2026-11-26. */
class NightAudit2Test {
    @Test fun `the code and not another number beside it`() {
        for (t in listOf(
            "482913 is your OTP for transaction of INR 500.00 on your card ending 1234",
            "482913 is the OTP for your txn of Rs 2,500 on card XX1234. Do not share",
            "482913 is your verification code. Valid till 26-11-2026",
            "482913 is your OTP. If not you, SMS BLOCK 4321 to 5676712",
            "482913 is the OTP for Aadhaar XXXXXXXX9012",
            "Your OTP is 482913. Card ending 1234",
            "Use 482913 as your login code",
            "G-482913 is your Google verification code.",
            "Your OTP is 482 913",
            "OTP for a/c XX5678 is 482913",
            "The OTP for card 4321 is 482913", "OTP for transaction on card 4321 is 482913", "Your verification code for account 55667788 is 482913",
            "OTP for User ID 55667788 is 482913", "OTP for payment to Merchant 123456 is 482913",
            "OTP for SBI Card is 482913", "Your OTP to login to your account is 482913. Do not share",
            "*482913* is your verification code", "OTP is *482913*", "OTP482913 is your code", "Transaction 884422 is pending, enter OTP 482913",
        )) assertEquals(t, "482913", Codes.find(t))
    }

    @Test fun `a code beside an order`() {
        assertEquals("7788", Codes.find("Your order 48291 is ready, show pickup code 7788"))
        assertEquals("4829", Codes.find("Your login PIN for A/C is 4829"))
        val started = System.nanoTime()
        Codes.find("code card" + " ".repeat(1000) + "x " + "1234 ".repeat(195))
        assertEquals("in good time", true, System.nanoTime() - started < 200_000_000)
    }

    @Test fun `no code at all`() {
        for (t in listOf("Your PIN for card 4321 was changed", "Your PIN for card *4321 was changed", "Never share OTP. Spent Rs  4500 at Shop")) assertEquals(t, null, Codes.find(t))
    }

    @Test fun `a refused battery card stays away as it falls`() {
        val a = RestCard.BatteryLow(15)
        assertEquals(null, RestCardRanker.pick(emptyList(), emptyList(), null, setOf(a), lowBattery = 10))
    }
}
