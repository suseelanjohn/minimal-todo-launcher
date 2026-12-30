package com.example.minimallauncher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HalfMoonRotaryWheel(
    ezraEnabled: Boolean,
    isEzraListening: Boolean,
    isEzraSpeaking: Boolean,
    ezraRmsLevel: Float,
    pulseScale: Float,
    hasCustomApp: Boolean,
    customAppLabel: String,
    onEzraClick: () -> Unit,
    onEzraLongClick: () -> Unit,
    onSearchClick: () -> Unit,
    onDialerClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onBrowserClick: () -> Unit,
    onCustomAppClick: () -> Unit,
    onCustomAppLongClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val g = LocalEzraGlass.current
    val scope = rememberCoroutineScope()

    // 6 Slots around 360° -> 3 slots visible across the sleek low-profile arch
    val slotIds = remember(ezraEnabled) {
        if (ezraEnabled) {
            listOf("EZRA", "SEARCH", "MESSAGES", "BROWSER", "CUSTOM", "DIALER")
        } else {
            listOf("SEARCH", "MESSAGES", "BROWSER", "CUSTOM", "DIALER", "SEARCH")
        }
    }
    val slotCount = slotIds.size
    val stepDeg = 360f / slotCount

    val rotationDeg = remember { Animatable(0f) }
    var lastSnappedIndex by remember { mutableIntStateOf(0) }

    fun normalizedIndex(deg: Float): Int {
        val raw = ((-deg) / stepDeg).roundToInt()
        return ((raw % slotCount) + slotCount) % slotCount
    }

    fun slotShortLabel(slotId: String): String = when (slotId) {
        "EZRA" -> if (isEzraListening) "LISTEN" else "EZRA"
        "SEARCH" -> "SEARCH"
        "DIALER" -> "PHONE"
        "MESSAGES" -> "MAIL"
        "BROWSER" -> "WEB"
        "CUSTOM" -> customAppLabel.uppercase(Locale.ENGLISH).take(7)
        else -> ""
    }

    BoxWithConstraints(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxWidth()
            .height(118.dp)
            .clipToBounds()
            .pointerInput(slotCount) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val targetStep = (rotationDeg.value / stepDeg).roundToInt() * stepDeg
                        scope.launch {
                            rotationDeg.animateTo(
                                targetValue = targetStep,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            )
                        }
                    },
                    onDragCancel = {
                        val targetStep = (rotationDeg.value / stepDeg).roundToInt() * stepDeg
                        scope.launch {
                            rotationDeg.animateTo(
                                targetStep,
                                spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)
                            )
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val newDeg = rotationDeg.value + (dragAmount * 0.34f)
                        scope.launch {
                            rotationDeg.snapTo(newDeg)
                        }
                        val idx = normalizedIndex(newDeg)
                        if (idx != lastSnappedIndex) {
                            lastSnappedIndex = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            }
    ) {
        val domeHeightDp = 118.dp
        // Wider virtual radius with pivot tucked below the bottom bezel -> gentle edge-to-edge arch, zero side gap
        val outerRadiusDp = maxWidth * 0.78f
        val pivotBelowBottomDp = (outerRadiusDp - domeHeightDp + 2.dp).coerceAtLeast(10.dp)
        val itemRingRadiusDp = outerRadiusDp - 44.dp
        val visualSlotSpreadDeg = 32f // Maps each 60° logical step to a crisp 32° visual arc so 3 slots fit cleanly edge-to-edge

        // 1. Low-Profile Full-Width Arch + Rotating Radial Dividers + Active Center Spotlight
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(domeHeightDp)
        ) {
            val outerR = outerRadiusDp.toPx()
            val cx = size.width / 2f
            val cy = size.height + pivotBelowBottomDp.toPx()
            val centerPt = Offset(cx, cy)

            // Outer dark charcoal arch fill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(g.glassSurfaceElevated, g.glassSurface),
                    center = centerPt,
                    radius = outerR
                ),
                radius = outerR,
                center = centerPt
            )

            // Subtle spotlight highlight on the active top-center sector
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(
                        g.accentEmerald.copy(alpha = 0.22f),
                        g.accentEmerald.copy(alpha = 0.02f)
                    ),
                    center = Offset(cx, size.height * 0.35f),
                    radius = outerR * 0.42f
                ),
                startAngle = -90f - (visualSlotSpreadDeg / 2f),
                sweepAngle = visualSlotSpreadDeg,
                useCenter = true,
                topLeft = Offset(cx - outerR, cy - outerR),
                size = Size(outerR * 2f, outerR * 2f)
            )

            // Rotating radial wedge dividers aligned to the visual arc spacing
            val rotScale = visualSlotSpreadDeg / stepDeg
            for (i in 0 until slotCount) {
                val rawLogical = (i * stepDeg) + (stepDeg / 2f) + rotationDeg.value
                val normLogical = ((rawLogical % 360f) + 540f) % 360f - 180f
                val visualAngle = -90.0 + (normLogical * rotScale)
                if (abs(normLogical) <= 115f) {
                    val rad = visualAngle * PI / 180.0
                    val innerR = (outerR - domeHeightDp.toPx() * 1.15f).coerceAtLeast(0f)
                    val startX = cx + (cos(rad) * innerR).toFloat()
                    val startY = cy + (sin(rad) * innerR).toFloat()
                    val endX = cx + (cos(rad) * outerR).toFloat()
                    val endY = cy + (sin(rad) * outerR).toFloat()
                    drawLine(
                        color = Color.White.copy(alpha = 0.15f),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // Crisp outer rim arc
            drawCircle(
                color = g.borderTopLeft,
                radius = outerR,
                center = centerPt,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // 2. Rotating Icons & Labels along the Gentle Low-Profile Arch
        val rotScale = visualSlotSpreadDeg / stepDeg
        slotIds.forEachIndexed { idx, slotId ->
            val rawAngle = (idx * stepDeg) + rotationDeg.value
            val normAngle = ((rawAngle % 360f) + 540f) % 360f - 180f // 0° = top-center
            val distFromCenter = abs(normAngle)

            if (distFromCenter <= 105f) {
                val visualDeg = normAngle * rotScale
                val rad = visualDeg * PI / 180.0
                val xOffsetDp = (sin(rad) * itemRingRadiusDp.value).dp
                val yFromBottomDp = (cos(rad) * itemRingRadiusDp.value).dp - pivotBelowBottomDp

                val isCenter = distFromCenter < 24f
                val alpha = when {
                    distFromCenter <= 64f -> 1f
                    else -> ((105f - distFromCenter) / 41f).coerceIn(0f, 1f)
                }
                val itemScale = when {
                    distFromCenter <= 25f -> 1.06f - (distFromCenter / 25f) * 0.06f
                    distFromCenter <= 65f -> 1.0f - ((distFromCenter - 25f) / 40f) * 0.10f
                    else -> 0.90f - ((distFromCenter - 65f) / 40f) * 0.18f
                }.coerceIn(0.70f, 1.08f)

                val isEzraSlot = slotId == "EZRA"
                val isEzraActive = isEzraSlot && (isEzraListening || isEzraSpeaking)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = xOffsetDp, y = -(yFromBottomDp - 30.dp))
                        .scale(itemScale)
                        .alpha(alpha)
                        .combinedClickable(
                            onClick = {
                                if (isCenter) {
                                    when (slotId) {
                                        "EZRA" -> onEzraClick()
                                        "SEARCH" -> onSearchClick()
                                        "DIALER" -> onDialerClick()
                                        "MESSAGES" -> onMessagesClick()
                                        "BROWSER" -> onBrowserClick()
                                        "CUSTOM" -> onCustomAppClick()
                                    }
                                } else {
                                    val delta = -normAngle
                                    scope.launch {
                                        rotationDeg.animateTo(
                                            targetValue = rotationDeg.value + delta,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessLow
                                            )
                                        )
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onLongClick = {
                                if (isCenter) {
                                    when (slotId) {
                                        "EZRA" -> onEzraLongClick()
                                        "CUSTOM" -> onCustomAppLongClick()
                                    }
                                }
                            }
                        )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(if (isCenter) 48.dp else 40.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isEzraActive -> g.accentEmerald
                                    isCenter -> g.glassSurfaceElevated
                                    else -> g.glassSurface
                                }
                            )
                            .border(
                                width = if (isCenter) 1.5.dp else 1.dp,
                                color = if (isCenter) g.accentEmerald.copy(alpha = 0.85f) else g.borderTopLeft,
                                shape = CircleShape
                            )
                    ) {
                        val iconTint = if (isEzraActive) Color(0xFF041014) else g.textPrimary
                        when (slotId) {
                            "EZRA" -> EzraOrbVectorIcon(
                                tint = iconTint,
                                pulseScale = if (isEzraListening) (1f + ezraRmsLevel * 0.35f) else if (isEzraSpeaking) pulseScale else 1f
                            )
                            "SEARCH" -> Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                            "DIALER" -> Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Dialer",
                                tint = iconTint,
                                modifier = Modifier.size(19.dp)
                            )
                            "MESSAGES" -> Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = "Messages",
                                tint = iconTint,
                                modifier = Modifier.size(19.dp)
                            )
                            "BROWSER" -> WorldGlobeVectorIcon(tint = iconTint)
                            "CUSTOM" -> Icon(
                                imageVector = if (hasCustomApp) Icons.Default.Star else Icons.Default.Add,
                                contentDescription = "Custom App",
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = slotShortLabel(slotId),
                        color = if (isCenter) g.accentGold else g.textSecondary,
                        fontSize = if (isCenter) 9.5.sp else 8.5.sp,
                        fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.9.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
