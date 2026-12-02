package id.sigapri.prod

import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.ProcessingState
import id.sigapri.prod.api.ReportApi
import id.sigapri.prod.api.TusUploader
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.Base64

/** Laporan dari outbox (V21), status (V25), banding (V27), dan unggah foto tus (V22–V24). */
class ReportApiTest {
    private val server = FakeServer()
    private val reports = ReportApi(server.api, TusUploader(server.api, chunkBytes = CHUNK))

    private val payload = SubmitReportPayload(
        id = "8f14e45f-ceea-4e7a-9d3c-1b2a3c4d5e6f",
        reporterCategory = Category.FLOOD,
        text = "Air setinggi lutut di depan pasar",
        location = GeoPoint(-6.2249, 106.8667),
        gpsAccuracyM = 12,
        pinShiftM = 40,
        reportedAt = Instant.parse("2026-10-03T07:05:00Z"),
        photoCount = 2,
        placeStreet = "Jl. Tebet Raya",
    )

    @Test
    fun submitReport_putsIdempotentSnakeCasePayload_andDecodesServerTime() = runBlocking<Unit> {
        server.handler = { json("""{"id":"${payload.id}","received_at":"2026-10-03T09:40:00Z","processing_state":"merged"}""", HttpStatusCode.Created) }

        val result = reports.submitReport(payload)

        assertEquals(Instant.parse("2026-10-03T09:40:00Z"), result.receivedAt)
        assertEquals(ProcessingState.MERGED, result.processingState)
        val call = server.last("/v1/reports/${payload.id}")
        assertEquals(HttpMethod.Put, call.method)
        assertEquals("access-1", call.bearer)
        val body = call.json
        assertEquals("flood", body.str("reporter_category"))
        assertEquals("2026-10-03T07:05:00Z", body.str("reported_at"))
        assertEquals("Jl. Tebet Raya", body.str("place_street"))
        assertFalse("null tidak dikirim (server menolak field tak dikenal)", body.containsKey("reporter_subtype"))
        assertFalse("camelCase tidak boleh sampai server", call.text.contains("reporterCategory"))
    }

    @Test
    fun reportStatus_sendsAtMost50IdsPerRequest() = runBlocking<Unit> {
        server.handler = { json("[]") }
        val ids = (1..120).map { "id-$it" }

        reports.reportStatus(ids)

        val batches = server.calls.map { it.query["ids"]!!.split(",") }
        assertEquals(listOf(50, 50, 20), batches.map { it.size })
        assertEquals(ids, batches.flatten())
    }

    @Test
    fun appeal_postsBody() = runBlocking<Unit> {
        server.handler = { noContent() }
        reports.submitAppeal("r-1", "Foto ini bukan wajah korban, mohon ditinjau.")
        assertEquals("Foto ini bukan wajah korban, mohon ditinjau.", server.last("/v1/reports/r-1/appeal").json.str("body"))
    }

    @Test
    fun tus_resumesFromServerOffset_inChunks_withMetadata() = runBlocking<Unit> {
        val photo = ByteArray(1_300) { it.toByte() }
        var received = CHUNK // percobaan sebelumnya sudah mengirim potongan pertama
        server.handler = { call ->
            when (call.method) {
                HttpMethod.Post -> created()
                HttpMethod.Head -> noContent(headersOf("Upload-Offset", received.toString()))
                HttpMethod.Patch -> {
                    received += call.body.size
                    noContent(headersOf("Upload-Offset", received.toString()))
                }
                else -> throw AssertionError(call.method.value)
            }
        }
        val progress = mutableListOf<Float>()

        reports.uploadPhoto("report-1", "photo-1", position = 2, bytes = photo) { progress += it }

        val create = server.last("/v1/uploads")
        assertEquals("1.0.0", create.headers["Tus-Resumable"])
        assertEquals("1300", create.headers["Upload-Length"])
        val metadata = create.headers["Upload-Metadata"]!!.split(",").associate { pair ->
            val (key, value) = pair.split(" ")
            key to Base64.getDecoder().decode(value).decodeToString()
        }
        assertEquals(mapOf("report_id" to "report-1", "photo_id" to "photo-1", "position" to "2", "content_type" to "image/jpeg"), metadata)

        val patches = server.calls.filter { it.method == HttpMethod.Patch }
        assertEquals(listOf("512", "1024"), patches.map { it.headers["Upload-Offset"] })
        assertEquals("application/offset+octet-stream", patches.first().contentType.toString())
        assertArrayEquals(photo.copyOfRange(512, 1024), patches[0].body)
        assertArrayEquals(photo.copyOfRange(1024, 1300), patches[1].body)
        assertEquals(512f / 1300, progress.first())
        assertEquals(1f, progress.last())
    }

    @Test
    fun tus_offsetMismatch_followsServer_completedUploadSendsNoChunks() = runBlocking<Unit> {
        val photo = ByteArray(700)
        var heads = 0
        server.handler = { call ->
            when (call.method) {
                HttpMethod.Post -> created()
                // HEAD pertama: 0 (jawaban PATCH sebelumnya hilang); setelah offset_mismatch server sudah punya semuanya.
                HttpMethod.Head -> noContent(headersOf("Upload-Offset", if (heads++ == 0) "0" else "700"))
                HttpMethod.Patch -> apiError(409, "offset_mismatch")
                else -> throw AssertionError(call.method.value)
            }
        }

        reports.uploadPhoto("report-1", "photo-2", 0, photo) {}

        assertEquals(1, server.calls.count { it.method == HttpMethod.Patch })
        assertEquals(2, heads)
    }

    @Test
    fun tus_invalidPhotoIsRejected_reportNotYetReceivedIsReported() = runBlocking<Unit> {
        server.handler = { call ->
            when (call.method) {
                HttpMethod.Post -> created()
                HttpMethod.Head -> noContent(headersOf("Upload-Offset", "0"))
                else -> apiError(422, "photo_invalid")
            }
        }
        assertEquals("photo_invalid", assertThrows<BackendException> { reports.uploadPhoto("r", "p", 0, ByteArray(10)) {} }.code)

        server.handler = { apiError(409, "report_not_received") }
        // Worker foto tetap mencoba ulang BackendException dengan backoff (Keputusan tambahan #12).
        assertEquals("report_not_received", assertThrows<BackendException> { reports.uploadPhoto("r", "p", 0, ByteArray(10)) {} }.code)
        assertTrue(server.calls.last().path == "/v1/uploads")
    }

    private companion object {
        const val CHUNK = 512
    }
}
