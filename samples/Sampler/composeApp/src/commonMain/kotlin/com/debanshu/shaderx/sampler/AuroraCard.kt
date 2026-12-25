package com.debanshu.shaderx.sampler

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debanshu.shaderlab.shaderx.compose.auroraBackground
import com.debanshu.shaderlab.shaderx.factory.ShaderFactory
import com.debanshu.shaderlab.shaderx.playback.ShaderPlayback
import com.debanshu.shaderlab.shaderx.result.ShaderError

/** Only the sky moves. Both the lettering and the compass are ordinary Compose foreground. */
@Composable
internal fun AuroraCard(
    playback: ShaderPlayback,
    sunset: Boolean,
    factory: ShaderFactory,
    onError: (ShaderError) -> Unit,
) {
    val sky = if (sunset) {
        Modifier.auroraBackground(
            baseColor = Color(0xFF190E30),
            glowColor = Color(0xFFFFCF76),
            accentColor = Color(0xFFF45697),
            playback = playback,
            factory = factory,
            onError = onError,
        )
    } else {
        Modifier.auroraBackground(playback = playback, factory = factory, onError = onError)
    }
    Column(
        Modifier.widthIn(max = 640.dp).fillMaxWidth().heightIn(min = 208.dp).aspectRatio(1.85f)
            .clip(RoundedCornerShape(24.dp)).then(sky)
            .background(Brush.verticalGradient(0.58f to Color.Transparent, 1f to Color(0x9906091B)))
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(Modifier.size(24.dp)) {
                repeat(8) { i ->
                    val angle = i * kotlin.math.PI / 4
                    val radius = size.width * if (i % 2 == 0) 0.5f else 0.32f
                    val ray = Offset(kotlin.math.cos(angle).toFloat(), kotlin.math.sin(angle).toFloat())
                    drawLine(Color.White, center + ray * 3.dp.toPx(), center + ray * radius, 1.5.dp.toPx())
                }
            }
            Text("POLARIS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
        }
        Column {
            Text("All access", color = Color.White, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-1).sp)
            Text("PREMIUM MEMBER", color = Color(0xDFFFFFFF), fontSize = 11.sp, letterSpacing = 1.6.sp)
        }
    }
}
