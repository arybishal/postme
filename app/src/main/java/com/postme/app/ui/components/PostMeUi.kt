package com.postme.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.ui.platformIcon
import com.postme.app.ui.theme.PostMeColors

object PostMeMotion {
    val SoftSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val SnappySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val SizeSpring = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

fun Modifier.softPressScale(
    pressedScale: Float = 0.96f,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = PostMeMotion.SnappySpring,
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

data class ScheduleCardColors(
    val background: Color,
    val content: Color,
    val subtext: Color
)

fun scheduleCardPalette(index: Int): ScheduleCardColors {
    return when (index % 4) {
        0 -> ScheduleCardColors(
            background = PostMeColors.Amber,
            content = PostMeColors.Black,
            subtext = PostMeColors.Black.copy(alpha = 0.78f)
        )
        1 -> ScheduleCardColors(
            background = PostMeColors.Periwinkle,
            content = PostMeColors.White,
            subtext = PostMeColors.White.copy(alpha = 0.86f)
        )
        2 -> ScheduleCardColors(
            background = PostMeColors.Mint,
            content = PostMeColors.White,
            subtext = PostMeColors.White.copy(alpha = 0.88f)
        )
        else -> ScheduleCardColors(
            background = PostMeColors.Coral,
            content = PostMeColors.White,
            subtext = PostMeColors.White.copy(alpha = 0.88f)
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionOneIcon: ImageVector? = null,
    actionOneDescription: String? = null,
    onActionOneClick: (() -> Unit)? = null,
    actionTwoIcon: ImageVector? = null,
    actionTwoDescription: String? = null,
    onActionTwoClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = PostMeColors.Black
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (actionOneIcon != null && onActionOneClick != null) {
                CircleIconButton(
                    icon = actionOneIcon,
                    contentDescription = actionOneDescription.orEmpty(),
                    onClick = onActionOneClick
                )
            }
            if (actionTwoIcon != null && onActionTwoClick != null) {
                CircleIconButton(
                    icon = actionTwoIcon,
                    contentDescription = actionTwoDescription.orEmpty(),
                    onClick = onActionTwoClick
                )
            }
        }
    }
}

@Composable
fun DetailHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIconButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Back",
            onClick = onBack
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = PostMeColors.Black
        )
        Spacer(Modifier.size(40.dp))
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = PostMeColors.SurfaceSubtle,
    tint: Color = PostMeColors.Black,
    size: Dp = 40.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = container,
        modifier = modifier
            .size(size)
            .softPressScale(0.92f, interactionSource)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size * 0.46f)
            )
        }
    }
}

@Composable
fun DiagonalActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    container: Color = PostMeColors.White,
    tint: Color = PostMeColors.Black,
    contentDescription: String = "Open"
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = container,
        modifier = modifier
            .size(size)
            .softPressScale(0.92f, interactionSource)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.NorthEast,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size * 0.46f)
            )
        }
    }
}

@Composable
fun PostMeCard(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    container: Color = PostMeColors.SurfaceSubtle,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .softPressScale(0.98f, interactionSource)
    } else {
        modifier.fillMaxWidth()
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            color = container,
            shape = RoundedCornerShape(24.dp),
            border = border,
            modifier = cardModifier
        ) {
            Column(
                modifier = Modifier.padding(padding),
                content = content
            )
        }
    } else {
        Surface(
            color = container,
            shape = RoundedCornerShape(24.dp),
            border = border,
            modifier = cardModifier
        ) {
            Column(
                modifier = Modifier.padding(padding),
                content = content
            )
        }
    }
}

@Composable
fun Pill(
    text: String,
    background: Color,
    color: Color = PostMeColors.Black,
    modifier: Modifier = Modifier
) {
    Surface(color = background, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun CoralSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.scale(0.84f),
        colors = SwitchDefaults.colors(
            checkedThumbColor = PostMeColors.White,
            checkedTrackColor = PostMeColors.Coral,
            checkedBorderColor = PostMeColors.Coral,
            uncheckedThumbColor = PostMeColors.White,
            uncheckedTrackColor = Color(0xFFE0E0E5),
            uncheckedBorderColor = Color(0xFFE0E0E5)
        )
    )
}

@Composable
fun SectionTitle(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (actionLabel != null && onAction != null) {
            val interactionSource = remember { MutableInteractionSource() }
            Surface(
                onClick = onAction,
                interactionSource = interactionSource,
                color = PostMeColors.CoralSoft,
                shape = RoundedCornerShape(50),
                modifier = Modifier.softPressScale(0.95f, interactionSource)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PostMeColors.Coral,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun PlatformBadge(
    iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    container: Color = PostMeColors.White
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .background(container, CircleShape)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = Color.Unspecified,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun OverlappingPlatformBadges(
    accounts: List<ChannelAccountEntity>,
    ringColor: Color,
    textColor: Color = PostMeColors.White,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 26.dp,
    maxVisible: Int = 3
) {
    if (accounts.isEmpty()) return
    val visible = accounts.take(maxVisible)
    val overflow = accounts.size - visible.size
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(badgeSize + (visible.size - 1) * (badgeSize * 0.62f))
        ) {
            visible.forEachIndexed { index, account ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = index * (badgeSize * 0.62f))
                        .size(badgeSize)
                        .background(PostMeColors.White, CircleShape)
                        .border(1.5.dp, ringColor, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(platformIcon(account.platform)),
                        contentDescription = account.platform.displayName,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(badgeSize * 0.54f)
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (overflow > 0) {
                "+$overflow Channels"
            } else {
                "${accounts.size} ${if (accounts.size == 1) "Channel" else "Channels"}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    PostMeCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun IconTile(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    container: Color = PostMeColors.CoralSoft,
    tint: Color = PostMeColors.Coral,
    size: Dp = 38.dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .background(container, RoundedCornerShape(12.dp))
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}
