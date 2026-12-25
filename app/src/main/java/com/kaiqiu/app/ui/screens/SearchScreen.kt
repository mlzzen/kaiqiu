@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaiqiu.app.KaiqiuApp
import com.kaiqiu.app.data.ArenaSummary
import com.kaiqiu.app.data.EventSummary
import com.kaiqiu.app.data.UserSummary
import com.kaiqiu.app.ui.components.CityPickerSheet
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.EventCard
import com.kaiqiu.app.ui.components.EventCardSkeleton
import com.kaiqiu.app.ui.components.InitialAvatar
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.components.LoadingState
import com.kaiqiu.app.ui.components.Pill
import com.kaiqiu.app.ui.components.PosterImage
import com.kaiqiu.app.ui.formatCount
import com.kaiqiu.app.ui.formatLocalDate
import com.kaiqiu.app.ui.formatPresetDateRange
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.launch

private val DistanceOptions = listOf(
    "不限" to "",
    "20公里内" to "lt20",
    "50公里内" to "lt50",
    "100公里内" to "lt100",
)
private val TagOptions = listOf("网红", "大奖赛", "青少年", "观察员")
private val ChinaZone: ZoneId = ZoneId.of("Asia/Shanghai")

@Composable
fun SearchScreen(
    onOpenEvent: (String) -> Unit,
    onOpenArena: (String) -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as KaiqiuApp).container
    val viewModel: SearchViewModel = kaiqiuViewModel {
        SearchViewModel(it.repository, it.session)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var showCityPicker by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var headerCollapsed by remember { mutableStateOf(false) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(shouldLoadMore, state.tab, state.hasRows, state.endReached, state.loadingMore) {
        if (shouldLoadMore && state.hasRows && state.hasSearched && !state.endReached && !state.loadingMore) {
            viewModel.loadMore()
        }
    }
    LaunchedEffect(state.tab) {
        headerCollapsed = false
        listState.scrollToItem(0)
    }
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            when {
                index > 0 || offset > 110 -> if (!headerCollapsed) headerCollapsed = true
                index == 0 && offset < 10 -> if (headerCollapsed) headerCollapsed = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AnimatedVisibility(
            visible = !headerCollapsed,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
        ) {
            Column {
                SearchTopHeader(
                    state = state,
                    onQueryChange = viewModel::onQueryChange,
                    onClearQuery = viewModel::clearQuery,
                    onSubmit = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        viewModel.submitSearch()
                    },
                )
                SearchTabSwitcher(
                    selected = state.tab,
                    onSelect = viewModel::setTab,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                )
                if (state.tab == SearchTab.EVENTS) {
                    EventsFilterBar(
                        filters = state.filters,
                        onCityClick = { showCityPicker = true },
                        onFilterClick = { showFilterSheet = true },
                        onClearExtra = viewModel::clearExtraFilters,
                    )
                }
            }
        }
        AnimatedVisibility(visible = headerCollapsed) {
            CollapsedSearchHeader(
                state = state,
                onExpand = { scope.launch { listState.animateScrollToItem(0) } },
                onOpenFilter = if (state.tab == SearchTab.EVENTS) {
                    { showFilterSheet = true }
                } else {
                    null
                },
            )
        }
        if (state.loading && state.hasRows) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(2.dp),
                color = MaterialTheme.kaiqiuColors.brand,
                trackColor = Color.Transparent,
            )
        } else {
            Spacer(Modifier.height(if (headerCollapsed) 2.dp else 6.dp))
        }

        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
            when {
                state.loading && !state.hasRows -> {
                    LoadingState(modifier = Modifier.fillMaxSize(), text = "正在查找，请稍候…")
                }
                state.error != null && !state.hasRows -> {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.TopCenter) {
                        ErrorState(message = state.error ?: "搜索失败", onRetry = viewModel::retry)
                    }
                }
                state.tab == SearchTab.PLAYERS && !state.hasSearched -> {
                    PlayerSearchIntro(
                        history = state.history,
                        onApplyHistory = viewModel::applyHistory,
                        onRemoveHistory = viewModel::removeHistory,
                        onClearHistory = viewModel::clearHistory,
                    )
                }
                !state.hasRows -> {
                    SearchEmptyState(
                        tab = state.tab,
                        hasExtraFilters = state.filters.extraFilterCount > 0,
                        onClearFilters = viewModel::clearExtraFilters,
                        onOpenSearchHint = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                        },
                    )
                }
                else -> {
                    when (state.tab) {
                        SearchTab.EVENTS -> EventsResultList(
                            events = state.events,
                            loadingMore = state.loadingMore,
                            error = state.error,
                            endReached = state.endReached,
                            listState = listState,
                            onOpenEvent = onOpenEvent,
                            onLoadMore = viewModel::loadMore,
                        )
                        SearchTab.ARENAS -> ArenasResultList(
                            arenas = state.arenas,
                            loadingMore = state.loadingMore,
                            error = state.error,
                            endReached = state.endReached,
                            listState = listState,
                            onOpenArena = onOpenArena,
                            onLoadMore = viewModel::loadMore,
                        )
                        SearchTab.PLAYERS -> PlayersResultList(
                            players = state.players,
                            loadingMore = state.loadingMore,
                            error = state.error,
                            endReached = state.endReached,
                            listState = listState,
                            onOpenUser = onOpenUser,
                            onLoadMore = viewModel::loadMore,
                        )
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerSheet(
            repository = container.repository,
            selectedCityName = state.filters.city,
            onSelect = { city ->
                viewModel.setCity(city.name)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false },
        )
    }
    if (showFilterSheet) {
        EventFilterSheet(
            current = state.filters,
            onApply = { filters ->
                viewModel.applyFilters(filters)
                showFilterSheet = false
                scope.launch { listState.animateScrollToItem(0) }
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun SearchTopHeader(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSubmit: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    val placeholder = when (state.tab) {
        SearchTab.EVENTS -> "搜索赛事名称"
        SearchTab.ARENAS -> "搜索球馆名称"
        SearchTab.PLAYERS -> "输入选手昵称"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("搜索", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "找比赛、找球馆、找球友",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted,
                )
            }
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(extra.brandSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = extra.brand,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f).height(54.dp),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = extra.textMuted, modifier = Modifier.size(21.dp))
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = onClearQuery, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空关键词", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = onSubmit, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.ArrowForward, contentDescription = "搜索", tint = extra.brand, modifier = Modifier.size(20.dp))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    disabledContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    cursorColor = extra.brand,
                ),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * Slim header shown after the user scrolls into the result list. It keeps the
 * current keyword / tab visible and offers a one-tap way back to the full
 * search and filter panel, while the event filter sheet can still be opened
 * directly from here.
 */
@Composable
private fun CollapsedSearchHeader(
    state: SearchUiState,
    onExpand: () -> Unit,
    onOpenFilter: (() -> Unit)?,
) {
    val extra = MaterialTheme.kaiqiuColors
    val summary = state.query.trim().ifBlank {
        when (state.tab) {
            SearchTab.EVENTS -> "赛事搜索"
            SearchTab.ARENAS -> "球馆搜索"
            SearchTab.PLAYERS -> "选手搜索"
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .height(48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onExpand,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier.padding(start = 11.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = extra.brand,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.ArrowDropDown,
                    contentDescription = "展开搜索",
                    tint = extra.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (onOpenFilter != null) {
            Surface(
                onClick = onOpenFilter,
                shape = RoundedCornerShape(50),
                color = extra.brandSoft,
                contentColor = extra.onBrandSoft,
                border = BorderStroke(1.dp, extra.brand.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (state.filters.extraFilterCount > 0) "筛选 · ${state.filters.extraFilterCount}" else "筛选",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchTabSwitcher(
    selected: SearchTab,
    onSelect: (SearchTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        SearchTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val tint = if (isSelected) Color.White else extra.textMuted
            Surface(
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) extra.brand else MaterialTheme.colorScheme.surface,
                contentColor = tint,
                border = BorderStroke(1.dp, if (isSelected) extra.brand else MaterialTheme.colorScheme.outline),
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = when (tab) {
                            SearchTab.EVENTS -> Icons.Rounded.CalendarMonth
                            SearchTab.ARENAS -> Icons.Rounded.Place
                            SearchTab.PLAYERS -> Icons.Rounded.Person
                        },
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(tab.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun EventsFilterBar(
    filters: SearchFilters,
    onCityClick: () -> Unit,
    onFilterClick: () -> Unit,
    onClearExtra: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    val hasExtra = filters.extraFilterCount > 0
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onCityClick,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 5.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = extra.brand, modifier = Modifier.size(15.dp))
                    Text(filters.city.removeSuffix("市"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "切换城市", tint = extra.textMuted, modifier = Modifier.size(18.dp))
                }
            }
            Surface(
                onClick = onFilterClick,
                shape = RoundedCornerShape(50),
                color = if (hasExtra) extra.brandSoft else MaterialTheme.colorScheme.surface,
                contentColor = if (hasExtra) extra.onBrandSoft else extra.textMuted,
                border = BorderStroke(1.dp, if (hasExtra) extra.brand.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (hasExtra) "筛选 · ${filters.extraFilterCount}" else "日期 / 距离 / 标签",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (hasExtra) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
            if (hasExtra) {
                TextButton(onClick = onClearExtra, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                    Text("清除", style = MaterialTheme.typography.labelMedium, color = extra.brand)
                }
            }
        }
        if (hasExtra) {
            val summary = buildList {
                if (filters.hasDateRange) add(formatPresetDateRange(filters.startDate, filters.endDate))
                if (filters.distance.isNotBlank()) {
                    add(DistanceOptions.firstOrNull { it.second == filters.distance }?.first ?: "已选距离")
                }
                if (filters.tags.isNotEmpty()) add(filters.tags.joinToString("、"))
            }.joinToString(" · ")
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted,
                modifier = Modifier.padding(bottom = 3.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun PlayerSearchIntro(
    history: List<String>,
    onApplyHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
    ) {
        if (history.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.PersonSearch,
                title = "搜索你关注的球手",
                message = "输入昵称或真实姓名，查看积分、战绩和近期状态",
                modifier = Modifier.padding(top = 30.dp),
            )
        } else {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "最近搜索",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearHistory) { Text("清空记录", style = MaterialTheme.typography.labelMedium) }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                history.forEach { keyword ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onApplyHistory(keyword) }
                            .padding(start = 13.dp, end = 5.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(keyword, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(4.dp))
                        IconButton(onClick = { onRemoveHistory(keyword) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "删除 $keyword", modifier = Modifier.size(15.dp), tint = extra.textMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            KaiqiuCard(modifier = Modifier.fillMaxWidth(), color = extra.brandSoft, borderColor = Color.Transparent) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("小提示", style = MaterialTheme.typography.titleSmall, color = extra.onBrandSoft, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "输入球友昵称或真实姓名后按搜索，即可查看对方的积分与比赛记录。",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.onBrandSoft,
                        lineHeight = 19.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchEmptyState(
    tab: SearchTab,
    hasExtraFilters: Boolean,
    onClearFilters: () -> Unit,
    onOpenSearchHint: () -> Unit,
) {
    val (icon, title, message) = when (tab) {
        SearchTab.EVENTS -> Triple(
            Icons.Rounded.CalendarMonth,
            "没有找到符合条件的赛事",
            if (hasExtraFilters) "试试调整日期、距离或标签筛选条件" else "换个关键词，或者试试其他城市",
        )
        SearchTab.ARENAS -> Triple(
            Icons.Rounded.Place,
            "没有找到相关球馆",
            "换个球馆名称或关键词再试试",
        )
        SearchTab.PLAYERS -> Triple(
            Icons.Rounded.PersonSearch,
            "没有找到这位选手",
            "请检查昵称是否正确，或换一个更短的关键词",
        )
    }
    Box(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.TopCenter) {
        EmptyState(
            icon = icon,
            title = title,
            message = message,
            actionLabel = if (tab == SearchTab.EVENTS && hasExtraFilters) "清除筛选" else null,
            onAction = if (tab == SearchTab.EVENTS && hasExtraFilters) onClearFilters else null,
        )
    }
}

@Composable
private fun EventsResultList(
    events: List<EventSummary>,
    loadingMore: Boolean,
    error: String?,
    endReached: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenEvent: (String) -> Unit,
    onLoadMore: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        items(count = events.size, key = { index -> events[index].id + "_$index" }) { index ->
            EventCard(
                event = events[index],
                onClick = { onOpenEvent(events[index].id) },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            )
        }
        item(key = "events_result_footer") {
            SearchLoadMoreFooter(
                loadingMore = loadingMore,
                error = error,
                endReached = endReached,
                onLoadMore = onLoadMore,
            )
        }
    }
}

@Composable
private fun ArenasResultList(
    arenas: List<ArenaSummary>,
    loadingMore: Boolean,
    error: String?,
    endReached: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenArena: (String) -> Unit,
    onLoadMore: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        items(count = arenas.size, key = { index -> "arena_${arenas[index].id}_$index" }) { index ->
            ArenaCard(
                arena = arenas[index],
                onClick = { onOpenArena(arenas[index].id) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        item(key = "arenas_result_footer") {
            SearchLoadMoreFooter(
                loadingMore = loadingMore,
                error = error,
                endReached = endReached,
                onLoadMore = onLoadMore,
            )
        }
    }
}

@Composable
private fun PlayersResultList(
    players: List<UserSummary>,
    loadingMore: Boolean,
    error: String?,
    endReached: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenUser: (String) -> Unit,
    onLoadMore: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        items(count = players.size, key = { index -> "player_${players[index].uid}_$index" }) { index ->
            PlayerCard(
                player = players[index],
                onClick = { onOpenUser(players[index].uid) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        item(key = "players_result_footer") {
            SearchLoadMoreFooter(
                loadingMore = loadingMore,
                error = error,
                endReached = endReached,
                onLoadMore = onLoadMore,
            )
        }
    }
}

@Composable
private fun ArenaCard(
    arena: ArenaSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    val rating = arena.rating.toDoubleOrNull() ?: 0.0
    KaiqiuCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterImage(
                url = arena.imageUrl,
                modifier = Modifier.size(98.dp).clip(RoundedCornerShape(14.dp)),
                contentDescription = arena.name,
                fallbackIconSize = 34.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = arena.name.ifBlank { "未命名球馆" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        Icons.Rounded.Place,
                        contentDescription = null,
                        tint = extra.textSubtle,
                        modifier = Modifier.size(15.dp).padding(top = 2.dp),
                    )
                    Text(
                        text = arena.locationLabel.ifBlank { "地址待补充" },
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (rating > 0.0) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = extra.gold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(rating.toString().let { if (it.length > 3) it.take(3) else it }, style = MaterialTheme.typography.labelMedium, color = extra.gold, fontWeight = FontWeight.SemiBold)
                        if (arena.reviewCount > 0) {
                            Text(" (${arena.reviewCount})", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                        }
                        Spacer(Modifier.width(9.dp))
                    }
                    if (arena.distance.isNotBlank()) {
                        Text("距你 ${arena.distance}", style = MaterialTheme.typography.labelSmall, color = extra.textMuted, maxLines = 1)
                    } else {
                        Text("${formatCount(arena.viewCount)} 浏览", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayerCard(
    player: UserSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    val subtitle = buildList {
        if (player.genderLabel.isNotBlank()) add(player.genderLabel)
        if (player.region.isNotBlank()) add(player.region)
        val year = player.birthYear
        if (year.isNotBlank() && year != "0") add("${year}年生")
    }.joinToString(" · ")
    KaiqiuCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialAvatar(name = player.displayName, imageUrl = player.avatar, size = 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = player.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (player.secondaryName.isNotBlank()) {
                        Text(
                            text = player.secondaryName,
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle.ifBlank { "开球网注册选手" },
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (player.maxScore.isNotBlank() && player.maxScore != "0") {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "最高积分 ${player.maxScore}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.textSubtle,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = player.score.ifBlank { "—" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = extra.brand,
                    fontWeight = FontWeight.Bold,
                )
                Text("当前积分", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
            }
        }
    }
}

@Composable
private fun SearchLoadMoreFooter(
    loadingMore: Boolean,
    error: String?,
    endReached: Boolean,
    onLoadMore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            loadingMore -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("正在加载更多…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            error != null -> {
                Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.kaiqiuColors.danger, textAlign = TextAlign.Center)
                TextButton(onClick = onLoadMore) { Text("加载失败，点击重试") }
            }
            endReached -> Text("—  没有更多了  —", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.kaiqiuColors.textSubtle)
            else -> TextButton(onClick = onLoadMore) { Text("加载更多") }
        }
    }
}

// ---------------------------------------------------------------------------
// Event filter sheet
// ---------------------------------------------------------------------------

@Composable
private fun EventFilterSheet(
    current: SearchFilters,
    onApply: (SearchFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var startDate by remember { mutableStateOf(current.startDate) }
    var endDate by remember { mutableStateOf(current.endDate) }
    var distance by remember { mutableStateOf(current.distance) }
    var tags by remember { mutableStateOf(current.tags) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now(ChinaZone) }

    fun setRange(start: LocalDate?, end: LocalDate?) {
        startDate = start
        endDate = end
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
        ) {
            Text("筛选赛事", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                "按日期、距离与赛事标签缩小范围",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))

            Text("比赛日期", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChoiceChip("不限", startDate == null && endDate == null) { setRange(null, null) }
                FilterChoiceChip("今天", startDate == today && endDate == today) { setRange(today, today) }
                FilterChoiceChip("近7天", startDate == today.minusDays(6) && endDate == today) {
                    setRange(today.minusDays(6), today)
                }
                FilterChoiceChip("近30天", startDate == today.minusDays(29) && endDate == today) {
                    setRange(today.minusDays(29), today)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("开始日期", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(3.dp))
                    OutlinedButton(
                        onClick = { showStartPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text(formatLocalDate(startDate), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("结束日期", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(3.dp))
                    OutlinedButton(
                        onClick = { showEndPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text(formatLocalDate(endDate), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (startDate != null || endDate != null) {
                TextButton(onClick = { setRange(null, null) }) { Text("清除日期") }
            }

            Spacer(Modifier.height(10.dp))
            Text("距离范围", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DistanceOptions.forEach { (label, value) ->
                    FilterChoiceChip(label, distance == value) { distance = value }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("赛事标签", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TagOptions.forEach { tag ->
                    val selected = tag in tags
                    FilterChoiceChip(tag, selected) {
                        tags = if (selected) tags - tag else tags + tag
                    }
                }
            }
            Spacer(Modifier.height(22.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        setRange(null, null)
                        distance = ""
                        tags = emptySet()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("重置") }
                Button(
                    onClick = {
                        onApply(
                            current.copy(
                                startDate = startDate,
                                endDate = endDate,
                                distance = distance,
                                tags = tags,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("查看结果")
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showStartPicker) {
        CalendarPickerDialog(
            initialDate = startDate,
            onDismiss = { showStartPicker = false },
            onPicked = { picked ->
                startDate = picked
                if (endDate != null && picked != null && endDate!!.isBefore(picked)) endDate = picked
                showStartPicker = false
            },
        )
    }
    if (showEndPicker) {
        CalendarPickerDialog(
            initialDate = endDate ?: startDate,
            onDismiss = { showEndPicker = false },
            onPicked = { picked ->
                endDate = picked
                if (startDate != null && picked != null && picked.isBefore(startDate!!)) startDate = picked
                showEndPicker = false
            },
        )
    }
}

@Composable
private fun FilterChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) extra.brandSoft else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) extra.onBrandSoft else extra.textMuted,
        border = BorderStroke(1.dp, if (selected) extra.brand.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

@Composable
private fun CalendarPickerDialog(
    initialDate: LocalDate?,
    onDismiss: () -> Unit,
    onPicked: (LocalDate?) -> Unit,
) {
    val initialMillis = remember(initialDate) {
        initialDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val picked = state.selectedDateMillis?.let {
                    Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                }
                onPicked(picked)
            }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    ) {
        DatePicker(state = state)
    }
}
