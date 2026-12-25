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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaiqiu.app.KaiqiuApp
import com.kaiqiu.app.data.RankingBoard
import com.kaiqiu.app.data.RankingCategory
import com.kaiqiu.app.data.RankingRow
import com.kaiqiu.app.data.primaryMetricFor
import com.kaiqiu.app.data.secondaryMetricFor
import com.kaiqiu.app.ui.components.CityPickerSheet
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.InitialAvatar
import com.kaiqiu.app.ui.components.LoadingState
import com.kaiqiu.app.ui.components.SectionTitle
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel

@Composable
fun RankingScreen(
    onOpenUser: (String) -> Unit,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as KaiqiuApp).container
    val viewModel: RankingViewModel = kaiqiuViewModel {
        RankingViewModel(it.repository, it.session)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCityPicker by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        RankingHeader(
            cityName = state.cityName,
            refreshing = state.loadingCategories || state.loadingBoard,
            onCityClick = { showCityPicker = true },
            onRefresh = {
                if (state.error != null && state.categories.isEmpty()) viewModel.retry()
                else viewModel.refreshBoard()
            },
        )

        when {
            state.loadingCategories && state.categories.isEmpty() -> {
                LoadingState(modifier = Modifier.fillMaxSize(), text = "正在加载排行榜…")
            }
            state.error != null && state.categories.isEmpty() -> {
                ErrorState(
                    message = state.error ?: "排行榜加载失败",
                    onRetry = viewModel::retry,
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                )
            }
            state.categories.isEmpty() -> {
                EmptyState(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "${state.cityName}暂无排行榜",
                    message = "可以切换其他城市查看当地榜单",
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
            else -> {
                CategoryRow(
                    categories = state.categories,
                    selectedTid = state.selectedTid,
                    onSelect = viewModel::selectTid,
                )
                val board = state.board
                when {
                    state.loadingBoard && board == null -> {
                        LoadingState(modifier = Modifier.fillMaxSize(), text = "正在更新榜单…")
                    }
                    state.boardError != null && board == null -> {
                        ErrorState(
                            message = state.boardError ?: "榜单加载失败",
                            onRetry = viewModel::retryBoard,
                            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                        )
                    }
                    board == null -> {
                        EmptyState(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "暂无榜单数据",
                            message = "稍后再来看看，或切换到其他榜单",
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                    else -> {
                        RankingBoardContent(
                            board = board,
                            category = state.selectedCategory,
                            selectedTid = state.selectedTid.orEmpty(),
                            onOpenUser = onOpenUser,
                        )
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerSheet(
            repository = container.repository,
            selectedCityName = state.cityName,
            onSelect = { city ->
                container.session.setCity(city)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false },
        )
    }
}

@Composable
private fun RankingHeader(
    cityName: String,
    refreshing: Boolean,
    onCityClick: () -> Unit,
    onRefresh: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(extra.brandSoft.copy(alpha = 0.72f), extra.background),
                ),
            )
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("排行榜", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "开球网 ChinaTT · 官方榜单",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted,
                )
            }
            Surface(
                onClick = onCityClick,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 9.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = extra.brand, modifier = Modifier.size(15.dp))
                    Text(cityName.removeSuffix("市"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "切换城市", tint = extra.textMuted, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = onRefresh) {
                if (refreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = "刷新榜单")
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    categories: List<RankingCategory>,
    selectedTid: String?,
    onSelect: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 3.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(categories, key = { it.tid }) { category ->
            val selected = category.tid == selectedTid
            Surface(
                onClick = { onSelect(category.tid) },
                shape = RoundedCornerShape(50),
                color = if (selected) extra.brand else MaterialTheme.colorScheme.surface,
                contentColor = if (selected) Color.White else extra.textMuted,
                border = BorderStroke(1.dp, if (selected) extra.brand else MaterialTheme.colorScheme.outline),
                shadowElevation = 0.dp,
            ) {
                Text(
                    text = category.shortName,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RankingBoardContent(
    board: RankingBoard,
    category: RankingCategory?,
    selectedTid: String,
    onOpenUser: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    val sourceMetricLabel = board.metricLabel.ifBlank { "历史最高" }
    val metricLabel = if (selectedTid == "2") "当前积分" else board.metricLabel.ifBlank { "榜单数据" }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item(key = "board_intro") {
            Column(modifier = Modifier.padding(horizontal = 18.dp).padding(top = 8.dp, bottom = 2.dp)) {
                val description = category?.description?.trim().orEmpty()
                Text(
                    text = description.ifBlank { board.title.ifBlank { category?.name.orEmpty() } },
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted,
                    lineHeight = 19.sp,
                )
            }
        }
        if (board.rows.isEmpty()) {
            item(key = "board_empty") {
                EmptyState(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "这个榜单暂时没有数据",
                    message = "换一个榜单分类看看",
                )
            }
        } else {
            item(key = "board_podium") {
                Spacer(Modifier.height(8.dp))
                RankingPodium(
                    rows = board.rows.take(3),
                    selectedTid = selectedTid,
                    metricLabel = metricLabel,
                    onOpenUser = onOpenUser,
                )
                Spacer(Modifier.height(18.dp))
            }
            if (board.rows.size > 3) {
                item(key = "board_list_title") {
                    SectionTitle(
                        title = "完整榜单",
                        subtitle = "共 ${board.rows.size} 位选手，点击可查看选手主页",
                        modifier = Modifier.padding(horizontal = 18.dp).padding(bottom = 6.dp),
                    )
                }
                itemsIndexed(
                    items = board.rows.drop(3),
                    key = { index, row -> "rank_${index + 4}_${row.uid}_$index" },
                ) { index, row ->
                    RankingListRow(
                        rank = index + 4,
                        row = row,
                        selectedTid = selectedTid,
                        primaryLabel = metricLabel,
                        secondaryText = row.secondaryMetricFor(selectedTid, sourceMetricLabel),
                        onClick = { onOpenUser(row.uid) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
            item(key = "board_footer") {
                Text(
                    text = "榜单数据来自开球网官方接口 · 仅供参考",
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.textSubtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
                )
            }
        }
    }
}

@Composable
private fun RankingPodium(
    rows: List<RankingRow>,
    selectedTid: String,
    metricLabel: String,
    onOpenUser: (String) -> Unit,
) {
    if (rows.isEmpty()) return
    val order = when {
        rows.size >= 3 -> listOf(1, 0, 2)
        rows.size == 2 -> listOf(0, 1)
        else -> listOf(0)
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        order.forEach { index ->
            val row = rows[index]
            val isChampion = index == 0
            val extra = MaterialTheme.kaiqiuColors
            val medalColors = when (index) {
                0 -> extra.gold to extra.goldSoft
                1 -> extra.silver to MaterialTheme.colorScheme.secondaryContainer
                else -> extra.bronze to extra.warningSoft
            }
            Box(modifier = Modifier.weight(1f).padding(top = if (isChampion) 0.dp else 18.dp)) {
                Surface(
                    onClick = { onOpenUser(row.uid) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isChampion) extra.brandSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isChampion) extra.brand.copy(alpha = 0.30f) else MaterialTheme.colorScheme.outline,
                    ),
                    shadowElevation = if (isChampion) 2.dp else 1.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.size(26.dp).clip(CircleShape).background(medalColors.second),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = medalColors.first,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        InitialAvatar(name = row.name, size = if (isChampion) 50.dp else 44.dp)
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = row.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = row.primaryMetricFor(selectedTid).ifBlank { "—" },
                            style = if (isChampion) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isChampion) extra.brand else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = metricLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.textMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingListRow(
    rank: Int,
    row: RankingRow,
    selectedTid: String,
    primaryLabel: String,
    secondaryText: String,
    onClick: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(30.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.labelLarge,
                color = if (rank <= 10) extra.brand else extra.textMuted,
                fontWeight = FontWeight.SemiBold,
            )
        }
        InitialAvatar(name = row.name, size = 38.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (secondaryText.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = secondaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = row.primaryMetricFor(selectedTid).ifBlank { "—" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.labelSmall,
                color = extra.textMuted,
                maxLines = 1,
            )
        }
    }
}
