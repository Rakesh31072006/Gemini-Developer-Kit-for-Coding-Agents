package com.example.data

import com.example.data.model.McpProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class McpProbeRepository {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    sealed interface Outcome {
        data class Ok(val result: McpProbeResult) : Outcome
        data class Error(val url: String, val message: String, val latencyMs: Long) : Outcome
    }

    suspend fun probe(rawUrl: String): Outcome = withContext(Dispatchers.IO) {
        val normalizedUrl = rawUrl.trim().let { input ->
            when {
                input.isBlank() -> SkillsCatalog.OFFICIAL_MCP_URL
                input.startsWith("http://") || input.startsWith("https://") -> input
                else -> "https://$input"
            }
        }

        val startNanos = System.nanoTime()
        try {
            val request = Request.Builder()
                .url(normalizedUrl)
                .header("Accept", "text/event-stream, application/json, text/html, */*")
                .head()
                .build()

            val response = client.newCall(request).execute()
            val finalResponse = if (response.code == 405 || response.code == 501) {
                response.close()
                val getReq = Request.Builder()
                    .url(normalizedUrl)
                    .header("Accept", "text/event-stream, application/json, */*")
                    .get()
                    .build()
                client.newCall(getReq).execute()
            } else {
                response
            }

            finalResponse.use { res ->
                val latencyMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                Outcome.Ok(
                    McpProbeResult(
                        url = normalizedUrl,
                        statusCode = res.code,
                        statusMessage = res.message.ifBlank { httpStatusText(res.code) },
                        latencyMs = latencyMs,
                        contentType = res.header("Content-Type"),
                        serverHeader = res.header("Server"),
                        tlsVersion = res.handshake?.tlsVersion?.javaName,
                        isReachable = res.code in 200..499,
                        checkedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        } catch (e: IllegalArgumentException) {
            val latencyMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            Outcome.Error(normalizedUrl, "Invalid URL format. Include a valid domain.", latencyMs)
        } catch (e: UnknownHostException) {
            val latencyMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            Outcome.Error(normalizedUrl, "DNS lookup failed — host could not be resolved.", latencyMs)
        } catch (e: SSLException) {
            val latencyMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            Outcome.Error(normalizedUrl, "TLS handshake failed: ${e.localizedMessage ?: "certificate error"}", latencyMs)
        } catch (e: IOException) {
            val latencyMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            Outcome.Error(normalizedUrl, e.localizedMessage ?: "Connection failed or timed out.", latencyMs)
        }
    }

    private fun httpStatusText(code: Int): String = when (code) {
        200 -> "OK"
        204 -> "No Content"
        301, 302, 307, 308 -> "Redirect"
        400 -> "Bad Request"
        401 -> "Auth Required"
        403 -> "Forbidden"
        404 -> "Not Found"
        405 -> "Method Not Allowed"
        else -> "HTTP $code"
    }
}
