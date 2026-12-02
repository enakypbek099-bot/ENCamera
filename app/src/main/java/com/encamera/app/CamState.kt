package com.encamera.app

import android.net.Uri
import androidx.camera.core.Camera
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.exp
import kotlin.math.ln

val AR_LABELS = listOf("3:4", "1:1", "16:9", "Полный")
val AR_RATIOS = listOf(0.75f, 1f, 9f / 16f, 0f)
val VRES = listOf("1080p", "4K", "8K")
val FX_NAMES = listOf(
    "Оригинал", "Яркий", "Тёплый", "Холодный", "Gold", "Portra", "ColorPlus",
    "E100", "C200", "500T", "Tri-X", "HP5", "Фейд", "Нуар", "Сепия",
    "Винтаж", "Кино", "Драма", "Пастель", "Закат", "Неон"
)

class CamState {
    var useBack by mutableStateOf(true)
    var mp by mutableIntStateOf(12)
    var arIndex by mutableIntStateOf(3)
    var raw by mutableStateOf(false)
    var live by mutableStateOf(false)
    var torch by mutableStateOf(false)
    var hasTorch by mutableStateOf(false)
    var mode by mutableStateOf("photo")
    var ctl by mutableStateOf("S")
    var dial by mutableStateOf<String?>(null)
    var wbIndex by mutableIntStateOf(0)
    var afLock by mutableStateOf(false)
    var fxOpen by mutableStateOf(false)
    var fx by mutableIntStateOf(0)
    var vi by mutableIntStateOf(0)
    var vfps by mutableIntStateOf(30)
    var zoom by mutableFloatStateOf(1f)
    var zo by mutableFloatStateOf(0f)
    var camera by mutableStateOf<Camera?>(null)
    var lastUri by mutableStateOf<Uri?>(null)
    var thumb by mutableStateOf<ImageBitmap?>(null)
    var viewer by mutableStateOf(false)

    private var zl = 0f
    private var zMin = 1f
    private var zMax = 1f
    private var prevAr = 3

    fun onBound(cam: Camera) {
        camera = cam
        hasTorch = cam.cameraInfo.hasFlashUnit()
        torch = false
        val z = cam.cameraInfo.zoomState.value
        zMin = z?.minZoomRatio ?: 1f
        zMax = z?.maxZoomRatio ?: 1f
        zl = 0f
        zoom = 1f
        zo = 0f
    }

    fun dragZoom(dxDp: Float) {
        zo += dxDp
        if (zMax <= zMin) return
        zl = (zl - dxDp * 0.014f).coerceIn(ln(zMin), ln(zMax))
        zoom = exp(zl)
        camera?.cameraControl?.setZoomRatio(zoom)
    }

    fun flip() {
        useBack = !useBack
        if (!useBack) mp = 12
    }

    @JvmName("switchMode")
    fun setMode(m: String) {
        val toVideo = m == "video"
        val wasVideo = mode == "video"
        if (toVideo && !wasVideo) {
            prevAr = arIndex
            arIndex = 3
        } else if (!toVideo && wasVideo) {
            arIndex = prevAr
        }
        mode = m
        dial = null
    }
}
