package uk.ac.leeds

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.pebble.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*

/**
 * Throw this from any route when the user's input cannot be used,
 * for example a non-numeric id. It is shown to the user as a 400 page.
 * [message] must be safe to show to users (no file paths or internals).
 */
class InvalidInputException(message: String) : RuntimeException(message)

/**
 * Throw this from any route when the thing the user asked for does not exist,
 * for example an id that is not in the timetable. It is shown as a 404 page.
 */
class ItemNotFoundException(message: String) : RuntimeException(message)

/**
 * Central error handling, so every unhappy path ends on a styled page with a way back:
 *
 *  - unknown URL                  -> 404 page
 *  - ItemNotFoundException        -> 404 page with the route's own message
 *  - InvalidInputException        -> 400 page with the route's own message
 *  - any other exception          -> 500 page; details go to the server log, never to the user
 */
fun Application.configureStatusPages() {
    install(StatusPages) {
        status(HttpStatusCode.NotFound) { call, status ->
            call.respondErrorPage(
                status,
                "Page not found",
                "We could not find that page. The link may be wrong or out of date."
            )
        }
        exception<ItemNotFoundException> { call, cause ->
            call.respondErrorPage(
                HttpStatusCode.NotFound,
                "Not found",
                cause.message ?: "We could not find what you were looking for."
            )
        }
        exception<InvalidInputException> { call, cause ->
            call.respondErrorPage(
                HttpStatusCode.BadRequest,
                "That link is not valid",
                cause.message ?: "Something in the address was not recognised."
            )
        }
        exception<Throwable> { call, cause ->
            // Full details are logged for developers; users only see a plain message.
            call.application.log.error("Unhandled error", cause)
            call.respondErrorPage(
                HttpStatusCode.InternalServerError,
                "Something went wrong",
                "Sorry, the timetable could not be loaded. Please try again in a moment."
            )
        }
    }
}

/** Renders templates/error.html with the given status, heading and message. */
private suspend fun ApplicationCall.respondErrorPage(
    status: HttpStatusCode,
    heading: String,
    message: String
) {
    val model = mapOf(
        "code" to status.value,
        "heading" to heading,
        "message" to message
    )
    respond(status, PebbleContent("error.html", model))
}
