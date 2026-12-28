package ps.wisal.admin

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.admin.core.AdminRequests
import ps.wisal.admin.core.AdminRole
import ps.wisal.admin.core.AdminRules
import ps.wisal.admin.core.ModerationState
import ps.wisal.admin.core.ReportStatus
import ps.wisal.admin.core.TimeText
import ps.wisal.admin.core.auditActionLabel
import ps.wisal.admin.core.categoryLabel
import ps.wisal.admin.core.parseAdminUser
import ps.wisal.admin.core.parseAuditEntry
import ps.wisal.admin.core.parsePendingPlace
import ps.wisal.admin.core.parseReport
import ps.wisal.admin.core.reportReasonLabel
import ps.wisal.admin.core.reportTargetLabel

class AdminMappingTest {
    private fun obj(raw: String) = JsonParser.parseString(raw).asJsonObject

    @Test
    fun roleWordsAndGate() {
        assertEquals(AdminRole.ADMIN, AdminRole.of("admin"))
        assertEquals(AdminRole.MODERATOR, AdminRole.of("MODERATOR"))
        assertEquals(AdminRole.MODERATOR, AdminRole.of("mod"))
        assertEquals(AdminRole.USER, AdminRole.of("user"))
        assertEquals(AdminRole.UNKNOWN, AdminRole.of(null))
        assertTrue(AdminRole.of("admin").canModerate)
        assertTrue(AdminRole.of("moderator").canModerate)
        assertFalse(AdminRole.of("user").canModerate)
        assertFalse(AdminRules.roleCanModerate(null))
    }

    @Test
    fun loginValidationRules() {
        assertNotNull(AdminRules.loginError("", ""))
        assertNotNull(AdminRules.loginError("", "secret"))
        assertNotNull(AdminRules.loginError("admin@example.com", ""))
        assertNull(AdminRules.loginError(" admin@example.com ", "secret"))
    }

    @Test
    fun rejectNeedsReason() {
        assertNotNull(AdminRules.rejectReasonError("   "))
        assertNull(AdminRules.rejectReasonError("مكرر مع مكان معتمد قريب"))
    }

    @Test
    fun requestBodiesMatchCatalogue() {
        val login = AdminRequests.login(" mod@example.com ", "pw")
        assertEquals("mod@example.com", login.get("identifier").asString)
        assertEquals("pw", login.get("password").asString)
        assertEquals("Android - Wisal Admin", login.get("deviceInfo").asString)

        val approve = AdminRequests.approvePlace("  ")
        assertFalse(approve.has("reason"))
        val approveWithNote = AdminRequests.approvePlace(" تم التحقق ")
        assertEquals("تم التحقق", approveWithNote.get("reason").asString)

        val reject = AdminRequests.rejectPlace(" مكرر ")
        assertEquals("مكرر", reject.get("reason").asString)

        val resolve = AdminRequests.resolveReport(ReportStatus.RESOLVED, " تم ", true)
        assertEquals("resolved", resolve.get("status").asString)
        assertEquals(true, resolve.get("hideTarget").asBoolean)
        assertEquals("تم", resolve.get("resolutionNote").asString)

        val dismiss = AdminRequests.resolveReport(ReportStatus.DISMISSED, null, false)
        assertEquals("dismissed", dismiss.get("status").asString)
        assertEquals(false, dismiss.get("hideTarget").asBoolean)
        assertFalse(dismiss.has("resolutionNote"))
    }

    @Test
    fun pendingPlaceParsesCatalogueShape() {
        val place = parsePendingPlace(
            obj(
                """
                {
                  "id": "675b10aa1122334455667788",
                  "name": "مكتبة النور المجتمعية",
                  "category": "library",
                  "description": "مكان هادئ للدراسة",
                  "location": {"type": "Point", "coordinates": [34.4512, 31.5125]},
                  "address": {"area": "الرمال", "landmark": "شارع عمر المختار", "details": "بجانب مركز الخدمة"},
                  "services": {"internet": true, "electricity": true, "charging": false, "workspace": true},
                  "contact": {"phone": "+970599001122", "website": null},
                  "suggestedBy": {"displayName": "سارة"},
                  "createdAt": "2026-12-25T01:00:00.000Z",
                  "moderationStatus": "pending",
                  "photos": [{"id": "p1"}, {"id": "p2"}]
                }
                """.trimIndent(),
            ),
        )
        assertNotNull(place)
        place!!
        assertEquals("مكتبة النور المجتمعية", place.name)
        assertEquals("مكتبة", place.categoryLabel)
        assertEquals("الرمال", place.area)
        assertEquals("شارع عمر المختار", place.landmark)
        assertEquals("الرمال · شارع عمر المختار", place.locationLine)
        assertEquals(34.4512, place.longitude!!, 0.00001)
        assertEquals(31.5125, place.latitude!!, 0.00001)
        assertEquals("\u206631.5125، 34.4512\u2069", place.coordinateText)
        assertEquals(3, place.availableServices.size)
        assertFalse(place.services.first { it.key == "charging" }.available!!)
        assertEquals("سارة", place.suggestedBy)
        assertEquals(2, place.photoCount)
        assertEquals("+970599001122", place.contactPhone)
        assertEquals(ModerationState.PENDING, place.moderation)
    }

    @Test
    fun pendingPlaceMissingFieldsStaySafe() {
        val place = parsePendingPlace(obj("""{"_id":"abc","name":"مكان","services":["internet","workspace"]}"""))
        assertNotNull(place)
        place!!
        assertEquals("abc", place.id)
        assertNull(place.area)
        assertNull(place.description)
        assertNull(place.coordinateText)
        assertEquals(2, place.availableServices.size)
        assertEquals(ModerationState.PENDING, place.moderation)
        assertNull(parsePendingPlace(obj("""{"name":"بلا معرف"}""")))
    }

    @Test
    fun statusSynonymsAndUnknowns() {
        assertEquals(ModerationState.PENDING, ModerationState.of("pending_review"))
        assertEquals(ModerationState.PENDING, ModerationState.of("queued"))
        assertEquals(ModerationState.APPROVED, ModerationState.of("published"))
        assertEquals(ModerationState.REJECTED, ModerationState.of("rejected"))
        assertEquals(ModerationState.HIDDEN, ModerationState.of("hidden"))
        assertEquals(ReportStatus.PENDING, ReportStatus.of("open"))
        assertEquals(ReportStatus.RESOLVED, ReportStatus.of("closed"))
        assertEquals(ReportStatus.DISMISSED, ReportStatus.of("ignored"))
        assertEquals(ReportStatus.UNKNOWN, ReportStatus.of("weird"))
    }

    @Test
    fun reportParsesNestedReviewAndFallbacks() {
        val report = parseReport(
            obj(
                """
                {
                  "_id": "r1",
                  "status": "pending",
                  "targetType": "review",
                  "targetId": "rev9",
                  "review": {"id": "rev9", "comment": "تعليق مسيء", "placeName": "مقهى الرمال"},
                  "reasonType": "offensive",
                  "details": "يحتوي إساءة",
                  "reporter": {"displayName": "أحمد"},
                  "createdAt": "2026-12-25T00:00:00.000Z"
                }
                """.trimIndent(),
            ),
        )
        assertNotNull(report)
        report!!
        assertEquals("r1", report.id)
        assertEquals(ReportStatus.PENDING, report.status)
        assertEquals("review", report.targetType)
        assertEquals("تقييم", report.targetTypeLabel)
        assertEquals("تقييم · مقهى الرمال", report.targetLine)
        assertEquals("محتوى مسيء", report.reasonLabel)
        assertEquals("تعليق مسيء", report.targetSnippet)
        assertEquals("أحمد", report.reporterName)
        assertEquals("r1", report.id)
        assertNull(parseReport(obj("""{"status":"pending"}""")))
    }

    @Test
    fun labelsCoverCatalogueValues() {
        assertEquals("مكان", reportTargetLabel("place"))
        assertEquals("تحديث حالة", reportTargetLabel("status_report"))
        assertEquals("معلومات غير دقيقة", reportReasonLabel("inaccurate"))
        assertEquals("سبب آخر", reportReasonLabel(null))
        assertEquals("مساحة عمل", categoryLabel("coworking"))
        assertEquals("اعتماد مكان", auditActionLabel("place_approved"))
        assertEquals("رفض مكان", auditActionLabel("place_rejected"))
        assertEquals("إخفاء محتوى", auditActionLabel("review_hidden"))
        assertEquals("معالجة بلاغ", auditActionLabel("report_resolved"))
        assertEquals("تجاهل بلاغ", auditActionLabel("report_dismissed"))
    }

    @Test
    fun auditEntryReadsCommonShapes() {
        val entry = parseAuditEntry(
            obj(
                """
                {
                  "_id": "log1",
                  "action": "place_rejected",
                  "targetType": "place",
                  "targetId": "675b10aa11",
                  "moderator": {"displayName": "منى", "role": "moderator"},
                  "reason": "مكرر",
                  "createdAt": "2026-12-25T01:00:00.000Z"
                }
                """.trimIndent(),
            ),
        )
        assertNotNull(entry)
        entry!!
        assertEquals("log1", entry.id)
        assertEquals("رفض مكان", entry.actionLabel)
        assertEquals("مكان · 675b10aa", entry.targetLine)
        assertEquals("منى", entry.actorName)
        assertEquals("moderator", entry.actorRole)
        assertEquals("مكرر", entry.reason)
    }

    @Test
    fun relativeArabicTime() {
        val now = 1_800_000_000_000L
        assertEquals("الآن", TimeText.relative((now - 20_000).toString(), now))
        assertEquals("قبل دقيقة", TimeText.relative((now - 60_000).toString(), now))
        assertEquals("قبل 5 دقائق", TimeText.relative((now - 5 * 60_000).toString(), now))
        assertEquals("قبل ساعة", TimeText.relative((now - 60 * 60_000).toString(), now))
        assertEquals("قبل ساعتين", TimeText.relative((now - 2 * 60 * 60_000).toString(), now))
        assertEquals("قبل 3 أيام", TimeText.relative((now - 3 * 24 * 60 * 60_000L).toString(), now))
        assertNull(TimeText.relative(null, now))
        assertNotNull(TimeText.parseMillis("2026-12-25T01:00:00.000Z"))
    }

    @Test
    fun adminUserParsing() {
        val user = parseAdminUser(
            obj("""{"id":"u1","displayName":"هشام","email":"admin@example.com","role":"admin"}"""),
        )
        assertEquals("u1", user.id)
        assertEquals("هشام", user.displayName)
        assertEquals(AdminRole.ADMIN, user.role)
        val fallback = parseAdminUser(obj("""{"role":"user"}"""))
        assertEquals("مشرف وِصال", fallback.displayName)
        assertFalse(fallback.role.canModerate)
    }
}
