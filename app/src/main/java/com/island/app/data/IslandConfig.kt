package com.island.app.data

import kotlin.math.roundToInt

/**
 * Adanın ekrandaki yeri ve boyutu. Bütün değerler dp'dir.
 */
data class IslandConfig(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val cornerRadius: Int,
) {
    /**
     * Değerleri ekranın ve adanın sınırlarına sığdırır.
     */
    fun sanitized(screenWidthDp: Float, screenHeightDp: Float): IslandConfig {
        val minWidth = MIN_WIDTH_DP.toFloat()
        val widthCap = minOf(MAX_WIDTH_DP.toFloat(), (screenWidthDp - EDGE_MARGIN_DP).coerceAtLeast(minWidth))
        val safeWidth = width.toFloat().coerceIn(minWidth, widthCap).roundToInt()

        val minHeight = MIN_HEIGHT_DP.toFloat()
        val heightCap = minOf(MAX_HEIGHT_DP.toFloat(), (screenHeightDp - EDGE_MARGIN_DP).coerceAtLeast(minHeight))
        val safeHeight = height.toFloat().coerceIn(minHeight, heightCap).roundToInt()

        val screenWidth = screenWidthDp.roundToInt()
        val screenHeight = screenHeightDp.roundToInt()
        val safeX = x.coerceIn(0, (screenWidth - safeWidth).coerceAtLeast(0))
        val safeY = y.coerceIn(0, (screenHeight - safeHeight).coerceAtLeast(0))
        val safeCorner = cornerRadius.coerceIn(0, minOf(MAX_CORNER_DP, safeWidth / 2, safeHeight / 2))

        return IslandConfig(
            x = safeX,
            y = safeY,
            width = safeWidth,
            height = safeHeight,
            cornerRadius = safeCorner,
        )
    }

    companion object {
        const val MIN_WIDTH_DP = 80
        const val MAX_WIDTH_DP = 360
        const val MIN_HEIGHT_DP = 24
        const val MAX_HEIGHT_DP = 80
        const val MAX_CORNER_DP = 40
        const val EDGE_MARGIN_DP = 8f

        const val DEFAULT_WIDTH_DP = 124
        const val DEFAULT_HEIGHT_DP = 36
        const val DEFAULT_CORNER_DP = 18
    }
}
