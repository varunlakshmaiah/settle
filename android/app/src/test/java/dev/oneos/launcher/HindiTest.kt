package dev.oneos.launcher

import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.HindiWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** N-10. */
class HindiTest {

    @Test fun `commands in Hindi mean what they mean in English`() {
        assertEquals(Command.Timer(600), CommandParser.parse("टाइमर 10"))
        assertEquals(Command.Timer(600), CommandParser.parse("टाइमर १० मिनट"))
        assertEquals(Command.Timer(600), CommandParser.parse("10 मिनट का टाइमर लगाओ"))
        assertEquals(Command.Timer(7200), CommandParser.parse("2 घंटे का टाइमर"))
        assertEquals(Command.Alarm(6, 30), CommandParser.parse("अलार्म 6:30"))
        assertEquals(Command.Alarm(18, 0), CommandParser.parse("शाम 6 बजे का अलार्म"))
        assertEquals(Command.Alarm(6, 0), CommandParser.parse("मुझे सुबह ६ बजे जगाओ"))
        assertEquals(Command.Today, CommandParser.parse("आज"))
        assertEquals(Command.Tomorrow, CommandParser.parse("कल"))
        assertEquals(Command.Torch, CommandParser.parse("टॉर्च"))
        assertEquals(Command.Help, CommandParser.parse("मदद"))
        assertEquals(Command.Call("प्रिया"), CommandParser.parse("प्रिया को कॉल करो"))
        assertEquals(Command.Call("प्रिया"), CommandParser.parse("कॉल प्रिया"))
        assertEquals(Command.Text("बेन"), CommandParser.parse("बेन को मैसेज भेजो"))
    }

    @Test fun `anything else is a search, in any language`() {
        assertNull(HindiWords.command("timer 10"))
        assertNull(HindiWords.command("प्रिया"))
        assertNull(CommandParser.parse("प्रिया शर्मा"))
    }
}
