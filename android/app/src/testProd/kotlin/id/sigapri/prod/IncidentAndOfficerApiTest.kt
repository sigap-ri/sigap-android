package id.sigapri.prod

import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.Category
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.prod.api.IncidentApi
import id.sigapri.prod.api.OfficerApi
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** Kejadian (V6–V8), aksi warga di Detail (V10–V20), dan mode petugas (V41–V43). */
class IncidentAndOfficerApiTest {
    private val server = FakeServer()
    private val incidents = IncidentApi(server.api)
    private val officer = OfficerApi(server.api)

    @Test
    fun nearby_sendsPlainCoordinates_andClampsRadiusToServerLimit() = runBlocking<Unit> {
        server.handler = { json("[]") }

        incidents.nearbyIncidents(GeoPoint(-6.2249, 106.8667), 20_000, includeResolved = true)

        val query = server.last("/v1/incidents").query
        assertEquals("-6.2249", query["lat"])
        assertEquals("106.8667", query["lng"])
        assertEquals("10000", query["radius_m"])
        assertEquals("true", query["include_resolved"])
    }

    @Test
    fun incidentAndDetail_notFoundIsNull_otherRejectionsThrow() = runBlocking<Unit> {
        server.handler = { apiError(404, "not_found") }
        assertNull(incidents.incident("inc-x"))
        assertNull(incidents.incidentDetail("inc-x"))

        server.handler = { apiError(400, "invalid_request") }
        assertEquals("invalid_request", assertThrows<BackendException> { incidents.incident("bukan uuid") }.code)
        assertEquals("/v1/incidents/bukan%20uuid", server.calls.last().path)
    }

    @Test
    fun citizenActions_useRestPathsAndSnakeCaseBodies() = runBlocking<Unit> {
        server.handler = { call ->
            if (call.path.endsWith("/comments")) {
                json(
                    """{"id":"c-1","author_type":"citizen","display_name":"Warga","text":"Air mulai surut","created_at":"2026-10-03T07:05:00Z"}""",
                    HttpStatusCode.Created,
                )
            } else {
                noContent()
            }
        }

        incidents.corroborate("inc-1", GeoPoint(-6.2, 106.8))
        incidents.uncorroborate("inc-1")
        incidents.setFollowing("inc-1", true)
        incidents.setFollowing("inc-1", false)
        val comment = incidents.postComment("inc-1", "Air mulai surut", anonymous = true, at = null)
        incidents.setHelpful("c-1", true)
        incidents.setHelpful("c-1", false)
        incidents.flagContent(ContentTarget.PHOTO, "p-1", AbuseReason.VICTIM_FACE_OR_CHILD, note = null)
        incidents.sendMergeFeedback("inc-1", MergeFeedbackReason.TOO_FAR, "Beda RT")
        incidents.disputeCategory("inc-1", Category.FLOOD, null)
        incidents.answerStillHappening("inc-1", StillHappeningAnswer.NO)

        assertEquals(
            listOf(
                "PUT /v1/incidents/inc-1/corroboration",
                "DELETE /v1/incidents/inc-1/corroboration",
                "PUT /v1/incidents/inc-1/follow",
                "DELETE /v1/incidents/inc-1/follow",
                "POST /v1/incidents/inc-1/comments",
                "PUT /v1/comments/c-1/helpful",
                "DELETE /v1/comments/c-1/helpful",
                "POST /v1/flags",
                "POST /v1/incidents/inc-1/merge-feedback",
                "POST /v1/incidents/inc-1/category-dispute",
                "POST /v1/incidents/inc-1/still-happening",
            ),
            server.calls.map { "${it.method.value} ${it.path}" },
        )
        assertEquals("-6.2", server.calls[0].json.str("lat"))
        val commentBody = server.calls[4].json
        assertEquals("true", commentBody.str("is_anonymous"))
        assertFalse("lokasi opsional tidak dikirim", commentBody.containsKey("lat"))
        assertEquals("Air mulai surut", comment.text)
        assertEquals("photo", server.calls[7].json.str("target_type"))
        assertEquals("victim_face_or_child", server.calls[7].json.str("reason"))
        assertEquals("too_far", server.calls[8].json.str("reason"))
        assertEquals("no", server.calls[10].json.str("answer"))
    }

    @Test
    fun officerActions_sendReasonAndIds_outOfScopeIsPermanent() = runBlocking<Unit> {
        server.handler = { noContent() }

        officer.changeIncidentStatus("inc-1", IncidentStatus.MONITORING, "Air surut di semua titik")
        officer.splitReports("inc-1", listOf("r-1", "r-2"), "Lokasi berbeda jauh")
        officer.publishOfficialUpdate("inc-1", "Posko GOR Jatinegara tetap buka untuk warga.", sourceUrl = null, notify = true)

        val status = server.last("/v1/officer/incidents/inc-1/status").json
        assertEquals("monitoring", status.str("status"))
        assertEquals("Air surut di semua titik", status.str("reason"))
        assertEquals(listOf("r-1", "r-2"), server.last("/v1/officer/incidents/inc-1/split").json["report_ids"]!!.jsonArray.map { it.jsonPrimitive.content })
        val update = server.last("/v1/officer/incidents/inc-1/updates")
        assertEquals(HttpMethod.Post, update.method)
        assertEquals("true", update.json.str("notify"))
        assertFalse(update.json.containsKey("source_url"))

        server.handler = { apiError(403, "out_of_scope", "Di luar kewenangan BPBD DKI Jakarta") }
        assertEquals("out_of_scope", assertThrows<BackendException> { officer.changeIncidentStatus("inc-2", IncidentStatus.RESOLVED, "Api sudah padam") }.code)
    }
}
