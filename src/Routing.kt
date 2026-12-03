package uk.ac.leeds

import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.pebble.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting() {
    routing {
        get("/") {
            val sampleUser = PebbleUser(1, "Xavier")
            call.respond(PebbleContent("pebble-index.html", mapOf("user" to sampleUser)))
        }
        staticResources("/static", "static")
    }
}