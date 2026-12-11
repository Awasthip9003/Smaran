package com.example

import com.example.alarm.VoiceTaskParser
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun parseSpokenTask_englishRelativeMinutes_extractsTitleAndSchedule() {
    val base = 1_700_000_000_000L
    val parsed = VoiceTaskParser.parseSpokenTask("Call dentist in 15 minutes", nowMillis = base)
    assertEquals("Call dentist", parsed.title)
    assertNotNull(parsed.triggerAtMillis)
    val expected =
      Calendar.getInstance().apply {
        timeInMillis = base + 15 * 60_000L
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
    assertEquals(expected, parsed.triggerAtMillis)
  }

  @Test
  fun parseSpokenTask_marathiDevanagariMinutes_extractsTitleAndSchedule() {
    val base = 1_700_000_000_000L
    val parsed = VoiceTaskParser.parseSpokenTask("१० मिनिटांनी औषध घेणे", nowMillis = base)
    assertEquals("औषध घेणे", parsed.title)
    assertNotNull(parsed.triggerAtMillis)
  }

  @Test
  fun parseSpokenTask_hindiHourPhrase_extractsTitleAndSchedule() {
    val base = 1_700_000_000_000L
    val parsed = VoiceTaskParser.parseSpokenTask("2 घंटे बाद मीटिंग", nowMillis = base)
    assertEquals("मीटिंग", parsed.title)
    assertNotNull(parsed.triggerAtMillis)
  }

  @Test
  fun parseSpokenTask_plainTextWithoutTime_keepsOriginalTitle() {
    val parsed = VoiceTaskParser.parseSpokenTask("Buy groceries and milk")
    assertEquals("Buy groceries and milk", parsed.title)
    assertNull(parsed.triggerAtMillis)
  }
}
