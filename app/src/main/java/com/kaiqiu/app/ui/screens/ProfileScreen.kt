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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaiqiu.app.KaiqiuApp
import com.kaiqiu.app.data.Account
import com.kaiqiu.app.data.ProfileEvent
import com.kaiqiu.app.data.ThemeMode
import com.kaiqiu.app.ui.LocalKaiqiuSnackbarHostState
import com.kaiqiu.app.ui.components.BrandMark
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.EventStatusBadge
import com.kaiqiu.app.ui.components.InitialAvatar
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.components.LoadingState
import com.kaiqiu.app.ui.components.PosterImage
import com.kaiqiu.app.ui.components.SectionTitle
import com.kaiqiu.app.ui.components.ThemeModeDialog
import com.kaiqiu.app.ui.formatEventDate
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel

@Composable
fun ProfileScreen(
    onOpenLogin: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenFollowing: () -> Unit,
    onOpenRanking: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenEvent: (String) -> Unit,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as KaiqiuApp).container
    val viewModel: ProfileViewModel = kaiqiuViewModel {
        ProfileViewModel(it.repository, it.session)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val account by container.session.account.collectAsStateWithLifecycle()
    val themeMode by container.session.themeMode.collectAsStateWithLifecycle()
    val snackbar = LocalKaiqiuSnackbarHostState.current
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.messageId) {
        if (state.messageId > 0) {
            state.message?.let { snackbar.showSnackbar(it) }
            viewModel.consumeMessage()
        }
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = viewModel::refresh,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "profile_top_bar") {
                ProfileTopBar(
                    themeMode = themeMode,
                    isLoggedIn = account != null,
                    onThemeClick = { showThemeDialog = true },
                )
            }
            if (account == null) {
                item(key = "guest_hero") {
                    GuestHeroCard(
                        onOpenLogin = onOpenLogin,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp),
                    )
                }
                item(key = "guest_explore") {
                    ExploreCard(
                        onOpenRanking = onOpenRanking,
                        onOpenSearch = onOpenSearch,
                        onOpenAbout = { showAboutDialog = true },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 14.dp),
                    )
                }
                item(key = "guest_features") {
                    GuestFeatureHints(modifier = Modifier.padding(horizontal = 20.dp).padding(top = 16.dp))
                }
            } else {
                val currentAccount = account!!
                item(key = "account_hero") {
                    AccountHeroCard(
                        account = currentAccount,
                        onOpenProfile = {
                            if (currentAccount.uid.isNotBlank()) onOpenUser(currentAccount.uid)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp),
                    )
                }
                item(key = "quick_actions") {
                    QuickActionsRow(
                        signing = state.signing,
                        onSignIn = viewModel::signInToday,
                        onOpenProfile = {
                            if (currentAccount.uid.isNotBlank()) onOpenUser(currentAccount.uid)
                        },
                        onOpenFollowing = onOpenFollowing,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp),
                    )
                }
                item(key = "events_header") {
                    SectionTitle(
                        title = "参赛记录",
                        subtitle = "点击赛事可查看详情与成绩",
                        modifier = Modifier.padding(horizontal = 18.dp).padding(top = 20.dp, bottom = 8.dp),
                    )
                }
                when {
                    state.loadingEvents && state.events.isEmpty() -> {
                        item(key = "events_loading") {
                            LoadingState(
                                modifier = Modifier.fillMaxWidth().height(130.dp),
                                text = "正在加载参赛记录…",
                            )
                        }
                    }
                    state.eventsError != null && state.events.isEmpty() -> {
                        item(key = "events_error") {
                            ErrorState(
                                message = state.eventsError ?: "参赛记录加载失败",
                                onRetry = viewModel::retryEvents,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            )
                        }
                    }
                    state.events.isEmpty() -> {
                        item(key = "events_empty") {
                            EmptyState(
                                icon = Icons.Rounded.CalendarMonth,
                                title = "还没有参赛记录",
                                message = "报名并参加开球网赛事后，记录会出现在这里",
                            )
                        }
                    }
                    else -> {
                        items(count = state.events.size, key = { index -> "my_event_${state.events[index].id}_$index" }) { index ->
                            ProfileEventCard(
                                event = state.events[index],
                                onClick = { onOpenEvent(state.events[index].id) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                        item(key = "events_footer") {
                            ProfileEventsFooter(
                                loading = state.loadingEvents,
                                error = state.eventsError,
                                endReached = state.eventsEndReached,
                                onLoadMore = viewModel::loadMore,
                                onRetry = viewModel::retryEvents,
                            )
                        }
                    }
                }
                item(key = "settings_card") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp)) {
                        KaiqiuCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                            ProfileLinkRow(
                                icon = Icons.Rounded.Info,
                                title = "关于开球网",
                                subtitle = "版本 1.0.0 · 原生 Android 客户端",
                                onClick = { showAboutDialog = true },
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showLogoutDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.kaiqiuColors.danger.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.kaiqiuColors.danger),
                        ) {
                            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("退出登录", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        ThemeModeDialog(
            current = themeMode,
            onSelect = { mode ->
                container.session.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }
    if (showLogoutDialog && account != null) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("退出登录", style = MaterialTheme.typography.titleLarge) },
            text = { Text("退出后本机将清除登录状态；城市、外观设置和搜索记录会保留。", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    viewModel.logout()
                }) { Text("退出", color = MaterialTheme.kaiqiuColors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("取消") }
            },
        )
    }
    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
private fun ProfileTopBar(
    themeMode: ThemeMode,
    isLoggedIn: Boolean,
    onThemeClick: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(extra.brandSoft.copy(alpha = 0.72f), extra.background)),
            )
            .statusBarsPadding()
            .padding(start = 18.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("我的", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (isLoggedIn) "管理账号、参赛记录与关注" else "登录后同步你的积分与关注",
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted,
            )
        }
        Surface(
            onClick = onThemeClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 1.dp,
        ) {
            Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when (themeMode) {
                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                        ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                    },
                    contentDescription = "切换外观模式",
                    tint = extra.textMuted,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun GuestHeroCard(
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    KaiqiuCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = extra.heroStart,
        borderColor = Color.Transparent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(extra.heroStart, extra.heroEnd)))
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White.copy(alpha = 0.14f)) {
                Box(modifier = Modifier.padding(6.dp)) {
                    BrandMark(side = 44.dp, shape = RoundedCornerShape(14.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "登录开球网",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = "同步积分与参赛记录，关注球友的每一场比赛。",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onOpenLogin,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = extra.heroStart,
                ),
            ) {
                Text("账号登录", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = "浏览赛事无需登录，登录后可使用个人主页与参赛名单等完整功能。",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun ExploreCard(
    onOpenRanking: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KaiqiuCard(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("探索开球网", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            ProfileLinkRow(
                icon = Icons.Rounded.EmojiEvents,
                title = "排行榜",
                subtitle = "查看城市积分榜与更多榜单",
                onClick = onOpenRanking,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileLinkRow(
                icon = Icons.Rounded.Search,
                title = "搜索球馆与选手",
                subtitle = "发现身边的球馆和球友",
                onClick = onOpenSearch,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProfileLinkRow(
                icon = Icons.Rounded.Info,
                title = "关于开球网",
                subtitle = "版本信息与数据说明",
                onClick = onOpenAbout,
            )
        }
    }
}

@Composable
private fun ProfileLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = RoundedCornerShape(11.dp), color = extra.brandSoft) {
            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = extra.brand, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(1.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun GuestFeatureHints(modifier: Modifier = Modifier) {
    val extra = MaterialTheme.kaiqiuColors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("登录后你可以", style = MaterialTheme.typography.labelMedium, color = extra.textMuted, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GuestHintChip("每日签到", Modifier.weight(1f))
            GuestHintChip("参赛记录", Modifier.weight(1f))
            GuestHintChip("我的关注", Modifier.weight(1f))
        }
    }
}

@Composable
private fun GuestHintChip(text: String, modifier: Modifier = Modifier) {
    val extra = MaterialTheme.kaiqiuColors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = extra.softCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = extra.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
        )
    }
}

@Composable
private fun AccountHeroCard(
    account: Account,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    val displayName = account.realname.ifBlank { account.username }.ifBlank { "开球网用户" }
    val subtitle = listOf(account.username.takeIf { it.isNotBlank() && it != displayName }, account.realname.takeIf { it.isNotBlank() && it != displayName })
        .filterNotNull().distinct().joinToString(" · ")
    KaiqiuCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpenProfile,
        shape = RoundedCornerShape(24.dp),
        color = extra.heroStart,
        borderColor = Color.Transparent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(extra.heroStart, extra.heroEnd)))
                .padding(horizontal = 17.dp, vertical = 17.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                    Box(modifier = Modifier.padding(3.dp)) {
                        InitialAvatar(name = displayName, imageUrl = account.image, size = 56.dp)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayName, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("我的主页", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.82f))
                    Spacer(Modifier.height(2.dp))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "进入我的主页", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountStat("当前积分", account.score, Modifier.weight(1f))
                AccountStat("当前信用", account.credit, Modifier.weight(1f))
                AccountStat("当前金币", account.gold, Modifier.weight(1f))
            }
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (account.uid.isNotBlank()) "UID ${account.uid}" else "开球网账号",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "点击卡片查看完整资料",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun AccountStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value.ifBlank { "—" },
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun QuickActionsRow(
    signing: Boolean,
    onSignIn: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenFollowing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuickActionTile(
            icon = Icons.Rounded.EventAvailable,
            title = if (signing) "签到中…" else "每日签到",
            subtitle = "领每日奖励",
            onClick = onSignIn,
            enabled = !signing,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            icon = Icons.Rounded.AccountCircle,
            title = "我的主页",
            subtitle = "积分与战绩",
            onClick = onOpenProfile,
            modifier = Modifier.weight(1f),
        )
        QuickActionTile(
            icon = Icons.Rounded.Groups,
            title = "我的关注",
            subtitle = "球友近期赛事",
            onClick = onOpenFollowing,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val extra = MaterialTheme.kaiqiuColors
    KaiqiuCard(modifier = modifier, onClick = if (enabled) onClick else null, shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(shape = RoundedCornerShape(11.dp), color = extra.brandSoft) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = extra.brand, modifier = Modifier.size(19.dp))
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.height(1.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = extra.textSubtle, maxLines = 1)
        }
    }
}

@Composable
private fun ProfileEventCard(
    event: ProfileEvent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    KaiqiuCard(modifier = modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterImage(
                url = event.posterUrl,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(13.dp)),
                contentDescription = event.title,
                fallbackIconSize = 26.dp,
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatEventDate(event.startTime),
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.textMuted,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    if (event.status.isNotBlank()) EventStatusBadge(event.status)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = event.title.ifBlank { "未命名赛事" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp,
                )
                if (event.city.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.Place, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(13.dp))
                        Text(event.city, style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileEventsFooter(
    loading: Boolean,
    error: String?,
    endReached: Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("正在加载更多…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            error != null -> {
                Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.kaiqiuColors.danger, textAlign = TextAlign.Center)
                TextButton(onClick = onRetry) { Text("加载失败，点击重试") }
            }
            endReached -> Text("—  已显示全部参赛记录  —", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.kaiqiuColors.textSubtle)
            else -> TextButton(onClick = onLoadMore) { Text("加载更多参赛记录") }
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            BrandMark(side = 46.dp, shape = RoundedCornerShape(14.dp))
        },
        title = { Text("关于开球网", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "开球网原生 Android 客户端",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "使用 Kotlin 与 Jetpack Compose 构建，参考开球网网页版的功能与交互，为用户提供赛事、球馆、选手、比分、排行和个人中心等移动端体验。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.kaiqiuColors.textMuted,
                    lineHeight = 20.sp,
                )
                Text(
                    "数据来自开球网公开接口，版权归开球网及相关权利人所有。本应用为独立开发的原生客户端，并非开球网官方发布。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.kaiqiuColors.textMuted,
                    lineHeight = 20.sp,
                )
                Text("版本 1.0.0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.kaiqiuColors.textSubtle)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("知道了") }
        },
    )
}
