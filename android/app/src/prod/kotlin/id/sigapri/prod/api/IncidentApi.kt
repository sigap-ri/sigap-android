package id.sigapri.prod.api

import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.Category
import id.sigapri.core.model.Comment
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.ApiRequest
import id.sigapri.prod.net.asPathSegment
import id.sigapri.prod.net.asQueryValue
import id.sigapri.prod.net.decode
import id.sigapri.prod.net.jsonBody
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** Kejadian & aksi warga di Detail: V6–V8 (tamu boleh membaca) dan V10–V20 (wajib masuk). */
class IncidentApi(private val api: ApiClient) : IncidentBackend {

    override suspend fun nearbyIncidents(center: GeoPoint, radiusM: Int, includeResolved: Boolean): List<Incident> {
        val query = listOf(
            "lat" to center.lat.asQueryValue(),
            "lng" to center.lng.asQueryValue(),
            "radius_m" to radiusM.coerceIn(MIN_RADIUS_M, MAX_RADIUS_M).toString(),
            "include_resolved" to includeResolved.toString(),
        )
        return api.guestAllowed(ApiRequest(HttpMethod.Get, "/v1/incidents", query)).decode(ListSerializer(Incident.serializer()))
    }

    override suspend fun incident(id: String): Incident? = nullIfNotFound {
        api.guestAllowed(ApiRequest(HttpMethod.Get, "/v1/incidents/${id.asPathSegment()}")).decode(Incident.serializer())
    }

    override suspend fun incidentDetail(id: String): IncidentDetail? = nullIfNotFound {
        api.guestAllowed(ApiRequest(HttpMethod.Get, "/v1/incidents/${id.asPathSegment()}/detail")).decode(IncidentDetail.serializer())
    }

    override suspend fun corroborate(incidentId: String, at: GeoPoint) {
        api.signedIn(ApiRequest(HttpMethod.Put, incidentPath(incidentId, "corroboration"), body = jsonBody(GeoPoint.serializer(), at)))
    }

    override suspend fun uncorroborate(incidentId: String) {
        api.signedIn(ApiRequest(HttpMethod.Delete, incidentPath(incidentId, "corroboration")))
    }

    override suspend fun setFollowing(incidentId: String, following: Boolean) {
        api.signedIn(ApiRequest(if (following) HttpMethod.Put else HttpMethod.Delete, incidentPath(incidentId, "follow")))
    }

    override suspend fun postComment(incidentId: String, body: String, anonymous: Boolean, at: GeoPoint?): Comment {
        val request = CommentBody(body, anonymous, at?.lat, at?.lng)
        return api.signedIn(ApiRequest(HttpMethod.Post, incidentPath(incidentId, "comments"), body = jsonBody(CommentBody.serializer(), request)))
            .decode(Comment.serializer())
    }

    override suspend fun setHelpful(commentId: String, helpful: Boolean) {
        api.signedIn(ApiRequest(if (helpful) HttpMethod.Put else HttpMethod.Delete, "/v1/comments/${commentId.asPathSegment()}/helpful"))
    }

    override suspend fun flagContent(target: ContentTarget, targetId: String, reason: AbuseReason, note: String?) {
        api.signedIn(ApiRequest(HttpMethod.Post, "/v1/flags", body = jsonBody(FlagBody.serializer(), FlagBody(target, targetId, reason, note))))
    }

    override suspend fun sendMergeFeedback(incidentId: String, reason: MergeFeedbackReason, note: String?) {
        api.signedIn(ApiRequest(HttpMethod.Post, incidentPath(incidentId, "merge-feedback"), body = jsonBody(MergeFeedbackBody.serializer(), MergeFeedbackBody(reason, note))))
    }

    override suspend fun disputeCategory(incidentId: String, suggested: Category, note: String?) {
        api.signedIn(ApiRequest(HttpMethod.Post, incidentPath(incidentId, "category-dispute"), body = jsonBody(DisputeBody.serializer(), DisputeBody(suggested, note))))
    }

    override suspend fun answerStillHappening(incidentId: String, answer: StillHappeningAnswer) {
        api.signedIn(ApiRequest(HttpMethod.Post, incidentPath(incidentId, "still-happening"), body = jsonBody(StillHappeningBody.serializer(), StillHappeningBody(answer))))
    }

    private fun incidentPath(id: String, action: String) = "/v1/incidents/${id.asPathSegment()}/$action"

    /** 404 `not_found`: kejadian tidak ada / sudah tidak publik — kontrak `IncidentBackend` meminta null. */
    private suspend fun <T> nullIfNotFound(block: suspend () -> T): T? = try {
        block()
    } catch (e: BackendException) {
        if (e.code == NOT_FOUND) null else throw e
    }

    @Serializable private data class CommentBody(val body: String, val isAnonymous: Boolean, val lat: Double?, val lng: Double?)
    @Serializable private data class FlagBody(val targetType: ContentTarget, val targetId: String, val reason: AbuseReason, val note: String?)
    @Serializable private data class MergeFeedbackBody(val reason: MergeFeedbackReason, val note: String?)
    @Serializable private data class DisputeBody(val suggested: Category, val note: String?)
    @Serializable private data class StillHappeningBody(val answer: StillHappeningAnswer)

    private companion object {
        const val NOT_FOUND = "not_found"

        /** Batas `radius_m` V6. Riwayat (20 km) dipangkas ke 10 km — batas server (docs/api.md, keputusan angka usulan). */
        const val MIN_RADIUS_M = 100
        const val MAX_RADIUS_M = 10_000
    }
}
