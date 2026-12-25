package ps.wisal.admin.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Arabic relative time for queue rows. Falls back to a short date when old. */
object TimeText {
    private val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
    )

    fun parseMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(iso)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return iso.toLongOrNull()
    }

    fun relative(iso: String?, nowMillis: Long = System.currentTimeMillis()): String? {
        val millis = parseMillis(iso) ?: return null
        val diff = (nowMillis - millis).coerceAtLeast(0L)
        val minutes = diff / 60_000
        val hours = minutes / 60
        val days = hours / 24
        return when {
            minutes < 1 -> "الآن"
            minutes == 1L -> "قبل دقيقة"
            minutes == 2L -> "قبل دقيقتين"
            minutes < 60 -> "قبل $minutes دقائق"
            hours == 1L -> "قبل ساعة"
            hours == 2L -> "قبل ساعتين"
            hours < 24 -> "قبل $hours ساعات"
            days == 1L -> "أمس"
            days == 2L -> "قبل يومين"
            days < 7 -> "قبل $days أيام"
            else -> SimpleDateFormat("d MMM yyyy", Locale("ar")).format(Date(millis))
        }
    }
}
