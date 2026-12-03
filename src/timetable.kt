package uk.ac.leeds

data class ClassSession(
     id
     day
     start
     end
     code
     name
     type
     building
     room: String
)

fun ReadRow(rows: String): ClassSession?{
     row = rows.split(",").map {it.trim()}
    if (row.size < 9){    
        return null
    }
    if (row[0].isblank()){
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

