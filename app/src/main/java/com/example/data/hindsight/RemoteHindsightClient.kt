package com.example.data.hindsight

import com.example.domain.model.BankDisposition
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.EngineType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Genuine HTTP adapter for Hindsight Cloud (https://api.hindsight.ai)
 * and Self-Hosted Hindsight (e.g. http://localhost:8888).
 *
 * Implements:
 * - POST /v1/default/banks/{bank_id}/memories
 * - POST /v1/default/banks/{bank_id}/memories/recall
 * - POST /v1/default/banks/{bank_id}/reflect
 * - GET  /v1/default/banks/{bank_id}/observations
 */
class RemoteHindsightClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) : HindsightAdapter {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun validateAndNormalizeBaseUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Hindsight API URL cannot be empty."))
        }
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase() ?: ""
            val isLocalHost = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
            when {
                scheme == "https" -> Result.success(trimmed)
                scheme == "http" && isLocalHost -> Result.success(trimmed)
                scheme == "http" -> Result.failure(
                    IllegalArgumentException("Cleartext HTTP is only permitted for localhost / 127.0.0.1 / 10.0.2.2. Use HTTPS for remote hosts.")
                )
                else -> Result.failure(IllegalArgumentException("URL must use https:// (or http://localhost)."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid Hindsight API URL format."))
        }
    }

    private fun sanitizeBankId(bankId: String): String {
        val clean = bankId.trim().replace(Regex("[^a-zA-Z0-9._-]"), "-")
        return clean.ifBlank { "default-bank" }
    }

    private fun buildRequest(url: String, token: String, method: String, bodyJson: JSONObject? = null): Request {
        val builder = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
        if (token.isNotBlank()) {
            builder.addHeader("Authorization", "Bearer $token")
        }
        if (method == "POST" && bodyJson != null) {
            builder.post(bodyJson.toString().toRequestBody(jsonMediaType))
        } else {
            builder.get()
        }
        return builder.build()
    }

    private suspend fun executeWithRetry(request: Request): Result<String> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        repeat(2) { attempt ->
            try {
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        return@withContext Result.success(body)
                    }
                    val status = response.code
                    val errMsg = when (status) {
                        401, 403 -> "Authentication failed (HTTP $status). Check your Hindsight API token."
                        404 -> "Memory bank or endpoint not found (HTTP 404). Verify Bank ID and API URL."
                        429 -> "Rate limited by Hindsight API (HTTP 429)."
                        in 500..599 -> "Hindsight server error (HTTP $status)."
                        else -> "Hindsight API returned HTTP $status."
                    }
                    if (status in 500..599 && attempt == 0) {
                        lastError = IOException(errMsg)
                    } else {
                        return@withContext Result.failure(IOException(errMsg))
                    }
                }
            } catch (e: IOException) {
                lastError = e
                if (attempt == 1) {
                    return@withContext Result.failure(
                        IOException("Network error reaching Hindsight endpoint: ${e.localizedMessage ?: "Connection failed"}")
                    )
                }
            }
        }
        Result.failure(lastError ?: IOException("Hindsight request failed."))
    }

    override suspend fun testConnection(
        engineType: EngineType,
        apiUrl: String,
        bankId: String,
        token: String
    ): ConnectionTestResult {
        val start = System.currentTimeMillis()
        if (engineType == EngineType.LOCAL_DEMO) {
            return ConnectionTestResult(
                success = true,
                status = ConnectionStatus.ACTIVE_LOCAL,
                message = "Instant Local Demo Engine verified and ready (SQLite/Room persistent storage).",
                latencyMs = System.currentTimeMillis() - start
            )
        }
        if (engineType == EngineType.HINDSIGHT_CLOUD && token.isBlank()) {
            return ConnectionTestResult(
                success = false,
                status = ConnectionStatus.DISCONNECTED,
                message = "Hindsight Cloud requires a session API token. Enter a token or switch to Instant Local Demo Engine.",
                latencyMs = System.currentTimeMillis() - start
            )
        }
        val baseUrl = validateAndNormalizeBaseUrl(apiUrl).getOrElse { err ->
            return ConnectionTestResult(
                success = false,
                status = ConnectionStatus.ERROR,
                message = err.message ?: "Invalid URL.",
                latencyMs = System.currentTimeMillis() - start
            )
        }
        val safeBank = sanitizeBankId(bankId)
        val url = "$baseUrl/v1/default/banks/$safeBank/observations"
        val req = buildRequest(url, token, "GET")
        val res = executeWithRetry(req)
        val latency = System.currentTimeMillis() - start
        return res.fold(
            onSuccess = {
                ConnectionTestResult(
                    success = true,
                    status = ConnectionStatus.CONNECTED,
                    message = "Connected to ${engineType.label} bank '$safeBank' (${latency}ms).",
                    latencyMs = latency
                )
            },
            onFailure = { err ->
                ConnectionTestResult(
                    success = false,
                    status = ConnectionStatus.ERROR,
                    message = err.message ?: "Connection failed.",
                    latencyMs = latency
                )
            }
        )
    }

    override suspend fun retainRemoteMemory(
        apiUrl: String,
        bankId: String,
        token: String,
        request: RetainRequest
    ): Result<String?> {
        val baseUrl = validateAndNormalizeBaseUrl(apiUrl).getOrElse { return Result.failure(it) }
        val safeBank = sanitizeBankId(bankId)
        val item = JSONObject().apply {
            put("content", request.content)
            put("context", "Deal: ${request.dealId} | Title: ${request.title} | Source: ${request.sourceType.label} | Participants: ${request.participants.joinToString(", ")}")
            put("metadata", JSONObject().apply {
                put("deal_id", request.dealId)
                put("source_type", request.sourceType.name)
                put("interaction_date", request.interactionDateLabel)
                put("participants", request.participants.joinToString(", "))
            })
        }
        val payload = JSONObject().apply {
            put("items", JSONArray().put(item))
        }
        val httpReq = buildRequest("$baseUrl/v1/default/banks/$safeBank/memories", token, "POST", payload)
        return executeWithRetry(httpReq).map { body ->
            runCatching {
                val obj = JSONObject(body)
                obj.optString("operation_id").ifBlank { obj.optString("id").ifBlank { null } }
            }.getOrNull()
        }
    }

    override suspend fun recallRemote(
        apiUrl: String,
        bankId: String,
        token: String,
        query: String,
        limit: Int
    ): Result<List<String>> {
        val baseUrl = validateAndNormalizeBaseUrl(apiUrl).getOrElse { return Result.failure(it) }
        val safeBank = sanitizeBankId(bankId)
        val payload = JSONObject().apply {
            put("query", query)
            put("max_tokens", 2048)
        }
        val httpReq = buildRequest("$baseUrl/v1/default/banks/$safeBank/memories/recall", token, "POST", payload)
        return executeWithRetry(httpReq).map { body ->
            val results = mutableListOf<String>()
            runCatching {
                val obj = JSONObject(body)
                val arr = obj.optJSONArray("results") ?: JSONArray()
                for (i in 0 until arr.length().coerceAtMost(limit)) {
                    val item = arr.optJSONObject(i)
                    val text = item?.optString("text").orEmpty().ifBlank { item?.optString("content").orEmpty() }
                    if (text.isNotBlank()) results.add(text)
                }
            }
            results
        }
    }

    override suspend fun reflectRemote(
        apiUrl: String,
        bankId: String,
        token: String,
        query: String,
        disposition: BankDisposition
    ): Result<String> {
        val baseUrl = validateAndNormalizeBaseUrl(apiUrl).getOrElse { return Result.failure(it) }
        val safeBank = sanitizeBankId(bankId)
        val payload = JSONObject().apply {
            put("query", query)
            put("budget", "mid")
        }
        val httpReq = buildRequest("$baseUrl/v1/default/banks/$safeBank/reflect", token, "POST", payload)
        return executeWithRetry(httpReq).map { body ->
            runCatching {
                JSONObject(body).optString("text").ifBlank { body }
            }.getOrDefault(body)
        }
    }

    override suspend fun fetchRemoteObservations(
        apiUrl: String,
        bankId: String,
        token: String
    ): Result<List<Pair<String, Int>>> {
        val baseUrl = validateAndNormalizeBaseUrl(apiUrl).getOrElse { return Result.failure(it) }
        val safeBank = sanitizeBankId(bankId)
        val httpReq = buildRequest("$baseUrl/v1/default/banks/$safeBank/observations", token, "GET")
        return executeWithRetry(httpReq).map { body ->
            val list = mutableListOf<Pair<String, Int>>()
            runCatching {
                val obj = JSONObject(body)
                val arr = obj.optJSONArray("observations") ?: obj.optJSONArray("items") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val text = o.optString("text").ifBlank { o.optString("content") }
                    val proof = o.optInt("proof_count", 1)
                    if (text.isNotBlank()) list.add(text to proof)
                }
            }
            list
        }
    }
}
