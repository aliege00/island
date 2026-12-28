package com.island.app.read

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Ekrandaki görünür metinleri erişilebilirlik ağacından toplar.
 *
 * Yalnızca bellekte çalışır. Toplanan metin kaydedilmez ve loglanmaz.
 */
class ScreenTextCollector(private val service: AccessibilityService) {

    /**
     * Görünür metinleri yukarıdan aşağı sırayla tek bir metinde döndürür.
     * Şifre alanları ve alt düğümleri atlanır.
     */
    fun collect(): String {
        val root = service.rootInActiveWindow ?: return ""
        val metrics = service.resources.displayMetrics
        val screen = Rect(0, 0, metrics.widthPixels, metrics.heightPixels)

        val items = mutableListOf<TextItem>()
        collectNode(root, screen, items)
        if (items.isEmpty()) return ""

        val lines = mutableListOf<String>()
        items
            .sortedWith(compareBy<TextItem> { it.top }.thenBy { it.left })
            .forEach { item ->
                if (lines.lastOrNull() != item.text) {
                    lines += item.text
                }
            }
        return lines.joinToString("\n")
    }

    private fun collectNode(
        node: AccessibilityNodeInfo,
        screen: Rect,
        out: MutableList<TextItem>,
    ) {
        // Şifre alanı ise içeriğini de okumadan bırak.
        if (node.isPassword) return

        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        val onScreen = node.isVisibleToUser && !bounds.isEmpty && Rect.intersects(bounds, screen)
        if (onScreen) {
            val label = node.text?.toString()?.trim().orEmpty().ifEmpty {
                node.contentDescription?.toString()?.trim().orEmpty()
            }
            if (label.isNotEmpty()) {
                out += TextItem(
                    text = label,
                    top = bounds.top.coerceAtLeast(0),
                    left = bounds.left.coerceAtLeast(0),
                )
            }
        }

        val childCount = node.childCount
        for (index in 0 until childCount) {
            val child = node.getChild(index) ?: continue
            collectNode(child, screen, out)
        }
    }

    private data class TextItem(
        val text: String,
        val top: Int,
        val left: Int,
    )
}
