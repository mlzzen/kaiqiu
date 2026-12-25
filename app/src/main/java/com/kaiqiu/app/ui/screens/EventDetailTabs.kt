@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiqiu.app.data.BracketGame
import com.kaiqiu.app.data.BracketRound
import com.kaiqiu.app.data.EventItem
import com.kaiqiu.app.data.GroupMember
import com.kaiqiu.app.data.GroupResultRow
import com.kaiqiu.app.data.HonorRow
import com.kaiqiu.app.data.ResultsData
import com.kaiqiu.app.data.ScheduleData
import com.kaiqiu.app.data.ScoreChange
import com.kaiqiu.app.ui.components.EmptyState
import com.kaiqiu.app.ui.components.Pill
import com.kaiqiu.app.ui.formatEpochTime
import com.kaiqiu.app.ui.formatSigned
import com.kaiqiu.app.ui.kaiqiuColors

@Composable
fun ScheduleSection(
    data: ScheduleData,
    item: EventItem?,
    onOpenUser: (String) -> Unit,
) {
    val groups = data.groups.withIndex().filter { it.value.isNotEmpty() }
    if (groups.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.CalendarMonth,
            title = "赛程尚未公布",
            message = "分组和开赛时间会在赛事准备完成后公布",
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    val extra = MaterialTheme.kaiqiuColors
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
        Text("分组赛程", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(
            text = buildString {
                append("按台号查看分组名单与开赛时间")
                val qual = item?.qualifyCount ?: 0
                if (qual > 0) append(" · 小组出线 $qual 人")
            },
            style = MaterialTheme.typography.bodySmall,
            color = extra.textMuted,
        )
        Spacer(Modifier.height(11.dp))
        groups.forEachIndexed { displayIndex, (originalIndex, members) ->
            key("schedule_group_${item?.id.orEmpty()}_$originalIndex") {
                ScheduleGroupCard(
                    index = originalIndex,
                    members = members,
                    tableNumber = data.tableNumbers.getOrNull(originalIndex),
                    fallbackTime = data.startTimes.getOrNull(originalIndex),
                    onOpenUser = onOpenUser,
                )
            }
            if (displayIndex < groups.lastIndex) Spacer(Modifier.height(11.dp))
        }
    }
}

@Composable
private fun ScheduleGroupCard(
    index: Int,
    members: List<GroupMember>,
    tableNumber: String?,
    fallbackTime: String?,
    onOpenUser: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    val table = tableNumber?.takeIf { it.isNotBlank() } ?: (index + 1).toString()
    val startTime = formatEpochTime(members.firstNotNullOfOrNull { it.startTime }) .ifBlank { fallbackTime.orEmpty() }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extra.softCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("第${table}台", extra.brand, Color.White)
                if (startTime.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = extra.textMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("$startTime 开赛", style = MaterialTheme.typography.labelMedium, color = extra.textMuted)
                }
                Spacer(Modifier.weight(1f))
                Text("${members.size} 人", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    members.forEachIndexed { memberIndex, member ->
                        val canOpen = member.uid.isNotBlank() && member.uid != "0"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (canOpen) Modifier.clickable { onOpenUser(member.uid) } else Modifier)
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${memberIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.textSubtle,
                                modifier = Modifier.width(18.dp),
                            )
                            Text(
                                text = member.displayName.ifBlank { "选手" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (canOpen) {
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = extra.textSubtle,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        if (memberIndex < members.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResultsSection(
    data: ResultsData,
    item: EventItem?,
    onOpenUser: (String) -> Unit,
    onOpenGame: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    val groups = data.groups.withIndex().filter { it.value.isNotEmpty() }
    val rounds = data.knockoutRounds
    val extraRounds = data.extraRounds
    if (!data.hasAny) {
        EmptyState(
            icon = Icons.Rounded.EmojiEvents,
            title = "暂无成绩信息",
            message = "比赛开始并录入比分后，这里会显示小组循环赛与淘汰赛结果",
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
        if (groups.isNotEmpty()) {
            Text("小组循环赛", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            val qual = item?.qualifyCount ?: 0
            Text(
                text = if (qual > 0) "红色名次为小组出线选手 · 左右滑动查看完整对阵" else "左右滑动查看完整对阵表",
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted,
            )
            Spacer(Modifier.height(9.dp))
            groups.forEachIndexed { displayIndex, (originalIndex, group) ->
                key("result_group_${item?.id.orEmpty()}_$originalIndex") {
                    GroupResultCard(
                        group = group,
                        groupNumber = originalIndex + 1,
                        qualCount = qual,
                        onOpenUser = onOpenUser,
                    )
                }
                if (displayIndex < groups.lastIndex) Spacer(Modifier.height(11.dp))
            }
            if (rounds.isNotEmpty() || extraRounds.isNotEmpty()) Spacer(Modifier.height(16.dp))
        }
        if (rounds.isNotEmpty()) {
            Text("淘汰赛对阵", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            BracketRounds(rounds = rounds, onOpenUser = onOpenUser, onOpenGame = onOpenGame)
            if (extraRounds.isNotEmpty()) Spacer(Modifier.height(14.dp))
        }
        if (extraRounds.isNotEmpty()) {
            Text("附加赛", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            BracketRounds(rounds = extraRounds, onOpenUser = onOpenUser, onOpenGame = onOpenGame)
        }
    }
}

@Composable
private fun GroupResultCard(
    group: List<GroupResultRow>,
    groupNumber: Int,
    qualCount: Int,
    onOpenUser: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extra.softCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("第${groupNumber}台", extra.brand, Color.White)
                Spacer(Modifier.width(8.dp))
                Text("小组循环赛", style = MaterialTheme.typography.labelMedium, color = extra.textMuted)
                Spacer(Modifier.weight(1f))
                Text("${group.size} 人", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
            ) {
                Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    GroupResultTable(
                        group = group,
                        qualCount = qualCount,
                        onOpenUser = onOpenUser,
                    )
                }
            }
        }
    }
}

private val nameColumnWidth: Dp = 110.dp
private val resultCellWidth: Dp = 44.dp
private val totalColumnWidth: Dp = 42.dp
private val rankColumnWidth: Dp = 40.dp
private val resultRowHeight: Dp = 40.dp

@Composable
private fun GroupResultTable(
    group: List<GroupResultRow>,
    qualCount: Int,
    onOpenUser: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(modifier = Modifier) {
        Row(
            modifier = Modifier.height(36.dp).background(extra.softCard),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TableHeaderCell("选手", nameColumnWidth, TextAlign.Start)
            for (i in group.indices) {
                TableHeaderCell("${i + 1}", resultCellWidth, TextAlign.Center)
            }
            TableHeaderCell("积分", totalColumnWidth, TextAlign.Center)
            TableHeaderCell("名次", rankColumnWidth, TextAlign.Center)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        group.forEachIndexed { rowIndex, row ->
            val rowBackground = if (rowIndex % 2 == 1) extra.softCard.copy(alpha = 0.55f) else Color.Transparent
            Row(
                modifier = Modifier.background(rowBackground),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val canOpen = row.uid.isNotBlank() && row.uid != "0"
                Row(
                    modifier = Modifier
                        .width(nameColumnWidth)
                        .height(resultRowHeight)
                        .then(if (canOpen) Modifier.clickable { onOpenUser(row.uid) } else Modifier)
                        .padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${rowIndex + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = extra.textSubtle,
                        modifier = Modifier.width(14.dp),
                    )
                    Text(
                        text = row.displayName.ifBlank { "选手" },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                for (columnIndex in group.indices) {
                    val other = group[columnIndex]
                    val pairKey = "${row.viewId}:${other.viewId}"
                    val rawScore = row.games[pairKey]?.trim().orEmpty()
                    val selfCell = columnIndex == rowIndex
                    val win = !selfCell && isWinningCell(row, pairKey, rawScore)
                    Box(
                        modifier = Modifier
                            .width(resultCellWidth)
                            .height(resultRowHeight)
                            .background(if (selfCell) extra.softCard else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (selfCell) "—" else rawScore.ifBlank { "·" },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = if (win) extra.brand else extra.textMuted,
                            fontWeight = if (win) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
                Box(
                    modifier = Modifier.width(totalColumnWidth).height(resultRowHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = row.score.ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                val rankValue = row.rank.toIntOrNull()
                val qualified = qualCount > 0 && rankValue != null && rankValue in 1..qualCount
                Box(
                    modifier = Modifier.width(rankColumnWidth).height(resultRowHeight).background(extra.softCard),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = row.rank.ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        fontWeight = if (qualified) FontWeight.Bold else FontWeight.Medium,
                        color = if (qualified) extra.danger else extra.textMuted,
                    )
                }
            }
            if (rowIndex < group.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    width: Dp,
    alignment: TextAlign,
) {
    val extra = MaterialTheme.kaiqiuColors
    Box(
        modifier = Modifier.width(width).height(36.dp).padding(horizontal = 3.dp),
        contentAlignment = when (alignment) {
            TextAlign.Start -> Alignment.CenterStart
            else -> Alignment.Center
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = extra.textMuted,
            textAlign = alignment,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun isWinningCell(row: GroupResultRow, pairKey: String, rawScore: String): Boolean {
    val color = row.colors[pairKey]
    if (color != null) return color == 1
    val parts = rawScore.split(":")
    if (parts.size != 2) return false
    val left = parts[0].trim()
    val right = parts[1].trim()
    val leftNumber = left.toIntOrNull()
    val rightNumber = right.toIntOrNull()
    if (leftNumber != null && rightNumber != null) return leftNumber > rightNumber
    if (right.contains("wo", ignoreCase = true) || right.contains("弃")) return true
    return false
}

@Composable
private fun BracketRounds(
    rounds: List<BracketRound>,
    onOpenUser: (String) -> Unit,
    onOpenGame: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        rounds.forEach { round ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        text = round.roundName.ifBlank { if (round.isExtra) "附加赛" else "淘汰赛" },
                        containerColor = if (round.isExtra) extra.warningSoft else extra.infoSoft,
                        contentColor = if (round.isExtra) extra.warning else extra.info,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text("${round.games.size} 场", style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                }
                Spacer(Modifier.height(7.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        round.games.forEachIndexed { index, game ->
                            BracketGameRow(game = game, onOpenUser = onOpenUser, onOpenGame = onOpenGame)
                            if (index < round.games.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketGameRow(
    game: BracketGame,
    onOpenUser: (String) -> Unit,
    onOpenGame: (String) -> Unit,
) {
    val winner = game.winnerSide
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BracketPlayerRow(
                name = game.username1.ifBlank { game.realname1 }.ifBlank { "待定" },
                result = game.result1,
                winner = winner == 1,
                onClick = if (game.uid1.isNotBlank() && game.uid1 != "0") {
                    { onOpenUser(game.uid1) }
                } else {
                    null
                },
            )
            Spacer(Modifier.height(3.dp))
            BracketPlayerRow(
                name = game.username2.ifBlank { game.realname2 }.ifBlank { "待定" },
                result = game.result2,
                winner = winner == 2,
                onClick = if (game.uid2.isNotBlank() && game.uid2 != "0") {
                    { onOpenUser(game.uid2) }
                } else {
                    null
                },
            )
        }
        if (game.gameId.isNotBlank()) {
            IconButton(onClick = { onOpenGame(game.gameId) }, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "查看对战详情",
                    tint = MaterialTheme.kaiqiuColors.textSubtle,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun BracketPlayerRow(
    name: String,
    result: String,
    winner: Boolean,
    onClick: (() -> Unit)?,
) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(if (winner) extra.brand else Color.Transparent),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (winner) FontWeight.SemiBold else FontWeight.Normal,
            color = if (winner) MaterialTheme.colorScheme.onSurface else extra.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = result.ifBlank { "—" },
            style = MaterialTheme.typography.labelMedium,
            color = if (winner) extra.brand else extra.textMuted,
            fontWeight = if (winner) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
fun HonorsSection(
    rows: List<HonorRow>,
    onOpenUser: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    if (rows.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.EmojiEvents,
            title = "暂无获奖信息",
            message = "比赛结束后将在这里公布各组别名次",
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        rows.forEachIndexed { index, row ->
            val (container, content) = honorColors(row.honor)
            val singleClickable = row.members.isEmpty() && row.uid.isNotBlank() && row.uid != "0"
            Surface(
                onClick = { onOpenUser(row.uid) },
                enabled = singleClickable,
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(42.dp).clip(CircleShape).background(container),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = row.displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(Modifier.width(6.dp))
                            Pill(row.honor.ifBlank { "荣誉" }, container, content)
                        }
                        if (row.members.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                row.members.forEach { member ->
                                    val uidValid = member.uid.isNotBlank() && member.uid != "0"
                                    Surface(
                                        onClick = { onOpenUser(member.uid) },
                                        enabled = uidValid,
                                        shape = RoundedCornerShape(50),
                                        color = extra.softCard,
                                    ) {
                                        Text(
                                            text = member.name.ifBlank { "队员" },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        } else if (row.uid.isNotBlank() && row.uid != "0") {
                            Spacer(Modifier.height(3.dp))
                            Text("点击查看选手主页", style = MaterialTheme.typography.labelSmall, color = extra.textSubtle)
                        }
                    }
                    if (singleClickable) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = extra.textSubtle,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun honorColors(honor: String): Pair<Color, Color> {
    val extra = MaterialTheme.kaiqiuColors
    return when {
        honor.contains("冠军") || honor.contains("第一名") || honor.contains("1") -> extra.goldSoft to extra.gold
        honor.contains("亚军") || honor.contains("第二名") || honor.contains("2") -> {
            MaterialTheme.colorScheme.secondaryContainer to extra.silver
        }
        honor.contains("季军") || honor.contains("第三名") || honor.contains("3") -> extra.warningSoft to extra.bronze
        else -> extra.brandSoft to extra.onBrandSoft
    }
}

@Composable
fun ScoreChangesSection(
    rows: List<ScoreChange>,
    onOpenUser: (String) -> Unit,
) {
    val extra = MaterialTheme.kaiqiuColors
    if (rows.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Timeline,
            title = "暂无积分变化",
            message = "积分计算完成后，这里会显示赛前、赛后积分和变化",
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
        Text("积分变化", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text("按选手查看本场赛事的积分变化", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
        Spacer(Modifier.height(9.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().background(extra.softCard).padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("选手", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                    Text("赛前", modifier = Modifier.width(42.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                    Text("赛后", modifier = Modifier.width(42.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                    Text("变化", modifier = Modifier.width(54.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = extra.textMuted)
                }
                rows.forEachIndexed { index, row ->
                    val canOpen = row.uid.isNotBlank() && row.uid != "0"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (canOpen) Modifier.clickable { onOpenUser(row.uid) } else Modifier)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = row.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = row.preScore.ifBlank { "—" },
                            modifier = Modifier.width(42.dp),
                            textAlign = TextAlign.End,
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textMuted,
                        )
                        Text(
                            text = row.postScore.ifBlank { "—" },
                            modifier = Modifier.width(42.dp),
                            textAlign = TextAlign.End,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Box(modifier = Modifier.width(54.dp), contentAlignment = Alignment.CenterEnd) {
                            val change = row.changeInt
                            val (container, content) = when {
                                change == null -> extra.softCard to extra.textMuted
                                change > 0 -> extra.successSoft to extra.success
                                change < 0 -> extra.dangerSoft to extra.danger
                                else -> extra.softCard to extra.textMuted
                            }
                            Pill(
                                text = if (row.change.isBlank()) "—" else formatSigned(row.change),
                                containerColor = container,
                                contentColor = content,
                            )
                        }
                    }
                    if (index < rows.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        }
    }
}
