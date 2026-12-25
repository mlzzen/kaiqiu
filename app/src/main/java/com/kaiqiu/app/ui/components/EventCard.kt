@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kaiqiu.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiqiu.app.data.EventState
import com.kaiqiu.app.data.EventSummary
import com.kaiqiu.app.ui.formatCount
import com.kaiqiu.app.ui.formatDistanceLabel
import com.kaiqiu.app.ui.formatEventDate
import com.kaiqiu.app.ui.kaiqiuColors

@Composable
fun EventStatusBadge(
    status: String,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    val state = EventState.from(status)
    val (background, foreground) = when (state) {
        EventState.OPEN -> extra.brand to Color.White
        EventState.LIVE -> extra.info to Color.White
        EventState.ENDED -> extra.textMuted to Color.White
        EventState.OTHER -> extra.warning to Color.White
    }
    Pill(
        text = status.ifBlank { "待定" },
        containerColor = background,
        contentColor = foreground,
        modifier = modifier,
    )
}

/**
 * Compact horizontal event card shared by the Home feed and Search results —
 * modeled after the mobile mini-program: poster on the left, title / status /
 * time / venue / distance / views / participants on the right. Shows roughly
 * twice as many events per screen as a large 16:9 poster card.
 */
@Composable
fun EventCard(
    event: EventSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    val distanceLabel = formatDistanceLabel(event.distance, event.juliKm)
    KaiqiuCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(98.dp)
                    .height(100.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                PosterImage(
                    url = event.posterUrl,
                    modifier = Modifier.matchParentSize(),
                    contentDescription = event.title,
                    fallbackIconSize = 34.dp,
                )
                Pill(
                    text = event.city.ifBlank { "赛事" },
                    containerColor = extra.brand,
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title.ifBlank { "未命名赛事" },
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = formatEventDate(event.startTime),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                        color = extra.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    EventStatusBadge(status = event.status)
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Rounded.Place,
                        contentDescription = null,
                        tint = extra.textSubtle,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = event.arenaName.ifBlank { event.city.ifBlank { "地点待定" } },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = extra.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = distanceLabel.ifBlank { event.label.ifBlank { "开球网赛事" } },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                        color = extra.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.Visibility,
                        contentDescription = "浏览",
                        tint = extra.textSubtle,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = formatCount(event.viewCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                        color = extra.textMuted,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extra.brandSoft,
                        contentColor = extra.onBrandSoft,
                    ) {
                        Text(
                            text = "${event.memberCount}人参加",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonBox(
    modifier: Modifier,
    color: Color,
    radius: Int = 8,
) {
    Box(modifier = modifier.clip(RoundedCornerShape(radius)).background(color))
}

@Composable
fun EventCardSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eventSkeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900), RepeatMode.Reverse),
        label = "alpha",
    )
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f * alpha + 0.04f)
    KaiqiuCard(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonBox(
                modifier = Modifier.width(98.dp).height(100.dp),
                color = color,
                radius = 12,
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                SkeletonBox(Modifier.fillMaxWidth(0.9f).height(18.dp), color, radius = 6)
                Spacer(Modifier.height(7.dp))
                SkeletonBox(Modifier.fillMaxWidth(0.58f).height(18.dp), color, radius = 6)
                Spacer(Modifier.height(11.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBox(Modifier.width(112.dp).height(16.dp), color, radius = 5)
                    Spacer(Modifier.weight(1f))
                    SkeletonBox(Modifier.width(54.dp).height(20.dp), color, radius = 10)
                }
                Spacer(Modifier.height(8.dp))
                SkeletonBox(Modifier.fillMaxWidth(0.72f).height(14.dp), color, radius = 5)
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBox(Modifier.width(72.dp).height(14.dp), color, radius = 5)
                    Spacer(Modifier.weight(1f))
                    SkeletonBox(Modifier.width(38.dp).height(14.dp), color, radius = 5)
                    Spacer(Modifier.width(6.dp))
                    SkeletonBox(Modifier.width(58.dp).height(18.dp), color, radius = 9)
                }
            }
        }
    }
}
