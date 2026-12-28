package com.island.app.data

import android.content.Context

/**
 * Ada ayarlarını cihazda saklar. Kayıt yoksa çentikten hesaplanan varsayılanı döndürür.
 */
class IslandConfigStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(geometry: DisplayGeometry = DisplayGeometry.read(appContext)): IslandConfig {
        if (!prefs.contains(KEY_X)) {
            return geometry.defaultConfig()
        }

        val saved = IslandConfig(
            x = prefs.getInt(KEY_X, 0),
            y = prefs.getInt(KEY_Y, 0),
            width = prefs.getInt(KEY_WIDTH, IslandConfig.DEFAULT_WIDTH_DP),
            height = prefs.getInt(KEY_HEIGHT, IslandConfig.DEFAULT_HEIGHT_DP),
            cornerRadius = prefs.getInt(KEY_CORNER, IslandConfig.DEFAULT_CORNER_DP),
        )
        return geometry.sanitize(saved)
    }

    fun save(config: IslandConfig) {
        prefs.edit()
            .putInt(KEY_X, config.x)
            .putInt(KEY_Y, config.y)
            .putInt(KEY_WIDTH, config.width)
            .putInt(KEY_HEIGHT, config.height)
            .putInt(KEY_CORNER, config.cornerRadius)
            .apply()
    }

    /**
     * Kayıtlı ayarları siler ve çentikten hesaplanan varsayılanı döndürür.
     */
    fun reset(geometry: DisplayGeometry = DisplayGeometry.read(appContext)): IslandConfig {
        prefs.edit().clear().apply()
        return geometry.defaultConfig()
    }

    private companion object {
        const val PREFS_NAME = "island_config"
        const val KEY_X = "x"
        const val KEY_Y = "y"
        const val KEY_WIDTH = "width"
        const val KEY_HEIGHT = "height"
        const val KEY_CORNER = "corner"
    }
}
