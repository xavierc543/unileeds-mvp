package uk.ac.leeds

data class ClassSession(
    val id: String,
    val day: String,
    val start: String,
    val end: String,
    val code: String,
    val name: String,
    val type: String,
    val building: String,
    val room: String,
    val image: String = ""
) {
    val openingHours: String
        get() = "$day, $start – $end"

    val description: String
        get() = "$code ($type) in $building, Room $room."
}

fun getAllClasses(filepath: String = "/data/timetable.csv"): List<ClassSession> {
    val file = object {}.javaClass.getResourceAsStream(filepath)
    if (file == null) {
        return emptyList()
    }
    val lines = file.bufferedReader().readLines()
    val classes = mutableListOf<ClassSession>()

    for (line in lines.drop(1)) {
        if (line.isBlank()) {
            continue
        }

        val session = readRow(line)

        if (session != null) {
            classes.add(session)
        }
    }
    return classes
}

fun readRow(line: String): ClassSession? {
    val row = line.split(",").map { it.trim() }
    if (row.size < 9) {
        return null
    }
    if (row[0].isBlank()) {
        return null
    }

    return ClassSession(
        id = row[0],
        day = row[1],
        start = row[2],
        end = row[3],
        code = row[4],
        name = row[5],
        type = row[6],
        building = row[7],
        room = row[8]
    )
}

fun getClassesForDay(classes: List<ClassSession>, day: String?): List<ClassSession> {
    if (day == null || day.isBlank() || day.equals("All", ignoreCase = true)) {
        return classes
    }

    val matchingClasses = mutableListOf<ClassSession>()
    val cleanDay = day.trim()

    for (session in classes) {
        if (session.day.equals(cleanDay, ignoreCase = true)) {
            matchingClasses.add(session)
        }
    }

    return matchingClasses
}