package com.reelguard.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelguard.app.core.model.LimitStatus
import com.reelguard.app.ui.theme.RgColors

@Composable
fun RgCard(
    modifier: Modifier = Modifier,
    borderColor: Color = RgColors.SurfaceBorder,
    backgroundColor: Color = RgColors.Surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = RgColors.TextMuted,
        modifier = modifier
    )
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    backgroundColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun statusColor(status: LimitStatus): Color = when (status) {
    LimitStatus.OK -> RgColors.AccentTeal
    LimitStatus.WARNING_FIRST -> RgColors.WarningAmber
    LimitStatus.WARNING_SECOND -> Color(0xFFFB923C)
    LimitStatus.LIMIT_REACHED -> RgColors.DangerRose
    LimitStatus.PAUSED -> RgColors.AccentBlue
}

@Composable
fun RgLinearProgress(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val clamped by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "linear_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(RgColors.SurfaceElevated)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
fun ScreenTimeGauge(
    percentUsed: Float,
    centerTitle: String,
    centerSubtitle: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp
) {
    val sweep by animateFloatAsState(
        targetValue = (percentUsed.coerceIn(0f, 100f) / 100f) * 260f,
        animationSpec = tween(700),
        label = "gauge_sweep"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val stroke = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = RgColors.SurfaceElevated,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = color,
                startAngle = 140f,
                sweepAngle = sweep,
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = RgColors.TextPrimary
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = RgColors.TextSecondary
            )
        }
    }
}

@Composable
fun PermissionBanner(
    missingText: String,
    onFixClick: () -> Unit
) {
    RgCard(
        borderColor = RgColors.WarningAmber.copy(alpha = 0.5f),
        backgroundColor = Color(0xFF1E1910),
        onClick = onFixClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = RgColors.WarningAmber,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Action Needed",
                    style = MaterialTheme.typography.labelLarge,
                    color = RgColors.WarningAmber
                )
                Text(
                    text = missingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = RgColors.TextSecondary
                )
            }
            Text(
                text = "Fix",
                style = MaterialTheme.typography.labelLarge,
                color = RgColors.WarningAmber
            )
        }
    }
}

@Composable
fun PinKeypad(
    enteredLength: Int,
    maxLength: Int = 6,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    submitLabel: String = "Confirm",
    submitEnabled: Boolean = enteredLength >= 4,
    errorText: String? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        // Dots indicator
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            repeat(maxLength) { idx ->
                val filled = idx < enteredLength
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) RgColors.AccentTeal else RgColors.SurfaceElevated)
                        .border(
                            1.5.dp,
                            if (filled) RgColors.AccentTeal else RgColors.SurfaceBorder,
                            CircleShape
                        )
                )
            }
        }

        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = RgColors.DangerRose,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else {
            Spacer(Modifier.height(16.dp))
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(Modifier.size(66.dp))
                        "DEL" -> Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(RgColors.SurfaceElevated)
                                .clickable(onClick = onBackspace),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = RgColors.TextPrimary
                            )
                        }
                        else -> Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(RgColors.SurfaceElevated)
                                .border(1.dp, RgColors.SurfaceBorder, CircleShape)
                                .clickable { onDigit(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RgColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onSubmit,
            enabled = submitEnabled,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RgColors.AccentTeal,
                contentColor = RgColors.Background
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(text = submitLabel, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SimpleBarChart(
    labels: List<String>,
    values: List<Float>,
    barColor: Color,
    goalLineValue: Float? = null,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(
        values.maxOrNull() ?: 1f,
        goalLineValue ?: 0f,
        1f
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            if (values.isEmpty()) return@Canvas
            val n = values.size
            val slotW = size.width / n.toFloat()
            val barW = (slotW * 0.56f).coerceIn(6f, 44f)

            if (goalLineValue != null && goalLineValue > 0f) {
                val y = size.height - ((goalLineValue / maxVal) * size.height * 0.9f)
                drawLine(
                    color = RgColors.WarningAmber.copy(alpha = 0.65f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.5f
                )
            }

            values.forEachIndexed { idx, v ->
                val ratio = (v / maxVal).coerceIn(0f, 1f)
                val h = (ratio * size.height * 0.9f).coerceAtLeast(if (v > 0f) 6f else 2f)
                val x = idx * slotW + (slotW - barW) / 2f
                val y = size.height - h
                val effectiveColor = if (goalLineValue != null && v > goalLineValue) {
                    RgColors.DangerRose
                } else {
                    barColor
                }
                drawRoundRect(
                    color = effectiveColor,
                    topLeft = Offset(x, y),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (labels.size <= 7) {
                labels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = RgColors.TextMuted
                    )
                }
            } else {
                Text(labels.first(), style = MaterialTheme.typography.bodySmall, color = RgColors.TextMuted)
                Text(labels[labels.size / 2], style = MaterialTheme.typography.bodySmall, color = RgColors.TextMuted)
                Text(labels.last(), style = MaterialTheme.typography.bodySmall, color = RgColors.TextMuted)
            }
        }
    }
}

@Composable
fun PaceholdBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.17f
        val barH = h * 0.44f
        val barY = h * 0.22f
        val radius = CornerRadius(barW / 2f, barW / 2f)

        drawRoundRect(
            color = RgColors.AccentTeal,
            topLeft = Offset(w * 0.26f, barY),
            size = Size(barW, barH),
            cornerRadius = radius
        )
        drawRoundRect(
            color = RgColors.AccentTeal,
            topLeft = Offset(w * 0.57f, barY),
            size = Size(barW, barH),
            cornerRadius = radius
        )
        drawArc(
            color = RgColors.TextPrimary,
            startAngle = 22f,
            sweepAngle = 136f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.42f),
            size = Size(w * 0.68f, h * 0.36f),
            style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
        )
    }
}

