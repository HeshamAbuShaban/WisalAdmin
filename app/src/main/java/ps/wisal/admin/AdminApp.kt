package ps.wisal.admin

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import java.net.URI
import ps.wisal.admin.ui.components.AccountSheetContent
import ps.wisal.admin.ui.components.AdminBottomBar
import ps.wisal.admin.core.GeoRules
import ps.wisal.admin.ui.screens.AuditScreen
import ps.wisal.admin.ui.screens.LoginScreen
import ps.wisal.admin.ui.screens.MapScreen
import ps.wisal.admin.ui.screens.PlaceDetailScreen
import ps.wisal.admin.ui.screens.ReportDetailScreen
import ps.wisal.admin.ui.screens.ReportsScreen
import ps.wisal.admin.ui.screens.ReviewScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminApp(vm: AdminViewModel) {
    var state by remember { mutableStateOf(vm.state) }
    DisposableEffect(vm) {
        val listener: (AdminUiState) -> Unit = { state = it }
        vm.observe(listener)
        onDispose { vm.removeObserver(listener) }
    }
    val dark = isSystemInDarkTheme()
    SystemBars(dark = dark)
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeMessage()
        }
    }
    var accountOpen by remember { mutableStateOf(false) }
    val apiHost = remember { hostLabel() }
    val session = state.session

    BackHandler(
        enabled = state.session != null && state.action == null &&
            (state.selectedPlace != null || state.selectedReport != null),
    ) {
        if (state.selectedPlace != null) vm.closePlace() else vm.closeReport()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when {
            !state.sessionChecked -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            session == null -> LoginScreen(
                identifier = state.loginIdentifier,
                password = state.loginPassword,
                busy = state.loginBusy,
                error = state.loginError,
                message = state.message,
                apiHost = apiHost,
                onIdentifierChange = vm::onIdentifierChange,
                onPasswordChange = vm::onPasswordChange,
                onLogin = vm::login,
            )

            state.selectedPlace != null -> {
                val place = state.selectedPlace!!
                PlaceDetailScreen(
                    place = place,
                    nearbyPending = GeoRules.pendingNear(place, state.pending.items),
                    nearbyPublished = GeoRules.publishedNear(place, state.nearbyPublished),
                    nearbyLoading = state.nearbyLoading,
                    nearbyError = state.nearbyError,
                    onRetryNearby = vm::retryNearby,
                    onOpenPlace = vm::selectPlace,
                    onBack = vm::closePlace,
                    onApprove = { vm.openAction(ActionKind.APPROVE_PLACE, place = state.selectedPlace) },
                    onReject = { vm.openAction(ActionKind.REJECT_PLACE, place = state.selectedPlace) },
                )
            }

            state.selectedReport != null -> ReportDetailScreen(
                report = state.selectedReport!!,
                onBack = vm::closeReport,
                onResolve = { vm.openAction(ActionKind.RESOLVE_REPORT, report = state.selectedReport) },
                onDismiss = { vm.openAction(ActionKind.DISMISS_REPORT, report = state.selectedReport) },
            )

            else -> Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (state.tab) {
                        AdminTab.REVIEW -> ReviewScreen(
                            user = session.user,
                            items = state.pending.items,
                            loading = state.pending.loading,
                            refreshing = state.pending.refreshing || state.pending.loadingMore,
                            loadingMore = state.pending.loadingMore,
                            error = state.pending.error,
                            hasMore = state.pending.hasMore,
                            onRefresh = vm::refreshReview,
                            onLoadMore = vm::loadMoreReview,
                            onOpenPlace = vm::selectPlace,
                            onAccount = { accountOpen = true },
                        )
                        AdminTab.MAP -> MapScreen(
                            user = session.user,
                            items = state.pending.items,
                            loading = state.pending.loading,
                            refreshing = state.pending.refreshing || state.pending.loadingMore,
                            error = state.pending.error,
                            onRefresh = vm::refreshReview,
                            onOpenPlace = vm::selectPlace,
                            onAccount = { accountOpen = true },
                        )
                        AdminTab.REPORTS -> ReportsScreen(
                            user = session.user,
                            filter = state.reportFilter,
                            current = state.reportLists[state.reportFilter] ?: ListState(),
                            onFilter = vm::setReportFilter,
                            onRefresh = { vm.refreshReports(state.reportFilter) },
                            onOpenReport = vm::selectReport,
                            onAccount = { accountOpen = true },
                        )
                        AdminTab.AUDIT -> AuditScreen(
                            user = session.user,
                            filter = state.auditFilter,
                            current = state.audit,
                            onFilter = vm::setAuditFilter,
                            onRefresh = vm::refreshAudit,
                            onAccount = { accountOpen = true },
                        )
                    }
                }
                AdminBottomBar(selected = state.tab, onSelect = vm::selectTab)
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = if (session != null && state.selectedPlace == null && state.selectedReport == null) 84.dp else 16.dp,
                )
                .padding(horizontal = 16.dp),
        )
    }

    state.action?.let { action ->
        AdminActionSheetHost(
            action = action,
            note = state.actionNote,
            hideTarget = state.actionHideTarget,
            busy = state.actionBusy,
            error = state.actionError,
            onNoteChange = vm::updateActionNote,
            onHideTargetChange = vm::updateActionHideTarget,
            onDismiss = vm::closeAction,
            onSubmit = vm::submitAction,
        )
    }

    if (accountOpen && session != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { accountOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Text(
                text = "الحساب",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 16.dp),
            )
            AccountSheetContent(
                user = session.user,
                apiHost = apiHost,
                onLogout = {
                    accountOpen = false
                    vm.logout()
                },
            )
        }
    }
}

@Composable
private fun AdminActionSheetHost(
    action: ActionRequest,
    note: String,
    hideTarget: Boolean,
    busy: Boolean,
    error: String?,
    onNoteChange: (String) -> Unit,
    onHideTargetChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    ps.wisal.admin.ui.screens.AdminActionSheet(
        action = action,
        note = note,
        hideTarget = hideTarget,
        busy = busy,
        error = error,
        onNoteChange = onNoteChange,
        onHideTargetChange = onHideTargetChange,
        onDismiss = onDismiss,
        onSubmit = onSubmit,
    )
}

private fun hostLabel(): String {
    val raw = BuildConfig.WISAL_ADMIN_API_BASE_URL
    return runCatching { URI(raw).host }.getOrNull() ?: raw
}

@Composable
private fun SystemBars(dark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
