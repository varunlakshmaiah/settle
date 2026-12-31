package dev.oneos.launcher

import dev.oneos.launcher.domain.FaultReport
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FaultReportTest {

    // U-2, rule 3: what was typed or read can be in a message, and a message never reaches the report.
    @Test fun keepsKindsAndPlacesButNoMessage() {
        val error = IllegalStateException("text from Priya: meet at 6", NumberFormatException("98765 43210"))
        val report = FaultReport.of(error, "Settle 1.0 (1), Android 16")
        assertTrue(report.startsWith("Settle 1.0 (1), Android 16"))
        assertTrue("java.lang.IllegalStateException" in report)
        assertTrue("Caused by java.lang.NumberFormatException" in report)
        assertTrue("FaultReportTest.keepsKindsAndPlacesButNoMessage" in report)
        assertFalse("Priya" in report)
        assertFalse("98765" in report)
    }

    @Test fun staysShortWhenCausesLoop() {
        val a = RuntimeException()
        val b = RuntimeException(a)
        a.initCause(b)
        val report = FaultReport.of(a, "")
        assertTrue(report.lines().size <= 1 + 2 * 26) // the line about the phone, then each error once
    }
}
