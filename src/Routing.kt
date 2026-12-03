package uk.ac.leeds

import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.pebble.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting() {
    routing {
        get("/") {
            val day = call.request.queryParameters["day"] ?: "All"
            val classes = getClassesForDay(getAllClasses(), day)

            call.respond(
                PebbleContent(
                    "pebble-index.html",
                    mapOf(
                        "classes" to classes,
                        "selectedDay" to day,
                        "active" to "home"
                    )
                )
            )
        }

        detailRoutes { id ->
            getAllClasses().find { it.id == id }
        }

        staticResources("/static", "static")
    }
}