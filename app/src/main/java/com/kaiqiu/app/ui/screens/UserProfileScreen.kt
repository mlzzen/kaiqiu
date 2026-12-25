@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaiqiu.app.KaiqiuApp
import com.kaiqiu.app.data.NamedRef
import com.kaiqiu.app.data.Rival
import com.kaiqiu.app.data.ScorePoint
import com.kaiqiu.app.data.UserGame
import com.kaiqiu.app.data.UserProfile
import com.kaiqiu.app.data.UserTag
import com.kaiqiu.app.ui.LocalKaiqiuSnackbarHostState
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.ErrorState
import com.kaiqiu.app.ui.components.InitialAvatar
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.components.KaiqiuTopBar
import com.kaiqiu.app.ui.components.LoadingState
import com.kaiqiu.app.ui.components.Pill
import com.kaiqiu.app.ui.components.ScoreTrendChart
import com.kaiqiu.app.ui.formatEventDate
import com.kaiqiu.app.ui.formatSigned
import com.kaiqiu.app.ui.htmlDescriptionToText
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel

@Composable
fun UserProfileScreen(
    uid: String,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val viewModel: UserProfileViewModel = kaiqiuViewModel {
        UserProfileViewModel(uid, it.repository, it.session)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val container = (LocalContext.current.applicationContext as KaiqiuApp).container
    val account by container.session.account.collectAsStateWithLifecycle()
    val isLoggedIn = account != null
    val snackbar = LocalKaiqiuSnackbarHostState.current

    LaunchedEffect(state.messageId) {
        if (state.messageId > 0) {
            state.message?.let { snackbar.showSnackbar(it) }
            viewModel.consumeMessage()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KaiqiuTopBar(
            title = "选手主页",
            onBack = onBack,
            actions = {
                IconButton(onClick = viewModel::refresh, enabled = !state.refreshing && state.profile != null) {
                    if (state.refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新选手主页")
                    }
                }
            },
        )
        when {
            state.loading && state.profile == null -> LoadingState(Modifier.fillMaxSize(), "正在加载选手资料…")
            state.authRequired && state.profile == null -> EmptyState(
                icon = Icons.Rounded.Lock,
                title = "登录后查看选手主页",
                message = "选手的积分、战绩与交手记录需要登录开球网账号后查看",
                actionLabel = "去登录",
                onAction = onOpenLogin,
                modifier = Modifier.padding(top = 30.dp),
            )
            state.error != null && state.profile == null -> ErrorState(
                message = state.error ?: "选手资料加载失败",
                onRetry = viewModel::retry,
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
            )
            state.profile == null -> LoadingState(Modifier.fillMaxSize(), "暂无选手资料")
            else -> {
                val profile = state.profile!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(bottom = 28.dp),
                ) {
                    if (state.error != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.kaiqiuColors.dangerSoft,
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(state.error ?: "刷新失败", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.kaiqiuColors.danger, modifier = Modifier.weight(1f))
                                TextButton(onClick = viewModel::refresh) { Text("重试") }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    UserHeroCard(
                        profile = profile,
                        isLoggedIn = isLoggedIn,
                        followBusy = state.followBusy,
                        onFollow = {
                            if (isLoggedIn) viewModel.toggleFollow() else onOpenLogin()
                        },
                        onRequestUnfollow = viewModel::toggleFollow,
                    )
                    if (state.scores.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        TrendCard(scores = state.scores)
                    }
                    val descriptionText = remember(profile.description) { htmlDescriptionToText(profile.description) }
                    if (descriptionText.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        ProfileSectionCard(title = "选手简介") {
                            SelectionContainer {
                                Text(
                                    text = descriptionText,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 21.sp, fontSize = 13.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    val basicRows = buildBasicRows(profile)
                    if (basicRows.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        ProfileSectionCard(title = "基础信息") {
                            basicRows.forEachIndexed { index, (label, value) ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.kaiqiuColors.textMuted, modifier = Modifier.width(78.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(value, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                }
                                if (index < basicRows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                    if (state.tags.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        ProfileSectionCard(title = "收到最多评价") {
                            TagsFlow(tags = state.tags)
                        }
                    }
                    if (profile.hasExtraProfileData()) {
                        Spacer(Modifier.height(12.dp))
                        PlayerArchiveCard(profile = profile, onOpenUser = onOpenUser, onOpenEvent = onOpenEvent)
                    }
                    Spacer(Modifier.height(12.dp))
                    RecentGamesCard(
                        uid = uid,
                        state = state,
                        onOpenUser = onOpenUser,
                        onOpenGame = onOpenGame,
                        onOpenEvent = onOpenEvent,
                        onLoadMore = viewModel::loadMoreGames,
                        onRetry = viewModel::retryGames,
                    )
                }
            }
        }
    }

    if (state.showUnfollowDialog && state.profile != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissUnfollowDialog,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("取消关注", style = MaterialTheme.typography.titleLarge) },
            text = { Text("确定不再关注 ${state.profile!!.displayName} 吗？", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmUnfollow) { Text("取消关注", color = MaterialTheme.kaiqiuColors.danger) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissUnfollowDialog) { Text("再想想") }
            },
        )
    }
}

@Composable
private fun UserHeroCard(
    profile: UserProfile,
    isLoggedIn: Boolean,
    followBusy: Boolean,
    onFollow: () -> Unit,
    onRequestUnfollow: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    KaiqiuCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), shape = RoundedCornerShape(24.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(extra.brandSoft, MaterialTheme.colorScheme.surface)))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(shape = CircleShape, color = extra.brandSoft) {
                Box(modifier = Modifier.padding(5.dp)) {
                    InitialAvatar(name = profile.displayName, imageUrl = profile.avatar, size = 88.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = profile.displayName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (profile.handle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text("@${profile.handle}", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
            }
            Spacer(Modifier.height(8.dp))
            Pill(
                text = if (profile.rank.isNotBlank()) "${profile.scope}排名 ${profile.rank}" else "${profile.scope}排名 暂无",
                containerColor = extra.brandSoft,
                contentColor = extra.onBrandSoft,
                leadingIcon = Icons.Rounded.EmojiEvents,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProfileStat("当前积分", profile.score, emphasized = true, modifier = Modifier.weight(1f))
                ProfileStat("年度积分", profile.yearScore, modifier = Modifier.weight(1f))
                ProfileStat("最高积分", profile.maxScore, modifier = Modifier.weight(1f))
            }
            if (profile.hasFollowed != -1) {
                Spacer(Modifier.height(14.dp))
                if (profile.hasFollowed == 1) {
                    OutlinedButton(
                        onClick = onRequestUnfollow,
                        enabled = !followBusy,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 9.dp),
                    ) {
                        if (followBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("处理中…")
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("已关注 · 点击取消")
                        }
                    }
                } else {
                    Button(
                        onClick = onFollow,
                        enabled = !followBusy,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 26.dp, vertical = 9.dp),
                    ) {
                        if (followBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("处理中…")
                        } else {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("关注 Ta")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    val extra = MaterialTheme.kaiqiuColors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (emphasized) extra.brandSoft else extra.softCard,
        border = BorderStroke(1.dp, if (emphasized) extra.brand.copy(alpha = 0.25f) else Color.Transparent),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value.ifBlank { "—" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (emphasized) extra.brand else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (emphasized) extra.onBrandSoft else extra.textMuted)
        }
    }
}

@Composable
private fun TrendCard(scores: List<ScorePoint>) {
    val maxScore = scores.maxOfOrNull { it.postScore } ?: 0
    val latest = scores.lastOrNull()?.postScore ?: 0
    val extra = MaterialTheme.kaiqiuColors
    ProfileSectionCard(
        title = "积分趋势",
        subtitle = "最近 ${scores.size} 场 · 最高 $maxScore · 最新 $latest",
    ) {
        Spacer(Modifier.height(2.dp))
        ScoreTrendChart(points = scores)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(extra.brand))
            Text("每场赛后积分（取最近 40 场）", style = MaterialTheme.typography.labelSmall, color = extra.textSubtle)
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    KaiqiuCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
            }
            Spacer(Modifier.height(9.dp))
            content()
        }
    }
}

private fun buildBasicRows(profile: UserProfile): List<Pair<String, String>> = buildList {
    if (profile.genderAge.isNotBlank()) add("性别年龄" to profile.genderAge)
    if (profile.resideProvince.isNotBlank()) add("所在地区" to profile.resideProvince)
    if (profile.background.isNotBlank()) add("专业背景" to profile.background)
    profile.equipment.forEach { (label, value) -> add(label to value) }
}

private fun UserProfile.hasExtraProfileData(): Boolean =
    beatTop3.isNotEmpty() || playedTop3.isNotEmpty() || beatMenTop3.isNotEmpty() ||
        beatWomenTop3.isNotEmpty() || rivals.isNotEmpty() || luckyRivals.isNotEmpty() ||
        cities.isNotEmpty() || oftenPlayers.isNotEmpty() || honors.isNotEmpty()

@Composable
private fun TagsFlow(tags: List<UserTag>) {
    val extra = MaterialTheme.kaiqiuColors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        tags.forEach { tag ->
            val (container, content) = when (tag.etype) {
                "-1" -> extra.dangerSoft to extra.danger
                "1" -> extra.brandSoft to extra.onBrandSoft
                else -> extra.infoSoft to extra.info
            }
            Pill(
                text = "${tag.name} (${tag.count})",
                containerColor = container,
                contentColor = content,
            )
        }
    }
}

@Composable
private fun PlayerArchiveCard(
    profile: UserProfile,
    onOpenUser: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    ProfileSectionCard(title = "选手档案") {
        @Composable
        fun refGroup(title: String, refs: List<NamedRef>) {
            if (refs.isEmpty()) return
            Text(title, style = MaterialTheme.typography.labelMedium, color = extra.textMuted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                refs.forEach { ref ->
                    Surface(
                        onClick = { if (ref.uid.isNotBlank() && ref.uid != "0") onOpenUser(ref.uid) },
                        enabled = ref.uid.isNotBlank() && ref.uid != "0",
                        shape = RoundedCornerShape(50),
                        color = extra.softCard,
                    ) {
                        Text(ref.name, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        refGroup("击败分数最高前三名", profile.beatTop3)
        refGroup("交手分数最高前三名", profile.playedTop3)
        refGroup("击败男子最高前三名", profile.beatMenTop3)
        refGroup("击败女子最高前三名", profile.beatWomenTop3)

        if (profile.rivals.isNotEmpty()) {
            RivalGroup(title = "苦主", rivals = profile.rivals, onOpenUser = onOpenUser, accent = extra.danger)
            Spacer(Modifier.height(11.dp))
        }
        if (profile.luckyRivals.isNotEmpty()) {
            RivalGroup(title = "福星", rivals = profile.luckyRivals, onOpenUser = onOpenUser, accent = extra.brand)
            Spacer(Modifier.height(11.dp))
        }

        if (profile.oftenPlayers.isNotEmpty()) {
            Text("经常交手", style = MaterialTheme.typography.labelMedium, color = extra.textMuted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                profile.oftenPlayers.forEach { name ->
                    Pill(name, extra.softCard, extra.textMuted)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (profile.cities.isNotEmpty()) {
            Text("曾参加比赛城市", style = MaterialTheme.typography.labelMedium, color = extra.textMuted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                profile.cities.forEach { city -> Pill(city, extra.softCard, extra.textMuted) }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (profile.honors.isNotEmpty()) {
            Text("近期荣耀", style = MaterialTheme.typography.labelMedium, color = extra.textMuted, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            profile.honors.forEachIndexed { index, honor ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(enabled = honor.eventId.isNotBlank()) {
                            if (honor.eventId.isNotBlank()) onOpenEvent(honor.eventId)
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = extra.gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = honor.subject.ifBlank { honor.honorTitle.ifBlank { "赛事荣誉" } },
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (honor.eventId.isNotBlank()) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = extra.textSubtle,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (index < profile.honors.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun RivalGroup(
    title: String,
    rivals: List<Rival>,
    onOpenUser: (String) -> Unit,
    accent: Color,
) {
    val extra = MaterialTheme.kaiqiuColors
    Text(title, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    rivals.forEach { rival ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .clickable(enabled = rival.uid.isNotBlank() && rival.uid != "0") {
                    if (rival.uid.isNotBlank() && rival.uid != "0") onOpenUser(rival.uid)
                }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${rival.name}${if (rival.score.isNotBlank()) "（${rival.score}）" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
                if (rival.detail.isNotBlank()) {
                    Spacer(Modifier.height(1.dp))
                    Text(rival.detail, style = MaterialTheme.typography.labelSmall, color = extra.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
internal fun RecentGamesCard(
    uid: String,
    state: UserProfileUiState,
    onOpenUser: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    ProfileSectionCard(
        title = "近期战绩",
        subtitle = if (state.games.isNotEmpty()) "点对手看主页 · 点比分看本场对战" else null,
    ) {
        when {
            state.gamesLoading && state.games.isEmpty() -> {
                LoadingState(modifier = Modifier.fillMaxWidth().height(120.dp), text = "正在加载近期战绩…")
            }
            state.gamesError != null && state.games.isEmpty() -> {
                Text(state.gamesError, style = MaterialTheme.typography.bodySmall, color = extra.danger)
                TextButton(onClick = onRetry) { Text("重新加载战绩") }
            }
            state.games.isEmpty() -> {
                Text(
                    "暂无近期战绩",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
            else -> {
                RecentGamesTable(
                    uid = uid,
                    games = state.games,
                    onOpenUser = onOpenUser,
                    onOpenGame = onOpenGame,
                    onOpenEvent = onOpenEvent,
                )
                Spacer(Modifier.height(8.dp))
                when {
                    state.gamesLoading -> Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("正在加载更多战绩…", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
                    }
                    state.gamesError != null -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(state.gamesError, style = MaterialTheme.typography.bodySmall, color = extra.danger)
                        TextButton(onClick = onRetry) { Text("点击重试") }
                    }
                    state.gamesEndReached -> Text(
                        "—  已显示全部近期战绩  —",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.textSubtle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                    else -> TextButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                        Text("加载更多战绩")
                    }
                }
            }
        }
    }
}

/**
 * Table-style recent games list, following kaiqiu-web / mini-program's
 * "近期战绩" table: 序号 / 球员 / 对手 / 比分 / 变化 / 日期.
 * Opponent names open their player profile, the score pill opens the match
 * detail, and the date opens the event when the API provides those ids.
 */
@Composable
private fun RecentGamesTable(
    uid: String,
    games: List<UserGame>,
    onOpenUser: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extra.softCard)
                    .height(30.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TableHeaderCell("序号", Modifier.width(26.dp), TextAlign.Center)
                TableHeaderCell("球员", Modifier.weight(1f), TextAlign.Start)
                TableHeaderCell("对手", Modifier.weight(1.12f), TextAlign.Start)
                TableHeaderCell("比分", Modifier.width(42.dp), TextAlign.Center)
                TableHeaderCell("变化", Modifier.width(34.dp), TextAlign.Center)
                TableHeaderCell("日期", Modifier.width(62.dp), TextAlign.Center)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            games.forEachIndexed { index, game ->
                RecentGameTableRow(
                    uid = uid,
                    game = game,
                    index = index,
                    onOpenUser = onOpenUser,
                    onOpenGame = onOpenGame,
                    onOpenEvent = onOpenEvent,
                )
                if (index < games.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    modifier: Modifier,
    alignment: TextAlign,
) {
    val extra = MaterialTheme.kaiqiuColors
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 2.dp),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
        color = extra.textMuted,
        fontWeight = FontWeight.SemiBold,
        textAlign = alignment,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun RecentGameTableRow(
    uid: String,
    game: UserGame,
    index: Int,
    onOpenUser: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    val own = game.ownResult(uid)
    val other = game.opponentResult(uid)
    val ownNumber = own.toIntOrNull()
    val otherNumber = other.toIntOrNull()
    val won = ownNumber != null && otherNumber != null && ownNumber > otherNumber
    val lost = ownNumber != null && otherNumber != null && ownNumber < otherNumber
    val scoreText = if (own.isBlank() || other.isBlank()) "—" else "$own:$other"
    val scoreColor = when {
        won -> extra.brand
        lost -> extra.danger
        else -> extra.textMuted
    }
    val scoreBackground = when {
        won -> extra.brandSoft
        lost -> extra.dangerSoft
        else -> extra.softCard
    }
    val changeText = game.ownChange(uid)
    val changeNumber = changeText.toIntOrNull()
    val changeColor = when {
        changeNumber != null && changeNumber > 0 -> extra.brand
        changeNumber != null && changeNumber < 0 -> extra.danger
        else -> extra.textMuted
    }
    val canOpenGame = game.gameId.isNotBlank() && game.flag == "0"
    val canOpenEvent = game.eventId.isNotBlank() && game.eventId != "0"
    val rowBackground = if (index % 2 == 1) extra.softCard.copy(alpha = 0.55f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = extra.textSubtle,
                maxLines = 1,
            )
        }

        // Own side. For doubles, the partner is listed below the main player.
        Column(modifier = Modifier.weight(1f).padding(horizontal = 2.dp)) {
            game.ownPlayers(uid).forEach { player ->
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                )
            }
        }

        // Opponent side — each name is independently tappable to open that player's profile.
        Column(modifier = Modifier.weight(1.12f).padding(horizontal = 2.dp)) {
            game.opponentPlayers(uid).forEach { player ->
                val clickable = player.hasValidUid && player.uid != uid
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = if (clickable) extra.brand else extra.textMuted,
                    fontWeight = if (clickable) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .then(
                            if (clickable) {
                                Modifier.clickable(role = Role.Button) { onOpenUser(player.uid) }
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 1.dp, vertical = 2.dp),
                )
            }
        }

        // Score — a tappable soft pill for singles; opens the concrete match.
        Box(modifier = Modifier.width(42.dp), contentAlignment = Alignment.Center) {
            if (canOpenGame) {
                Surface(
                    onClick = { onOpenGame(game.gameId) },
                    shape = RoundedCornerShape(8.dp),
                    color = scoreBackground,
                    contentColor = scoreColor,
                ) {
                    Text(
                        text = scoreText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 15.sp),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            } else {
                Text(
                    text = scoreText,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 15.sp),
                    color = scoreColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        // Rating change.
        Box(modifier = Modifier.width(34.dp), contentAlignment = Alignment.Center) {
            Text(
                text = if (changeText.isBlank()) "—" else formatSigned(changeText),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = changeColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        // Date — opens the event page, matching the web/mini-program behaviour.
        Box(modifier = Modifier.width(62.dp), contentAlignment = Alignment.Center) {
            val dateText = game.date.take(10).ifBlank { "—" }
            val dateModifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .then(
                    if (canOpenEvent) {
                        Modifier.clickable(role = Role.Button) { onOpenEvent(game.eventId) }
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 1.dp, vertical = 4.dp)
            Text(
                text = dateText,
                modifier = dateModifier,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
                color = if (canOpenEvent) extra.brand else extra.textMuted,
                fontWeight = if (canOpenEvent) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
