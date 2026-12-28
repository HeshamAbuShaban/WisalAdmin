package ps.wisal.admin.core

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Thin client for the admin operations in the Wisal OpenAPI catalogue:
 * login/refresh/logout, pending places, reports and audit logs.
 *
 * The client never stores an admin key; it only holds a moderator account's
 * bearer token, and refuses accounts whose role is not admin/moderator.
 */
class AdminApi(
    baseUrl: String,
    private val sessionStore: SessionStore,
    private val gson: Gson = GsonBuilder().create(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build(),
) {
    private val baseUrl = baseUrl.trimEnd('/') + "/"

    suspend fun login(identifier: String, password: String): Session {
        val body = AdminRequests.login(identifier, password)
        val data = send("POST", "auth/login", body = body, authenticated = false)
        val userJson = data.objOrNull("user") ?: throw AdminApiException("BAD_RESPONSE", "رد غير متوقع من الخادم")
        val tokens = data.objOrNull("tokens") ?: throw AdminApiException("BAD_RESPONSE", "رد غير متوقع من الخادم")
        val access = tokens.strOrNull("accessToken") ?: throw AdminApiException("BAD_RESPONSE", "رد غير متوقع من الخادم")
        val refresh = tokens.strOrNull("refreshToken") ?: ""
        val user = parseAdminUser(userJson)
        if (!user.role.canModerate) {
            throw AdminApiException(
                code = "NOT_ADMIN",
                message = "هذا الحساب ليس حساب إشراف. استخدم حساب مشرف أو مدير.",
                httpStatus = 403,
            )
        }
        val session = Session(accessToken = access, refreshToken = refresh, user = user)
        sessionStore.save(session)
        return session
    }

    suspend fun logout() {
        val session = sessionStore.load()
        sessionStore.clear()
        if (session != null && session.refreshToken.isNotBlank()) {
            runCatching {
                val body = JsonObject().apply {
                    addProperty("refreshToken", session.refreshToken)
                    addProperty("allDevices", false)
                }
                val request = Request.Builder()
                    .url(baseUrl + "auth/logout")
                    .post(body.toString().toRequestBody(JSON))
                    .build()
                withContext(Dispatchers.IO) { client.newCall(request).execute().close() }
            }
        }
    }

    suspend fun pendingPlaces(cursor: String? = null): Page<PendingPlace> {
        val url = baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("admin/places/pending")
            .addQueryParameter("limit", "30")
            .apply { if (!cursor.isNullOrBlank()) addQueryParameter("cursor", cursor) }
            .build()
        val data = send("GET", url.toString(), authenticated = true)
        val items = data.arrOrNull("items")?.mapNotNull { element ->
            element.takeIf { it.isJsonObject }?.let { parsePendingPlace(it.asJsonObject) }
        }.orEmpty()
        val pagination = data.objOrNull("pagination")
        val next = pagination?.strOrNull("nextCursor")
        val hasMore = pagination?.boolOrNull("hasMore") ?: (next != null)
        return Page(items = items, nextCursor = next, hasMore = hasMore)
    }

    suspend fun approvePlace(placeId: String, reason: String?) {
        send(
            "POST",
            "admin/places/${encodeSegment(placeId)}/approve",
            body = AdminRequests.approvePlace(reason),
            authenticated = true,
        )
    }

    suspend fun rejectPlace(placeId: String, reason: String) {
        send(
            "POST",
            "admin/places/${encodeSegment(placeId)}/reject",
            body = AdminRequests.rejectPlace(reason),
            authenticated = true,
        )
    }

    /**
     * Published places around a pending suggestion, via the public places
     * search (read-only). Used to warn the reviewer about an overlap with the
     * live map before approving.
     */
    suspend fun nearbyPlaces(
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = GeoRules.PUBLISHED_RADIUS_METERS,
    ): List<PendingPlace> {
        val url = baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("places")
            .addQueryParameter("latitude", String.format(java.util.Locale.US, "%.6f", latitude))
            .addQueryParameter("longitude", String.format(java.util.Locale.US, "%.6f", longitude))
            .addQueryParameter("radiusMeters", radiusMeters.toInt().toString())
            .addQueryParameter("limit", "10")
            .build()
        val data = send("GET", url.toString(), authenticated = true)
        return data.arrOrNull("items")?.mapNotNull { element ->
            element.takeIf { it.isJsonObject }?.let { parsePendingPlace(it.asJsonObject) }
        }.orEmpty()
    }

    suspend fun reports(status: ReportStatus): List<ReportItem> {
        val url = baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("admin/reports")
            .addQueryParameter("status", status.raw)
            .build()
        val data = send("GET", url.toString(), authenticated = true)
        return data.arrOrNull("items")?.mapNotNull { element ->
            element.takeIf { it.isJsonObject }?.let { parseReport(it.asJsonObject) }
        }.orEmpty()
    }

    suspend fun resolveReport(
        reportId: String,
        status: ReportStatus,
        note: String?,
        hideTarget: Boolean,
    ) {
        send(
            "PATCH",
            "admin/reports/${encodeSegment(reportId)}",
            body = AdminRequests.resolveReport(status, note, hideTarget),
            authenticated = true,
        )
    }

    suspend fun auditLogs(targetType: String? = null): List<AuditEntry> {
        val url = baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("admin/audit-logs")
            .apply { if (!targetType.isNullOrBlank()) addQueryParameter("targetType", targetType) }
            .build()
        val data = send("GET", url.toString(), authenticated = true)
        return data.arrOrNull("items")?.mapNotNull { element ->
            element.takeIf { it.isJsonObject }?.let { parseAuditEntry(it.asJsonObject) }
        }.orEmpty()
    }

    // -----------------------------------------------------------------------

    private suspend fun send(
        method: String,
        pathOrUrl: String,
        body: JsonObject? = null,
        authenticated: Boolean,
        retried: Boolean = false,
    ): JsonObject = withContext(Dispatchers.IO) {
        val url = if (pathOrUrl.startsWith("http")) pathOrUrl else baseUrl + pathOrUrl
        val session = if (authenticated) sessionStore.load() else null
        if (authenticated && session == null) throw AdminSessionExpiredException()
        val builder = Request.Builder().url(url)
        if (session != null) builder.header("Authorization", "Bearer ${session.accessToken}")
        val payload = body?.toString() ?: if (method == "GET") null else "{}"
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((payload ?: "{}").toRequestBody(JSON))
            "PATCH" -> builder.patch((payload ?: "{}").toRequestBody(JSON))
            else -> builder.method(method, (payload ?: "{}").toRequestBody(JSON))
        }
        val response = try {
            client.newCall(builder.build()).execute()
        } catch (e: IOException) {
            throw AdminApiException("NETWORK", "لا يوجد اتصال بالخادم. تحقق من الإنترنت وحاول من جديد.")
        }
        response.use { res ->
            val raw = res.body?.string().orEmpty()
            val json = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            if (res.code == 401 && authenticated && !retried) {
                val refreshed = refreshTokens(session!!)
                if (!refreshed) throw AdminSessionExpiredException()
                return@withContext send(method, pathOrUrl, body, authenticated, retried = true)
            }
            if (res.isSuccessful && json?.boolOrNull("success") != false) {
                return@withContext json?.objOrNull("data") ?: JsonObject()
            }
            val errorObj = json?.objOrNull("error")
            val code = errorObj?.strOrNull("code") ?: "HTTP_${res.code}"
            val message = errorObj?.strOrNull("message")?.let(::arabicError) ?: fallbackError(res.code)
            if (res.code == 401 && authenticated) throw AdminSessionExpiredException()
            throw AdminApiException(code = code, message = message, httpStatus = res.code)
        }
    }

    private suspend fun refreshTokens(session: Session): Boolean = withContext(Dispatchers.IO) {
        if (session.refreshToken.isBlank()) return@withContext false
        val body = JsonObject().apply { addProperty("refreshToken", session.refreshToken) }
        val request = Request.Builder()
            .url(baseUrl + "auth/refresh")
            .post(body.toString().toRequestBody(JSON))
            .build()
        val ok = runCatching {
            client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return@runCatching false
                val json = JsonParser.parseString(res.body?.string().orEmpty()).asJsonObject
                val data = json.objOrNull("data") ?: return@runCatching false
                val tokens = data.objOrNull("tokens") ?: data
                val access = tokens.strOrNull("accessToken") ?: return@runCatching false
                val refresh = tokens.strOrNull("refreshToken") ?: session.refreshToken
                sessionStore.save(session.copy(accessToken = access, refreshToken = refresh))
                true
            }
        }.getOrDefault(false)
        if (!ok) sessionStore.clear()
        ok
    }

    private fun encodeSegment(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun fallbackError(code: Int): String = when (code) {
        400, 422 -> "بعض البيانات غير مكتملة. راجع الحقول وحاول من جديد."
        403 -> "ليست لديك صلاحية لهذا الإجراء."
        404 -> "لم يعد هذا العنصر موجوداً. حدّث القائمة."
        409 -> "تمت معالجة هذا العنصر من مشرف آخر. حدّث القائمة."
        429 -> "محاولات كثيرة. انتظر قليلاً ثم حاول."
        in 500..599 -> "تعذّر الوصول إلى الخادم. حاول بعد قليل."
        else -> "تعذّر إكمال الطلب."
    }

    private fun arabicError(message: String): String = when {
        message.contains("صلاحي") || message.contains("forbidden", ignoreCase = true) -> "ليست لديك صلاحية لهذا الإجراء."
        message.contains("مكرر", ignoreCase = true) -> "هذا المكان مكرر مع مكان معتمد قريب."
        message.contains("مقترح", ignoreCase = true) && message.contains("اعتماد", ignoreCase = true) ->
            "لا يمكنك اعتماد مكان اقترحته بنفسك. راجعه مشرف آخر."
        message.contains("انتهت", ignoreCase = true) && message.contains("جلسة", ignoreCase = true) ->
            "انتهت صلاحية الجلسة. سجّل الدخول من جديد."
        else -> message
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
