package com.island.app.target

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

/**
 * Erişilebilirlik ağacında yazıya ve içerik açıklamasına göre arar.
 *
 * Karşılaştırma Türkçe büyük/küçük harf kuralına uyar: I/ı ve İ/i eşleşir.
 * Sonuçlar yukarıdan aşağı, soldan sağa sıralanır.
 */
class TreeTargetFinder(private val service: AccessibilityService) : TargetFinder {

    override suspend fun findAll(query: String): List<Target> {
        val needle = normalize(query)
        if (needle.isEmpty()) return emptyList()

        val root = service.rootInActiveWindow ?: return emptyList()
        val metrics = service.resources.displayMetrics
        val screen = Rect(0, 0, metrics.widthPixels, metrics.heightPixels)

        val found = mutableListOf<Target>()
        collect(root, screen, needle, found)
        return found
            .sortedWith(compareBy<Target> { it.bounds.top }.thenBy { it.bounds.left })
            .distinctBy { it.bounds }
    }

    private fun collect(
        node: AccessibilityNodeInfo,
        screen: Rect,
        needle: String,
        out: MutableList<Target>,
    ) {
        if (node.isPassword) return

        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        val visible = node.isVisibleToUser && !bounds.isEmpty && Rect.intersects(bounds, screen)
        if (visible) {
            val label = matchingLabel(node, needle)
            if (label != null) {
                out += Target(label = label, bounds = Rect(bounds))
                // Eşleşen öğenin alt öğeleri aynı hedefi tekrar üretmesin.
                return
            }
        }

        val childCount = node.childCount
        for (index in 0 until childCount) {
            val child = node.getChild(index) ?: continue
            collect(child, screen, needle, out)
        }
    }

    private fun matchingLabel(node: AccessibilityNodeInfo, needle: String): String? {
        val text = node.text?.toString()?.trim().orEmpty()
        if (text.isNotEmpty() && normalize(text).contains(needle)) return text

        val description = node.contentDescription?.toString()?.trim().orEmpty()
        if (description.isNotEmpty() && normalize(description).contains(needle)) return description
        return null
    }

    companion object {
        private val TURKISH = Locale.forLanguageTag("tr-TR")

        /** Türkçe kurallarla küçük harfe çevirir: I → ı, İ → i. */
        fun normalize(value: String): String = value.trim().lowercase(TURKISH)
    }
}
