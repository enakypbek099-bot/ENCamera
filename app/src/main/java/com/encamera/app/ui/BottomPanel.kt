package com.encamera.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encamera.app.CamState
import com.encamera.app.FX_NAMES
import java.util.Locale

@Composable
fun BottomPanel(st: CamState, onShutter: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.45f to Color(0xCC000000),
                    1f to Color(0xCC000000)
                )
            )
            .navigationBarsPadding()
    ) {
        ZoomRow(st)
        if (st.fxOpen) FxRow(st) else if (st.mode != "video") ReadoutRow(st)
        Dock(st, onShutter)
        Tabs(st)
    }
}

@Composable
private fun ZoomRow(st: CamState) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            String.format(Locale.US, "%.1fx", st.zoom),
            Modifier.width(44.dp),
            textAlign = TextAlign.End,
            color = C.Tx,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = AppFont
        )
        Canvas(
            Modifier
                .width(196.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0x66000000))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dx ->
                        change.consume()
                        st.dragZoom(dx / density)
                    }
                }
        ) {
            val cx = size.width / 2f
            val step = 10.dp.toPx()
            val off = (st.zo % 10f).dp.toPx()
            val th = 14.dp.toPx()
            val top = (size.height - th) / 2f
            for (k in -25..25) {
                val x = cx + k * step + off
                drawLine(Color(0x66FFFFFF), Offset(x, top), Offset(x, top + th), 1.dp.toPx())
            }
            drawLine(
                C.Accent,
                Offset(cx, 3.dp.toPx()),
                Offset(cx, size.height - 3.dp.toPx()),
                2.dp.toPx()
            )
        }
        val shape = RoundedCornerShape(17.dp)
        Box(
            Modifier
                .size(width = 40.dp, height = 34.dp)
                .clip(shape)
                .background(if (st.fxOpen) C.Cream else C.Pill)
                .border(1.dp, if (st.fxOpen) C.Cream else C.PillBorder, shape)
                .clickable { st.fxOpen = !st.fxOpen; st.dial = null },
            contentAlignment = Alignment.Center
        ) {
            SvgIcon(Ic.fx, 20.dp, if (st.fxOpen) C.OnCream else C.Tx)
        }
    }
}

@Composable
private fun FxRow(st: CamState) {
    LazyRow(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(FX_NAMES) { i, name ->
            val sel = st.fx == i
            val sh = RoundedCornerShape(18.dp)
            Column(
                Modifier.width(56.dp).clickable { st.fx = i },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(sh)
                        .background(Color(0xFF1A1512))
                        .then(if (sel) Modifier.border(2.dp, Color.White, sh) else Modifier)
                )
                Text(
                    name,
                    Modifier.padding(top = 5.dp),
                    color = if (sel) Color.White else C.Dim,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AppFont,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ReadoutRow(st: CamState) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Readout("SS", "Авто", st.ctl == "I", st.dial == "SS") {
                st.dial = if (st.dial == "SS") null else "SS"
            }
            Readout("EV", "0.0", false, st.dial == "EV") {
                st.dial = if (st.dial == "EV") null else "EV"
            }
            Readout("ISO", "Авто", st.ctl == "S", st.dial == "ISO") {
                st.dial = if (st.dial == "ISO") null else "ISO"
            }
        }
        Msi(st)
    }
}

@Composable
private fun Readout(
    label: String,
    value: String,
    off: Boolean,
    active: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        Modifier
            .alpha(if (off) 0.35f else 1f)
            .clip(shape)
            .background(C.Glass)
            .border(1.dp, if (active) C.Accent else Color(0x1CFFFFFF), shape)
            .clickable(enabled = !off, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = C.Dim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = AppFont)
        Text(value, color = C.Tx, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = AppFont)
    }
}

@Composable
private fun Msi(st: CamState) {
    val shape = RoundedCornerShape(17.dp)
    Row(
        Modifier
            .height(34.dp)
            .clip(shape)
            .background(C.Glass)
            .border(1.dp, Color(0x1FFFFFFF), shape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("M", "S", "I").forEach { k ->
            val on = st.ctl == k
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (on) Color(0xFF2C211B) else Color.Transparent)
                    .then(if (on) Modifier.border(1.dp, Color(0x40FFFFFF), CircleShape) else Modifier)
                    .clickable { st.ctl = k; st.dial = null },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    k,
                    color = if (on) Color.White else C.Dim,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = AppFont
                )
            }
        }
    }
}

@Composable
private fun Dock(st: CamState, onShutter: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail of the last photo
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(10.dp))
                .clickable(enabled = st.lastUri != null) { st.viewer = true }
        ) {
            val t = st.thumb
            if (t != null) {
                Image(t, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }

        // AE/AF lock ring
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (st.afLock) Brush.linearGradient(listOf(C.Accent, C.Accent))
                    else Brush.radialGradient(listOf(Color(0xFF2E2E2E), Color(0xFF141414)))
                )
                .border(2.dp, C.Accent, CircleShape)
                .clickable { st.afLock = !st.afLock },
            contentAlignment = Alignment.Center
        ) {
            SvgIcon(Ic.af, 20.dp, if (st.afLock) C.OnAccent else C.Tx)
        }

        // Shutter
        val video = st.mode == "video"
        val src = remember { MutableInteractionSource() }
        val pressed by src.collectIsPressedAsState()
        val sc by animateFloatAsState(if (pressed) 0.92f else 1f, tween(100), label = "shut")
        Box(
            Modifier
                .size(66.dp)
                .scale(sc)
                .drawBehind {
                    val r = size.minDimension / 2f
                    drawCircle(if (video) Color(0x88FF3B2F) else Color(0x18FFFFFF), r + 5.dp.toPx())
                    drawCircle(Color(0xFF1D1815), r + 4.dp.toPx())
                }
                .clip(CircleShape)
                .background(
                    if (video) Brush.radialGradient(listOf(Color(0xFFFF6A5A), Color(0xFFD3291D)))
                    else Brush.radialGradient(listOf(Color(0xFFECECEC), Color(0xFFA9A9A9)))
                )
                .clickable(interactionSource = src, indication = null, onClick = onShutter)
        )

        // White balance
        Box(
            Modifier
                .size(54.dp)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFFEE4444), Color(0xFFFFBB33), Color(0xFF44CC66),
                            Color(0xFF3388FF), Color(0xFFCC44FF), Color(0xFFEE4444)
                        )
                    ),
                    CircleShape
                )
                .padding(3.dp)
                .clip(CircleShape)
                .background(C.Bg)
                .clickable { st.wbIndex = (st.wbIndex + 1) % Ic.wb.size },
            contentAlignment = Alignment.Center
        ) {
            SvgIcon(Ic.wb[st.wbIndex], 27.dp, C.Tx)
        }

        // Flip camera
        Box(
            Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(C.Bg)
                .border(1.5.dp, Color(0x55FFFFFF), CircleShape)
                .clickable { st.flip() },
            contentAlignment = Alignment.Center
        ) {
            SvgIcon(Ic.flip, 27.dp, C.Tx)
        }
    }
}

@Composable
private fun Tabs(st: CamState) {
    Spacer(Modifier.height(0.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 0.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("photo" to "Фото", "video" to "Видео", "more" to "Ещё").forEach { (key, label) ->
            val on = st.mode == key
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) Color(0x1AFFFFFF) else Color.Transparent)
                    .clickable { if (key != "more") st.setMode(key) }
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    label,
                    color = if (on) Color.White else C.Dim,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AppFont
                )
            }
        }
    }
}
