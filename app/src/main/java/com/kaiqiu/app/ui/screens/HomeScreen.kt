@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.kaiqiu.app.data.EventState
import com.kaiqiu.app.ui.components.BrandLockup
import com.kaiqiu.app.ui.components.BrandMark
import com.kaiqiu.app.ui.components.CityPickerSheet
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.EventCard
import com.kaiqiu.app.ui.components.EventCardSkeleton
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.components.SectionTitle
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel

private data class FilterOption(val state: EventState?, val label: String)

private val HomeFilterOptions = listOf(
    FilterOption(null, "全部"),
    FilterOption(EventState.OPEN, "报名中"),
    FilterOption(EventState.LIVE, "比赛中"),
    FilterOption(EventState.ENDED, "已结束"),
)

@Composable
fun HomeScreen(
    onOpenEvent: (String) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as KaiqiuApp).container
    val viewModel: HomeViewModel = kaiqiuViewModel {
        HomeViewModel(it.repository, it.session)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var showCityPicker by rememberSaveable { mutableStateOf(false) }

    val events = remember(state.events, state.filter) {
        if (state.filter == null) state.events else state.events.filter { it.state == state.filter }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            layoutInfo.totalItemsCount > 0 && lastVisible >= layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(shouldLoadMore, state.events.size, state.filter) {
        if (shouldLoadMore && state.events.isNotEmpty() && !state.endReached && !state.loadingMore) {
            viewModel.loadMore()
        }
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = viewModel::refresh,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = 22.dp),
        ) {
            item(key = "home_header") {
                HomeHeader(
                    cityName = state.cityName,
                    onCityClick = { showCityPicker = true },
                    onSearchClick = onOpenSearch,
                )
            }
            item(key = "events_section_header") {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    SectionTitle(
                        title = "近期赛事",
                        subtitle = "发现身边正在报名的乒乓球比赛",
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    Spacer(Modifier.height(11.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HomeFilterOptions.forEach { option ->
                            HomeFilterChip(
                                label = option.label,
                                selected = state.filter == option.state,
                                onClick = { viewModel.setFilter(option.state) },
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                }
            }

            when {
                state.loading && state.events.isEmpty() -> {
                    items(count = 5, key = { "home_skeleton_$it" }) {
                        EventCardSkeleton(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }
                }
                state.error != null && state.events.isEmpty() -> {
                    item(key = "home_error") {
                        ErrorState(
                            message = state.error ?: "赛事加载失败",
                            onRetry = viewModel::retry,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                state.events.isEmpty() -> {
                    item(key = "home_empty") {
                        EmptyState(
                            icon = Icons.Rounded.SportsTennis,
                            title = "${state.cityName}暂无近期赛事",
                            message = "可以切换城市，或在搜索中查找其他赛事",
                            actionLabel = "去搜索",
                            onAction = onOpenSearch,
                        )
                    }
                }
                events.isEmpty() -> {
                    item(key = "home_filter_empty") {
                        EmptyState(
                            icon = Icons.Rounded.SportsTennis,
                            title = "这个状态下暂时没有赛事",
                            message = "换个筛选条件，或查看全部近期赛事",
                            actionLabel = "查看全部",
                            onAction = { viewModel.setFilter(null) },
                        )
                    }
                }
                else -> {
                    items(
                        count = events.size,
                        key = { index -> events[index].id.ifBlank { "event_$index" } + "_${index}" },
                    ) { index ->
                        EventCard(
                            event = events[index],
                            onClick = { onOpenEvent(events[index].id) },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            item(key = "home_footer") {
                HomeListFooter(
                    hasItems = state.events.isNotEmpty(),
                    loadingMore = state.loadingMore,
                    loadMoreError = state.loadMoreError,
                    endReached = state.endReached,
                    onLoadMore = viewModel::loadMore,
                )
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
private fun HomeHeader(
    cityName: String,
    onCityClick: () -> Unit,
    onSearchClick: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(extra.brandSoft.copy(alpha = 0.92f), extra.background),
                ),
            )
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandLockup(modifier = Modifier.weight(1f))
            Surface(
                onClick = onCityClick,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = extra.brand,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = cityName.removeSuffix("市"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Icon(
                        Icons.Rounded.ArrowDropDown,
                        contentDescription = "切换城市",
                        tint = extra.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(extra.brand))
                    Text(
                        text = "身边赛事 · 实时更新",
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.onBrandSoft,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "发现身边的\n好比赛",
                    style = MaterialTheme.typography.displaySmall,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "赛程、比分与积分，随时掌握",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.textMuted,
                )
            }
            Box(
                modifier = Modifier.size(88.dp).clip(CircleShape).background(extra.brandSoft),
                contentAlignment = Alignment.Center,
            ) {
                BrandMark(side = 56.dp, shape = RoundedCornerShape(18.dp))
            }
        }
        Spacer(Modifier.height(17.dp))
        Surface(
            onClick = onSearchClick,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(52.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 1.dp,
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = extra.textMuted,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "搜索比赛、球馆或选手",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.textMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(extra.brand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "进入搜索",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun HomeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) extra.brand else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) Color.White else extra.textMuted,
        border = BorderStroke(1.dp, if (selected) extra.brand else MaterialTheme.colorScheme.outline),
        shadowElevation = if (selected) 0.dp else 0.dp,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun HomeListFooter(
    hasItems: Boolean,
    loadingMore: Boolean,
    loadMoreError: String?,
    endReached: Boolean,
    onLoadMore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            !hasItems -> Unit
            loadingMore -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("正在加载更多…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            loadMoreError != null -> {
                Text(
                    text = loadMoreError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.kaiqiuColors.danger,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = onLoadMore) { Text("加载失败，点击重试") }
            }
            endReached -> {
                Text(
                    text = "—  已经到底啦  —",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.kaiqiuColors.textSubtle,
                )
            }
            else -> {
                TextButton(onClick = onLoadMore) { Text("加载更多赛事") }
            }
        }
    }
}
