package com.island.app.capture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.ScreenshotResult
import android.graphics.Bitmap
import android.view.Display
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * [ScreenCapture] arayüzünün `AccessibilityService.takeScreenshot()` ile uygulaması.
 *
 * Servis yapılandırmasında `canTakeScreenshot="true"` olmalıdır. Görüntü alındıktan sonra
 * donanım tamponundan yazılım bitmap'ine kopyalanır. Bitmap yalnızca bellekte tutulur;
 * iş bloğu bitince geri dönüştürülür. Diske hiçbir şey yazılmaz.
 */
class AccessibilityScreenCapture(
    private val service: AccessibilityService,
) : ScreenCapture {

    override suspend fun <T> capture(use: (Bitmap) -> T): Result<T> {
        val bitmap = takeScreenshot().getOrElse { return Result.failure(it) }
        return try {
            Result.success(use(bitmap))
        } catch (error: Throwable) {
            Result.failure(error)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private suspend fun takeScreenshot(): Result<Bitmap> =
        suspendCancellableCoroutine { continuation ->
            val callback = object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(result: ScreenshotResult) {
                    val converted = runCatching { result.toSoftwareBitmap() }
                    if (continuation.isActive) {
                        continuation.resume(
                            converted.fold(
                                onSuccess = { Result.success(it) },
                                onFailure = { Result.failure(it) },
                            ),
                        )
                    } else {
                        converted.getOrNull()?.recycle()
                    }
                }

                override fun onFailure(errorCode: Int) {
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(ScreenCaptureException(errorCode)))
                    }
                }
            }

            try {
                service.takeScreenshot(Display.DEFAULT_DISPLAY, service.mainExecutor, callback)
            } catch (error: RuntimeException) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(error))
                }
            }
        }

    /**
     * Donanım tamponunu yazılım bitmap'ine kopyalar ve tamponu kapatır.
     * Kopya, tampon kapatıldıktan sonra da kullanılabilir.
     */
    private fun ScreenshotResult.toSoftwareBitmap(): Bitmap {
        val buffer = hardwareBuffer
        try {
            val wrapped = Bitmap.wrapHardwareBuffer(buffer, colorSpace)
                ?: throw IllegalStateException("Ekran görüntüsü bitmap'e çevrilemedi.")
            val software = wrapped.copy(Bitmap.Config.ARGB_8888, false)
                ?: throw IllegalStateException("Ekran görüntüsü kopyalanamadı.")
            return software
        } finally {
            buffer.close()
        }
    }
}

/** `takeScreenshot()` hata kodunu taşır. */
class ScreenCaptureException(val errorCode: Int) :
    Exception("Ekran görüntüsü alınamadı (kod $errorCode)")
