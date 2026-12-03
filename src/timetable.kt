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
    val room: String
)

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
