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
        get() = "$day, $start - $end"

    val description: String
        get() = "$code ($type) in $building, Room $room."
}

fun getAllClasses(filepath: String = "/data/timetable.csv"): List<ClassSession> {
    val file = ClassSession::class.java.getResourceAsStream(filepath)
    if (file == null) {
        return emptyList()
    }

    val lines = file.bufferedReader().readLines()
    val classes = mutableListOf<ClassSession>()

    for (i in 1 until lines.size) {
        val line = lines[i]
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
    val row = line.split(",")
    if (row.size < 9) {
        return null
    }

    val id = row[0].trim()
    if (id.isEmpty()) {
        return null
    }

    val idNum = id.toIntOrNull()
    var photo = "edward-boyle-library.jpg"
    if (idNum != null && idNum % 2 == 1) {
        photo = "parkinson-building.jpg"
    }

    return ClassSession(
        id = id,
        day = row[1].trim(),
        start = row[2].trim(),
        end = row[3].trim(),
        code = row[4].trim(),
        name = row[5].trim(),
        type = row[6].trim(),
        building = row[7].trim(),
        room = row[8].trim(),
        image = photo
    )
}

fun getClassesForDay(classes: List<ClassSession>, day: String?): List<ClassSession> {
    if (day == null || day.isBlank() || day.trim().lowercase() == "all") {
        return classes
    }

    val result = mutableListOf<ClassSession>()
    val targetDay = day.trim().lowercase()

    for (session in classes) {
        if (session.day.trim().lowercase() == targetDay) {
            result.add(session)
        }
    }

    return result
}