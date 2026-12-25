package ps.wisal.admin.core

import com.google.gson.JsonObject

/** Pure validation rules shared by the ViewModel and unit tests. */
object AdminRules {
    fun loginError(identifier: String, password: String): String? = when {
        identifier.isBlank() && password.isBlank() -> "أدخل البريد أو الهاتف وكلمة المرور."
        identifier.isBlank() -> "أدخل البريد الإلكتروني أو رقم الهاتف."
        password.isBlank() -> "أدخل كلمة المرور."
        else -> null
    }

    fun rejectReasonError(note: String): String? =
        if (note.isBlank()) "سبب الرفض مطلوب. اكتب سبباً قصيراً للمقترح." else null

    fun roleCanModerate(roleRaw: String?): Boolean = AdminRole.of(roleRaw).canModerate
}

/** JSON bodies exactly as the admin operations in the OpenAPI catalogue describe them. */
object AdminRequests {
    fun login(identifier: String, password: String): JsonObject = JsonObject().apply {
        addProperty("identifier", identifier.trim())
        addProperty("password", password)
        addProperty("deviceInfo", "Android - Wisal Admin")
    }

    fun approvePlace(reason: String?): JsonObject = JsonObject().apply {
        if (!reason.isNullOrBlank()) addProperty("reason", reason.trim())
    }

    fun rejectPlace(reason: String): JsonObject = JsonObject().apply {
        addProperty("reason", reason.trim())
    }

    fun resolveReport(status: ReportStatus, note: String?, hideTarget: Boolean): JsonObject = JsonObject().apply {
        addProperty("status", status.raw)
        addProperty("hideTarget", hideTarget)
        if (!note.isNullOrBlank()) addProperty("resolutionNote", note.trim())
    }
}
