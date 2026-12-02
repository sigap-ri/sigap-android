package id.sigapri.prod.api

import id.sigapri.core.data.remote.OfficerBackend
import id.sigapri.core.model.IncidentStatus
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.ApiRequest
import id.sigapri.prod.net.asPathSegment
import id.sigapri.prod.net.jsonBody
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable

/**
 * Mode petugas (V41–V43). Server memeriksa keanggotaan instansi dan kewenangan kategori + wilayah; di luar kewenangan
 * → `BackendException` `out_of_scope`.
 */
class OfficerApi(private val api: ApiClient) : OfficerBackend {

    override suspend fun publishOfficialUpdate(incidentId: String, body: String, sourceUrl: String?, notify: Boolean) {
        api.signedIn(ApiRequest(HttpMethod.Post, path(incidentId, "updates"), body = jsonBody(UpdateBody.serializer(), UpdateBody(body, sourceUrl, notify))))
    }

    override suspend fun changeIncidentStatus(incidentId: String, status: IncidentStatus, reason: String) {
        api.signedIn(ApiRequest(HttpMethod.Post, path(incidentId, "status"), body = jsonBody(StatusBody.serializer(), StatusBody(status, reason))))
    }

    override suspend fun splitReports(incidentId: String, reportIds: List<String>, reason: String) {
        api.signedIn(ApiRequest(HttpMethod.Post, path(incidentId, "split"), body = jsonBody(SplitBody.serializer(), SplitBody(reportIds, reason))))
    }

    private fun path(incidentId: String, action: String) = "/v1/officer/incidents/${incidentId.asPathSegment()}/$action"

    @Serializable private data class UpdateBody(val body: String, val sourceUrl: String?, val notify: Boolean)
    @Serializable private data class StatusBody(val status: IncidentStatus, val reason: String)
    @Serializable private data class SplitBody(val reportIds: List<String>, val reason: String)
}
