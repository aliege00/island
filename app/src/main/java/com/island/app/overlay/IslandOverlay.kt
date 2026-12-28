package com.island.app.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.island.app.data.IslandConfig
import com.island.app.target.Target
import com.island.app.ui.IslandColors
import com.island.app.ui.IslandIcons
import com.island.app.ui.pressBounce
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

enum class IslandAction(val label: String) {
    Locate("Nerede?"),
    ReadScreen("Ekranı oku"),
    Settings("Ayarlar"),
}

private val OpenSpring: SpringSpec<Float> = spring(dampingRatio = 0.66f, stiffness = 400f)
private val CloseSpring: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 520f)
private val PressDownSpring: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 1400f)
private val PressReleaseSpring: SpringSpec<Float> = spring(dampingRatio = 0.32f, stiffness = 520f)

private const val EXPANDED_WIDTH_DP = 336f
private const val EXPANDED_HEIGHT_DP = 284f
private const val SIDE_MARGIN_DP = 12f
private const val VERTICAL_MARGIN_DP = 4f

/**
 * Ada penceresinin içeriği.
 *
 * Pencere kapalıyken yalnızca ada kadardır. Açılırken pencere bir kez tam ekran
 * olur; büyüme, kayma ve yay salınımı hep bu pencerenin içinde çizilir.
 * Kapanınca animasyon bittikten sonra pencere yeniden ada boyutuna küçülür.
 */
@Composable
fun IslandOverlay(
    config: IslandConfig,
    expanded: Boolean,
    fullScreen: Boolean,
    reading: Boolean,
    locate: LocateUiState,
    onOpenRequest: () -> Unit,
    onCollapseRequest: () -> Unit,
    onCollapsed: () -> Unit,
    onAction: (IslandAction) -> Unit,
    onStopReading: () -> Unit,
    onLocateSearch: (String) -> Unit,
    onLocateCancel: () -> Unit,
    onLocateSelect: (Target) -> Unit,
    onLocateConfirm: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val densityValue = density.density
        val rootWidthPx = constraints.maxWidth.toFloat()
        val rootHeightPx = constraints.maxHeight.toFloat()

        val metrics = remember(config, fullScreen, rootWidthPx, rootHeightPx, densityValue) {
            OverlayMetrics.calculate(
                config = config,
                rootWidth = rootWidthPx,
                rootHeight = rootHeightPx,
                density = densityValue,
                fullScreen = fullScreen,
            )
        }

        val progress = remember { Animatable(0f) }
        val press = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val baseInteraction = remember { MutableInteractionSource() }

        val latestOnOpen by rememberUpdatedState(onOpenRequest)
        val latestOnCollapse by rememberUpdatedState(onCollapseRequest)
        val latestOnCollapsed by rememberUpdatedState(onCollapsed)
        val latestReading by rememberUpdatedState(reading)
        val latestOnStopReading by rememberUpdatedState(onStopReading)

        LaunchedEffect(expanded) {
            if (expanded) {
                progress.animateTo(1f, OpenSpring)
            } else {
                progress.animateTo(0f, CloseSpring)
                latestOnCollapsed()
            }
        }

        // Bulunan öğenin dairesi: belirince yayla büyür, kapanırken adaya çekilir.
        val markerTarget = locate.target
        val markerGrow = remember { Animatable(0f) }
        LaunchedEffect(markerTarget) {
            if (markerTarget == null) {
                markerGrow.snapTo(0f)
            } else {
                markerGrow.snapTo(0.55f)
                markerGrow.animateTo(1f, OpenSpring)
            }
        }

        val compactActive = !fullScreen
        LaunchedEffect(compactActive) {
            if (!compactActive) press.snapTo(0f)
        }

        val actionsEnabled by remember(expanded) {
            derivedStateOf { expanded && progress.value > 0.92f }
        }

        // Dışarıya dokunma alanı. Yalnızca pencere tam ekranken çalışır.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (fullScreen) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures { latestOnCollapse() }
                        }
                    } else {
                        Modifier
                    },
                ),
        )

        // Ada yüzeyi: aynı çizim hem kapalı adayı hem açık paneli taşır.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val squish = (1f - progress.value).coerceIn(0f, 1f)
                    scaleX = 1f + 0.08f * press.value * squish
                    scaleY = 1f - 0.10f * press.value * squish
                    transformOrigin = TransformOrigin(
                        if (metrics.rootWidth > 0f) metrics.compactCenterX / metrics.rootWidth else 0.5f,
                        if (metrics.rootHeight > 0f) metrics.compactCenterY / metrics.rootHeight else 0.5f,
                    )
                }
                .drawWithContent {
                    val p = progress.value
                    val cardLeft = metrics.leftAt(p)
                    val cardTop = metrics.topAt(p)
                    val cardWidth = metrics.widthAt(p)
                    val cardHeight = metrics.heightAt(p)
                    val cardRadius = metrics.radiusAt(p)
                    val cardSize = Size(cardWidth, cardHeight)

                    drawRoundRect(
                        color = IslandColors.Black,
                        topLeft = Offset(cardLeft, cardTop),
                        size = cardSize,
                        cornerRadius = CornerRadius(cardRadius, cardRadius),
                    )

                    val clip = Path().apply {
                        addRoundRect(
                            RoundRect(
                                Rect(cardLeft, cardTop, cardLeft + cardWidth, cardTop + cardHeight),
                                CornerRadius(cardRadius, cardRadius),
                            ),
                        )
                    }
                    clipPath(clip) {
                        this@drawWithContent.drawContent()
                    }

                    drawRoundRect(
                        color = IslandColors.Border,
                        topLeft = Offset(cardLeft, cardTop),
                        size = cardSize,
                        cornerRadius = CornerRadius(cardRadius, cardRadius),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                .then(
                    if (compactActive) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    press.animateTo(1f, PressDownSpring)
                                    val released = tryAwaitRelease()
                                    scope.launch { press.animateTo(0f, PressReleaseSpring) }
                                    if (released) {
                                        if (latestReading) {
                                            latestOnStopReading()
                                        } else {
                                            latestOnOpen()
                                        }
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(
                modifier = Modifier
                    .width(with(density) { metrics.expandedWidth.toDp() })
                    .height(with(density) { metrics.expandedHeight.toDp() })
                    .graphicsLayer {
                        val p = progress.value
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = metrics.leftAt(p)
                        translationY = metrics.topAt(p)
                        scaleX = metrics.widthAt(p) / metrics.expandedWidth
                        scaleY = metrics.heightAt(p) / metrics.expandedHeight
                    }
                    .then(
                        if (fullScreen) {
                            Modifier.clickable(
                                interactionSource = baseInteraction,
                                indication = null,
                                onClick = {},
                            )
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (locate.phase == LocatePhase.None) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .graphicsLayer {
                                    val reveal = ((progress.value - 0.08f) / 0.50f).coerceIn(0f, 1f)
                                    translationY = -(1f - reveal) * 22.dp.toPx()
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ada",
                                    color = IslandColors.LightGray,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "Cihazda çalışır",
                                    color = IslandColors.Gray,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 1,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(IslandColors.Blue),
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .graphicsLayer {
                                    val reveal = ((progress.value - 0.26f) / 0.74f).coerceIn(0f, 1f)
                                    translationY = (1f - reveal) * 220.dp.toPx()
                                }
                                .padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IslandAction.entries.forEach { action ->
                                ActionRow(
                                    action = action,
                                    enabled = actionsEnabled,
                                    onClick = { onAction(action) },
                                )
                            }
                        }
                    }
                } else {
                    LocatePanel(
                        locate = locate,
                        onSearch = onLocateSearch,
                        onCancel = onLocateCancel,
                        onSelect = onLocateSelect,
                        onConfirm = onLocateConfirm,
                    )
                }

                // Okurken ada "Durdur" düğmesi olur; panel açıkken görünmez.
                if (reading && progress.value < 0.05f) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Durdur",
                            color = IslandColors.LightGray,
                            fontSize = (metrics.compactHeight / densityValue * 0.40f)
                                .coerceIn(9f, 15f)
                                .sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }

        // Bulunan öğenin el çizimi dairesi. "Tamam" ile adaya doğru çekilir.
        if (markerTarget != null && fullScreen) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = progress.value.coerceIn(0f, 1f)
                val scale = markerGrow.value * p
                if (scale <= 0.001f) return@Canvas

                val centerX = mixFloat(markerTarget.bounds.exactCenterX(), metrics.compactCenterX, 1f - p)
                val centerY = mixFloat(markerTarget.bounds.exactCenterY(), metrics.compactCenterY, 1f - p)
                val pad = 10.dp.toPx()
                val rx = (markerTarget.bounds.width() / 2f + pad) * scale
                val ry = (markerTarget.bounds.height() / 2f + pad) * scale
                if (rx <= 0f || ry <= 0f) return@Canvas

                drawHandDrawnOval(
                    centerX = centerX,
                    centerY = centerY,
                    rx = rx,
                    ry = ry,
                    strokeWidth = 3.dp.toPx(),
                    phase = 0f,
                )
                drawHandDrawnOval(
                    centerX = centerX + 1.5.dp.toPx(),
                    centerY = centerY - 1.dp.toPx(),
                    rx = rx * 0.985f,
                    ry = ry * 0.985f,
                    strokeWidth = 1.4.dp.toPx(),
                    phase = 0.7f,
                )
            }
        }
    }
}

@Composable
private fun LocatePanel(
    locate: LocateUiState,
    onSearch: (String) -> Unit,
    onCancel: () -> Unit,
    onSelect: (Target) -> Unit,
    onConfirm: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(locate.phase) {
        if (locate.phase == LocatePhase.Query) {
            delay(120)
            focusRequester.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
            focusManager.clearFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        when (locate.phase) {
            LocatePhase.Query -> {
                LocateHeader(title = "Nerede?", onCancel = onCancel)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = IslandColors.LightGray,
                        fontSize = 15.sp,
                    ),
                    placeholder = {
                        Text(
                            text = "Yazı ya da açıklama",
                            color = IslandColors.Gray,
                            fontSize = 14.sp,
                            maxLines = 1,
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IslandColors.Blue,
                        unfocusedBorderColor = IslandColors.BorderStrong,
                        focusedContainerColor = IslandColors.DarkBlue,
                        unfocusedContainerColor = IslandColors.DarkBlue,
                        cursorColor = IslandColors.Blue,
                    ),
                )
                if (locate.message != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = locate.message,
                        color = IslandColors.Blue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.weight(1f))
                LocateButton(
                    text = "Ara",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    onClick = { onSearch(query) },
                )
            }

            LocatePhase.Choices -> {
                LocateHeader(title = "Hangi biri?", onCancel = onCancel)
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    locate.results.forEach { target ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressBounce(pressedScale = 0.97f, onClick = { onSelect(target) })
                                .clip(RoundedCornerShape(13.dp))
                                .background(IslandColors.DarkBlue)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = target.label ?: "Öğe",
                                color = IslandColors.LightGray,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            LocatePhase.Marked -> {
                LocateHeader(title = "Bulundu", onCancel = null)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = locate.target?.label ?: "Öğe",
                    color = IslandColors.LightGray,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                )
                Spacer(Modifier.weight(1f))
                LocateButton(
                    text = "Tamam",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    onClick = onConfirm,
                )
            }

            LocatePhase.None -> Unit
        }
    }
}

@Composable
private fun LocateHeader(
    title: String,
    onCancel: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = IslandColors.LightGray,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (onCancel != null) {
            Text(
                text = "Vazgeç",
                color = IslandColors.Gray,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier
                    .pressBounce(pressedScale = 0.94f, onClick = onCancel)
                    .clip(RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun LocateButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .pressBounce(pressedScale = 0.96f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(IslandColors.Blue)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = IslandColors.Black,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun ActionRow(
    action: IslandAction,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .pressBounce(enabled = enabled, pressedScale = 0.965f, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .background(IslandColors.DarkBlue)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(IslandColors.IconWell),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = action.icon(),
                contentDescription = null,
                tint = IslandColors.Blue,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = action.label,
            color = IslandColors.LightGray,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun IslandAction.icon(): ImageVector = when (this) {
    IslandAction.Locate -> IslandIcons.locate
    IslandAction.ReadScreen -> IslandIcons.readScreen
    IslandAction.Settings -> IslandIcons.settings
}

private fun DrawScope.drawHandDrawnOval(
    centerX: Float,
    centerY: Float,
    rx: Float,
    ry: Float,
    strokeWidth: Float,
    phase: Float,
) {
    val path = Path()
    val sweep = (Math.PI * 2.0 * 1.05).toFloat()
    val start = (-Math.PI * 0.62).toFloat() + phase
    val steps = 56
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val angle = start + sweep * t
        val wobble = 1f +
            0.035f * sin(angle * 3f + 0.9f + phase) +
            0.018f * sin(angle * 5f - 0.4f) +
            (t - 0.5f) * 0.06f
        val x = centerX + cos(angle) * rx * wobble
        val y = centerY + sin(angle) * ry * wobble
        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    drawPath(
        path = path,
        color = IslandColors.Blue,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun mixFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/**
 * Piksel ölçüleriyle ada ve panel dikdörtgenleri.
 */
private data class OverlayMetrics(
    val compactLeft: Float,
    val compactTop: Float,
    val compactWidth: Float,
    val compactHeight: Float,
    val expandedLeft: Float,
    val expandedTop: Float,
    val expandedWidth: Float,
    val expandedHeight: Float,
    val radius: Float,
    val rootWidth: Float,
    val rootHeight: Float,
) {
    val compactCenterX: Float get() = compactLeft + compactWidth / 2f
    val compactCenterY: Float get() = compactTop + compactHeight / 2f

    fun leftAt(p: Float): Float = mix(compactLeft, expandedLeft, p)

    fun topAt(p: Float): Float = mix(compactTop, expandedTop, p)

    fun widthAt(p: Float): Float = mix(compactWidth, expandedWidth, p).coerceAtLeast(1f)

    fun heightAt(p: Float): Float = mix(compactHeight, expandedHeight, p).coerceAtLeast(1f)

    fun radiusAt(p: Float): Float = radius
        .coerceAtMost(widthAt(p) / 2f)
        .coerceAtMost(heightAt(p) / 2f)
        .coerceAtLeast(0f)

    companion object {
        fun calculate(
            config: IslandConfig,
            rootWidth: Float,
            rootHeight: Float,
            density: Float,
            fullScreen: Boolean,
        ): OverlayMetrics {
            val width = rootWidth.coerceAtLeast(1f)
            val height = rootHeight.coerceAtLeast(1f)

            val compactLeft: Float
            val compactTop: Float
            val compactWidth: Float
            val compactHeight: Float

            if (fullScreen) {
                compactLeft = config.x * density
                compactTop = config.y * density
                compactWidth = (config.width * density).coerceAtMost(width).coerceAtLeast(1f)
                compactHeight = (config.height * density).coerceAtMost(height).coerceAtLeast(1f)
            } else {
                compactLeft = 0f
                compactTop = 0f
                compactWidth = width
                compactHeight = height
            }

            val sideMargin = SIDE_MARGIN_DP * density
            val verticalMargin = VERTICAL_MARGIN_DP * density

            val maxExpandedWidth = (width - 2f * sideMargin).coerceAtLeast(1f)
            val expandedWidth = maxOf(compactWidth, minOf(EXPANDED_WIDTH_DP * density, maxExpandedWidth))
                .coerceAtMost(width)
            val expandedHeight = minOf(EXPANDED_HEIGHT_DP * density, (height - 2f * verticalMargin).coerceAtLeast(1f))
                .coerceAtLeast(1f)

            val maxLeft = (width - expandedWidth - sideMargin).coerceAtLeast(0f)
            val minLeft = minOf(sideMargin, maxLeft)
            val expandedLeft = (compactLeft + compactWidth / 2f - expandedWidth / 2f).coerceIn(minLeft, maxLeft)
            val maxTop = (height - expandedHeight - verticalMargin).coerceAtLeast(0f)
            val expandedTop = compactTop.coerceIn(0f, maxTop)

            return OverlayMetrics(
                compactLeft = compactLeft,
                compactTop = compactTop,
                compactWidth = compactWidth,
                compactHeight = compactHeight,
                expandedLeft = expandedLeft,
                expandedTop = expandedTop,
                expandedWidth = expandedWidth,
                expandedHeight = expandedHeight,
                radius = config.cornerRadius * density,
                rootWidth = width,
                rootHeight = height,
            )
        }

        private fun mix(start: Float, stop: Float, fraction: Float): Float =
            start + (stop - start) * fraction
    }
}
