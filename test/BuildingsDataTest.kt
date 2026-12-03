package uk.ac.leeds

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks that resources/data/buildings.csv is safe for the building details page to use. */
class BuildingsDataTest {

    // Same rule the details route uses for ids: letters, digits, '_' and '-', up to 40 characters.
    private val idPattern = Regex("^[A-Za-z0-9_-]{1,40}$")

    /** Reads a CSV from the classpath and returns its rows without the header or blank lines. */
    private fun readRows(path: String): List<List<String>> {
        val resource = BuildingsDataTest::class.java.getResource(path)
            ?: error("$path was not found on the classpath")
        return resource.readText().lines()
            .filter { it.isNotBlank() }
            .drop(1)
            .map { InputValidator.splitCsvLine(it) }
    }

    private val buildings = readRows("/data/buildings.csv")

    @Test
    fun `buildings file is not empty`() {
        assertTrue(buildings.isNotEmpty())
    }

    @Test
    fun `every building row has seven columns`() {
        for (row in buildings) {
            assertEquals(7, row.size, "wrong number of columns in row: $row")
        }
    }

    @Test
    fun `building ids are unique`() {
        val ids = buildings.map { it[0] }
        assertEquals(ids.size, ids.toSet().size, "duplicate ids found in $ids")
    }

    @Test
    fun `building ids are safe to use in a url`() {
        for (row in buildings) {
            assertTrue(idPattern.matches(row[0]), "unsafe id: ${row[0]}")
        }
    }

    @Test
    fun `every building has a name and a type`() {
        for (row in buildings) {
            assertTrue(row[1].isNotBlank(), "blank name in row: $row")
            assertTrue(row[2].isNotBlank(), "blank type in row: $row")
        }
    }

    @Test
    fun `images are local file names and never web links`() {
        for (row in buildings) {
            val image = row[6]
            val isLocalFileName = !image.contains("://") && !image.contains("/")
            assertTrue(image.isEmpty() || isLocalFileName, "image must be a local file name: $image")
        }
    }

    @Test
    fun `every building used in the timetable has a details entry`() {
        val names = buildings.map { it[1].lowercase() }
        val timetableBuildings = readRows("/data/timetable.csv")
            .filter { it.size == InputValidator.COLUMN_COUNT }
            .map { it[7] }
            .filter { it.isNotBlank() }
            .toSet()
        for (building in timetableBuildings) {
            assertTrue(
                names.any { it.contains(building.lowercase()) },
                "timetable uses \"$building\" but buildings.csv has no entry for it"
            )
        }
    }
}
