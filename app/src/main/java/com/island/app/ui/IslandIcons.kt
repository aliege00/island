package com.island.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Eylemler için sade çizgi simgeleri. Renk, Icon tarafından maviye boyanır.
 */
object IslandIcons {
    val locate: ImageVector by lazy {
        ImageVector.Builder(
            name = "Locate",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 21f)
                curveTo(12f, 21f, 5.5f, 14.6f, 5.5f, 9.2f)
                curveTo(5.5f, 5.5f, 8.4f, 2.8f, 12f, 2.8f)
                curveTo(15.6f, 2.8f, 18.5f, 5.5f, 18.5f, 9.2f)
                curveTo(18.5f, 14.6f, 12f, 21f, 12f, 21f)
                close()
                circle(12f, 9.2f, 2.5f)
            }
        }.build()
    }

    val readScreen: ImageVector by lazy {
        ImageVector.Builder(
            name = "ReadScreen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 9f)
                lineTo(4f, 4f)
                lineTo(9f, 4f)

                moveTo(15f, 4f)
                lineTo(20f, 4f)
                lineTo(20f, 9f)

                moveTo(20f, 15f)
                lineTo(20f, 20f)
                lineTo(15f, 20f)

                moveTo(9f, 20f)
                lineTo(4f, 20f)
                lineTo(4f, 15f)

                moveTo(7f, 12f)
                lineTo(17f, 12f)
            }
        }.build()
    }

    val settings: ImageVector by lazy {
        ImageVector.Builder(
            name = "Settings",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(4f, 12f)
                lineTo(20f, 12f)
                moveTo(4f, 17f)
                lineTo(20f, 17f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(9f, 7f, 2.1f)
                circle(15f, 12f, 2.1f)
                circle(8f, 17f, 2.1f)
            }
        }.build()
    }
}

private fun PathBuilder.circle(cx: Float, cy: Float, radius: Float) {
    val k = radius * 0.5522848f
    moveTo(cx, cy - radius)
    curveTo(cx + k, cy - radius, cx + radius, cy - k, cx + radius, cy)
    curveTo(cx + radius, cy + k, cx + k, cy + radius, cx, cy + radius)
    curveTo(cx - k, cy + radius, cx - radius, cy + k, cx - radius, cy)
    curveTo(cx - radius, cy - k, cx - k, cy - radius, cx, cy - radius)
    close()
}
