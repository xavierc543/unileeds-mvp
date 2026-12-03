package uk.ac.leeds

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Unit tests for the unhappy paths: bad user input and malformed CSV rows. */
class InputValidatorTest {

    // A correct row, used as the starting point for the "one thing wrong" tests below.
    private val goodRow = listOf(
        "1", "Monday", "9:00", "11:00", "COMP2850", "Software Engineering", "Lecture", "William Bragg", "UG Lab (2.05)"
    )

    /** Copy of [goodRow] with one column replaced. */
    private fun rowWith(index: Int, value: String): List<String> =
        goodRow.toMutableList().also { it[index] = value }

    // ---------- cleanQuery ----------

    @Test
    fun `missing search text becomes an empty string`() {
        assertEquals("", InputValidator.cleanQuery(null))
        assertEquals("", InputValidator.cleanQuery("   "))
    }

    @Test
    fun `search text is trimmed and inner spaces are collapsed`() {
        assertEquals("software engineering", InputValidator.cleanQuery("  software    engineering  "))
    }

    @Test
    fun `search text longer than the limit is cut off`() {
        val cleaned = InputValidator.cleanQuery("a".repeat(200))
        assertEquals(InputValidator.MAX_QUERY_LENGTH, cleaned.length)
    }

    // ---------- parseDay and parseType ----------

    @Test
    fun `missing or blank day means no filter`() {
        assertEquals(ParamResult.Missing, InputValidator.parseDay(null))
        assertEquals(ParamResult.Missing, InputValidator.parseDay(""))
        assertEquals(ParamResult.Missing, InputValidator.parseDay("  "))
    }

    @Test
    fun `day is matched whatever the capitalisation`() {
        assertEquals(ParamResult.Valid("Monday"), InputValidator.parseDay("monday"))
        assertEquals(ParamResult.Valid("Wednesday"), InputValidator.parseDay(" WEDNESDAY "))
    }

    @Test
    fun `unknown day is reported as invalid`() {
        assertEquals(ParamResult.Invalid("Funday"), InputValidator.parseDay("Funday"))
        assertEquals(ParamResult.Invalid("Mon"), InputValidator.parseDay("Mon"))
    }

    @Test
    fun `known type is valid and unknown type is invalid`() {
        assertEquals(ParamResult.Valid("Lab"), InputValidator.parseType("lab"))
        assertEquals(ParamResult.Invalid("disco"), InputValidator.parseType("disco"))
    }

    @Test
    fun `very long invalid value is shortened before it is echoed back`() {
        val result = InputValidator.parseType("x".repeat(500))
        assertTrue(result is ParamResult.Invalid)
        assertEquals(InputValidator.MAX_QUERY_LENGTH, (result as ParamResult.Invalid).raw.length)
    }

    // ---------- parseId ----------

    @Test
    fun `positive whole number id is accepted`() {
        assertEquals(7, InputValidator.parseId("7"))
        assertEquals(18, InputValidator.parseId(" 18 "))
    }

    @Test
    fun `ids that are not positive whole numbers are rejected`() {
        val badIds = listOf(null, "", "abc", "-1", "0", "1.5", "1e3", "7; DROP TABLE", "<script>", "99999999999")
        for (bad in badIds) {
            assertNull(InputValidator.parseId(bad), "expected $bad to be rejected")
        }
    }

    // ---------- warningFor and noResultsMessage ----------

    @Test
    fun `warning is only produced for invalid values`() {
        assertNull(InputValidator.warningFor("day", ParamResult.Missing))
        assertNull(InputValidator.warningFor("day", ParamResult.Valid("Monday")))
        val warning = InputValidator.warningFor("day", ParamResult.Invalid("Funday"))
        assertNotNull(warning)
        assertTrue(warning!!.contains("Funday"))
        assertTrue(warning.contains("day"))
    }

    @Test
    fun `no results message repeats what the user searched for`() {
        val message = InputValidator.noResultsMessage("zzzzz", "Monday", "Lab")
        assertTrue(message.contains("zzzzz"))
        assertTrue(message.contains("Monday"))
        assertTrue(message.contains("Lab"))
    }

    @Test
    fun `no results message with no filters says the timetable is empty`() {
        assertEquals(
            "There are no sessions in the timetable yet.",
            InputValidator.noResultsMessage("", null, null)
        )
    }

    // ---------- parseTime ----------

    @Test
    fun `times with and without a leading zero are accepted`() {
        assertEquals(540, InputValidator.parseTime("9:00"))
        assertEquals(540, InputValidator.parseTime("09:00"))
        assertEquals(0, InputValidator.parseTime("0:00"))
        assertEquals(1439, InputValidator.parseTime("23:59"))
    }

    @Test
    fun `impossible or badly written times are rejected`() {
        val badTimes = listOf(null, "", "25:00", "12:60", "9", "9.00", "nine", "9:0", "-1:00", "24:00")
        for (bad in badTimes) {
            assertNull(InputValidator.parseTime(bad), "expected $bad to be rejected")
        }
    }

    // ---------- splitCsvLine ----------

    @Test
    fun `plain line is split on commas`() {
        assertEquals(listOf("1", "Monday", "9:00"), InputValidator.splitCsvLine("1,Monday,9:00"))
    }

    @Test
    fun `comma inside quotes stays in one field`() {
        val fields = InputValidator.splitCsvLine("1,\"Guest Lecture, Industry Speaker\",Lecture")
        assertEquals(listOf("1", "Guest Lecture, Industry Speaker", "Lecture"), fields)
    }

    @Test
    fun `doubled quote inside quotes becomes one quote`() {
        val fields = InputValidator.splitCsvLine("1,\"The \"\"Big\"\" Lab\",Lab")
        assertEquals("The \"Big\" Lab", fields[1])
    }

    @Test
    fun `empty trailing field is kept`() {
        assertEquals(listOf("17", "The Edge", ""), InputValidator.splitCsvLine("17,The Edge,"))
    }

    // ---------- rowError ----------

    @Test
    fun `correct row has no error`() {
        assertNull(InputValidator.rowError(goodRow))
    }

    @Test
    fun `blank building and room are allowed`() {
        assertNull(InputValidator.rowError(rowWith(7, "")))
        assertNull(InputValidator.rowError(rowWith(8, "")))
    }

    @Test
    fun `row with too few or too many columns is rejected`() {
        assertNotNull(InputValidator.rowError(goodRow.dropLast(3)))
        assertNotNull(InputValidator.rowError(goodRow + "extra"))
    }

    @Test
    fun `row with a bad id is rejected`() {
        assertNotNull(InputValidator.rowError(rowWith(0, "abc")))
        assertNotNull(InputValidator.rowError(rowWith(0, "-4")))
        assertNotNull(InputValidator.rowError(rowWith(0, "")))
    }

    @Test
    fun `row with an unknown day is rejected`() {
        assertNotNull(InputValidator.rowError(rowWith(1, "Someday")))
    }

    @Test
    fun `row with an impossible time is rejected`() {
        assertNotNull(InputValidator.rowError(rowWith(2, "25:99")))
        assertNotNull(InputValidator.rowError(rowWith(3, "late")))
    }

    @Test
    fun `row that ends before or when it starts is rejected`() {
        assertNotNull(InputValidator.rowError(rowWith(3, "8:00")))
        assertNotNull(InputValidator.rowError(rowWith(3, "9:00")))
    }

    @Test
    fun `row with a blank code or name is rejected`() {
        assertNotNull(InputValidator.rowError(rowWith(4, "")))
        assertNotNull(InputValidator.rowError(rowWith(5, "")))
    }

    @Test
    fun `row with an unknown type is rejected`() {
        assertNotNull(InputValidator.rowError(rowWith(6, "Party")))
    }

    // ---------- checkCsv ----------

    private val header = "id,day,start,end,code,name,type,building,room"

    @Test
    fun `bad rows are skipped and good rows are kept`() {
        val lines = listOf(
            header,
            "1,Monday,9:00,11:00,COMP2850,Software Engineering,Lecture,William Bragg,UG Lab (2.05)",
            "2,Monday,9:00",
            "abc,Tuesday,9:00,11:00,COMP2860,Beyond The Core,Lecture,Chemistry,LTA (2.15)",
            "4,Friday,25:99,11:00,COMP2850,Software Engineering,Lab,Worsley,SR (9.60)",
            "5,Friday,11:00,12:00,COMP2860,\"Beyond The Core, Tutorial\",Tutorial,Michael Sadler,"
        )
        val report = InputValidator.checkCsv(lines)
        assertEquals(listOf("1", "5"), report.validRows.map { it[0] })
        assertEquals(listOf(3, 4, 5), report.errors.map { it.lineNumber })
    }

    @Test
    fun `duplicate id keeps the first row and rejects the second`() {
        val lines = listOf(
            header,
            "1,Monday,9:00,11:00,COMP2850,Software Engineering,Lecture,William Bragg,UG Lab (2.05)",
            "1,Tuesday,9:00,11:00,COMP2860,Beyond The Core,Lecture,Chemistry,LTA (2.15)"
        )
        val report = InputValidator.checkCsv(lines)
        assertEquals(1, report.validRows.size)
        assertEquals("Monday", report.validRows[0][1])
        assertEquals(1, report.errors.size)
        assertTrue(report.errors[0].reason.contains("duplicate"))
    }

    @Test
    fun `blank lines are ignored and are not errors`() {
        val lines = listOf(
            header,
            "",
            "1,Monday,9:00,11:00,COMP2850,Software Engineering,Lecture,William Bragg,UG Lab (2.05)",
            "   "
        )
        val report = InputValidator.checkCsv(lines)
        assertEquals(1, report.validRows.size)
        assertTrue(report.errors.isEmpty())
    }

    @Test
    fun `file with only a header gives no rows and no errors`() {
        val report = InputValidator.checkCsv(listOf(header))
        assertTrue(report.validRows.isEmpty())
        assertTrue(report.errors.isEmpty())
    }

    @Test
    fun `empty file gives no rows and no errors`() {
        val report = InputValidator.checkCsv(emptyList())
        assertTrue(report.validRows.isEmpty())
        assertTrue(report.errors.isEmpty())
    }

    // ---------- the real dataset ----------

    @Test
    fun `every row in the real timetable csv is valid`() {
        val resource = InputValidatorTest::class.java.getResource("/data/timetable.csv")
        assertNotNull(resource, "resources/data/timetable.csv was not found on the classpath")
        val report = InputValidator.checkCsv(resource!!.readText().lines())
        assertTrue(report.errors.isEmpty(), "bad rows in timetable.csv: ${report.errors}")
        assertTrue(report.validRows.size >= 18, "expected at least 18 sessions")
    }
}
