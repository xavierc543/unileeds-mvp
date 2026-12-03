package uk.ac.leeds

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.routing.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Stand-in record so these tests do not depend on the lead's Models.kt.
data class DetailTestPlace(
    val id: String,
    val name: String,
    val type: String,
    val building: String,
    val openingHours: String,
    val description: String
)

class DetailRoutesTest {

    private val places = listOf(
        DetailTestPlace("1", "Test Library", "Library", "Main Building", "08:00-22:00", "A quiet study space."),
        DetailTestPlace("2", "Markup Cluster", "Cluster", "East Building", "24 hours", "<b>bold</b> & more")
    )

    private fun ApplicationTestBuilder.setup(onLookup: (String) -> Unit = {}) {
        application {
            configurePebble()
            routing {
                detailRoutes { id ->
                    onLookup(id)
                    places.firstOrNull { it.id == id }
                }
            }
        }
    }

    @Test
    fun `valid id renders the record's details`() = testApplication {
        setup()
        val response = client.get("/item/1")
        val body = response.bodyAsText()
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(body.contains("Test Library"))
        assertTrue(body.contains("Main Building"))
        assertTrue(body.contains("08:00-22:00"))
        assertTrue(body.contains("A quiet study space."))
    }

    @Test
    fun `detail page uses the shared navbar and footer`() = testApplication {
        setup()
        val body = client.get("/item/1").bodyAsText()
        assertTrue(body.contains("navbar-burger"))
        assertTrue(body.contains("<footer"))
    }

    @Test
    fun `unknown id returns 404 with a not found page`() = testApplication {
        setup()
        val response = client.get("/item/999")
        assertEquals(HttpStatusCode.NotFound, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("Place not found"))
        assertTrue(body.contains("Check the spelling"))
        assertTrue(body.contains("Find a place"))
    }

    @Test
    fun `negative id returns 404`() = testApplication {
        setup()
        assertEquals(HttpStatusCode.NotFound, client.get("/item/-1").status)
    }

    @Test
    fun `invalid characters return 404 without calling the lookup`() = testApplication {
        var lookups = 0
        setup { lookups++ }
        assertEquals(HttpStatusCode.NotFound, client.get("/item/bad%20id").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/item/%3Cscript%3Ealert(1)%3C%2Fscript%3E").status)
        assertEquals(0, lookups)
    }

    @Test
    fun `overlong id returns 404 without calling the lookup`() = testApplication {
        var lookups = 0
        setup { lookups++ }
        assertEquals(HttpStatusCode.NotFound, client.get("/item/" + "a".repeat(41)).status)
        assertEquals(0, lookups)
    }

    @Test
    fun `record text is HTML-escaped`() = testApplication {
        setup()
        val body = client.get("/item/2").bodyAsText()
        assertEquals(HttpStatusCode.OK, client.get("/item/2").status)
        assertFalse(body.contains("<b>bold</b>"))
        assertTrue(body.contains("&lt;b&gt;bold&lt;/b&gt;"))
    }
}
