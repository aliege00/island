package com.island.app.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.island.app.capture.AccessibilityScreenCapture
import com.island.app.capture.ScreenCapture
import com.island.app.data.DisplayGeometry
import com.island.app.data.IslandConfig
import com.island.app.data.IslandConfigStore
import com.island.app.read.ScreenReader
import com.island.app.read.ScreenTextCollector
import com.island.app.target.Target
import com.island.app.target.TreeTargetFinder
import com.island.app.ui.IslandTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Ada penceresini barındıran erişilebilirlik servisi.
 *
 * Pencere türü TYPE_ACCESSIBILITY_OVERLAY'dır; ayrı bir kayan pencere izni gerekmez.
 * Kapalıyken pencere yalnızca ada boyutundadır. Panel açılırken pencere bir kez
 * tam ekran olur ve tüm animasyon pencere içinde oynar.
 */
class IslandAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var overlayOwner: OverlayLifecycleOwner? = null

    private val configState = mutableStateOf(
        IslandConfig(
            x = 0,
            y = 0,
            width = IslandConfig.DEFAULT_WIDTH_DP,
            height = IslandConfig.DEFAULT_HEIGHT_DP,
            cornerRadius = IslandConfig.DEFAULT_CORNER_DP,
        ),
    )
    private val expandedState = mutableStateOf(false)
    private val fullScreenState = mutableStateOf(false)

    /** 2. aşama: ekran görüntüsü kaynağı. Henüz eylemlere bağlı değil. */
    val screenCapture: ScreenCapture by lazy(LazyThreadSafetyMode.NONE) {
        AccessibilityScreenCapture(this)
    }

    private val readingState = mutableStateOf(false)
    private val locateState = mutableStateOf(LocateUiState())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var readJob: Job? = null
    private var screenReader: ScreenReader? = null
    private var locateJob: Job? = null
    private var locateShownAt = 0L
    private var collapseWaiter: CompletableDeferred<Unit>? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WindowManager::class.java)
        configState.value = IslandConfigStore(this).load(DisplayGeometry.read(this))
        instance = this
        attachOverlay()
    }

    private fun attachOverlay() {
        if (overlayView != null) return
        val manager = windowManager ?: return

        val view = ComposeView(this)
        val owner = OverlayLifecycleOwner()
        owner.create()
        owner.start()

        view.setViewTreeLifecycleOwner(owner)
        view.setViewTreeViewModelStoreOwner(owner)
        view.setViewTreeSavedStateRegistryOwner(owner)
        view.setContent {
            IslandTheme {
                IslandOverlay(
                    config = configState.value,
                    expanded = expandedState.value,
                    fullScreen = fullScreenState.value,
                    reading = readingState.value,
                    locate = locateState.value,
                    onOpenRequest = ::expandOverlay,
                    onCollapseRequest = ::cancelLocateAndCollapse,
                    onCollapsed = ::onCollapseFinished,
                    onAction = ::onAction,
                    onStopReading = ::stopReading,
                    onLocateSearch = ::searchLocate,
                    onLocateCancel = ::cancelLocateAndCollapse,
                    onLocateSelect = ::selectLocateTarget,
                    onLocateConfirm = ::confirmLocate,
                )
            }
        }

        try {
            manager.addView(view, compactLayoutParams(configState.value))
            overlayView = view
            overlayOwner = owner
        } catch (error: RuntimeException) {
            Log.e(TAG, "Ada penceresi eklenemedi.", error)
            owner.destroy()
            stopSelf()
        }
    }

    private fun expandOverlay() {
        val view = overlayView ?: return
        val manager = windowManager ?: return
        if (expandedState.value || readingState.value) return

        if (!fullScreenState.value) {
            try {
                manager.updateViewLayout(view, fullScreenLayoutParams(focusable = locateState.value.phase == LocatePhase.Query))
            } catch (error: RuntimeException) {
                Log.e(TAG, "Ada penceresi büyütülemedi.", error)
                return
            }
            fullScreenState.value = true
        }
        expandedState.value = true
    }

    private fun collapseOverlay() {
        if (expandedState.value) {
            expandedState.value = false
        }
    }

    private fun onCollapseFinished() {
        try {
            clearLocateState()
            if (expandedState.value || !fullScreenState.value) return
            val view = overlayView ?: return
            val manager = windowManager ?: return

            try {
                manager.updateViewLayout(view, compactLayoutParams(configState.value))
                fullScreenState.value = false
            } catch (error: RuntimeException) {
                Log.e(TAG, "Ada penceresi küçültülemedi.", error)
            }
        } finally {
            collapseWaiter?.let { waiter ->
                collapseWaiter = null
                waiter.complete(Unit)
            }
        }
    }

    /**
     * Ayarlar ekranından gelen taslağı canlı olarak uygular. Kaydetmez.
     */
    private fun applyPreview(config: IslandConfig) {
        val geometry = DisplayGeometry.read(this)
        val safe = geometry.sanitize(config)
        if (safe == configState.value) return

        configState.value = safe

        // Panel açıksa pencere zaten tam ekrandır; yalnızca içerik yer değiştirir.
        if (fullScreenState.value) return
        val view = overlayView ?: return
        val manager = windowManager ?: return
        try {
            manager.updateViewLayout(view, compactLayoutParams(safe))
        } catch (error: RuntimeException) {
            Log.e(TAG, "Ada penceresi önizleme için güncellenemedi.", error)
        }
    }

    private fun onAction(action: IslandAction) {
        when (action) {
            IslandAction.ReadScreen -> startReading()
            IslandAction.Locate -> startLocate()
            IslandAction.Settings ->
                Toast.makeText(this, "${action.label} · sonraki aşamada", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * "Nerede?" kartını açar. Pencere klavye alabilmesi için odaklanabilir olur.
     */
    private fun startLocate() {
        if (readingState.value || !expandedState.value) return
        locateJob?.cancel()
        locateJob = null
        setOverlayFocus(true)
        locateState.value = LocateUiState(phase = LocatePhase.Query)
    }

    private fun searchLocate(rawQuery: String) {
        if (locateState.value.phase != LocatePhase.Query) return
        val query = rawQuery.trim()
        if (query.isEmpty()) {
            locateState.value = locateState.value.copy(message = "Önce bir şey yaz.")
            return
        }

        locateJob?.cancel()
        locateState.value = locateState.value.copy(message = null)
        locateJob = serviceScope.launch {
            val results = withContext(Dispatchers.Default) {
                TreeTargetFinder(this@IslandAccessibilityService).findAll(query)
            }
            if (!isActive || locateState.value.phase != LocatePhase.Query) return@launch
            when {
                results.isEmpty() -> {
                    locateState.value = locateState.value.copy(
                        results = emptyList(),
                        message = "Bulamadım.",
                    )
                }
                results.size == 1 -> showLocateTarget(results.first())
                else -> {
                    setOverlayFocus(false)
                    hideKeyboard()
                    locateShownAt = SystemClock.uptimeMillis()
                    locateState.value = locateState.value.copy(
                        phase = LocatePhase.Choices,
                        results = results,
                        target = null,
                        message = null,
                    )
                }
            }
        }
    }

    private fun selectLocateTarget(target: Target) {
        if (locateState.value.phase != LocatePhase.Choices) return
        showLocateTarget(target)
    }

    private fun showLocateTarget(target: Target) {
        setOverlayFocus(false)
        hideKeyboard()
        locateShownAt = SystemClock.uptimeMillis()
        locateState.value = locateState.value.copy(
            phase = LocatePhase.Marked,
            results = emptyList(),
            target = target,
            message = null,
        )
    }

    /** "Tamam": kart ve daire adaya çekilir; işaret kapanış bitince temizlenir. */
    private fun confirmLocate() {
        if (locateState.value.phase != LocatePhase.Marked) return
        setOverlayFocus(false)
        hideKeyboard()
        collapseOverlay()
    }

    private fun cancelLocateAndCollapse() {
        if (locateState.value.phase != LocatePhase.None) {
            locateJob?.cancel()
            locateJob = null
            setOverlayFocus(false)
            hideKeyboard()
            locateState.value = LocateUiState()
        }
        collapseOverlay()
    }

    private fun clearLocateState() {
        locateJob?.cancel()
        locateJob = null
        locateShownAt = 0L
        if (locateState.value != LocateUiState()) {
            locateState.value = LocateUiState()
        }
    }

    /** Tam ekran pencerenin klavye alabilmesi için odak bayrağını günceller. */
    private fun setOverlayFocus(focusable: Boolean) {
        if (!fullScreenState.value) return
        val view = overlayView ?: return
        val manager = windowManager ?: return
        try {
            manager.updateViewLayout(view, fullScreenLayoutParams(focusable))
        } catch (error: RuntimeException) {
            Log.e(TAG, "Ada penceresi odak durumu güncellenemedi.", error)
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(InputMethodManager::class.java) ?: return
        val token = overlayView?.windowToken ?: return
        imm.hideSoftInputFromWindow(token, 0)
    }

    /**
     * Panelin kapanmasını bekler, ekrandaki görünür metni toplar ve Türkçe okur.
     * Metin yalnızca bellekte tutulur; kaydedilmez ve loglanmaz.
     */
    private fun startReading() {
        if (readingState.value) return
        collapseOverlay()
        readingState.value = true

        readJob = serviceScope.launch {
            try {
                awaitCollapsed()

                val text = withContext(Dispatchers.Default) {
                    ScreenTextCollector(this@IslandAccessibilityService).collect()
                }
                if (!isActive || !readingState.value) return@launch
                if (text.isBlank()) {
                    Toast.makeText(
                        this@IslandAccessibilityService,
                        "Ekranda okunacak metin bulunamadı.",
                        Toast.LENGTH_SHORT,
                    ).show()
                    finishReading()
                    return@launch
                }

                val reader = ScreenReader(this@IslandAccessibilityService)
                screenReader = reader
                if (!reader.connect()) {
                    Toast.makeText(
                        this@IslandAccessibilityService,
                        "Cihazda metin okuma servisi açılamadı.",
                        Toast.LENGTH_LONG,
                    ).show()
                    finishReading()
                    return@launch
                }
                if (!isActive || !readingState.value) {
                    finishReading()
                    return@launch
                }
                if (!reader.hasOfflineTurkishVoice()) {
                    Toast.makeText(
                        this@IslandAccessibilityService,
                        "Cihazda internet gerektirmeyen Türkçe ses yok. Ayarlar'dan Türkçe metin okuma sesini indirin.",
                        Toast.LENGTH_LONG,
                    ).show()
                    finishReading()
                    return@launch
                }

                reader.speak(text) { finishReading() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                finishReading()
            }
        }
    }

    /** Panel kapanıp pencere yeniden ada boyuna küçülene kadar bekler. */
    private suspend fun awaitCollapsed() {
        if (!fullScreenState.value) return
        val waiter = CompletableDeferred<Unit>()
        collapseWaiter = waiter
        try {
            waiter.await()
        } finally {
            if (collapseWaiter === waiter) {
                collapseWaiter = null
            }
        }
    }

    private fun finishReading() {
        screenReader?.stopAndRelease()
        screenReader = null
        readingState.value = false
        readJob = null
    }

    /** Adadaki "Durdur" düğmesi okumayı durdurur. */
    private fun stopReading() {
        if (!readingState.value) return
        val job = readJob
        readJob = null
        job?.cancel()
        finishReading()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val manager = windowManager ?: return
        val geometry = DisplayGeometry.read(this)
        val safe = geometry.sanitize(configState.value)
        if (safe != configState.value) {
            configState.value = safe
        }

        val view = overlayView ?: return
        try {
            if (fullScreenState.value) {
                manager.updateViewLayout(
                    view,
                    fullScreenLayoutParams(focusable = locateState.value.phase == LocatePhase.Query),
                )
            } else {
                manager.updateViewLayout(view, compactLayoutParams(safe))
            }
        } catch (error: RuntimeException) {
            Log.e(TAG, "Ada penceresi yapılandırma değişiminde güncellenemedi.", error)
        }
    }

    /**
     * İşaretli ya da seçim bekleyen hedef varken ekran kayar veya değişirse
     * işaret temizlenir ve kart adaya çekilir. Kendi penceremiz ve klavye sayılmaz.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        val phase = locateState.value.phase
        if (phase != LocatePhase.Choices && phase != LocatePhase.Marked) return

        val pkg = e.packageName?.toString().orEmpty()
        if (pkg.isEmpty() || pkg == packageName || pkg == inputMethodPackage()) return
        if (SystemClock.uptimeMillis() - locateShownAt < LOCATE_SETTLE_MS) return

        when (e.eventType) {
            AccessibilityEvent.TYPE_VIEW_SCROLLED,
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            -> {
                clearLocateState()
                setOverlayFocus(false)
                hideKeyboard()
                collapseOverlay()
            }
        }
    }

    private fun inputMethodPackage(): String {
        val id = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD,
        ) ?: return ""
        return id.substringBefore('/')
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        locateJob?.cancel()
        locateJob = null
        locateState.value = LocateUiState()
        readJob?.cancel()
        readJob = null
        screenReader?.stopAndRelease()
        screenReader = null
        readingState.value = false
        serviceScope.cancel()
        detachOverlay()
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    private fun detachOverlay() {
        val view = overlayView
        overlayView = null
        if (view != null) {
            try {
                windowManager?.removeViewImmediate(view)
            } catch (error: RuntimeException) {
                Log.w(TAG, "Ada penceresi kaldırılamadı.", error)
            }
        }
        overlayOwner?.destroy()
        overlayOwner = null
        expandedState.value = false
        fullScreenState.value = false
        collapseWaiter?.let { waiter ->
            collapseWaiter = null
            waiter.complete(Unit)
        }
    }

    private fun compactLayoutParams(config: IslandConfig): WindowManager.LayoutParams {
        val geometry = DisplayGeometry.read(this)
        val safe = geometry.sanitize(config)
        val density = geometry.density

        return WindowManager.LayoutParams(
            (safe.width * density).roundToInt().coerceAtLeast(1),
            (safe.height * density).roundToInt().coerceAtLeast(1),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            COMPACT_FLAGS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (safe.x * density).roundToInt()
            y = (safe.y * density).roundToInt()
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            title = WINDOW_TITLE
        }
    }

    private fun fullScreenLayoutParams(focusable: Boolean = false): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            if (focusable) FOCUSABLE_FULLSCREEN_FLAGS else FULLSCREEN_FLAGS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            if (focusable) {
                softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            }
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            title = WINDOW_TITLE
        }

    companion object {
        private const val TAG = "IslandOverlay"
        private const val WINDOW_TITLE = "Ada"

        // Kendi penceremizin ve klavyenin olaylarını yok saymak için kısa bekleme.
        private const val LOCATE_SETTLE_MS = 450L

        private val COMPACT_FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        private val FULLSCREEN_FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        // FLAG_NOT_FOCUSABLE yok: metin kutusu odak alır ve klavye açılabilir.
        private val FOCUSABLE_FULLSCREEN_FLAGS = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        @Volatile
        var instance: IslandAccessibilityService? = null
            private set

        /**
         * Ayarlar ekranındaki taslağı çalışan adaya uygular. Servis kapalıysa bir şey yapmaz.
         */
        fun preview(config: IslandConfig) {
            instance?.applyPreview(config)
        }

        /**
         * Ada adası servisinin sistem ayarlarında açık olup olmadığını söyler.
         */
        fun isEnabled(context: Context): Boolean {
            val manager = context.getSystemService(AccessibilityManager::class.java) ?: return false
            if (!manager.isEnabled) return false

            val expected = ComponentName(context, IslandAccessibilityService::class.java)
            val enabledServices = manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK,
            ) ?: return false

            return enabledServices.any { info ->
                val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
                ComponentName(serviceInfo.packageName, serviceInfo.name) == expected
            }
        }
    }
}
