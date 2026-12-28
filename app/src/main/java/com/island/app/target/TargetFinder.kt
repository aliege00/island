package com.island.app.target

import android.graphics.Rect

/**
 * Ekranda aranan öğeleri bulur.
 *
 * 3. aşamada erişilebilirlik ağacını kullanan [TreeTargetFinder] uygular.
 * Model ve OCR yoktur.
 */
interface TargetFinder {
    suspend fun findAll(query: String): List<Target>
}

data class Target(
    val label: String?,
    val bounds: Rect,
)
