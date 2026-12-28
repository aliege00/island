package com.island.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.island.app.data.DisplayGeometry
import com.island.app.data.IslandConfig
import kotlin.math.roundToInt

/**
 * Ada ayarları: canlı önizleme, X/Y/boyut/köşe kaydırıcıları, kaydet ve sıfırla.
 *
 * Ekrandaki mini telefon, seçilen dikdörtgeni gerçek ekran oranına göre gösterir.
 * Değerler dp'dir. Bu ekran bir şey kaydetmez; kaydetme ve sıfırlama dışarıdan gelir.
 */
@Composable
fun SettingsScreen(
    geometry: DisplayGeometry,
    draft: IslandConfig,
    status: String?,
    onDraftChange: (IslandConfig) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
) {
    val screenWidth = geometry.widthDp.roundToInt().coerceAtLeast(IslandConfig.MIN_WIDTH_DP)
    val screenHeight = geometry.heightDp.roundToInt().coerceAtLeast(IslandConfig.MIN_HEIGHT_DP)

    val widthMin = minOf(IslandConfig.MIN_WIDTH_DP, screenWidth)
    val widthMax = minOf(
        IslandConfig.MAX_WIDTH_DP,
        (geometry.widthDp - IslandConfig.EDGE_MARGIN_DP).roundToInt(),
    ).coerceAtLeast(widthMin)
    val heightMin = minOf(IslandConfig.MIN_HEIGHT_DP, screenHeight)
    val heightMax = minOf(
        IslandConfig.MAX_HEIGHT_DP,
        (geometry.heightDp - IslandConfig.EDGE_MARGIN_DP).roundToInt(),
    ).coerceAtLeast(heightMin)

    val maxX = (screenWidth - draft.width).coerceAtLeast(0)
    val maxY = (screenHeight - draft.height).coerceAtLeast(0)
    val maxCorner = minOf(IslandConfig.MAX_CORNER_DP, draft.width / 2, draft.height / 2).coerceAtLeast(0)

    val widthRange = safeIncreasingRange(widthMin.toFloat(), widthMax.toFloat())
    val heightRange = safeIncreasingRange(heightMin.toFloat(), heightMax.toFloat())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IslandColors.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 28.dp),
        ) {
            BrandHeader {
                Text(
                    text = "İzni yönet",
                    color = IslandColors.Gray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .pressBounce(pressedScale = 0.95f, onClick = onOpenAccessibilitySettings)
                        .clip(RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }

            Spacer(Modifier.height(20.dp))
            StatusPill(text = "Çalışıyor")

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Adanı ayarla.",
                color = IslandColors.LightGray,
                fontSize = 32.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.8).sp,
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Değerleri değiştir; ada anında güncellenir. Beğendiğinde kaydet.",
                color = IslandColors.Gray,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )

            Spacer(Modifier.height(20.dp))
            LivePreviewCard(geometry = geometry, config = draft)

            Spacer(Modifier.height(22.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ConfigSlider(
                    label = "X",
                    value = draft.x.coerceAtMost(maxX),
                    valueRange = sliderRange(maxX),
                    enabled = maxX > 0,
                    onValueChange = { raw ->
                        val newX = raw.roundToInt().coerceIn(0, maxX)
                        onDraftChange(draft.copy(x = newX))
                    },
                )

                ConfigSlider(
                    label = "Y",
                    value = draft.y.coerceAtMost(maxY),
                    valueRange = sliderRange(maxY),
                    enabled = maxY > 0,
                    onValueChange = { raw ->
                        val newY = raw.roundToInt().coerceIn(0, maxY)
                        onDraftChange(draft.copy(y = newY))
                    },
                )

                ConfigSlider(
                    label = "Genişlik",
                    value = draft.width,
                    valueRange = widthRange,
                    enabled = widthMax > widthMin,
                    onValueChange = { raw ->
                        val newWidth = raw.roundToInt().coerceIn(widthMin, widthMax)
                        val newCorner = draft.cornerRadius.coerceAtMost(
                            minOf(IslandConfig.MAX_CORNER_DP, newWidth / 2, draft.height / 2),
                        )
                        val newX = draft.x.coerceAtMost((screenWidth - newWidth).coerceAtLeast(0))
                        onDraftChange(
                            draft.copy(
                                width = newWidth,
                                x = newX,
                                cornerRadius = newCorner,
                            ),
                        )
                    },
                )

                ConfigSlider(
                    label = "Yükseklik",
                    value = draft.height,
                    valueRange = heightRange,
                    enabled = heightMax > heightMin,
                    onValueChange = { raw ->
                        val newHeight = raw.roundToInt().coerceIn(heightMin, heightMax)
                        val newCorner = draft.cornerRadius.coerceAtMost(
                            minOf(IslandConfig.MAX_CORNER_DP, draft.width / 2, newHeight / 2),
                        )
                        val newY = draft.y.coerceAtMost((screenHeight - newHeight).coerceAtLeast(0))
                        onDraftChange(
                            draft.copy(
                                height = newHeight,
                                y = newY,
                                cornerRadius = newCorner,
                            ),
                        )
                    },
                )

                ConfigSlider(
                    label = "Köşe",
                    value = draft.cornerRadius.coerceAtMost(maxCorner),
                    valueRange = safeIncreasingRange(0f, maxCorner.toFloat()),
                    enabled = maxCorner > 0,
                    onValueChange = { raw ->
                        val newCorner = raw.roundToInt().coerceIn(0, maxCorner)
                        onDraftChange(draft.copy(cornerRadius = newCorner))
                    },
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlatButton(
                    text = "Kaydet",
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                    primary = true,
                )
                FlatButton(
                    text = "Sıfırla",
                    onClick = onReset,
                    modifier = Modifier.weight(1f),
                    primary = false,
                )
            }

            if (status != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = status,
                    color = IslandColors.Blue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun LivePreviewCard(
    geometry: DisplayGeometry,
    config: IslandConfig,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(IslandColors.Panel)
            .padding(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Canlı önizleme",
                color = IslandColors.LightGray,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${config.width} × ${config.height} dp",
                color = IslandColors.Gray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhonePreview(
                geometry = geometry,
                config = config,
                modifier = Modifier
                    .width(108.dp)
                    .height(216.dp),
            )

            Spacer(Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                PreviewStat(label = "X", value = "${config.x} dp")
                PreviewStat(label = "Y", value = "${config.y} dp")
                PreviewStat(label = "Genişlik", value = "${config.width} dp")
                PreviewStat(label = "Yükseklik", value = "${config.height} dp")
                PreviewStat(label = "Köşe", value = "${config.cornerRadius} dp")
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Ölçüler dp birimindedir. Ada, seçtiğin noktada ekranın üstünde durur.",
            color = IslandColors.Gray,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun PhonePreview(
    geometry: DisplayGeometry,
    config: IslandConfig,
    modifier: Modifier = Modifier,
) {
    val phoneShape = RoundedCornerShape(20.dp)
    val previewDensity = LocalDensity.current
    val screenWidth = geometry.widthDp.coerceAtLeast(1f)
    val screenHeight = geometry.heightDp.coerceAtLeast(1f)

    BoxWithConstraints(
        modifier = modifier
            .clip(phoneShape)
            .background(IslandColors.PanelRaised)
            .border(1.dp, IslandColors.Border, phoneShape),
    ) {
        val phoneWidthPx = constraints.maxWidth.toFloat()
        val phoneHeightPx = constraints.maxHeight.toFloat()

        val previewWidthPx = (config.width / screenWidth * phoneWidthPx).coerceAtLeast(8f)
        val previewHeightPx = (config.height / screenHeight * phoneHeightPx).coerceAtLeast(5f)
        val previewXPx = (config.x / screenWidth * phoneWidthPx)
            .coerceIn(0f, (phoneWidthPx - previewWidthPx).coerceAtLeast(0f))
        val previewYPx = (config.y / screenHeight * phoneHeightPx)
            .coerceIn(0f, (phoneHeightPx - previewHeightPx).coerceAtLeast(0f))
        val previewRadiusPx = (config.cornerRadius / screenHeight * phoneHeightPx)
            .coerceIn(2f, previewHeightPx / 2f)

        val previewWidthDp = with(previewDensity) { previewWidthPx.toDp() }
        val previewHeightDp = with(previewDensity) { previewHeightPx.toDp() }
        val previewRadiusDp = with(previewDensity) { previewRadiusPx.toDp() }
        val islandShape = RoundedCornerShape(previewRadiusDp)

        Box(
            modifier = Modifier
                .offset { IntOffset(previewXPx.roundToInt(), previewYPx.roundToInt()) }
                .size(previewWidthDp, previewHeightDp)
                .clip(islandShape)
                .background(IslandColors.Black)
                .border(1.dp, IslandColors.Blue, islandShape),
        )
    }
}

@Composable
private fun PreviewStat(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = IslandColors.Gray,
            fontSize = 13.sp,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = value,
            color = IslandColors.LightGray,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ConfigSlider(
    label: String,
    value: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = IslandColors.Gray,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "$value dp",
                color = IslandColors.LightGray,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Slider(
            value = value.toFloat().coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = IslandColors.Blue,
                activeTrackColor = IslandColors.Blue,
                inactiveTrackColor = IslandColors.Border,
                activeTickColor = IslandColors.Black,
                inactiveTickColor = IslandColors.Border,
                disabledThumbColor = IslandColors.Gray,
                disabledActiveTrackColor = IslandColors.Border,
                disabledInactiveTrackColor = IslandColors.Panel,
            ),
        )
    }
}

private fun safeIncreasingRange(start: Float, end: Float): ClosedFloatingPointRange<Float> =
    if (end > start) start..end else start..(start + 1f)

private fun sliderRange(max: Int): ClosedFloatingPointRange<Float> =
    if (max > 0) 0f..max.toFloat() else 0f..1f
