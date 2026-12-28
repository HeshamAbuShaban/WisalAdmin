# ملخص واجهة الإشراف المستخدمة

المصدر: كتالوج OpenAPI الخاص بوِصال (`https://wisal.midad.xyz` — 39 مساراً). التطبيق يستخدم هذه النقاط فقط:

## المصادقة

- `POST /api/v1/auth/login`
  - الطلب: `{"identifier": "<email|phone>", "password": "...", "deviceInfo": "Android - Wisal Admin"}`
  - الاستجابة: `data.user {id, displayName, role, ...}` و`data.tokens {accessToken, refreshToken}`
  - يُسمح فقط بـ `role` = `admin` أو `moderator` (أو مرادفاتها)؛ غير ذلك يُرفض محلياً برسالة عربية.
- `POST /api/v1/auth/refresh` — `{"refreshToken": "..."}`
- `POST /api/v1/auth/logout` — `{"refreshToken": "...", "allDevices": false}`

## الأماكن

- `GET /api/v1/admin/places/pending?limit=30&cursor=<opaque>`
  - الاستجابة: `data.items[]` و`data.pagination {nextCursor, hasMore}`
  - شكل المكان: `id, name, category, description, location {type:"Point", coordinates:[lng,lat]}, address {area, landmark, details}, services {internet, electricity, charging, workspace}, contact {phone, website}, suggestedBy {displayName}, photos[], createdAt, moderationStatus`
- `POST /api/v1/admin/places/{id}/approve` — `{reason?}` (لا يمكن اعتماد مكان اقترحه المشرف نفسه: 403)
- `POST /api/v1/admin/places/{id}/reject` — `{reason}` إلزامي
- `GET /api/v1/places?latitude=<lat>&longitude=<lng>&radiusMeters=150&limit=10`
  - بحث المستخدم العام، يُستخدم للقراءة فقط في تفاصيل المكان المعلّق للتحذير إن كان قريباً (≤150 م) من مكان منشور.
  - الاستجابة: `data.items[]` بشكل قريب من شكل المكان أعلاه؛ التحليل عبر `parsePendingPlace` الدفاعي.

## البلاغات

- `GET /api/v1/admin/reports?status=pending|resolved|dismissed`
  - الاستجابة: `data.items[]` بأشكال متغيرة (الحقول المستهدفة قد تكون مسطّحة أو داخل `place`/`review`/`statusReport`)؛ التحليل يقرأ الحقلين معاً.
  - الحقول المدعومة: `id/_id, status, targetType, targetId, reasonType, details, reporter, createdAt, resolutionNote, handledBy`.
- `PATCH /api/v1/admin/reports/{id}`
  - الطلب: `{"status": "resolved"|"dismissed", "resolutionNote"?: "...", "hideTarget": true|false}`
  - `hideTarget` يظهر فقط في واجهة البلاغ، ومفعّل افتراضياً عند «معالجة البلاغ» فقط.

## سجل القرارات

- `GET /api/v1/admin/audit-logs?targetType=place|review|status_report`
  - الاستجابة: `data.items[]` بحقول تقريبية: `id/_id, action, targetType, targetId, moderator {displayName, role}, reason, createdAt`.
  - الخريطة العربية للإجراءات في `Models.kt` (`auditActionLabel`) تغطي: approve, reject, hide/hidden, restore/unhide, resolve, dismiss, role/permission, login.

## أخطاء

- مغلّف الاستجابة: `{success, data}` أو `{success:false, error:{code, message}}`.
- 401 مع طلب مُصادق: تُجرَّب إعادة التجديد مرة واحدة؛ إن فشلت تُمسح الجلسة ويُعاد المستخدم للدخول.
- 400/403/404/409/422/429/5xx: رسائل عربية مبسّطة عبر `fallbackError` و`arabicError`.

## ملاحظات

- لا يستخدم التطبيق أي `service key` أو بيانات اعتماد ثابتة.
- النقاط التالية من الكتالوج غير مستخدمة في هذه النسخة: `PATCH admin/places/{id}/visibility`، `PATCH admin/reviews/{id}/moderate`، `PATCH admin/status-reports/{id}/moderate`، `PATCH admin/users/{id}/role`، وبقية مسارات المستخدم العامة.
- الخريطة تستخدم خرائط OpenFreeMap عبر MapLibre (بلا مفتاح)؛ لا علاقة لها بواجهة البرمجة.
