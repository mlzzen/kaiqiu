@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kaiqiu.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kaiqiu.app.data.ThemeMode
import com.kaiqiu.app.ui.kaiqiuColors

/** A compact recreation of the paddle-and-ball logo used by the web app. */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    side: Dp = 38.dp,
    shape: Shape = RoundedCornerShape(30),
) {
    Canvas(modifier = modifier.size(side).clip(shape)) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF34D399), Color(0xFF047857)),
                start = Offset.Zero,
                end = Offset(w, h),
            ),
        )
        rotate(degrees = -28f, pivot = Offset(w * 0.46f, h * 0.45f)) {
            drawOval(
                color = Color.White,
                topLeft = Offset(w * 0.24f, h * 0.15f),
                size = Size(w * 0.42f, h * 0.55f),
            )
            drawOval(
                color = Color(0xFF047857).copy(alpha = 0.88f),
                topLeft = Offset(w * 0.32f, h * 0.24f),
                size = Size(w * 0.26f, h * 0.37f),
            )
        }
        drawLine(
            color = Color.White,
            start = Offset(w * 0.54f, h * 0.62f),
            end = Offset(w * 0.80f, h * 0.86f),
            strokeWidth = w * 0.115f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = Color(0xFFFDE047), radius = w * 0.09f, center = Offset(w * 0.79f, h * 0.22f))
        drawCircle(color = Color(0xFFFEF9C3), radius = w * 0.03f, center = Offset(w * 0.76f, h * 0.19f))
    }
}

@Composable
fun BrandLockup(
    modifier: Modifier = Modifier,
    markSize: Dp = 34.dp,
    title: String = "开球网",
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        BrandMark(side = markSize)
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        )
    }
}

@Composable
fun KaiqiuCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = modifier
        .shadow(elevation = 1.dp, shape = shape, clip = false)
        .clip(shape)
        .background(color)
        .border(1.dp, borderColor, shape)
    if (onClick != null) {
        Column(
            modifier = base.clickable(role = Role.Button, onClick = onClick),
            content = content,
        )
    } else {
        Column(modifier = base, content = content)
    }
}

@Composable
fun Pill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    iconSize: Dp = 12.dp,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(iconSize))
            }
            Text(text = text, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

/**
 * Coil image with a lightweight branded fallback underneath. Keeping the fallback
 * in the layout instead of using subcomposition makes long lists cheap to scroll.
 */
@Composable
fun PosterImage(
    url: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    fallbackIconSize: Dp = 56.dp,
) {
    val extra = MaterialTheme.kaiqiuColors
    val context = LocalContext.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.linearGradient(listOf(extra.brandSoft, extra.softCard))),
        )
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = extra.brand.copy(alpha = 0.07f),
                radius = size.minDimension * 0.38f,
                center = Offset(size.width * 0.86f, size.height * 0.18f),
            )
            drawCircle(
                color = extra.brand.copy(alpha = 0.05f),
                radius = size.minDimension * 0.24f,
                center = Offset(size.width * 0.12f, size.height * 0.92f),
            )
        }
        Icon(
            imageVector = Icons.Rounded.SportsTennis,
            contentDescription = null,
            tint = extra.brand.copy(alpha = 0.30f),
            modifier = Modifier.size(fallbackIconSize),
        )
        if (url.isNotBlank()) {
            val request = remember(url) {
                ImageRequest.Builder(context).data(url).crossfade(true).build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
fun InitialAvatar(
    name: String,
    imageUrl: String? = null,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val extra = MaterialTheme.kaiqiuColors
    val palette = listOf(
        extra.brandSoft to extra.onBrandSoft,
        extra.infoSoft to extra.info,
        extra.warningSoft to extra.warning,
        extra.goldSoft to extra.gold,
        extra.successSoft to extra.success,
    )
    val (background, foreground) = palette[(name.hashCode().let { if (it < 0) -it else it }) % palette.size]
    val initial = name.trim().firstOrNull()?.toString()?.uppercase() ?: "球"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            color = foreground,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.38f).sp,
        )
        if (!imageUrl.isNullOrBlank()) {
            val context = LocalContext.current
            val request = remember(imageUrl) {
                ImageRequest.Builder(context).data(imageUrl).crossfade(true).build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    text: String = "正在加载…",
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            modifier = Modifier.size(30.dp),
            strokeWidth = 3.dp,
        )
        Spacer(Modifier.height(12.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "加载失败",
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(shape = CircleShape, color = extra.dangerSoft) {
            Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = extra.danger, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text("重新加载")
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val extra = MaterialTheme.kaiqiuColors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 38.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(shape = CircleShape, color = extra.brandSoft) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = extra.brand, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun KaiqiuTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(54.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "返回")
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            actions()
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        action?.invoke()
    }
}

@Composable
fun ThemeModeDialog(
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("外观模式", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSelect(mode) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = current == mode, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}
