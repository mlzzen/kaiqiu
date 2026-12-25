@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.AuthRequiredException
import com.kaiqiu.app.data.EventMember
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.SessionStore
import com.kaiqiu.app.data.toUserMessage
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.InitialAvatar
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.components.KaiqiuTopBar
import com.kaiqiu.app.ui.components.LoadingState
import com.kaiqiu.app.ui.components.Pill
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MembersUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val authRequired: Boolean = false,
    val members: List<EventMember> = emptyList(),
)

class MembersViewModel(
    private val eventId: String,
    private val itemId: String,
    private val repository: KaiqiuRepository,
    private val session: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MembersUiState())
    val uiState: StateFlow<MembersUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            session.token.collectLatest { fetch() }
        }
    }

    private suspend fun fetch() {
        _uiState.update { it.copy(loading = true, error = null) }
        try {
            val members = repository.getEventMembers(eventId, itemId)
            _uiState.update {
                it.copy(
                    loading = false,
                    error = null,
                    authRequired = false,
                    members = members,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthRequiredException) {
            _uiState.update {
                it.copy(loading = false, error = null, authRequired = true, members = emptyList())
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(loading = false, error = e.toUserMessage(), authRequired = false)
            }
        }
    }

    fun retry() {
        viewModelScope.launch { fetch() }
    }
}

@Composable
fun MembersScreen(
    eventId: String,
    itemId: String,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    onLogin: () -> Unit,
) {
    val viewModel: MembersViewModel = kaiqiuViewModel {
        MembersViewModel(eventId, itemId, it.repository, it.session)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KaiqiuTopBar(
            title = "参赛名单",
            onBack = onBack,
            actions = {
                IconButton(onClick = viewModel::retry, enabled = !state.loading) {
                    if (state.loading && state.members.isNotEmpty()) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新名单")
                    }
                }
            },
        )
        when {
            state.loading && state.members.isEmpty() -> {
                LoadingState(modifier = Modifier.fillMaxSize(), text = "正在加载参赛名单…")
            }
            state.authRequired -> {
                EmptyState(
                    icon = Icons.Rounded.Lock,
                    title = "登录后查看参赛名单",
                    message = "参赛名单仅向已登录的开球网用户开放，登录后再回来刷新即可",
                    actionLabel = "去登录",
                    onAction = onLogin,
                    modifier = Modifier.padding(top = 30.dp),
                )
            }
            state.error != null && state.members.isEmpty() -> {
                ErrorState(
                    message = state.error ?: "参赛名单加载失败",
                    onRetry = viewModel::retry,
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                )
            }
            state.members.isEmpty() -> {
                EmptyState(
                    icon = Icons.Rounded.Groups,
                    title = "暂无参赛选手",
                    message = "报名开放后，选手名单会显示在这里",
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "members_summary") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.kaiqiuColors.brandSoft,
                            border = BorderStroke(1.dp, Color.Transparent),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.kaiqiuColors.brand,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "共 ${state.members.size} 人 · 按报名顺序展示",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.kaiqiuColors.onBrandSoft,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    itemsIndexed(
                        items = state.members,
                        key = { index, member -> "member_${member.uid}_${member.number}_$index" },
                    ) { index, member ->
                        MemberCard(
                            member = member,
                            fallbackNumber = index + 1,
                            onClick = if (member.uid.isNotBlank() && member.uid != "0") {
                                { onOpenUser(member.uid) }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberCard(
    member: EventMember,
    fallbackNumber: Int,
    onClick: (() -> Unit)?,
) {
    val extra = MaterialTheme.kaiqiuColors
    val (paidContainer, paidContent) = when (member.paid) {
        "1" -> extra.successSoft to extra.success
        "2" -> extra.infoSoft to extra.info
        else -> extra.warningSoft to extra.warning
    }
    val name = member.displayName
    KaiqiuCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = member.number.ifBlank { "$fallbackNumber" },
                style = MaterialTheme.typography.labelMedium,
                color = extra.textSubtle,
                modifier = Modifier.width(26.dp),
            )
            InitialAvatar(name = name, size = 42.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = member.score.ifBlank { "—" },
                        style = MaterialTheme.typography.titleMedium,
                        color = extra.brand,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (member.realname.isNotBlank() && member.realname != name) {
                    Spacer(Modifier.height(1.dp))
                    Text(member.realname, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (member.sexLabel != "—") {
                        Pill(member.sexLabel, extra.softCard, extra.textMuted)
                    }
                    Pill(member.paidLabel, paidContainer, paidContent)
                    Text(
                        text = "报名积分",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.textSubtle,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
        }
    }
}
