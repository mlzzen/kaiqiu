@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.ArenaDetail
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.toUserMessage
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.components.KaiqiuTopBar
import com.kaiqiu.app.ui.components.LoadingState
import com.kaiqiu.app.ui.components.Pill
import com.kaiqiu.app.ui.components.PosterImage
import com.kaiqiu.app.ui.formatCount
import com.kaiqiu.app.ui.htmlDescriptionToText
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArenaDetailUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val detail: ArenaDetail? = null,
)

class ArenaDetailViewModel(
    private val arenaId: String,
    private val repository: KaiqiuRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ArenaDetailUiState())
    val uiState: StateFlow<ArenaDetailUiState> = _uiState.asStateFlow()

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
                val detail = repository.getArenaDetail(arenaId)
                _uiState.update { it.copy(loading = false, refreshing = false, error = null, detail = detail) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = e.toUserMessage(),
                    )
                }
            }
        }
    }

    fun retry() = load(false)

    fun refresh() = load(true)
}

@Composable
fun ArenaDetailScreen(
    arenaId: String,
    onBack: () -> Unit,
) {
    val viewModel: ArenaDetailViewModel = kaiqiuViewModel {
        ArenaDetailViewModel(arenaId, it.repository)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KaiqiuTopBar(
            title = "球馆详情",
            onBack = onBack,
            actions = {
                IconButton(onClick = viewModel::refresh, enabled = !state.refreshing && state.detail != null) {
                    if (state.refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新球馆")
                    }
                }
            },
        )
        when {
            state.loading && state.detail == null -> LoadingState(Modifier.fillMaxSize(), "正在加载球馆详情…")
            state.error != null && state.detail == null -> ErrorState(
                message = state.error ?: "球馆详情加载失败",
                onRetry = viewModel::retry,
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
            )
            state.detail == null -> LoadingState(Modifier.fillMaxSize(), "暂无球馆信息")
            else -> ArenaDetailContent(detail = state.detail!!)
        }
    }
}

@Composable
private fun ArenaDetailContent(detail: ArenaDetail) {
    val extra = MaterialTheme.kaiqiuColors
    val rating = detail.rating.toDoubleOrNull() ?: 0.0
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 28.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                PosterImage(
                    url = detail.imageUrl,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = detail.name,
                    fallbackIconSize = 74.dp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.14f), Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                            ),
                        ),
                )
                Pill(
                    text = "开球网 · 球馆",
                    containerColor = Color(0xB30F172A),
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp),
                )
            }
            KaiqiuCard(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 152.dp),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(7.dp),
                    ) {
                        if (detail.region.isNotBlank()) {
                            Pill(detail.region, extra.brandSoft, extra.onBrandSoft, leadingIcon = Icons.Rounded.Place)
                        }
                        if (rating > 0.0) {
                            Pill(
                                text = "评分 $rating",
                                containerColor = extra.goldSoft,
                                contentColor = extra.gold,
                                leadingIcon = Icons.Rounded.Star,
                            )
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(
                        text = detail.name.ifBlank { "未命名球馆" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 28.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Rounded.Place,
                            contentDescription = null,
                            tint = extra.textSubtle,
                            modifier = Modifier.size(16.dp).padding(top = 1.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = listOf(detail.region, detail.address).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "地址待补充" },
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textMuted,
                            lineHeight = 19.sp,
                        )
                    }
                    Spacer(Modifier.height(11.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)) {
                        ArenaMeta(Icons.Rounded.Visibility, "${formatCount(detail.viewCount)} 浏览")
                        if (detail.distance.isNotBlank() && detail.distance != "未知") {
                            Text("距你 ${detail.distance}", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                        }
                        if (detail.reviewCount > 0) {
                            Text("${detail.reviewCount} 条评价", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        KaiqiuCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
                Text("球馆信息", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(9.dp))
                val rows = buildList {
                    add("球馆地址" to listOf(detail.province, detail.city, detail.district, detail.address).filter { it.isNotBlank() }.distinct().joinToString(" ").ifBlank { "待补充" })
                    if (detail.contact.isNotBlank()) add("联系人" to detail.contact)
                    val phone = listOf(detail.mobile, detail.phone).filter { it.isNotBlank() }.distinct().joinToString(" / ")
                    if (phone.isNotBlank()) add("联系电话" to phone)
                    if (detail.weChat.isNotBlank()) add("微信" to detail.weChat)
                    if (detail.averagePrice.isNotBlank() && detail.averagePrice != "0") add("人均消费" to "¥${detail.averagePrice}")
                    if (detail.shortName.isNotBlank() && detail.shortName != detail.name) add("简称" to detail.shortName)
                }
                rows.forEachIndexed { index, (label, value) ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, modifier = Modifier.width(72.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(value, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    }
                    if (index < rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        val introText = remember(detail.intro) { htmlDescriptionToText(detail.intro) }
        if (introText.isNotBlank()) {
            var expanded by rememberSaveable(detail.id) { mutableStateOf(false) }
            val previewLimit = 360
            val visible = if (expanded || introText.length <= previewLimit) introText else introText.take(previewLimit).trimEnd() + "…"
            Spacer(Modifier.height(14.dp))
            KaiqiuCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
                    Text("球馆介绍", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(
                            text = visible,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 21.sp, fontSize = 13.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (introText.length > previewLimit) {
                        TextButton(
                            onClick = { expanded = !expanded },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                        ) {
                            Text(if (expanded) "收起介绍" else "展开全部介绍", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "球馆信息来自开球网官方接口，出行前建议先电话确认营业时间。",
            style = MaterialTheme.typography.labelSmall,
            color = extra.textSubtle,
            modifier = Modifier.padding(horizontal = 22.dp),
        )
    }
}

@Composable
private fun ArenaMeta(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val extra = MaterialTheme.kaiqiuColors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
    }
}
