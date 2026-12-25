@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.GameDetail
import com.kaiqiu.app.data.GameInfo
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.toUserMessage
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameDetailUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val detail: GameDetail? = null,
)

class GameDetailViewModel(
    private val gameId: String,
    private val repository: KaiqiuRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GameDetailUiState())
    val uiState: StateFlow<GameDetailUiState> = _uiState.asStateFlow()

    init {
        load(refresh = false)
    }

    fun load(refresh: Boolean = true) {
        if (_uiState.value.refreshing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loading = it.detail == null,
                    refreshing = refresh && it.detail != null,
                    error = null,
                )
            }
            try {
                val detail = repository.getGameDetail(gameId)
                _uiState.update { it.copy(loading = false, refreshing = false, error = null, detail = detail) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, refreshing = false, error = e.toUserMessage()) }
            }
        }
    }

    fun retry() = load(false)

    fun refresh() = load(true)
}

@Composable
fun GameDetailScreen(
    gameId: String,
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenGame: (String) -> Unit,
) {
    val viewModel: GameDetailViewModel = kaiqiuViewModel {
        GameDetailViewModel(gameId, it.repository)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KaiqiuTopBar(
            title = "对战详情",
            onBack = onBack,
            actions = {
                IconButton(onClick = viewModel::refresh, enabled = !state.refreshing && state.detail != null) {
                    if (state.refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新对战详情")
                    }
                }
            },
        )
        when {
            state.loading && state.detail == null -> LoadingState(Modifier.fillMaxSize(), "正在加载对战详情…")
            state.error != null && state.detail == null -> ErrorState(
                message = state.error ?: "对战详情加载失败",
                onRetry = viewModel::retry,
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
            )
            state.detail == null -> LoadingState(Modifier.fillMaxSize(), "暂无对战信息")
            else -> GameDetailContent(
                detail = state.detail!!,
                error = state.error,
                onOpenEvent = onOpenEvent,
                onOpenGame = onOpenGame,
            )
        }
    }
}

@Composable
private fun GameDetailContent(
    detail: GameDetail,
    error: String?,
    onOpenEvent: (String) -> Unit,
    onOpenGame: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    val game = detail.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
    ) {
        if (error != null) {
            Text(error, style = MaterialTheme.typography.bodySmall, color = extra.danger, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
        }
        KaiqiuCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(extra.brandSoft, MaterialTheme.colorScheme.surface)))
                    .padding(horizontal = 14.dp, vertical = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("开球网 · 赛事对阵", extra.brand, Color.White)
                    val roundLabel = if (game.groupId == "-1") "淘汰赛" else "小组赛"
                    Pill(roundLabel, extra.infoSoft, extra.info)
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GamePlayerColumn(
                        name = game.username1.ifBlank { game.realname1 }.ifBlank { "选手一" },
                        realName = game.realname1,
                        score = game.beforeScore1,
                        winner = game.winnerSide == 1,
                        modifier = Modifier.weight(1f),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = game.result1.ifBlank { "—" },
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (game.winnerSide == 1) extra.brand else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = " : ",
                                style = MaterialTheme.typography.headlineSmall,
                                color = extra.textSubtle,
                            )
                            Text(
                                text = game.result2.ifBlank { "—" },
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (game.winnerSide == 2) extra.brand else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("本场比分", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                    }
                    GamePlayerColumn(
                        name = game.username2.ifBlank { game.realname2 }.ifBlank { "选手二" },
                        realName = game.realname2,
                        score = game.beforeScore2,
                        winner = game.winnerSide == 2,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(15.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScoreStatColumn("赛前积分", game.beforeScore1, game.beforeScore2, Modifier.weight(1f))
                    if (!game.changeScore1.isBlank() || !game.changeScore2.isBlank()) {
                        ScoreStatColumn("积分变化", game.changeScore1, game.changeScore2, Modifier.weight(1f))
                    }
                    if (game.afterScore1.isNotBlank() || game.afterScore2.isNotBlank()) {
                        ScoreStatColumn("赛后积分", game.afterScore1, game.afterScore2, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(13.dp))
                Text(
                    text = buildString {
                        append(formatEventDate(game.startTime))
                        if (game.groupId.isNotBlank()) append(" · ${if (game.groupId == "-1") "淘汰赛" else "小组赛"}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.textMuted,
                )
                if (game.title.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = game.eventId.isNotBlank() && game.eventId != "0") {
                                onOpenEvent(game.eventId)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.brand,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (game.eventId.isNotBlank() && game.eventId != "0") {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "查看赛事", tint = extra.brand, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        KaiqiuCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 15.dp)) {
                Text("历史交手全记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(11.dp))
                SurfaceRow(
                    leftName = game.username1.ifBlank { game.realname1 }.ifBlank { "选手一" },
                    rightName = game.username2.ifBlank { game.realname2 }.ifBlank { "选手二" },
                    leftWins = detail.winCount1,
                    rightWins = detail.winCount2,
                )
                Spacer(Modifier.height(12.dp))
                if (detail.history.isEmpty()) {
                    Text(
                        "暂无历史交手记录",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.textMuted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    detail.history.forEachIndexed { index, item ->
                        HistoryGameRow(
                            item = item,
                            onClick = if (item.gameId.isNotBlank()) {
                                { onOpenGame(item.gameId) }
                            } else {
                                null
                            },
                        )
                        if (index < detail.history.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "对战数据来自开球网官方接口，积分变化以官方最终计算为准。",
            style = MaterialTheme.typography.labelSmall,
            color = extra.textSubtle,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

@Composable
private fun GamePlayerColumn(
    name: String,
    realName: String,
    score: String,
    winner: Boolean,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        InitialAvatar(name = name, size = 54.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (realName.isNotBlank() && realName != name) {
            Text(
                text = realName,
                style = MaterialTheme.typography.labelSmall,
                color = extra.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(5.dp))
        if (winner) {
            Pill("胜", extra.brandSoft, extra.onBrandSoft)
        } else {
            Text("赛前 ${score.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = extra.textSubtle)
        }
    }
}

@Composable
private fun ScoreStatColumn(
    label: String,
    value1: String,
    value2: String,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value1.ifBlank { "—" },
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(":", style = MaterialTheme.typography.labelSmall, color = extra.textSubtle)
            Text(
                text = value2.ifBlank { "—" },
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SurfaceRow(
    leftName: String,
    rightName: String,
    leftWins: Int,
    rightWins: Int,
) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = leftName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Text(leftWins.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = extra.brand)
            Text("—", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
            Text(rightWins.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = extra.info)
        }
        Text(
            text = rightName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
    Text(
        text = "历史交手胜负场",
        style = MaterialTheme.typography.labelSmall,
        color = extra.textSubtle,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}

@Composable
private fun HistoryGameRow(
    item: GameInfo,
    onClick: (() -> Unit)?,
) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildString {
                    append(formatEventDate(item.startTime))
                    if (item.groupId == "-1") append(" · 淘汰赛") else if (item.groupId.isNotBlank()) append(" · 小组赛")
                },
                style = MaterialTheme.typography.labelSmall,
                color = extra.textMuted,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${item.username1.ifBlank { item.realname1 }.ifBlank { "选手一" }}  vs  ${item.username2.ifBlank { item.realname2 }.ifBlank { "选手二" }}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${item.result1.ifBlank { "—" }}:${item.result2.ifBlank { "—" }}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (onClick != null) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "查看这场对战", tint = extra.textSubtle, modifier = Modifier.size(18.dp))
        }
    }
}
