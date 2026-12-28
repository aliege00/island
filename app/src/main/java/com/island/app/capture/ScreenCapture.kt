package com.island.app.capture

import android.graphics.Bitmap

/**
 * Ekran görüntüsü kaynağı.
 *
 * Uygulaması [AccessibilityScreenCapture]'tir; `AccessibilityService.takeScreenshot()`
 * kullanır. Görüntü yalnızca bellekte yaşar. [capture] verilen iş bloğu bitince
 * bitmap'i geri dönüştürür; çağıran taraf bitmap'i saklamamalıdır.
 */
interface ScreenCapture {
    /**
     * Ekran görüntüsünü alır, [use] bloğuna verir ve blok bitince belleği serbest bırakır.
     * Blok içinde yapılan işin sonucunu döndürür.
     */
    suspend fun <T> capture(use: (Bitmap) -> T): Result<T>
}
