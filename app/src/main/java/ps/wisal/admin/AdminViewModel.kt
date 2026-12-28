package ps.wisal.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ps.wisal.admin.core.AdminApi
import ps.wisal.admin.core.AdminApiException
import ps.wisal.admin.core.AdminSessionExpiredException
import ps.wisal.admin.core.ReportItem
import ps.wisal.admin.core.ReportStatus
import ps.wisal.admin.core.AuditEntry
import ps.wisal.admin.core.PendingPlace
import ps.wisal.admin.core.Session
import ps.wisal.admin.core.SessionStore

enum class AdminTab { REVIEW, MAP, REPORTS, AUDIT }

enum class ActionKind(val title: String) {
    APPROVE_PLACE("اعتماد المكان ونشره"),
    REJECT_PLACE("رفض المكان"),
    RESOLVE_REPORT("معالجة البلاغ"),
    DISMISS_REPORT("تجاهل البلاغ"),
}

data class ActionRequest(
    val kind: ActionKind,
    val targetId: String,
    val targetTitle: String,
    val targetType: String? = null,
) {
    val isPlace: Boolean get() = kind == ActionKind.APPROVE_PLACE || kind == ActionKind.REJECT_PLACE
    val isReject: Boolean get() = kind == ActionKind.REJECT_PLACE || kind == ActionKind.DISMISS_REPORT
    val targetTypeLabel: String?
        get() = when (targetType) {
            "place" -> "المكان"
            "review" -> "التقييم"
            "status_report", "status-report", "status" -> "تحديث الحالة"
            "user" -> "المستخدم"
            else -> "المحتوى"
        }
}

data class ListState<T>(
    val items: List<T> = emptyList(),
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
)

data class AdminUiState(
    val sessionChecked: Boolean = false,
    val session: Session? = null,
    val loginIdentifier: String = "",
    val loginPassword: String = "",
    val loginBusy: Boolean = false,
    val loginError: String? = null,
    val tab: AdminTab = AdminTab.REVIEW,
    val pending: ListState<PendingPlace> = ListState(),
    val selectedPlace: PendingPlace? = null,
    val nearbyPublished: List<PendingPlace> = emptyList(),
    val nearbyLoading: Boolean = false,
    val nearbyError: String? = null,
    val reportFilter: ReportStatus = ReportStatus.PENDING,
    val reportLists: Map<ReportStatus, ListState<ReportItem>> = emptyMap(),
    val selectedReport: ReportItem? = null,
    val auditFilter: String? = null,
    val audit: ListState<AuditEntry> = ListState(),
    val action: ActionRequest? = null,
    val actionNote: String = "",
    val actionHideTarget: Boolean = true,
    val actionBusy: Boolean = false,
    val actionError: String? = null,
    val message: String? = null,
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application)
    private val api = AdminApi(BuildConfig.WISAL_ADMIN_API_BASE_URL, sessionStore)
    private var loadJob: Job? = null

    var state: AdminUiState = AdminUiState()
        private set

    private val listeners = mutableListOf<(AdminUiState) -> Unit>()

    init {
        val restored = sessionStore.load()
        if (restored == null || !restored.user.role.canModerate) {
            sessionStore.clear()
            update { it.copy(sessionChecked = true) }
        } else {
            update { it.copy(sessionChecked = true, session = restored) }
            refreshReview()
            refreshReports(ReportStatus.PENDING)
        }
    }

    fun observe(listener: (AdminUiState) -> Unit) {
        listeners += listener
        listener(state)
    }

    fun removeObserver(listener: (AdminUiState) -> Unit) {
        listeners -= listener
    }

    private fun update(transform: (AdminUiState) -> AdminUiState) {
        state = transform(state)
        listeners.toList().forEach { it(state) }
    }

    fun consumeMessage() = update { it.copy(message = null) }

    // --- Login ---------------------------------------------------------------

    fun onIdentifierChange(value: String) = update { it.copy(loginIdentifier = value, loginError = null) }

    fun onPasswordChange(value: String) = update { it.copy(loginPassword = value, loginError = null) }

    fun login() {
        val s = state
        if (s.loginBusy) return
        val identifier = s.loginIdentifier.trim()
        val password = s.loginPassword
        val error = ps.wisal.admin.core.AdminRules.loginError(identifier, password)
        if (error != null) {
            update { it.copy(loginError = error) }
            return
        }
        update { it.copy(loginBusy = true, loginError = null) }
        viewModelScope.launch {
            try {
                val session = api.login(identifier, password)
                update {
                    it.copy(
                        session = session,
                        loginBusy = false,
                        loginPassword = "",
                        loginError = null,
                        tab = AdminTab.REVIEW,
                    )
                }
                refreshReview()
                refreshReports(ReportStatus.PENDING)
            } catch (e: AdminApiException) {
                update { it.copy(loginBusy = false, loginError = e.message) }
            } catch (e: Exception) {
                update { it.copy(loginBusy = false, loginError = "تعذّر إكمال الطلب. حاول من جديد.") }
            }
        }
    }

    fun logout() {
        val job = viewModelScope.launch { api.logout() }
        update {
            AdminUiState(
                sessionChecked = true,
                message = "تم تسجيل الخروج.",
            )
        }
        loadJob?.cancel()
    }

    private fun forceLogout(message: String) {
        sessionStore.clear()
        update {
            AdminUiState(
                sessionChecked = true,
                message = message,
            )
        }
    }

    private fun handleFailure(e: Exception, apply: (AdminUiState, String) -> AdminUiState) {
        if (e is AdminSessionExpiredException) {
            forceLogout(e.message)
            return
        }
        val text = (e as? AdminApiException)?.message ?: "تعذّر إكمال الطلب. حاول من جديد."
        update { apply(it, text) }
    }

    // --- Tabs ----------------------------------------------------------------

    fun selectTab(tab: AdminTab) {
        if (state.tab == tab) return
        update { it.copy(tab = tab) }
        when (tab) {
            AdminTab.REVIEW, AdminTab.MAP -> if (!state.pending.loaded && !state.pending.loading) refreshReview()
            AdminTab.REPORTS -> {
                val current = state.reportLists[state.reportFilter]
                if (current == null || (!current.loaded && !current.loading)) refreshReports(state.reportFilter)
            }
            AdminTab.AUDIT -> if (!state.audit.loaded && !state.audit.loading) refreshAudit()
        }
    }

    // --- Review queue --------------------------------------------------------

    fun refreshReview() {
        update { it.copy(pending = it.pending.copy(loading = it.pending.items.isEmpty(), refreshing = it.pending.items.isNotEmpty(), error = null)) }
        viewModelScope.launch {
            try {
                val page = api.pendingPlaces()
                update {
                    it.copy(
                        pending = ListState(
                            items = page.items,
                            loaded = true,
                            nextCursor = page.nextCursor,
                            hasMore = page.hasMore,
                        ),
                    )
                }
            } catch (e: Exception) {
                handleFailure(e) { s, msg ->
                    s.copy(pending = s.pending.copy(loading = false, refreshing = false, error = msg))
                }
            }
        }
    }

    fun loadMoreReview() {
        val current = state.pending
        if (current.loading || current.refreshing || current.loadingMore || !current.hasMore) return
        val cursor = current.nextCursor ?: return
        update { it.copy(pending = it.pending.copy(loadingMore = true, error = null)) }
        viewModelScope.launch {
            try {
                val page = api.pendingPlaces(cursor)
                update { s ->
                    val existing = s.pending.items
                    val merged = (existing + page.items).distinctBy { it.id }
                    s.copy(
                        pending = s.pending.copy(
                            items = merged,
                            loadingMore = false,
                            nextCursor = page.nextCursor,
                            hasMore = page.hasMore,
                        ),
                    )
                }
            } catch (e: Exception) {
                handleFailure(e) { s, msg -> s.copy(pending = s.pending.copy(loadingMore = false, error = msg)) }
            }
        }
    }

    fun selectPlace(place: PendingPlace) {
        update {
            it.copy(
                selectedPlace = place,
                nearbyPublished = emptyList(),
                nearbyLoading = false,
                nearbyError = null,
            )
        }
        loadNearbyPublished(place)
    }

    fun closePlace() {
        update {
            it.copy(
                selectedPlace = null,
                nearbyPublished = emptyList(),
                nearbyLoading = false,
                nearbyError = null,
            )
        }
    }

    fun retryNearby() {
        state.selectedPlace?.let { loadNearbyPublished(it) }
    }

    private fun loadNearbyPublished(place: PendingPlace) {
        val latitude = place.latitude
        val longitude = place.longitude
        if (latitude == null || longitude == null) {
            update { it.copy(nearbyPublished = emptyList(), nearbyLoading = false, nearbyError = null) }
            return
        }
        update { it.copy(nearbyPublished = emptyList(), nearbyLoading = true, nearbyError = null) }
        viewModelScope.launch {
            try {
                val places = api.nearbyPlaces(latitude, longitude)
                if (state.selectedPlace?.id != place.id) return@launch
                update { it.copy(nearbyPublished = places, nearbyLoading = false, nearbyError = null) }
            } catch (e: Exception) {
                if (e is AdminSessionExpiredException) {
                    forceLogout(e.message)
                    return@launch
                }
                if (state.selectedPlace?.id != place.id) return@launch
                update {
                    it.copy(
                        nearbyLoading = false,
                        nearbyError = "تعذّر جلب الأماكن المنشورة القريبة. تحقق من الاتصال وأعد المحاولة.",
                    )
                }
            }
        }
    }

    // --- Reports -------------------------------------------------------------

    fun setReportFilter(status: ReportStatus) {
        update { it.copy(reportFilter = status) }
        val current = state.reportLists[status]
        if (current == null || (!current.loaded && !current.loading)) refreshReports(status)
    }

    fun refreshReports(status: ReportStatus = state.reportFilter) {
        val existing = state.reportLists[status]
        val loaded = existing?.loaded == true && existing.items.isNotEmpty()
        update {
            it.copy(
                reportLists = it.reportLists + (status to (existing ?: ListState()).copy(
                    loading = !loaded,
                    refreshing = loaded,
                    error = null,
                )),
            )
        }
        viewModelScope.launch {
            try {
                val items = api.reports(status)
                update { s ->
                    s.copy(
                        reportLists = s.reportLists + (status to ListState(
                            items = items,
                            loaded = true,
                        )),
                    )
                }
            } catch (e: Exception) {
                handleFailure(e) { s, msg ->
                    val base = s.reportLists[status] ?: ListState()
                    s.copy(reportLists = s.reportLists + (status to base.copy(loading = false, refreshing = false, error = msg)))
                }
            }
        }
    }

    fun selectReport(report: ReportItem) = update { it.copy(selectedReport = report) }

    fun closeReport() = update { it.copy(selectedReport = null) }

    // --- Audit ---------------------------------------------------------------

    fun setAuditFilter(targetType: String?) {
        if (state.auditFilter == targetType) return
        update { it.copy(auditFilter = targetType) }
        refreshAudit()
    }

    fun refreshAudit() {
        val target = state.auditFilter
        val loaded = state.audit.loaded && state.audit.items.isNotEmpty()
        update { it.copy(audit = it.audit.copy(loading = !loaded, refreshing = loaded, error = null)) }
        viewModelScope.launch {
            try {
                val items = api.auditLogs(target)
                update { it.copy(audit = ListState(items = items, loaded = true)) }
            } catch (e: Exception) {
                handleFailure(e) { s, msg -> s.copy(audit = s.audit.copy(loading = false, refreshing = false, error = msg)) }
            }
        }
    }

    // --- Actions -------------------------------------------------------------

    fun openAction(kind: ActionKind, place: PendingPlace? = null, report: ReportItem? = null) {
        val request = when {
            place != null -> ActionRequest(kind, place.id, place.name)
            report != null -> ActionRequest(kind, report.id, report.reasonLabel, report.targetType)
            else -> return
        }
        update {
            it.copy(
                action = request,
                actionNote = "",
                actionHideTarget = kind == ActionKind.RESOLVE_REPORT,
                actionError = null,
                actionBusy = false,
            )
        }
    }

    fun closeAction() {
        if (state.actionBusy) return
        update { it.copy(action = null, actionNote = "", actionError = null) }
    }

    fun updateActionNote(value: String) = update { it.copy(actionNote = value, actionError = null) }

    fun updateActionHideTarget(value: Boolean) = update { it.copy(actionHideTarget = value) }

    fun submitAction() {
        val s = state
        val action = s.action ?: return
        if (s.actionBusy) return
        val note = s.actionNote.trim()
        if (action.kind == ActionKind.REJECT_PLACE) {
            val reasonError = ps.wisal.admin.core.AdminRules.rejectReasonError(note)
            if (reasonError != null) {
                update { it.copy(actionError = reasonError) }
                return
            }
        }
        update { it.copy(actionBusy = true, actionError = null) }
        viewModelScope.launch {
            try {
                when (action.kind) {
                    ActionKind.APPROVE_PLACE -> api.approvePlace(action.targetId, note.takeIf { it.isNotBlank() })
                    ActionKind.REJECT_PLACE -> api.rejectPlace(action.targetId, note)
                    ActionKind.RESOLVE_REPORT -> api.resolveReport(action.targetId, ReportStatus.RESOLVED, note.takeIf { it.isNotBlank() }, s.actionHideTarget)
                    ActionKind.DISMISS_REPORT -> api.resolveReport(action.targetId, ReportStatus.DISMISSED, note.takeIf { it.isNotBlank() }, s.actionHideTarget)
                }
                val successMessage = when (action.kind) {
                    ActionKind.APPROVE_PLACE -> "تم اعتماد المكان ونشره."
                    ActionKind.REJECT_PLACE -> "تم رفض المكان وتسجيل السبب."
                    ActionKind.RESOLVE_REPORT -> "تمت معالجة البلاغ."
                    ActionKind.DISMISS_REPORT -> "تم تجاهل البلاغ."
                }
                update { st ->
                    val newPending = if (action.isPlace) {
                        st.pending.copy(items = st.pending.items.filterNot { it.id == action.targetId })
                    } else st.pending
                    val newReports = if (!action.isPlace) {
                        st.reportLists.mapValues { (filter, list) ->
                            if (filter == st.reportFilter) list.copy(items = list.items.filterNot { it.id == action.targetId }) else list
                        }
                    } else st.reportLists
                    st.copy(
                        action = null,
                        actionNote = "",
                        actionBusy = false,
                        selectedPlace = if (action.isPlace) null else st.selectedPlace,
                        nearbyPublished = if (action.isPlace) emptyList() else st.nearbyPublished,
                        nearbyLoading = if (action.isPlace) false else st.nearbyLoading,
                        nearbyError = if (action.isPlace) null else st.nearbyError,
                        selectedReport = if (!action.isPlace) null else st.selectedReport,
                        pending = newPending,
                        reportLists = newReports,
                        message = successMessage,
                    )
                }
                if (action.isPlace) {
                    refreshReview()
                    if (state.audit.loaded) refreshAudit()
                } else {
                    refreshReports(state.reportFilter)
                    if (state.audit.loaded) refreshAudit()
                }
            } catch (e: Exception) {
                if (e is AdminSessionExpiredException) {
                    forceLogout(e.message)
                } else {
                    val text = (e as? AdminApiException)?.message ?: "تعذّر إكمال الطلب. حاول من جديد."
                    update { it.copy(actionBusy = false, actionError = text) }
                }
            }
        }
    }
}
