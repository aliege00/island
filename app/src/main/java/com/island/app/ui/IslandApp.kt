package com.island.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.island.app.data.DisplayGeometry
import com.island.app.data.IslandConfig
import com.island.app.data.IslandConfigStore
import com.island.app.overlay.IslandAccessibilityService

private val IslandConfigSaver = listSaver<IslandConfig, Int>(
    save = { listOf(it.x, it.y, it.width, it.height, it.cornerRadius) },
    restore = { values ->
        IslandConfig(
            x = values[0],
            y = values[1],
            width = values[2],
            height = values[3],
            cornerRadius = values[4],
        )
    },
)

/**
 * Uygulamanın iki durumu: izin yönlendirmesi ve ayar ekranı.
 * Kaydedilmemiş taslak, ayar ekranından çıkılırken adadan geri alınır.
 */
@Composable
fun IslandApp(store: IslandConfigStore) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val geometry = remember { DisplayGeometry.read(context) }

    var enabled by remember { mutableStateOf(IslandAccessibilityService.isEnabled(context)) }
    var draft by rememberSaveable(stateSaver = IslandConfigSaver) {
        mutableStateOf(store.load(geometry))
    }
    var status by rememberSaveable { mutableStateOf<String?>(null) }

    val latestDraft by rememberUpdatedState(draft)
    val latestGeometry by rememberUpdatedState(geometry)

    val openAccessibilitySettings: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    enabled = IslandAccessibilityService.isEnabled(context)
                }

                Lifecycle.Event.ON_PAUSE -> {
                    // Kaydedilmemiş taslağı ve adadaki canlı önizlemeyi kayıtlı hale döndür.
                    val saved = store.load(latestGeometry)
                    if (latestDraft != saved) {
                        draft = saved
                        status = null
                        IslandAccessibilityService.preview(saved)
                    }
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(enabled, geometry) {
        if (enabled) {
            val safe = geometry.sanitize(draft)
            if (safe != draft) {
                draft = safe
            }
            IslandAccessibilityService.preview(safe)
        }
    }

    if (enabled) {
        SettingsScreen(
            geometry = geometry,
            draft = draft,
            status = status,
            onDraftChange = { updated ->
                val safe = geometry.sanitize(updated)
                if (safe != draft) {
                    draft = safe
                    status = null
                    IslandAccessibilityService.preview(safe)
                }
            },
            onSave = {
                val safe = geometry.sanitize(draft)
                draft = safe
                store.save(safe)
                IslandAccessibilityService.preview(safe)
                status = "Kaydedildi."
            },
            onReset = {
                val defaults = store.reset(geometry)
                draft = defaults
                IslandAccessibilityService.preview(defaults)
                status = "Sıfırlandı."
            },
            onOpenAccessibilitySettings = openAccessibilitySettings,
        )
    } else {
        OnboardingScreen(onOpenAccessibilitySettings = openAccessibilitySettings)
    }
}
