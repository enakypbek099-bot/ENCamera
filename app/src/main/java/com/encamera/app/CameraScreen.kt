package com.encamera.app

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.provider.MediaStore
import android.util.Rational
import android.view.Surface
import android.widget.Toast
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.encamera.app.ui.BottomPanel
import com.encamera.app.ui.C
import com.encamera.app.ui.FocusOverlay
import com.encamera.app.ui.TopBar
import com.encamera.app.ui.Viewer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCamera2Interop::class)
private fun buildCapture(front: Boolean): ImageCapture {
    val sel = ResolutionSelector.Builder()
        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
        .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
        .build()
    val b = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
        .setJpegQuality(98)
        .setResolutionSelector(sel)
    val ext = Camera2Interop.Extender(b)
    ext.setCaptureRequestOption(
        CaptureRequest.NOISE_REDUCTION_MODE,
        if (front) CaptureRequest.NOISE_REDUCTION_MODE_FAST
        else CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY
    )
    ext.setCaptureRequestOption(
        CaptureRequest.EDGE_MODE,
        CaptureRequest.EDGE_MODE_HIGH_QUALITY
    )
    return b.build()
}

@Composable
fun CameraScreen() {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val st = remember { CamState() }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    val flash = remember { Animatable(0f) }

    val previewView = remember {
        PreviewView(ctx).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val prevSel = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
    }
    val capBack = remember { buildCapture(false) }
    val capFront = remember { buildCapture(true) }
    val imageCapture = if (st.useBack) capBack else capFront

    LaunchedEffect(st.useBack, viewSize) {
        if (viewSize.width == 0 || viewSize.height == 0) return@LaunchedEffect
        val provider = ProcessCameraProvider.getInstance(ctx).get()
        val preview = Preview.Builder()
            .setResolutionSelector(prevSel)
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val selector = if (st.useBack) CameraSelector.DEFAULT_BACK_CAMERA
        else CameraSelector.DEFAULT_FRONT_CAMERA
        val viewPort = ViewPort.Builder(
            Rational(viewSize.width, viewSize.height),
            Surface.ROTATION_0
        ).setScaleType(ViewPort.FILL_CENTER).build()
        val group = UseCaseGroup.Builder()
            .setViewPort(viewPort)
            .addUseCase(preview)
            .addUseCase(imageCapture)
            .build()
        provider.unbindAll()
        val cam = provider.bindToLifecycle(lifecycleOwner, selector, group)
        st.onBound(cam)
    }

    LaunchedEffect(st.torch, st.camera) {
        st.camera?.cameraControl?.enableTorch(st.torch)
    }

    fun lockAt(x: Float, y: Float) {
        st.lockApplied = true
        st.afLock = true
        st.focusAndHold(previewView.meteringPointFactory, x, y)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            delay(700)
            if (st.afLock) st.setAeLock(true)
        }
    }

    fun unlock() {
        st.afLock = false
        st.lockApplied = false
        st.setAeLock(false)
        st.camera?.cameraControl?.cancelFocusAndMetering()
        st.fpStamp++
    }

    // AE/AF button in the bottom panel
    LaunchedEffect(st.afLock) {
        if (st.afLock != st.lockApplied) {
            if (st.afLock) lockAt(viewSize.width / 2f, viewSize.height / 2f)
            else unlock()
        }
    }

    fun shoot() {
        if (st.mode != "photo") return
        scope.launch {
            flash.snapTo(0.7f)
            flash.animateTo(0f, tween(250))
        }
        takePhoto(ctx, imageCapture, !st.useBack, st, scope)
    }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val r = AR_RATIOS[st.arIndex]
            var w = maxWidth
            var h = maxHeight
            if (r > 0f) {
                h = maxWidth / r
                w = maxWidth
                if (h > maxHeight) {
                    h = maxHeight
                    w = maxHeight * r
                }
            }
            val bw = w
            val bh = h
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(bw, bh)
                    .clip(RoundedCornerShape(if (r > 0f) 20.dp else 0.dp))
                    .onSizeChanged { viewSize = it }
            ) {
                AndroidView({ previewView }, Modifier.fillMaxSize())

                // touch layer: tap = focus, long press = AE/AF lock, vertical swipe = EV
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { o ->
                                    if (st.afLock) unlock()
                                    else st.tapFocus(previewView.meteringPointFactory, o.x, o.y)
                                },
                                onLongPress = { o -> lockAt(o.x, o.y) }
                            )
                        }
                        .pointerInput(Unit) {
                            var ev0 = 0f
                            var acc = 0f
                            detectVerticalDragGestures(
                                onDragStart = { o ->
                                    ev0 = st.evc
                                    acc = 0f
                                    if (!st.afLock) st.showFp(o.x, o.y)
                                },
                                onDragEnd = { st.fpStamp++ },
                                onDragCancel = { st.fpStamp++ },
                                onVerticalDrag = { change, dy ->
                                    change.consume()
                                    acc += dy
                                    st.setEv(ev0 - acc / density / 40f)
                                    st.fpStamp++
                                }
                            )
                        }
                )

                Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flash.value)))
                FocusOverlay(st, bw, bh)
            }
        }

        Column(Modifier.align(Alignment.TopCenter)) {
            TopBar(st, onSettings = { /* step 9 */ })
        }
        Column(Modifier.align(Alignment.BottomCenter)) {
            BottomPanel(st, onShutter = { shoot() })
        }

        val uri = st.lastUri
        if (st.viewer && uri != null) {
            Viewer(uri, onClose = { st.viewer = false })
        }
    }
}

private fun takePhoto(
    ctx: Context,
    imageCapture: ImageCapture,
    front: Boolean,
    st: CamState,
    scope: CoroutineScope
) {
    val name = "IMG_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/ENCamera")
    }
    val output = ImageCapture.OutputFileOptions.Builder(
        ctx.contentResolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        values
    ).setMetadata(ImageCapture.Metadata().apply { isReversedHorizontal = front }).build()

    imageCapture.takePicture(
        output,
        ContextCompat.getMainExecutor(ctx),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                Toast.makeText(ctx, "Сохранено в галерею", Toast.LENGTH_SHORT).show()
                val uri = result.savedUri ?: return
                st.lastUri = uri
                scope.launch(Dispatchers.IO) {
                    ImageUtil.load(ctx, uri, 160)?.let { st.thumb = it.asImageBitmap() }
                }
            }

            override fun onError(e: ImageCaptureException) {
                Toast.makeText(ctx, "Ошибка съёмки", Toast.LENGTH_SHORT).show()
            }
        }
    )
}
