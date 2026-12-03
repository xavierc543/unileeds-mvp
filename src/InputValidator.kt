package uk.ac.leeds

/**
 * Result of checking one optional query parameter such as ?day= or ?type=.
 *
 * Missing  - the user did not send it, so no filter is applied.
 * Valid    - it matched one of the allowed options; [Valid.value] is the tidy spelling.
 * Invalid  - the user sent something we do not recognise; [Invalid.raw] is what they typed.
 */
sealed class ParamResult {
    object Missing : ParamResult()
    data class Valid(val value: String) : ParamResult()
    data class Invalid(val raw: String) : ParamResult()
}

/** One rejected line of a CSV file: which line it was and why it was rejected. */
data class RowError(val lineNumber: Int, val reason: String)

/** Outcome of checking a whole CSV file: the usable rows plus every rejected line. */
data class CsvReport(val validRows: List<List<String>>, val errors: List<RowError>)

/**
 * All input checking for the timetable app lives here, so routes never trust raw input.
 *
 * It covers two kinds of input:
 *  1. what users type into the URL (search text, day, type, id)
 *  2. rows read from resources/data/timetable.csv
 *
 * Nothing in this file depends on Ktor, so every function can be unit tested directly.
 */
object InputValidator {

    /** Longest search text we accept. Anything longer is cut off. */
    const val MAX_QUERY_LENGTH = 50

    /** timetable.csv columns: id, day, start, end, code, name, type, building, room. */
    const val COLUMN_COUNT = 9

    val DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    val TYPES = listOf("Lecture", "Lab", "Seminar", "Tutorial", "Meeting", "Sport")

    private val ID_PATTERN = Regex("^[0-9]{1,9}$")
    private val TIME_PATTERN = Regex("^([0-9]{1,2}):([0-9]{2})$")
    private val WHITESPACE = Regex("\\s+")

    // ---------------------------------------------------------------
    // 1. Input from the URL
    // ---------------------------------------------------------------

    /**
     * Tidies free-text search input: null becomes "", outer spaces are removed,
     * runs of spaces become one space, and the text is cut to [MAX_QUERY_LENGTH].
     * HTML is NOT removed here; Pebble escapes it when the page is rendered.
     */
    fun cleanQuery(raw: String?): String =
        raw.orEmpty().trim().replace(WHITESPACE, " ").take(MAX_QUERY_LENGTH).trim()

    /** Checks ?day= against [DAYS], ignoring upper and lower case. */
    fun parseDay(raw: String?): ParamResult = matchOption(raw, DAYS)

    /** Checks ?type= against [TYPES], ignoring upper and lower case. */
    fun parseType(raw: String?): ParamResult = matchOption(raw, TYPES)

    private fun matchOption(raw: String?, options: List<String>): ParamResult {
        val cleaned = raw.orEmpty().trim()
        if (cleaned.isEmpty()) return ParamResult.Missing
        val match = options.firstOrNull { it.equals(cleaned, ignoreCase = true) }
        return if (match != null) {
            ParamResult.Valid(match)
        } else {
            ParamResult.Invalid(cleaned.take(MAX_QUERY_LENGTH))
        }
    }

    /**
     * Turns an id from the URL into a positive whole number.
     * Returns null for anything else: blank, letters, negatives, decimals, zero, or too long.
     */
    fun parseId(raw: String?): Int? {
        val cleaned = raw.orEmpty().trim()
        if (!ID_PATTERN.matches(cleaned)) return null
        val id = cleaned.toInt()
        return if (id > 0) id else null
    }

    /**
     * Warning text to show above the results when a filter was ignored,
     * or null when there is nothing to warn about.
     */
    fun warningFor(paramName: String, result: ParamResult): String? =
        if (result is ParamResult.Invalid) {
            "\"${result.raw}\" is not a valid $paramName, so that filter was ignored."
        } else {
            null
        }

    /** Message for the results area when a search or filter matches nothing. */
    fun noResultsMessage(query: String, day: String?, type: String?): String {
        val parts = mutableListOf<String>()
        if (query.isNotEmpty()) parts.add("matching \"$query\"")
        if (day != null) parts.add("on $day")
        if (type != null) parts.add("of type $type")
        return if (parts.isEmpty()) {
            "There are no sessions in the timetable yet."
        } else {
            "No sessions found " + parts.joinToString(" ") + "."
        }
    }

    // ---------------------------------------------------------------
    // 2. Rows from timetable.csv
    // ---------------------------------------------------------------

    /**
     * Turns a time such as "9:00" or "14:30" into minutes after midnight (540, 870).
     * Returns null if it is not a real 24-hour time.
     */
    fun parseTime(raw: String?): Int? {
        val match = TIME_PATTERN.matchEntire(raw.orEmpty().trim()) ?: return null
        val hours = match.groupValues[1].toInt()
        val minutes = match.groupValues[2].toInt()
        if (hours > 23 || minutes > 59) return null
        return hours * 60 + minutes
    }

    /**
     * Splits one CSV line into fields. A field wrapped in double quotes may contain commas,
     * and "" inside a quoted field means one literal quote character.
     */
    fun splitCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                current.append('"')
                i++
            } else if (c == '"') {
                inQuotes = !inQuotes
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString().trim())
                current.setLength(0)
            } else {
                current.append(c)
            }
            i++
        }
        fields.add(current.toString().trim())
        return fields
    }

    /**
     * Checks one timetable row. Returns null if the row is usable,
     * or a short reason explaining the first thing wrong with it.
     */
    fun rowError(fields: List<String>): String? {
        if (fields.size != COLUMN_COUNT) {
            return "expected $COLUMN_COUNT columns but found ${fields.size}"
        }
        if (parseId(fields[0]) == null) return "id must be a positive whole number"
        if (parseDay(fields[1]) !is ParamResult.Valid) return "day is not a day of the week"

        val start = parseTime(fields[2]) ?: return "start is not a valid time"
        val end = parseTime(fields[3]) ?: return "end is not a valid time"
        if (end <= start) return "end must be after start"

        if (fields[4].isEmpty()) return "code is blank"
        if (fields[5].isEmpty()) return "name is blank"
        if (parseType(fields[6]) !is ParamResult.Valid) return "type is not recognised"

        // building (7) and room (8) are optional, so blank is allowed.
        return null
    }

    /**
     * Checks every line of a CSV file and sorts them into usable rows and rejected lines.
     *
     * - The first line is skipped if it is the header (starts with "id").
     * - Blank lines are ignored and are not counted as errors.
     * - If two rows share an id, the first is kept and the later one is rejected.
     * - A bad row never stops the rest of the file from loading.
     */
    fun checkCsv(lines: List<String>): CsvReport {
        val validRows = mutableListOf<List<String>>()
        val errors = mutableListOf<RowError>()
        val seenIds = mutableSetOf<Int>()

        lines.forEachIndexed { index, line ->
            val lineNumber = index + 1
            val isHeader = index == 0 && line.trim().startsWith("id", ignoreCase = true)
            if (line.isBlank() || isHeader) return@forEachIndexed

            val fields = splitCsvLine(line)
            val problem = rowError(fields)
            if (problem != null) {
                errors.add(RowError(lineNumber, problem))
                return@forEachIndexed
            }

            val id = fields[0].toInt()
            if (!seenIds.add(id)) {
                errors.add(RowError(lineNumber, "duplicate id $id"))
                return@forEachIndexed
            }
            validRows.add(fields)
        }
        return CsvReport(validRows, errors)
    }
}
