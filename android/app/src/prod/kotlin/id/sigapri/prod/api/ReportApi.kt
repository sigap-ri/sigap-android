package id.sigapri.prod.api

import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.ReportStatusResult
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.data.remote.SubmitReportResult
import id.sigapri.core.model.OwnReport
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.ApiRequest
import id.sigapri.prod.net.asPathSegment
import id.sigapri.prod.net.decode
import id.sigapri.prod.net.jsonBody
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** Laporan dari outbox (V21, idempoten), foto lewat tus (V22–V24), status (V25), Laporan Saya (V26), banding (V27). */
class ReportApi(private val api: ApiClient, private val uploader: TusUploader) : ReportBackend {

    /** 201 diterima pertama kali, 200 kiriman ulang dengan isi sama — keduanya sukses bagi outbox. */
    override suspend fun submitReport(payload: SubmitReportPayload): SubmitReportResult =
        api.signedIn(ApiRequest(HttpMethod.Put, "/v1/reports/${payload.id.asPathSegment()}", body = jsonBody(SubmitReportPayload.serializer(), payload)))
            .decode(SubmitReportResult.serializer())

    override suspend fun uploadPhoto(reportId: String, photoId: String, position: Int, bytes: ByteArray, onProgress: suspend (Float) -> Unit) =
        uploader.upload(reportId, photoId, position, bytes, onProgress)

    /** Maks 50 id per permintaan (V25); daftar lebih panjang dipecah. */
    override suspend fun reportStatus(ids: List<String>): List<ReportStatusResult> = ids.chunked(MAX_STATUS_IDS).flatMap { batch ->
        api.signedIn(ApiRequest(HttpMethod.Get, "/v1/reports/status", query = listOf("ids" to batch.joinToString(","))))
            .decode(ListSerializer(ReportStatusResult.serializer()))
    }

    override suspend fun myReports(): List<OwnReport> =
        api.signedIn(ApiRequest(HttpMethod.Get, "/v1/me/reports")).decode(ListSerializer(OwnReport.serializer()))

    override suspend fun submitAppeal(reportId: String, body: String) {
        api.signedIn(ApiRequest(HttpMethod.Post, "/v1/reports/${reportId.asPathSegment()}/appeal", body = jsonBody(AppealBody.serializer(), AppealBody(body))))
    }

    @Serializable private data class AppealBody(val body: String)

    private companion object {
        const val MAX_STATUS_IDS = 50
    }
}
