package uk.ac.leeds

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Route tests for the error pages. The test app has a few routes that fail on purpose,
 * so these tests do not depend on anyone else's routes.
 */
class StatusPagesTest {

    private fun Application.failingApp() {
        configureStatusPages()
        configurePebble()
        routing {
            get("/crash") {
                throw IllegalStateException("secret-database-path /var/data")
            }
            get("/bad-input") {
                throw InvalidInputException("The id <script>alert(1)</script> is not a number.")
            }
            get("/missing-item") {
                throw ItemNotFoundException("There is no session with id 9999.")
            }
        }
    }

    @Test
    fun `unknown url gives a styled 404 page`() = testApplication {
        application { failingApp() }
        val response = client.get("/this-page-does-not-exist")
        val body = response.bodyAsText()
        assertEquals(HttpStatusCode.NotFound, response.status)
        assertTrue(body.contains("Page not found"))
        assertTrue(body.contains("bulma"))
    }

    @Test
    fun `404 page has a link back to the timetable`() = testApplication {
        application { failingApp() }
        val body = client.get("/nope").bodyAsText()
        assertTrue(body.contains("href=\"/\""))
        assertTrue(body.contains("Back to timetable"))
    }

    @Test
    fun `missing item gives 404 with the route's own message`() = testApplication {
        application { failingApp() }
        val response = client.get("/missing-item")
        assertEquals(HttpStatusCode.NotFound, response.status)
        assertTrue(response.bodyAsText().contains("There is no session with id 9999."))
    }

    @Test
    fun `invalid input gives a 400 page`() = testApplication {
        application { failingApp() }
        val response = client.get("/bad-input")
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(response.bodyAsText().contains("That link is not valid"))
    }

    @Test
    fun `user input shown on an error page is escaped`() = testApplication {
        application { failingApp() }
        val body = client.get("/bad-input").bodyAsText()
        assertFalse(body.contains("<script>alert(1)</script>"))
        assertTrue(body.contains("&lt;script&gt;"))
    }

    @Test
    fun `unexpected error gives a 500 page`() = testApplication {
        application { failingApp() }
        val response = client.get("/crash")
        assertEquals(HttpStatusCode.InternalServerError, response.status)
        assertTrue(response.bodyAsText().contains("Something went wrong"))
    }

    @Test
    fun `500 page does not leak the exception or its message`() = testApplication {
        application { failingApp() }
        val body = client.get("/crash").bodyAsText()
        assertFalse(body.contains("secret-database-path"))
        assertFalse(body.contains("IllegalStateException"))
        assertFalse(body.contains("at uk.ac.leeds"))
    }

    @Test
    fun `error pages are responsive`() = testApplication {
        application { failingApp() }
        val body = client.get("/nope").bodyAsText()
        assertTrue(body.contains("name=\"viewport\""))
    }
}
