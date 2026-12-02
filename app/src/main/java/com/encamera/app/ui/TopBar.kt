package com.encamera.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.encamera.app.AR_LABELS
import com.encamera.app.CamState

@Composable
fun Pill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    on: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(17.dp)
    Row(
        modifier
            .height(34.dp)
            .widthIn(min = 34.dp)
            .clip(shape)
            .background(if (on) C.Accent else C.Pill)
            .border(1.dp, if (on) C.Accent else C.PillBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun PillText(text: String, on: Boolean = false) {
    Text(
        text,
        color = if (on) C.OnAccent else C.Tx,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = AppFont,
        maxLines = 1,
        softWrap = false
    )
}

@Composable
fun TopBar(st: CamState, onSettings: () -> Unit) {
    val video = st.mode == "video"
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xAA000000), Color.Transparent)))
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill(onSettings) { SvgIcon(Ic.settings, 20.dp, C.Tx) }
            if (st.hasTorch) {
                Pill({ st.torch = !st.torch }, on = st.torch) {
                    SvgIcon(Ic.torch, 20.dp, if (st.torch) C.OnAccent else C.Tx)
                }
            }
        }
        if (!video) {
            MpSwitch(st)
            Pill({ st.arIndex = (st.arIndex + 1) % AR_LABELS.size }) {
                PillText(AR_LABELS[st.arIndex])
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Pill({ st.raw = !st.raw }, on = st.raw) { PillText("RAW", st.raw) }
                Pill({ st.live = !st.live }, on = st.live) {
                    LiveIcon(18.dp, if (st.live) C.OnAccent else C.Tx)
                    PillText("LIVE", st.live)
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val list = st.vres
                val idx = st.vi.coerceAtMost(list.size - 1)
                Pill({ st.vi = (idx + 1) % list.size }) { PillText(list[idx]) }
                Pill({ st.vfps = if (st.vfps == 30) 60 else 30 }) { PillText(st.vfps.toString()) }
            }
        }
    }
}

@Composable
private fun MpSwitch(st: CamState) {
    val shape = RoundedCornerShape(17.dp)
    Row(
        Modifier
            .clip(shape)
            .background(C.Pill)
            .border(1.dp, C.PillBorder, shape)
    ) {
        val items = if (st.useBack) listOf(12, 50) else listOf(12)
        items.forEach { v ->
            val on = st.mp == v
            Box(
                Modifier
                    .height(32.dp)
                    .background(if (on) C.Seg else Color.Transparent)
                    .clickable { st.mp = v }
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$v МП",
                    color = if (on) C.Tx else C.Dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AppFont,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
