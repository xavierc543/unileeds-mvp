package uk.ac.leeds

import io.ktor.http.*
import io.ktor.server.pebble.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

// Only letters, digits, '_' and '-' up to 40 chars are treated as a possible id.
// Anything else is rejected before the lookup runs.
private val VALID_ID = Regex("^[A-Za-z0-9_-]{1,40}$")

/**
 * GET /item/{id}: detail page for one place (building, cluster or library).
 *
 * The lookup is passed in so this file does not depend on the lead's CsvParser/Models.
 * [findById] returns the record for that id, or null if there is none.
 * The record only needs readable properties that detail.html uses:
 * name, and optionally type, building, openingHours, description, image.
 */
fun Route.detailRoutes(findById: (String) -> Any?) {
    get("/item/{id}") {
        val rawId = call.parameters["id"].orEmpty()
        val item = if (VALID_ID.matches(rawId)) findById(rawId) else null

        if (item == null) {
            call.respond(
                HttpStatusCode.NotFound,
                PebbleContent("detail.html", mapOf("found" to false, "active" to ""))
            )
        } else {
            call.respond(
                PebbleContent("detail.html", mapOf("found" to true, "item" to item, "active" to ""))
            )
        }
    }
}
