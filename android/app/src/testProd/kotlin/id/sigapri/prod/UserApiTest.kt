package id.sigapri.prod

import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.prod.api.UserApi
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Profil, Area Pantau, notifikasi, pengajuan akun instansi, pencarian tempat, token push (V5, V9, V28–V40). */
class UserApiTest {
    private val server = FakeServer()
    private val users = UserApi(server.api)

    @Test
    fun watchAreas_putFullObject_patchEnabled_delete() = runBlocking<Unit> {
        val area = WatchArea("6f1c2a3b-0000-4000-8000-000000000001", WatchAreaKind.HOME, "Rumah", "Jl. Bidara Raya", GeoPoint(-6.2249, 106.8667), radiusM = 1500)
        server.handler = { call ->
            if (call.method == HttpMethod.Put) {
                json("""{"id":"${area.id}","kind":"home","name":"Rumah","center":{"lat":-6.2249,"lng":106.8667},"radius_m":1500,"enabled":true,"active_incident_count":2}""")
            } else {
                noContent()
            }
        }

        assertEquals(2, users.saveWatchArea(area).activeIncidentCount)
        users.setWatchAreaEnabled(area.id, false)
        users.deleteWatchArea(area.id)

        val path = "/v1/me/watch-areas/${area.id}"
        assertEquals(listOf("PUT $path", "PATCH $path", "DELETE $path"), server.calls.map { "${it.method.value} ${it.path}" })
        val sent = server.calls[0].json
        assertEquals("home", sent.str("kind"))
        assertEquals("1500", sent.str("radius_m"))
        assertEquals("false", server.calls[1].json.str("enabled"))
    }

    @Test
    fun settingsNameAndNotifications_matchServerSchemas() = runBlocking<Unit> {
        server.handler = { noContent() }

        users.saveNotificationSettings(NotificationSettings(mapOf("area" to true, "ask" to false), quietEnabled = true, quietFrom = "22:00", quietTo = "05:00"))
        users.saveDisplayName("Rina S.")
        users.markNotificationsRead((1..250).map { "n-$it" })
        users.savePushToken("fcm-token-1")

        val settings = server.last("/v1/me/notification-settings").json
        assertEquals("22:00", settings.str("quiet_from"))
        assertEquals("2000", settings.str("notify_radius_m"))
        assertEquals("hide", settings.str("sensitive_media"))
        assertEquals("false", settings["types"]!!.jsonObject.str("ask"))
        assertEquals("Rina S.", server.last("/v1/me").json.str("display_name"))
        val reads = server.calls.filter { it.path == "/v1/me/notifications/read" }
        assertEquals("maks 200 id per permintaan", listOf(200, 50), reads.map { it.json["ids"]!!.jsonArray.size })
        val push = server.last("/v1/me/push-token")
        assertEquals(HttpMethod.Put, push.method)
        assertEquals("fcm-token-1", push.json.str("token"))
        assertEquals("android", push.json.str("platform"))
    }

    @Test
    fun agencyApplication_nullWhenNeverApplied_multipartWithJsonAndDocument() = runBlocking<Unit> {
        server.handler = { call ->
            if (call.method == HttpMethod.Get) {
                json("null")
            } else {
                json("""{"agency":"BPBD DKI Jakarta","submitted_at":"2026-10-03T03:14:00Z","eta_date":"2026-10-08","status":"pending"}""", HttpStatusCode.Created)
            }
        }
        assertNull(users.agencyApplication())

        val application = AgencyApplication("BPBD DKI Jakarta", listOf(Category.FLOOD, Category.LANDSLIDE), "andi.pratama@bpbd.jakarta.go.id", "198703142010011007", "surat/tugas.pdf")
        val status = users.submitAgencyApplication(application, "%PDF-1.7 isi".encodeToByteArray())

        assertEquals("pending", status.status)
        val post = server.calls.last()
        assertTrue(post.contentType.toString().startsWith("multipart/form-data"))
        val body = post.text
        assertTrue(Regex("name=\"?application\"?").containsMatchIn(body))
        assertTrue("JSON snake_case di bagian application", body.contains("\"employee_id\":\"198703142010011007\""))
        assertTrue(body.contains("\"scopes\":[\"flood\",\"landslide\"]"))
        assertTrue(Regex("name=\"?document\"?").containsMatchIn(body))
        assertTrue("nama file aman", body.contains("filename=\"surat_tugas.pdf\""))
        assertTrue("jenis dari isi file", body.contains("Content-Type: application/pdf"))
    }

    @Test
    fun search_shortQueryIsNotSent_otherwiseGuestAllowed() = runBlocking<Unit> {
        server.handler = { json("""[{"kind":"street","name":"Jl. Otista Raya","admin_hierarchy":"Jatinegara, Jakarta Timur","distance_m":800}]""") }

        assertTrue(users.searchPlaces(" a ", GeoPoint(-6.2, 106.8)).isEmpty())
        assertTrue(server.calls.isEmpty())

        val results = users.searchPlaces("otista", GeoPoint(-6.2, 106.8))

        assertEquals("Jl. Otista Raya", results.single().name)
        assertEquals("otista", server.last("/v1/places/search").query["q"])
    }
}
