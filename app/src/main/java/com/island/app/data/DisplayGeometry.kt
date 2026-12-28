package com.island.app.data

import android.content.Context
import android.graphics.Rect
import android.view.WindowManager
import kotlin.math.roundToInt

/**
 * Ekranın ve üstteki kamera çentiğinin piksel ölçüleri.
 */
data class DisplayGeometry(
    val widthPx: Int,
    val heightPx: Int,
    val density: Float,
    val topCutoutPx: Rect?,
) {
    val widthDp: Float get() = widthPx / density
    val heightDp: Float get() = heightPx / density

    fun sanitize(config: IslandConfig): IslandConfig = config.sanitized(widthDp, heightDp)

    /**
     * İlk konum tahmini: üstte bir çentik varsa ada çentiğin ortasına oturur.
     * Çentik yoksa ekranın üst ortasına yerleşir.
     */
    fun defaultConfig(): IslandConfig {
        val cutout = topCutoutPx
        val candidateWidth: Float
        val candidateHeight: Float
        val centerX: Float

        if (cutout != null) {
            candidateWidth = maxOf(IslandConfig.DEFAULT_WIDTH_DP.toFloat(), cutout.width() / density + 28f)
            candidateHeight = maxOf(IslandConfig.DEFAULT_HEIGHT_DP.toFloat(), cutout.height() / density + 10f)
            centerX = cutout.exactCenterX() / density
        } else {
            candidateWidth = IslandConfig.DEFAULT_WIDTH_DP.toFloat()
            candidateHeight = IslandConfig.DEFAULT_HEIGHT_DP.toFloat()
            centerX = widthDp / 2f
        }

        val candidateTop = if (cutout != null) {
            (cutout.exactCenterY() / density - candidateHeight / 2f).coerceAtLeast(0f)
        } else {
            8f
        }

        val width = candidateWidth.roundToInt()
        val height = candidateHeight.roundToInt()
        val config = IslandConfig(
            x = (centerX - width / 2f).roundToInt(),
            y = candidateTop.roundToInt(),
            width = width,
            height = height,
            cornerRadius = minOf(IslandConfig.DEFAULT_CORNER_DP, height / 2),
        )
        return config.sanitized(widthDp, heightDp)
    }

    companion object {
        fun read(context: Context): DisplayGeometry {
            val windowManager = context.getSystemService(WindowManager::class.java)
            val metrics = windowManager.maximumWindowMetrics
            val bounds = metrics.bounds
            val density = context.resources.displayMetrics.density.coerceAtLeast(0.1f)

            // Yalnızca ekranın üst kenarına değen çentiği kullan.
            // Yatay modda yandaki çentik üst çentik sayılmaz.
            val topCutout = metrics.windowInsets.displayCutout
                ?.boundingRects
                ?.filter { rect ->
                    rect.top <= 0 &&
                        rect.width() > 0 &&
                        rect.height() > 0 &&
                        rect.width() < bounds.width() / 2
                }
                ?.maxByOrNull { rect -> rect.width().toLong() * rect.height().toLong() }

            return DisplayGeometry(
                widthPx = bounds.width(),
                heightPx = bounds.height(),
                density = density,
                topCutoutPx = topCutout,
            )
        }
    }
}
