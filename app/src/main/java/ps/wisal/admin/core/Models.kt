package ps.wisal.admin.core

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject

enum class AdminRole(val raw: String, val label: String) {
    ADMIN("admin", "مدير"),
    MODERATOR("moderator", "مشرف"),
    USER("user", "مستخدم"),
    UNKNOWN("", "غير معروف");

    val canModerate: Boolean get() = this == ADMIN || this == MODERATOR

    companion object {
        fun of(raw: String?): AdminRole = when (raw?.trim()?.lowercase()) {
            "admin" -> ADMIN
            "moderator", "mod" -> MODERATOR
            "user" -> USER
            else -> UNKNOWN
        }
    }
}

data class AdminUser(
    val id: String,
    val displayName: String,
    val email: String?,
    val phone: String?,
    val role: AdminRole,
)

data class Session(
    val accessToken: String,
    val refreshToken: String,
    val user: AdminUser,
)

data class ServiceFlag(
    val key: String,
    val label: String,
    val available: Boolean?,
)

enum class ModerationState(val raw: String, val label: String, val tone: String) {
    PENDING("pending", "بانتظار المراجعة", "AMBER"),
    APPROVED("approved", "منشور", "TEAL"),
    REJECTED("rejected", "مرفوض", "DANGER"),
    HIDDEN("hidden", "مخفي", "NEUTRAL");

    companion object {
        fun of(raw: String?): ModerationState = when (raw?.trim()?.lowercase()) {
            "pending", "pending_review", "in_review", "under_review", "queued" -> PENDING
            "approved", "published", "active", "visible", "live" -> APPROVED
            "rejected", "refused", "declined" -> REJECTED
            "hidden", "removed", "deleted", "blocked" -> HIDDEN
            else -> PENDING
        }
    }
}

data class PendingPlace(
    val id: String,
    val name: String,
    val categoryRaw: String?,
    val categoryLabel: String,
    val area: String?,
    val landmark: String?,
    val addressDetails: String?,
    val description: String?,
    val services: List<ServiceFlag>,
    val latitude: Double?,
    val longitude: Double?,
    val contactPhone: String?,
    val contactWebsite: String?,
    val suggestedBy: String?,
    val createdAt: String?,
    val moderation: ModerationState,
    val photoCount: Int,
    val extraNote: String?,
) {
    val locationLine: String?
        get() = listOfNotNull(area, landmark).distinct().joinToString(" · ").ifBlank { null }

    val coordinateText: String?
        get() = if (latitude != null && longitude != null) {
            String.format(java.util.Locale.US, "%.4f, %.4f", latitude, longitude)
        } else null

    val availableServices: List<ServiceFlag>
        get() = services.filter { it.available == true }
}

enum class ReportStatus(val raw: String, val label: String, val tone: String) {
    PENDING("pending", "بانتظار المعالجة", "AMBER"),
    RESOLVED("resolved", "تمت المعالجة", "TEAL"),
    DISMISSED("dismissed", "تم التجاهل", "NEUTRAL"),
    UNKNOWN("", "بلاغ", "NEUTRAL");

    companion object {
        fun of(raw: String?): ReportStatus = when (raw?.trim()?.lowercase()) {
            "pending", "open", "new", "in_review", "under_review" -> PENDING
            "resolved", "closed", "actioned", "handled" -> RESOLVED
            "dismissed", "rejected", "ignored" -> DISMISSED
            else -> UNKNOWN
        }
    }
}

data class ReportItem(
    val id: String,
    val status: ReportStatus,
    val targetType: String?,
    val targetId: String?,
    val targetLabel: String?,
    val targetSnippet: String?,
    val reasonType: String?,
    val reasonLabel: String,
    val details: String?,
    val reporterName: String?,
    val createdAt: String?,
    val resolutionNote: String?,
    val handledBy: String?,
) {
    val targetTypeLabel: String
        get() = reportTargetLabel(targetType)

    val targetLine: String?
        get() = listOfNotNull(targetTypeLabel.takeIf { it.isNotBlank() }, targetLabel?.takeIf { it.isNotBlank() })
            .joinToString(" · ").ifBlank { null }
}

data class AuditEntry(
    val id: String,
    val actionRaw: String?,
    val actionLabel: String,
    val targetType: String?,
    val targetId: String?,
    val actorName: String?,
    val actorRole: String?,
    val reason: String?,
    val createdAt: String?,
) {
    val targetLine: String?
        get() = listOfNotNull(
            targetType?.let { auditTargetLabel(it) },
            targetId?.take(8),
        ).joinToString(" · ").ifBlank { null }
}

data class Page<T>(
    val items: List<T>,
    val nextCursor: String?,
    val hasMore: Boolean,
)

open class AdminApiException(
    val code: String,
    override val message: String,
    val httpStatus: Int? = null,
) : Exception(message)

class AdminSessionExpiredException : AdminApiException(
    code = "SESSION_EXPIRED",
    message = "انتهت صلاحية الجلسة. سجّل الدخول من جديد.",
    httpStatus = 401,
)

// ---------------------------------------------------------------------------
// Defensive JSON readers. The server catalogue shows examples, not full schemas,
// so every field is optional and has a safe fallback.
// ---------------------------------------------------------------------------

fun JsonElement?.asStringOrNull(): String? {
    if (this == null || isJsonNull) return null
    return runCatching { if (isJsonPrimitive) asString else null }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
}

fun JsonObject.strOrNull(vararg keys: String): String? {
    for (key in keys) {
        val value = get(key)?.asStringOrNull()
        if (value != null) return value
    }
    return null
}

fun JsonObject.objOrNull(vararg keys: String): JsonObject? {
    for (key in keys) {
        val value = get(key)
        if (value != null && value.isJsonObject) return value.asJsonObject
    }
    return null
}

fun JsonObject.arrOrNull(vararg keys: String): JsonArray? {
    for (key in keys) {
        val value = get(key)
        if (value != null && value.isJsonArray) return value.asJsonArray
    }
    return null
}

fun JsonObject.boolOrNull(vararg keys: String): Boolean? {
    for (key in keys) {
        val value = get(key) ?: continue
        if (value.isJsonNull) continue
        if (value.isJsonPrimitive && value.asJsonPrimitive.isBoolean) return value.asBoolean
        if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
            when (value.asString.trim().lowercase()) {
                "true", "1", "yes" -> return true
                "false", "0", "no" -> return false
            }
        }
    }
    return null
}

fun JsonObject.doubleOrNull(vararg keys: String): Double? {
    for (key in keys) {
        val value = get(key) ?: continue
        if (value.isJsonPrimitive && value.asJsonPrimitive.isNumber) return value.asDouble
        if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
            value.asString.trim().toDoubleOrNull()?.let { return it }
        }
    }
    return null
}

fun JsonObject.idOrNull(vararg keys: String = arrayOf("id", "_id")): String? = strOrNull(*keys)

fun JsonObject.displayNameOrNull(vararg keys: String): String? {
    for (key in keys) {
        val value = get(key) ?: continue
        if (value.isJsonObject) {
            val nested = value.asJsonObject
            nested.strOrNull("displayName", "name", "fullName", "title", "username", "email")?.let { return it }
        } else {
            value.asStringOrNull()?.let { return it }
        }
    }
    return null
}

fun categoryLabel(raw: String?): String = when (raw?.trim()?.lowercase()) {
    "cafe", "café" -> "مقهى"
    "coworking" -> "مساحة عمل"
    "community_center" -> "مركز مجتمعي"
    "library" -> "مكتبة"
    "mosque" -> "مسجد"
    "school" -> "مدرسة"
    "university" -> "جامعة"
    "training_center" -> "مركز تدريب"
    "other" -> "أخرى"
    else -> raw?.trim()?.ifBlank { null } ?: "مكان"
}

fun reportTargetLabel(raw: String?): String = when (raw?.trim()?.lowercase()) {
    "place" -> "مكان"
    "review" -> "تقييم"
    "status_report", "status-report", "statusreport", "status" -> "تحديث حالة"
    "user" -> "مستخدم"
    else -> raw?.trim()?.ifBlank { null } ?: "محتوى"
}

fun reportReasonLabel(raw: String?): String = when (raw?.trim()?.lowercase()) {
    "inaccurate", "incorrect" -> "معلومات غير دقيقة"
    "closed", "permanently_closed" -> "المكان مغلق"
    "duplicate" -> "مكان مكرر"
    "spam" -> "محتوى مزعج"
    "offensive", "abuse", "harassment" -> "محتوى مسيء"
    "wrong_location", "location" -> "موقع خاطئ"
    "outdated" -> "معلومة قديمة"
    "other", null, "" -> "سبب آخر"
    else -> raw.trim()
}

fun auditActionLabel(raw: String?): String {
    val value = raw?.trim()?.lowercase() ?: return "قرار إشراف"
    return when {
        "approve" in value -> "اعتماد مكان"
        "reject" in value -> "رفض مكان"
        "restore" in value || "unhide" in value -> "استعادة محتوى"
        "hide" in value || "hidden" in value -> "إخفاء محتوى"
        "dismiss" in value -> "تجاهل بلاغ"
        "resolve" in value -> "معالجة بلاغ"
        "role" in value || "permission" in value -> "تعديل دور مستخدم"
        "login" in value -> "تسجيل دخول"
        else -> raw.trim()
    }
}

fun auditTargetLabel(raw: String?): String = when (raw?.trim()?.lowercase()) {
    "place" -> "مكان"
    "review" -> "تقييم"
    "status_report", "status-report", "statusreport", "status" -> "تحديث حالة"
    "report" -> "بلاغ"
    "user" -> "مستخدم"
    else -> raw?.trim()?.ifBlank { null } ?: "سجل"
}

private fun JsonObject.servicesOf(): List<ServiceFlag> {
    val labels = listOf(
        "internet" to "إنترنت",
        "electricity" to "كهرباء",
        "charging" to "شحن",
        "workspace" to "مساحة عمل",
    )
    val servicesObj = objOrNull("services")
    val servicesArr = arrOrNull("services")
    return labels.map { (key, label) ->
        val value: Boolean? = when {
            servicesObj != null -> servicesObj.boolOrNull(key)
            servicesArr != null -> servicesArr.any { it.asStringOrNull() == key }
            else -> null
        }
        ServiceFlag(key = key, label = label, available = value)
    }
}

fun parseAdminUser(json: JsonObject): AdminUser = AdminUser(
    id = json.idOrNull("id", "_id", "userId").orEmpty(),
    displayName = json.strOrNull("displayName", "name", "fullName", "username")
        ?: json.strOrNull("email", "phone")
        ?: "مشرف وِصال",
    email = json.strOrNull("email"),
    phone = json.strOrNull("phone"),
    role = AdminRole.of(json.strOrNull("role")),
)

fun parsePendingPlace(json: JsonObject): PendingPlace? {
    val id = json.idOrNull("id", "_id", "placeId") ?: return null
    val address = json.objOrNull("address")
    val location = json.objOrNull("location", "coordinates")
    val coords = location?.arrOrNull("coordinates")
    val latitude = location?.doubleOrNull("lat", "latitude")
        ?: coords?.takeIf { it.size() >= 2 }?.get(1)?.let { runCatching { it.asDouble }.getOrNull() }
    val longitude = location?.doubleOrNull("lng", "lon", "longitude")
        ?: coords?.takeIf { it.size() >= 2 }?.get(0)?.let { runCatching { it.asDouble }.getOrNull() }
    val contact = json.objOrNull("contact")
    val moderationRaw = json.strOrNull("moderationStatus", "status")
        ?: json.objOrNull("moderation")?.strOrNull("status")
    val photos = json.arrOrNull("photos", "images")
    return PendingPlace(
        id = id,
        name = json.strOrNull("name", "title") ?: "مكان بلا اسم",
        categoryRaw = json.strOrNull("category", "type"),
        categoryLabel = categoryLabel(json.strOrNull("category", "type")),
        area = address?.strOrNull("area", "city") ?: json.strOrNull("area"),
        landmark = address?.strOrNull("landmark", "street") ?: json.strOrNull("landmark"),
        addressDetails = address?.strOrNull("details", "description") ?: json.strOrNull("address"),
        description = json.strOrNull("description", "notes", "note", "summary"),
        services = json.servicesOf(),
        latitude = latitude,
        longitude = longitude,
        contactPhone = contact?.strOrNull("phone") ?: json.strOrNull("phone", "contactPhone"),
        contactWebsite = contact?.strOrNull("website") ?: json.strOrNull("website"),
        suggestedBy = json.displayNameOrNull("suggestedBy", "submittedBy", "createdBy", "user")
            ?: json.strOrNull("suggestedByName", "createdByName", "author"),
        createdAt = json.strOrNull("createdAt", "submittedAt", "updatedAt")
            ?: json.objOrNull("moderation")?.strOrNull("createdAt", "submittedAt"),
        moderation = ModerationState.of(moderationRaw ?: "pending"),
        photoCount = photos?.size() ?: 0,
        extraNote = json.strOrNull("moderationNote", "reviewNote"),
    )
}

fun parseReport(json: JsonObject): ReportItem? {
    val id = json.idOrNull("id", "_id", "reportId") ?: return null
    val target = json.objOrNull("target") ?: json.objOrNull("place") ?: json.objOrNull("review")
    val targetType = json.strOrNull("targetType", "targetModel")
        ?: target?.strOrNull("type", "kind")
        ?: when {
            json.get("review")?.isJsonObject == true -> "review"
            json.get("place")?.isJsonObject == true -> "place"
            else -> null
        }
    val targetId = json.idOrNull("targetId")
        ?: target?.idOrNull("id", "_id")
        ?: json.objOrNull("place")?.idOrNull("id", "_id")
        ?: json.objOrNull("review")?.idOrNull("id", "_id")
    val place = json.objOrNull("place")
    val review = json.objOrNull("review")
    val targetObj = place ?: review ?: target
    val targetLabel = targetObj?.strOrNull("name", "title", "placeName", "displayName")
        ?: json.strOrNull("targetName", "placeName")
    val targetSnippet = when {
        review != null -> review.strOrNull("comment", "text", "content")
        targetObj != null -> targetObj.strOrNull("comment", "text", "content", "description")
        else -> json.strOrNull("targetSnippet", "targetText")
    }
    val reporter = json.displayNameOrNull("reporter", "reportedBy", "user", "createdBy")
        ?: json.strOrNull("reporterName")
    return ReportItem(
        id = id,
        status = ReportStatus.of(json.strOrNull("status", "state")),
        targetType = targetType,
        targetId = targetId,
        targetLabel = targetLabel,
        targetSnippet = targetSnippet,
        reasonType = json.strOrNull("reasonType", "reason", "type"),
        reasonLabel = reportReasonLabel(json.strOrNull("reasonType", "reason", "type")),
        details = json.strOrNull("details", "description", "note", "message", "comment"),
        reporterName = reporter,
        createdAt = json.strOrNull("createdAt", "reportedAt", "timestamp", "updatedAt"),
        resolutionNote = json.strOrNull("resolutionNote", "moderationNote", "adminNote", "note"),
        handledBy = json.displayNameOrNull("resolvedBy", "handledBy", "moderator", "admin")
            ?: json.strOrNull("resolvedByName"),
    )
}

fun parseAuditEntry(json: JsonObject): AuditEntry? {
    val id = json.idOrNull("id", "_id", "logId")
        ?: listOf(
            json.strOrNull("timestamp", "createdAt").orEmpty(),
            json.strOrNull("action").orEmpty(),
            json.strOrNull("targetId").orEmpty(),
        ).joinToString("-")
    val actor = json.objOrNull("actor", "moderator", "admin", "user", "performedBy")
    val actionRaw = json.strOrNull("action", "type", "event", "decision", "actionType")
    return AuditEntry(
        id = id.ifBlank { "audit" },
        actionRaw = actionRaw,
        actionLabel = auditActionLabel(actionRaw),
        targetType = json.strOrNull("targetType", "targetModel")
            ?: json.objOrNull("target")?.strOrNull("type", "kind", "model"),
        targetId = json.idOrNull("targetId")
            ?: json.objOrNull("target")?.idOrNull("id", "_id"),
        actorName = actor?.displayNameOrNull("displayName", "name", "email", "username")
            ?: json.strOrNull("actorName", "moderatorName", "adminName")
            ?: json.displayNameOrNull("actor", "moderator", "admin", "performedBy"),
        actorRole = actor?.strOrNull("role") ?: json.strOrNull("actorRole"),
        reason = json.strOrNull("reason", "note", "resolutionNote", "details", "message"),
        createdAt = json.strOrNull("createdAt", "timestamp", "at", "time"),
    )
}
