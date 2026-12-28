package com.island.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.island.app.data.IslandConfigStore
import com.island.app.ui.IslandApp
import com.island.app.ui.IslandTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        deleteLegacyCaptures()

        val store = IslandConfigStore(applicationContext)
        setContent {
            IslandTheme {
                IslandApp(store = store)
            }
        }
    }

    /**
     * Eski sürümlerin ekran görüntüsü kaydettiği klasörü siler.
     * Ekran görüntüleri artık yalnızca bellekte tutulur.
     */
    private fun deleteLegacyCaptures() {
        val folder = File(noBackupFilesDir, LEGACY_CAPTURES_DIR)
        if (folder.exists()) {
            folder.deleteRecursively()
        }
    }

    private companion object {
        const val LEGACY_CAPTURES_DIR = "captures"
    }
}
