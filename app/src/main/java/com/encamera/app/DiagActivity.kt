package com.encamera.app

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.CamcorderProfile
import android.os.Build
import android.os.Bundle
import android.util.Size
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encamera.app.ui.C
import com.encamera.app.ui.Pill
import com.encamera.app.ui.PillText
import java.util.Locale
import kotlin.math.sqrt

class DiagActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = buildCameraReport(this)
        setContent { DiagScreen(report) }
    }
}

@Composable
fun DiagScreen(report: String) {
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(C.Bg)
            .padding(16.dp)
    ) {
        Text(
            "Диагностика камеры",
            color = C.Accent,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(12.dp))
        Row {
            Pill({
                val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("camera", report))
                Toast.makeText(ctx, "Скопировано", Toast.LENGTH_SHORT).show()
            }) { PillText("Копировать") }
            Spacer(Modifier.padding(horizontal = 5.dp))
            Pill({
                val i = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, report)
                ctx.startActivity(Intent.createChooser(i, null))
            }) { PillText("Отправить") }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            report,
            color = C.Tx,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        )
    }
}

private val CAPS = mapOf(
    0 to "BACKWARD_COMPATIBLE", 1 to "MANUAL_SENSOR", 2 to "MANUAL_POST_PROCESSING",
    3 to "RAW", 4 to "PRIVATE_REPROCESSING", 5 to "READ_SENSOR_SETTINGS",
    6 to "BURST_CAPTURE", 7 to "YUV_REPROCESSING", 8 to "DEPTH_OUTPUT",
    9 to "HIGH_SPEED_VIDEO", 10 to "MOTION_TRACKING", 11 to "LOGICAL_MULTI_CAMERA",
    12 to "MONOCHROME", 13 to "SECURE_IMAGE_DATA", 14 to "SYSTEM_CAMERA",
    15 to "OFFLINE_PROCESSING", 16 to "ULTRA_HIGH_RESOLUTION_SENSOR",
    17 to "REMOSAIC_REPROCESSING", 18 to "DYNAMIC_RANGE_TEN_BIT",
    19 to "STREAM_USE_CASE", 20 to "COLOR_SPACE_PROFILES"
)
private val EXT = mapOf(0 to "AUTOMATIC", 1 to "FACE_RETOUCH", 2 to "BOKEH", 3 to "HDR", 4 to "NIGHT")
private val LEVEL = mapOf(0 to "LIMITED", 1 to "FULL", 2 to "LEGACY", 3 to "LEVEL_3", 4 to "EXTERNAL")

private fun mp(w: Int, h: Int): String =
    String.format(Locale.US, "%.1f", w.toLong() * h / 1_000_000.0)

private fun sizes(arr: Array<Size>?, n: Int): String {
    if (arr == null || arr.isEmpty()) return "-"
    return arr.sortedByDescending { it.width.toLong() * it.height }
        .take(n)
        .joinToString(", ") { "${it.width}x${it.height} (${mp(it.width, it.height)}MP)" }
}

@SuppressLint("NewApi")
private fun describe(sb: StringBuilder, c: CameraCharacteristics, indent: String) {
    val fl = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
    val ph = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
    val eq = if (fl != null && ph != null) {
        val diag = sqrt(ph.width * ph.width + ph.height * ph.height)
        fl.joinToString { String.format(Locale.US, "%.0fmm", it * 43.27f / diag) }
    } else "?"
    sb.appendLine("${indent}focal: ${fl?.joinToString { "${it}mm" } ?: "?"} (35mm-equiv: $eq)")

    val px = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
    sb.appendLine(
        "${indent}sensor: ${ph?.width}x${ph?.height} mm, pixelArray: ${px?.width}x${px?.height}" +
            (if (px != null) " (${mp(px.width, px.height)}MP)" else "")
    )
    val zr = c.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
    sb.appendLine("${indent}zoomRatioRange: ${zr?.lower}..${zr?.upper}")
    sb.appendLine("${indent}maxDigitalZoom: ${c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM)}")
    c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)?.let {
        sb.appendLine("${indent}ISO: ${it.lower}..${it.upper}")
    }
    c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)?.let {
        sb.appendLine("${indent}shutter: ${it.lower / 1e9}..${it.upper / 1e9} s")
    }
    c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)?.let {
        sb.appendLine(
            "${indent}EV: ${it.lower}..${it.upper} step ${c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)}"
        )
    }
    sb.appendLine(
        "${indent}noiseReductionModes: " +
            (c.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)?.joinToString() ?: "?")
    )
    sb.appendLine(
        "${indent}edgeModes: " +
            (c.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)?.joinToString() ?: "?")
    )
    val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
    if (map != null) {
        sb.appendLine("${indent}JPEG: ${sizes(map.getOutputSizes(ImageFormat.JPEG), 4)}")
        sb.appendLine("${indent}JPEG hi-res: ${sizes(map.getHighResolutionOutputSizes(ImageFormat.JPEG), 3)}")
        sb.appendLine("${indent}RAW: ${sizes(map.getOutputSizes(ImageFormat.RAW_SENSOR), 3)}")
        sb.appendLine("${indent}YUV: ${sizes(map.getOutputSizes(ImageFormat.YUV_420_888), 2)}")
    }
    val mx = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION)
    sb.appendLine(
        "${indent}MAX_RES JPEG: " +
            (if (mx != null) sizes(mx.getOutputSizes(ImageFormat.JPEG), 3) else "none")
    )
}

@SuppressLint("NewApi")
@OptIn(ExperimentalCamera2Interop::class)
fun buildCameraReport(ctx: Context): String {
    val sb = StringBuilder()
    sb.appendLine(
        "Device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    )
    val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val ids = try {
        cm.cameraIdList
    } catch (e: Exception) {
        emptyArray<String>()
    }
    sb.appendLine("cameraIdList: ${ids.joinToString()}")

    for (id in ids) {
        sb.appendLine()
        try {
            val c = cm.getCameraCharacteristics(id)
            sb.appendLine("=== Camera id $id ===")
            val facing = c.get(CameraCharacteristics.LENS_FACING)
            sb.appendLine(
                "facing: " + when (facing) {
                    0 -> "FRONT"
                    1 -> "BACK"
                    2 -> "EXTERNAL"
                    else -> "?"
                }
            )
            sb.appendLine("hardwareLevel: ${LEVEL[c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)] ?: "?"}")
            val caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
            sb.appendLine("caps: " + (caps?.joinToString { CAPS[it] ?: "#$it" } ?: "?"))
            val phys = c.physicalCameraIds
            sb.appendLine("physicalIds: " + (if (phys.isEmpty()) "none" else phys.joinToString()))
            try {
                val ec = cm.getCameraExtensionCharacteristics(id)
                sb.appendLine("extensions: " + ec.supportedExtensions.joinToString { EXT[it] ?: "#$it" })
            } catch (e: Exception) {
                sb.appendLine("extensions: error ${e.javaClass.simpleName}")
            }
            val idInt = id.toIntOrNull()
            if (idInt != null) {
                val q = listOf(
                    "1080p" to CamcorderProfile.QUALITY_1080P,
                    "2160p" to CamcorderProfile.QUALITY_2160P,
                    "8K" to CamcorderProfile.QUALITY_8KUHD
                )
                sb.appendLine(
                    "video: " + q.joinToString { (n, k) ->
                        if (CamcorderProfile.hasProfile(idInt, k)) {
                            val p = CamcorderProfile.get(idInt, k)
                            "$n ${p?.videoFrameWidth}x${p?.videoFrameHeight}@${p?.videoFrameRate}"
                        } else "$n -"
                    }
                )
            }
            describe(sb, c, "")
            for (pid in phys) {
                sb.appendLine("--- physical $pid ---")
                try {
                    describe(sb, cm.getCameraCharacteristics(pid), "  ")
                } catch (e: Exception) {
                    sb.appendLine("  not accessible: ${e.javaClass.simpleName}")
                }
            }
        } catch (e: Exception) {
            sb.appendLine("=== Camera id $id error: ${e.javaClass.simpleName} ${e.message} ===")
        }
    }

    sb.appendLine()
    sb.appendLine("=== CameraX availableCameraInfos ===")
    try {
        val provider = ProcessCameraProvider.getInstance(ctx).get()
        for (ci in provider.availableCameraInfos) {
            val z = ci.zoomState.value
            sb.appendLine(
                "id ${Camera2CameraInfo.from(ci).cameraId}: zoom ${z?.minZoomRatio}..${z?.maxZoomRatio}, flash=${ci.hasFlashUnit()}"
            )
        }
    } catch (e: Exception) {
        sb.appendLine("error: ${e.javaClass.simpleName} ${e.message}")
    }
    return sb.toString()
}
