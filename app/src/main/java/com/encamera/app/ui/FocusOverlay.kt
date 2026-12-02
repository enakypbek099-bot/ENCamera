package com.encamera.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encamera.app.CamState
import kotlinx.coroutines.delay

@Composable
fun FocusOverlay(st: CamState, boxW: Dp, boxH: Dp) {
    LaunchedEffect(st.fpStamp, st.afLock) {
        if (st.fpShow && !st.afLock) {
            delay(3000)
            if (!st.afLock) st.fpShow = false
        }
    }
    if (st.fpShow) FocusBody(st, boxW, boxH)
}

private fun evFromY(yDp: Float): Float = (52f - (yDp - 6f)) / 44f * 3f

@Composable
private fun FocusBody(st: CamState, boxW: Dp, boxH: Dp) {
    val d = LocalDensity.current
    val x = with(d) { st.fpX.toDp().value }
    val y = with(d) { st.fpY.toDp().value }
    val flip = x > boxW.value - 120f
    val evs = maxOf(0f, 52f - y) - maxOf(0f, y + 52f - boxH.value)
    val railLeft = if (flip) x - 50f else x + 46f
    val railTop = y - 52f + evs
    val sunTop = 52f - st.evc / 3f * 44f - 12f

    // focus square
    Box(
        Modifier
            .offset((x - 32f).dp, (y - 32f).dp)
            .size(64.dp)
            .border(if (st.afLock) 2.5.dp else 1.5.dp, C.Accent, RoundedCornerShape(6.dp))
    )

    // EV rail
    Box(
        Modifier
            .offset(railLeft.dp, railTop.dp)
            .size(width = 2.dp, height = 104.dp)
            .background(Color(0x77FFFFFF), RoundedCornerShape(1.dp))
    )

    // sun
    Box(
        Modifier
            .offset((railLeft - 11f).dp, (railTop + sunTop).dp)
            .size(24.dp)
            .background(Color(0xAA000000), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        SvgIcon(Ic.wb[1], 16.dp, C.Accent)
    }

    // rail touch area
    Box(
        Modifier
            .offset((railLeft - 18f).dp, (railTop - 6f).dp)
            .size(width = 38.dp, height = 116.dp)
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    st.setEv(evFromY(o.y / density))
                    st.fpStamp++
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { o -> st.setEv(evFromY(o.y / density)) },
                    onDragEnd = { st.fpStamp++ },
                    onDragCancel = { st.fpStamp++ },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        st.setEv(evFromY(change.position.y / density))
                        st.fpStamp++
                    }
                )
            }
    )

    if (st.afLock) {
        Box(
            Modifier
                .offset((x - 56f).dp, (y + 38f).dp)
                .width(112.dp)
                .background(C.Accent, RoundedCornerShape(8.dp))
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "AE/AF блокировка",
                color = C.OnAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = AppFont,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
