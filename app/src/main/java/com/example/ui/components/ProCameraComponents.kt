package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ProcessingProgress
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.RecordRed
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (Modifier) -> Unit
) {
    Scaffold(
        containerColor = AmoledBlack,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianSurface,
                    titleContentColor = TextPrimary
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = actions
            )
        },
        bottomBar = bottomBar
    ) { innerPadding ->
        content(Modifier.padding(innerPadding))
    }
}

@Composable
fun BeforeAfterComparisonView(
    beforeBitmap: Bitmap?,
    afterBitmap: Bitmap?,
    modifier: Modifier = Modifier,
    emptyPlaceholder: @Composable () -> Unit = {}
) {
    if (beforeBitmap == null && afterBitmap == null) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianSurface)
                .border(1.dp, SubtleOutline, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            emptyPlaceholder()
        }
        return
    }

    var splitFraction by remember { mutableFloatStateOf(0.5f) }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(AmoledBlack)
            .border(1.dp, SubtleOutline, RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    if (size.width > 0) {
                        splitFraction = (splitFraction + dragAmount / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                    }
                }
            }
    ) {
        val fullWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val splitWidthDp = maxWidth * splitFraction

        // Base layer: AFTER (Enhanced)
        val rightBmp = afterBitmap ?: beforeBitmap
        if (rightBmp != null) {
            Image(
                bitmap = rightBmp.asImageBitmap(),
                contentDescription = "Enhanced after preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Clipped left layer: BEFORE (Original)
        if (beforeBitmap != null) {
            Box(
                modifier = Modifier
                    .width(splitWidthDp)
                    .fillMaxHeight()
                    .clipToBounds()
            ) {
                Image(
                    bitmap = beforeBitmap.asImageBitmap(),
                    contentDescription = "Original before preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(this@BoxWithConstraints.maxWidth)
                        .fillMaxHeight()
                )
            }
        }

        // Divider line and drag handle
        val lineX = fullWidthPx * splitFraction
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White,
                start = Offset(lineX, 0f),
                end = Offset(lineX, size.height),
                strokeWidth = 3f
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset((lineX - 18.dp.toPx()).roundToInt(), 0) }
                .align(Alignment.CenterStart)
                .size(36.dp)
                .clip(CircleShape)
                .background(PixelBlue)
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CompareArrows,
                contentDescription = "Drag to compare before and after",
                tint = AmoledBlack,
                modifier = Modifier.size(20.dp)
            )
        }

        // Badges
        TelemetryBadge(
            text = "ORIGINAL",
            color = TextPrimary,
            containerColor = Color.Black.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        )
        TelemetryBadge(
            text = "ENHANCED",
            color = PixelBlue,
            containerColor = Color.Black.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        )
    }
}

@Composable
fun ProcessingHudCard(
    progress: ProcessingProgress,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "diamond_vfx")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_phase"
    )
    val twinklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle_phase"
    )

    val pct = progress.progress.coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(22.dp),
        color = SlateCard.copy(alpha = 0.96f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.4.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    CyanAccent.copy(alpha = 0.55f + 0.45f * twinklePhase),
                    Color.White.copy(alpha = 0.85f),
                    PixelBlue.copy(alpha = 0.7f)
                )
            )
        ),
        tonalElevation = 10.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Sweeping crystalline prism shimmer & floating diamond sparkles behind HUD content
            Canvas(modifier = Modifier.matchParentSize()) {
                val beamX = (shimmerPhase * 1.6f - 0.3f) * size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.08f),
                            CyanAccent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        start = Offset(beamX - size.width * 0.25f, 0f),
                        end = Offset(beamX + size.width * 0.25f, size.height)
                    )
                )

                // Ambient diamond micro-sparkles across the card corners
                drawDiamondStar(
                    center = Offset(size.width * 0.88f, size.height * 0.20f),
                    radius = 8.dp.toPx() * (0.5f + 0.7f * twinklePhase),
                    color = Color.White.copy(alpha = 0.55f + 0.40f * twinklePhase)
                )
                drawDiamondStar(
                    center = Offset(size.width * 0.14f, size.height * 0.82f),
                    radius = 6.dp.toPx() * (1.1f - 0.55f * twinklePhase),
                    color = CyanAccent.copy(alpha = 0.45f + 0.45f * (1f - twinklePhase))
                )
                drawDiamondStar(
                    center = Offset(size.width * 0.76f, size.height * 0.78f),
                    radius = 5.dp.toPx() * (0.6f + 0.6f * sin(shimmerPhase * PI.toFloat()).coerceAtLeast(0f)),
                    color = Color(0xFFE0F7FA)
                )
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Faceted Sparkling Diamond Emblem
                    DiamondSparkleEmblem(
                        shimmerPhase = shimmerPhase,
                        twinklePhase = twinklePhase,
                        modifier = Modifier.size(62.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = progress.stage,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (progress.detailText.isNotBlank()) {
                            Text(
                                text = progress.detailText,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                        }
                    }

                    Text(
                        text = "${(pct * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Diamond Light-Beam Progress Track with Starburst Glint at Tip
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                ) {
                    val barHeight = 6.dp.toPx()
                    val topY = (size.height - barHeight) / 2f
                    val fillW = (size.width * pct).coerceIn(barHeight, size.width)

                    drawRoundRect(
                        color = SubtleOutline,
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, barHeight),
                        cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                    )

                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(PixelBlue, CyanAccent, Color.White)
                        ),
                        topLeft = Offset(0f, topY),
                        size = Size(fillW, barHeight),
                        cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                    )

                    // Leading-edge diamond sparkle
                    val tipX = fillW
                    val tipY = size.height / 2f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = 7.dp.toPx(),
                        center = Offset(tipX, tipY)
                    )
                    drawDiamondStar(
                        center = Offset(tipX, tipY),
                        radius = 9.dp.toPx() * (0.75f + 0.35f * twinklePhase),
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✦ Diamond Prism Engine",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent.copy(alpha = 0.85f)
                    )
                    Button(
                        onClick = onCancel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RecordRed.copy(alpha = 0.18f),
                            contentColor = RecordRed
                        ),
                        modifier = Modifier.testTag("cancel_processing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_cancel_processing),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiamondSparkleEmblem(
    shimmerPhase: Float,
    twinklePhase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Halo glow behind gem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CyanAccent.copy(alpha = 0.38f + 0.25f * twinklePhase),
                    PixelBlue.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = Offset(cx, cy)
        )

        // Cut-diamond vertices
        val topY = h * 0.16f
        val girdleY = h * 0.40f
        val bottomY = h * 0.86f
        val topLeft = Offset(cx - w * 0.20f, topY)
        val topRight = Offset(cx + w * 0.20f, topY)
        val leftCorner = Offset(cx - w * 0.36f, girdleY)
        val rightCorner = Offset(cx + w * 0.36f, girdleY)
        val midLeft = Offset(cx - w * 0.14f, girdleY)
        val midRight = Offset(cx + w * 0.14f, girdleY)
        val tip = Offset(cx, bottomY)

        val sweepX = cx + cos(shimmerPhase * 2f * PI.toFloat()) * w * 0.35f

        // Outer diamond silhouette fill
        val outerPath = Path().apply {
            moveTo(topLeft.x, topLeft.y)
            lineTo(topRight.x, topRight.y)
            lineTo(rightCorner.x, rightCorner.y)
            lineTo(tip.x, tip.y)
            lineTo(leftCorner.x, leftCorner.y)
            close()
        }
        drawPath(
            path = outerPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFB2EBF2),
                    Color.White,
                    CyanAccent,
                    PixelBlue
                ),
                start = Offset(sweepX - w * 0.2f, topY),
                end = Offset(sweepX + w * 0.2f, bottomY)
            )
        )

        // Highlighted crown facet gleam (alternates with shimmerPhase)
        val crownFacet = Path().apply {
            moveTo(topLeft.x, topLeft.y)
            lineTo(topRight.x, topRight.y)
            lineTo(midRight.x, midRight.y)
            lineTo(midLeft.x, midLeft.y)
            close()
        }
        drawPath(
            path = crownFacet,
            color = Color.White.copy(alpha = 0.45f + 0.45f * twinklePhase)
        )

        // Center pavilion prism facet
        val centerFacet = Path().apply {
            moveTo(midLeft.x, midLeft.y)
            lineTo(midRight.x, midRight.y)
            lineTo(tip.x, tip.y)
            close()
        }
        drawPath(
            path = centerFacet,
            color = CyanAccent.copy(alpha = 0.42f + 0.30f * (1f - twinklePhase))
        )

        // Crisp facet cut lines & bright outline
        drawPath(path = outerPath, color = Color.White, style = Stroke(width = 1.6.dp.toPx()))
        drawLine(Color.White.copy(alpha = 0.85f), leftCorner, rightCorner, strokeWidth = 1.1.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.75f), topLeft, midLeft, strokeWidth = 1f)
        drawLine(Color.White.copy(alpha = 0.75f), topRight, midRight, strokeWidth = 1f)
        drawLine(Color.White.copy(alpha = 0.8f), midLeft, tip, strokeWidth = 1.1.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.8f), midRight, tip, strokeWidth = 1.1.dp.toPx())

        // Orbiting 4-point diamond glints on crown corners
        val angle1 = shimmerPhase * 2f * PI.toFloat()
        drawDiamondStar(
            center = Offset(
                cx + cos(angle1) * w * 0.36f,
                cy + sin(angle1) * h * 0.34f
            ),
            radius = 7.dp.toPx() * (0.65f + 0.45f * twinklePhase),
            color = Color.White
        )
        drawDiamondStar(
            center = Offset(topRight.x + 3.dp.toPx(), topRight.y - 2.dp.toPx()),
            radius = 8.dp.toPx() * (0.5f + 0.6f * (1f - twinklePhase)),
            color = Color(0xFFE0F7FA)
        )
    }
}

private fun DrawScope.drawDiamondStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.24f
    val starPath = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = starPath, color = color)
    drawLine(
        color = color.copy(alpha = 0.6f),
        start = Offset(center.x - radius * 0.7f, center.y - radius * 0.7f),
        end = Offset(center.x + radius * 0.7f, center.y + radius * 0.7f),
        strokeWidth = 1f,
        cap = StrokeCap.Round
    )
}

@Composable
fun ProSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    displayValue: String,
    onValueChange: (Float) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                text = displayValue,
                style = MaterialTheme.typography.labelMedium,
                color = PixelBlue,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = PixelBlue,
                activeTrackColor = PixelBlue,
                inactiveTrackColor = SubtleOutline
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun TelemetryBadge(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
