@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.AuthRequiredException
import com.kaiqiu.app.data.EventSummary
import com.kaiqiu.app.data.Followee
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.SessionStore
import com.kaiqiu.app.data.toUserMessage
import com.kaiqiu.app.ui.LocalKaiqiuSnackbarHostState
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.InitialAvatar
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.components.KaiqiuTopBar
import com.kaiqiu.app.ui.components.LoadingState
import com.kaiqiu.app.ui.components.Pill
import com.kaiqiu.app.ui.formatEventDate
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FollowingUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val authRequired: Boolean = false,
    val rows: List<Followee> = emptyList(),
    val expandedUid: String? = null,
    val expandedMatches: List<EventSummary> = emptyList(),
    val expandedLoading: Boolean = false,
    val expandedError: String? = null,
    val pendingUnfollow: Followee? = null,
    val actionBusyUid: String? = null,
    val message: String? = null,
    val messageId: Long = 0,
)

class FollowingViewModel(
    private val repository: KaiqiuRepository,
    private val session: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FollowingUiState())
    val uiState: StateFlow<FollowingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            session.token.collectLatest { token ->
                if (token.isBlank()) {
                    _uiState.value = FollowingUiState(loading = false, authRequired = true)
                } else {
                    load(showLoading = _uiState.value.rows.isEmpty())
                }
            }
        }
    }

    private suspend fun load(showLoading: Boolean) {
        if (showLoading) _uiState.update { it.copy(loading = true, error = null) }
        _uiState.update { it.copy(refreshing = true, error = null) }
        try {
            val rows = repository.getFollowing()
            _uiState.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    error = null,
                    authRequired = false,
                    rows = rows,
                    expandedUid = null,
                    expandedMatches = emptyList(),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthRequiredException) {
            _uiState.update { it.copy(loading = false, refreshing = false, authRequired = true, rows = emptyList()) }
        } catch (e: Exception) {
            _uiState.update { it.copy(loading = false, refreshing = false, error = e.toUserMessage()) }
        }
    }

    fun retry() {
        viewModelScope.launch { load(showLoading = true) }
    }

    fun refresh() {
        if (_uiState.value.refreshing || session.token.value.isBlank()) return
        viewModelScope.launch { load(showLoading = false) }
    }

    fun toggleExpanded(row: Followee) {
        if (_uiState.value.expandedUid == row.uid) {
            _uiState.update {
                it.copy(expandedUid = null, expandedMatches = emptyList(), expandedError = null, expandedLoading = false)
            }
            return
        }
        _uiState.update {
            it.copy(
                expandedUid = row.uid,
                expandedMatches = emptyList(),
                expandedError = null,
                expandedLoading = true,
            )
        }
        viewModelScope.launch {
            try {
                val matches = repository.getFolloweeEnrolledMatches(row.uid)
                if (_uiState.value.expandedUid == row.uid) {
                    _uiState.update {
                        it.copy(expandedLoading = false, expandedMatches = matches, expandedError = null)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRequiredException) {
                session.signOut()
            } catch (e: Exception) {
                if (_uiState.value.expandedUid == row.uid) {
                    _uiState.update { it.copy(expandedLoading = false, expandedError = e.toUserMessage()) }
                }
            }
        }
    }

    fun retryExpanded(row: Followee) {
        val uid = row.uid
        if (_uiState.value.expandedUid != uid || _uiState.value.expandedLoading) return
        _uiState.update { it.copy(expandedLoading = true, expandedError = null) }
        viewModelScope.launch {
            try {
                val matches = repository.getFolloweeEnrolledMatches(uid)
                if (_uiState.value.expandedUid == uid) {
                    _uiState.update { it.copy(expandedLoading = false, expandedMatches = matches, expandedError = null) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRequiredException) {
                session.signOut()
            } catch (e: Exception) {
                if (_uiState.value.expandedUid == uid) {
                    _uiState.update { it.copy(expandedLoading = false, expandedError = e.toUserMessage()) }
                }
            }
        }
    }

    fun requestUnfollow(row: Followee) {
        _uiState.update { it.copy(pendingUnfollow = row) }
    }

    fun dismissUnfollow() {
        _uiState.update { it.copy(pendingUnfollow = null) }
    }

    fun confirmUnfollow() {
        val row = _uiState.value.pendingUnfollow ?: return
        _uiState.update { it.copy(pendingUnfollow = null, actionBusyUid = row.uid) }
        viewModelScope.launch {
            try {
                repository.cancelFollow(row.uid)
                _uiState.update { state ->
                    state.copy(
                        actionBusyUid = null,
                        rows = state.rows.filterNot { it.uid == row.uid },
                        expandedUid = if (state.expandedUid == row.uid) null else state.expandedUid,
                        expandedMatches = if (state.expandedUid == row.uid) emptyList() else state.expandedMatches,
                    )
                }
                emitMessage("已取消关注 ${row.displayName}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRequiredException) {
                session.signOut()
            } catch (e: Exception) {
                _uiState.update { it.copy(actionBusyUid = null) }
                emitMessage(e.toUserMessage())
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun emitMessage(text: String) {
        _uiState.update { it.copy(message = text, messageId = it.messageId + 1) }
    }
}

@Composable
fun FollowingScreen(
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
) {
    val viewModel: FollowingViewModel = kaiqiuViewModel {
        FollowingViewModel(it.repository, it.session)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalKaiqiuSnackbarHostState.current

    LaunchedEffect(state.messageId) {
        if (state.messageId > 0) {
            state.message?.let { snackbar.showSnackbar(it) }
            viewModel.consumeMessage()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KaiqiuTopBar(
            title = "我的关注",
            onBack = onBack,
            actions = {
                IconButton(onClick = viewModel::refresh, enabled = !state.refreshing && !state.authRequired) {
                    if (state.refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新关注列表")
                    }
                }
            },
        )
        when {
            state.loading && state.rows.isEmpty() -> LoadingState(Modifier.fillMaxSize(), "正在加载关注列表…")
            state.authRequired -> EmptyState(
                icon = Icons.Rounded.Lock,
                title = "登录后查看我的关注",
                message = "关注感兴趣的球友，随时了解他们的近期赛事",
                actionLabel = "去登录",
                onAction = onOpenLogin,
                modifier = Modifier.padding(top = 30.dp),
            )
            state.error != null && state.rows.isEmpty() -> ErrorState(
                message = state.error ?: "关注列表加载失败",
                onRetry = viewModel::retry,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            )
            state.rows.isEmpty() -> EmptyState(
                icon = Icons.Rounded.Groups,
                title = "还没有关注球友",
                message = "在选手主页点击“关注 Ta”，他们的近期赛事会显示在这里",
                modifier = Modifier.padding(top = 26.dp),
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = state.rows,
                        key = { index, row -> "following_${row.uid}_$index" },
                    ) { _, row ->
                        FolloweeCard(
                            row = row,
                            expanded = state.expandedUid == row.uid,
                            expandedLoading = state.expandedLoading,
                            expandedError = state.expandedError,
                            expandedMatches = state.expandedMatches,
                            busy = state.actionBusyUid == row.uid,
                            onToggle = { viewModel.toggleExpanded(row) },
                            onRetryExpanded = { viewModel.retryExpanded(row) },
                            onOpenUser = { onOpenUser(row.uid) },
                            onRequestUnfollow = { viewModel.requestUnfollow(row) },
                            onOpenEvent = onOpenEvent,
                        )
                    }
                }
            }
        }
    }

    val pending = state.pendingUnfollow
    if (pending != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissUnfollow,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("取消关注", style = MaterialTheme.typography.titleLarge) },
            text = { Text("确定不再关注 ${pending.displayName} 吗？", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmUnfollow) { Text("不再关注", color = MaterialTheme.kaiqiuColors.danger) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissUnfollow) { Text("再想想") }
            },
        )
    }
}

@Composable
private fun FolloweeCard(
    row: Followee,
    expanded: Boolean,
    expandedLoading: Boolean,
    expandedError: String?,
    expandedMatches: List<EventSummary>,
    busy: Boolean,
    onToggle: () -> Unit,
    onRetryExpanded: () -> Unit,
    onOpenUser: () -> Unit,
    onRequestUnfollow: () -> Unit,
    onOpenEvent: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    KaiqiuCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenUser),
                ) {
                    InitialAvatar(name = row.displayName, imageUrl = row.avatar, size = 50.dp)
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = row.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (row.handle.isNotBlank()) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = row.handle,
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Pill(
                        text = if (expanded) "收起近期赛事" else "查看近期赛事",
                        containerColor = if (expanded) extra.softCard else extra.brandSoft,
                        contentColor = if (expanded) extra.textMuted else extra.onBrandSoft,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = if (expanded) "收起近期赛事" else "查看近期赛事",
                    tint = extra.textSubtle,
                    modifier = Modifier.size(20.dp),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onOpenUser) { Text("进入主页", style = MaterialTheme.typography.labelMedium) }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onRequestUnfollow,
                    enabled = !busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = extra.danger),
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(5.dp))
                        Text("处理中…", style = MaterialTheme.typography.labelMedium)
                    } else {
                        Text("不再关注", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = "${row.displayName}的近期报名赛事",
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.textMuted,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(7.dp))
                    when {
                        expandedLoading -> Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(17.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(7.dp))
                            Text("正在查询近期赛事…", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
                        }
                        expandedError != null -> Column(modifier = Modifier.fillMaxWidth()) {
                            Text(expandedError, style = MaterialTheme.typography.bodySmall, color = extra.danger)
                            TextButton(onClick = onRetryExpanded) { Text("点击重试") }
                        }
                        expandedMatches.isEmpty() -> Text(
                            "暂无近期报名比赛",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textMuted,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                        else -> {
                            expandedMatches.forEachIndexed { index, event ->
                                EnrolledEventRow(event = event, onClick = { onOpenEvent(event.id) })
                                if (index < expandedMatches.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnrolledEventRow(event: EventSummary, onClick: () -> Unit) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = RoundedCornerShape(9.dp), color = extra.brandSoft) {
            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = extra.brand, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title.ifBlank { "未命名赛事" },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp,
            )
            val meta = listOf(
                listOf(event.city, event.province).filter { it.isNotBlank() }.distinct().joinToString(" "),
                formatEventDate(event.startTime).takeIf { event.startTime.isNotBlank() }.orEmpty(),
            ).filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(meta, style = MaterialTheme.typography.labelSmall, color = extra.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(18.dp))
    }
}
