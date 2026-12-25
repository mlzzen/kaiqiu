@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kaiqiu.app.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaiqiu.app.data.EventDetail
import com.kaiqiu.app.data.EventItem
import com.kaiqiu.app.data.toUserMessage
import com.kaiqiu.app.ui.LoadState
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.components.KaiqiuTopBar
import com.kaiqiu.app.ui.components.LoadingState
import com.kaiqiu.app.ui.components.Pill
import com.kaiqiu.app.ui.components.PosterImage
import com.kaiqiu.app.ui.components.SectionTitle
import com.kaiqiu.app.ui.formatCount
import com.kaiqiu.app.ui.formatEventDate
import com.kaiqiu.app.ui.formatPrice
import com.kaiqiu.app.ui.htmlDescriptionToText
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel

@Composable
fun EventDetailScreen(
    eventId: String,
    onBack: () -> Unit,
    onOpenMembers: (itemId: String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenGame: (String) -> Unit,
) {
    val viewModel: EventDetailViewModel = kaiqiuViewModel {
        EventDetailViewModel(eventId, it.repository)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KaiqiuTopBar(
            title = "赛事详情",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = viewModel::refresh,
                    enabled = !state.refreshing && state.detail != null,
                ) {
                    if (state.refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新赛事")
                    }
                }
            },
        )
        when {
            state.loading && state.detail == null -> {
                LoadingState(modifier = Modifier.fillMaxSize(), text = "正在加载赛事详情…")
            }
            state.error != null && state.detail == null -> {
                ErrorState(
                    message = state.error ?: "赛事详情加载失败",
                    onRetry = viewModel::retryDetail,
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                )
            }
            state.detail == null -> {
                EmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "没有找到这场赛事",
                    message = "赛事可能已下架，请返回首页看看其他比赛",
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
            else -> {
                val detail = state.detail!!
                val selectedItem = detail.items.firstOrNull { it.id == state.selectedItemId }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .navigationBarsPadding()
                        .padding(bottom = 28.dp),
                ) {
                    EventHero(detail = detail)
                    if (state.error != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.kaiqiuColors.dangerSoft,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = state.error ?: "刷新失败",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.kaiqiuColors.danger,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = viewModel::refresh) { Text("重试") }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    EventItemSection(
                        detail = detail,
                        selectedItem = selectedItem,
                        selectedItemId = state.selectedItemId,
                        onSelectItem = viewModel::selectItem,
                        onOpenMembers = onOpenMembers,
                    )
                    Spacer(Modifier.height(14.dp))
                    EventTabsCard(
                        state = state,
                        selectedItem = selectedItem,
                        onSelectTab = viewModel::selectTab,
                        onRetry = viewModel::retryTab,
                        onOpenUser = onOpenUser,
                        onOpenGame = onOpenGame,
                    )
                    Spacer(Modifier.height(14.dp))
                    EventInfoCard(detail = detail, onOpenUser = onOpenUser)
                    val descriptionText = remember(detail.encodedDescription) {
                        htmlDescriptionToText(detail.encodedDescription)
                    }
                    if (descriptionText.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        EventDescriptionCard(
                            text = descriptionText,
                            expanded = state.descriptionExpanded,
                            onToggle = viewModel::toggleDescription,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventHero(detail: EventDetail) {
    val extra = MaterialTheme.kaiqiuColors
    Box(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(204.dp)) {
            PosterImage(
                url = detail.posterUrl,
                modifier = Modifier.fillMaxSize(),
                contentDescription = detail.title,
                fallbackIconSize = 70.dp,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.18f),
                            0.55f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.46f),
                        ),
                    ),
            )
            Pill(
                text = "开球网 · 赛事",
                containerColor = Color(0xB30F172A),
                contentColor = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp),
            )
        }
        KaiqiuCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 150.dp),
            shape = RoundedCornerShape(22.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Pill(
                        text = detail.city.ifBlank { "赛事" },
                        containerColor = extra.brandSoft,
                        contentColor = extra.onBrandSoft,
                        leadingIcon = Icons.Rounded.Place,
                    )
                    if (detail.label.isNotBlank()) {
                        Pill(
                            text = detail.label,
                            containerColor = extra.infoSoft,
                            contentColor = extra.info,
                        )
                    }
                    if (detail.province.isNotBlank() && detail.province != detail.city) {
                        Text(detail.province, style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = detail.title.ifBlank { "赛事详情" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 28.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(11.dp))
                EventMetaLine(
                    icon = Icons.Rounded.CalendarMonth,
                    text = buildString {
                        append(formatEventDate(detail.startTime))
                        if (detail.endTime.isNotBlank() && detail.endTime != "0") append(" 至 ${detail.endTime}")
                    },
                )
                Spacer(Modifier.height(6.dp))
                EventMetaLine(
                    icon = Icons.Rounded.Place,
                    text = listOf(detail.arenaName, detail.city, detail.province)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" · ")
                        .ifBlank { detail.location.ifBlank { "地点待定" } },
                )
                Spacer(Modifier.height(11.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    EventMetaItem(Icons.Rounded.Visibility, "${formatCount(detail.viewCount)} 浏览")
                    EventMetaItem(Icons.Rounded.Groups, "${detail.memberCount} 人参加")
                    if (detail.organizerName.isNotBlank()) {
                        Spacer(Modifier.weight(1f))
                        EventMetaItem(Icons.Rounded.Person, detail.organizerName, maxWidth = 96.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun EventMetaLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val extra = MaterialTheme.kaiqiuColors
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(16.dp).padding(top = 1.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, lineHeight = 19.sp)
    }
}

@Composable
private fun EventMetaItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    maxWidth: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
) {
    val extra = MaterialTheme.kaiqiuColors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(14.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = extra.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (maxWidth != androidx.compose.ui.unit.Dp.Unspecified) Modifier.width(maxWidth) else Modifier,
        )
    }
}

@Composable
private fun EventItemSection(
    detail: EventDetail,
    selectedItem: EventItem?,
    selectedItemId: String?,
    onSelectItem: (String) -> Unit,
    onOpenMembers: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
        if (detail.items.isEmpty()) {
            KaiqiuCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("比赛项目正在准备中", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "组别和报名信息公布后会显示在这里",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.textMuted,
                    )
                }
            }
            return
        }
        Spacer(Modifier.height(10.dp))
        SectionTitle(
            title = "比赛项目",
            subtitle = if (detail.items.size > 1) "共 ${detail.items.size} 个分项，左右滑动切换" else null,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Spacer(Modifier.height(10.dp))
        if (detail.items.size > 1) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(detail.items, key = { it.id }) { item ->
                    val selected = item.id == selectedItemId
                    Surface(
                        onClick = { onSelectItem(item.id) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) extra.brand else MaterialTheme.colorScheme.surface,
                        contentColor = if (selected) Color.White else extra.textMuted,
                        border = BorderStroke(1.dp, if (selected) extra.brand else MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = item.name.ifBlank { "分项 ${item.id}" },
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        if (selectedItem != null) {
            KaiqiuCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedItem.name.ifBlank { "比赛项目" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val meta = listOf(
                                selectedItem.matchType,
                                selectedItem.condition.takeIf { it.isNotBlank() }?.let { "限制 $it" } ?: "",
                            ).filter { it.isNotBlank() }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Pill(
                            text = "${selectedItem.currentCount}/${selectedItem.availableCount} 人",
                            containerColor = extra.brandSoft,
                            contentColor = extra.onBrandSoft,
                            leadingIcon = Icons.Rounded.Groups,
                        )
                    }
                    val total = selectedItem.availableCount
                    if (total > 0) {
                        Spacer(Modifier.height(11.dp))
                        LinearProgressIndicator(
                            progress = { (selectedItem.currentCount.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = extra.brand,
                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                            drawStopIndicator = {},
                        )
                        Spacer(Modifier.height(5.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("已报名 ${selectedItem.currentCount} 人", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                            Spacer(Modifier.weight(1f))
                            Text("名额 $total 人", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Pill(
                            text = "报名费 ${formatPrice(selectedItem.fee)}",
                            containerColor = extra.softCard,
                            contentColor = extra.textMuted,
                        )
                        if (selectedItem.qualifyCount > 0) {
                            Pill(
                                text = "小组出线 ${selectedItem.qualifyCount} 人",
                                containerColor = extra.softCard,
                                contentColor = extra.textMuted,
                            )
                        }
                        if (selectedItem.startTime1.isNotBlank() && selectedItem.startTime1 != "0") {
                            Pill(
                                text = "开赛 ${selectedItem.startTime1}",
                                containerColor = extra.softCard,
                                contentColor = extra.textMuted,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { onOpenMembers(selectedItem.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("查看参赛名单")
                    }
                }
            }
        }
    }
}

@Composable
private fun EventTabsCard(
    state: EventDetailUiState,
    selectedItem: EventItem?,
    onSelectTab: (EventTab) -> Unit,
    onRetry: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenGame: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    KaiqiuCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        TabRow(
            selectedTabIndex = state.tab.ordinal,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = extra.brand,
            divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) },
        ) {
            EventTab.entries.forEach { tab ->
                val selected = state.tab == tab
                Tab(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    selectedContentColor = extra.brand,
                    unselectedContentColor = extra.textMuted,
                    text = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                )
            }
        }
        val contentModifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)
        when (state.tab) {
            EventTab.SCHEDULE -> TabLoadContent(state.schedule, onRetry) { data ->
                ScheduleSection(data = data, item = selectedItem, onOpenUser = onOpenUser)
            }
            EventTab.RESULTS -> TabLoadContent(state.results, onRetry) { data ->
                ResultsSection(data = data, item = selectedItem, onOpenUser = onOpenUser, onOpenGame = onOpenGame)
            }
            EventTab.HONORS -> TabLoadContent(state.honors, onRetry) { data ->
                HonorsSection(rows = data, onOpenUser = onOpenUser)
            }
            EventTab.SCORES -> TabLoadContent(state.scores, onRetry) { data ->
                ScoreChangesSection(rows = data, onOpenUser = onOpenUser)
            }
        }
    }
}

@Composable
private fun <T> TabLoadContent(
    loadState: LoadState<T>,
    onRetry: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    when (loadState) {
        is LoadState.Success -> content(loadState.data)
        is LoadState.Failure -> ErrorState(
            message = loadState.message,
            onRetry = onRetry,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        )
        else -> LoadingState(modifier = Modifier.fillMaxWidth().height(170.dp), text = "正在加载…")
    }
}

@Composable
private fun EventInfoCard(detail: EventDetail, onOpenUser: (String) -> Unit) {
    val extra = MaterialTheme.kaiqiuColors
    KaiqiuCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
            Text("赛事信息", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            val rows = buildList {
                add("比赛时间" to listOf(detail.startTime, detail.endTime).filter { it.isNotBlank() && it != "0" }.joinToString(" 至 ").ifBlank { "待定" })
                add("比赛地点" to detail.location.ifBlank {
                    listOf(detail.province, detail.city, detail.arenaName).filter { it.isNotBlank() }.joinToString(" ")
                }.ifBlank { "待定" })
                if (detail.enrollStartTime.isNotBlank() && detail.enrollStartTime != "0") add("开始报名" to detail.enrollStartTime)
                if (detail.deadline.isNotBlank() && detail.deadline != "0") add("报名截止" to detail.deadline)
                if (detail.organizerName.isNotBlank()) add("赛事主办" to detail.organizerName)
                if (detail.contact.isNotBlank()) add("联系人" to listOf(detail.contact, detail.mobile).filter { it.isNotBlank() }.joinToString(" · "))
                if (detail.wechat.isNotBlank()) add("微信" to detail.wechat)
            }
            rows.forEachIndexed { index, (label, value) ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.textMuted,
                        modifier = Modifier.width(74.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    val organizerRow = label == "赛事主办" && detail.organizerUid.isNotBlank() && detail.organizerUid != "0"
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (organizerRow) extra.brand else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (organizerRow) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = if (organizerRow) {
                            Modifier.weight(1f).clickable { onOpenUser(detail.organizerUid) }
                        } else {
                            Modifier.weight(1f)
                        },
                    )
                }
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun EventDescriptionCard(
    text: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    val previewLimit = 360
    val visibleText = if (expanded || text.length <= previewLimit) text else text.take(previewLimit).trimEnd() + "…"
    KaiqiuCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
            Text("赛事说明", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            SelectionContainer {
                Text(
                    text = visibleText,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 21.sp, fontSize = 13.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (text.length > previewLimit) {
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)) {
                    Text(if (expanded) "收起说明" else "展开全部说明", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
