package org.ladybird.androidport

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun Home(options: Options, privateTab: Boolean) {
    val night = options.night()
    val sky = MaterialTheme.colorScheme.surface
    val clock = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val date = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru")) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(60000 - System.currentTimeMillis() % 60000)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val accent = MaterialTheme.colorScheme.primary
        if (options.wallpaper == "Фото") options.bitmap("wall.jpg")?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(sky.copy(alpha = .56f)))
        }
        if (options.wallpaper == "Сияние") Box(Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(lerp(sky, accent, .5f), sky, lerp(sky, Color(0xFF9263D5), .48f)))))
        val short = maxHeight < 340.dp
        val showDate = maxHeight > 170.dp
        Column(Modifier.align(Alignment.Center).offset(y = if (short) (-12).dp else (-42).dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (!short) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Brand(options, privateTab)
                    Spacer(Modifier.width(8.dp))
                    Text(if (privateTab) "Инкогнито" else "Mira", fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                }
                Spacer(Modifier.height(20.dp))
            }
            if (options.clock) Text(now.format(clock), fontSize = if (short) 40.sp else 68.sp,
                lineHeight = if (short) 50.sp else 80.sp, fontWeight = FontWeight.Light,
                letterSpacing = (-2).sp, maxLines = 1)
            if (showDate && options.date) Text(now.format(date).replaceFirstChar { it.titlecase() },
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (options.wallpaper == "Озеро") Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(if (short) .22f else .32f)) {
            val w = size.width
            val h = size.height
            val haze = if (night) Color(0xFF24494C) else Color(0xFFFFF2D9)
            val water = if (options.hue.isNotEmpty()) accent else if (night) Color(0xFF28575E) else Color(0xFF81BEB4)
            drawRect(Brush.verticalGradient(listOf(sky, haze, water), endY = h * 1.2f))
            drawCircle(if (night) Color(0xFFFFDA9B) else Color(0xFFFFBB73), minOf(w * .082f, h * .19f), Offset(w * .72f, h * .39f))
            fun ridge(start: Float, middle: Float, end: Float, floor: Float, color: Color) {
                val path = Path().apply {
                    moveTo(0f, h * start)
                    cubicTo(w*.22f,h*(start-.1f),w*.33f,h*(middle+.06f),w*.5f,h*middle)
                    cubicTo(w*.77f,h*(middle-.13f),w*.65f,h*(end+.24f),w,h*end)
                    lineTo(w,h*floor)
                    lineTo(0f,h*floor)
                    close()
                }
                drawPath(path, color)
            }
            ridge(.28f,.43f,.24f,.65f,if (night) Color(0xFF346164) else Color(0xFFB6D7C7))
            ridge(.41f,.58f,.29f,.68f,if (night) Color(0xFF174347) else Color(0xFF59A599))
            val shore = if (night) Color(0xFF08262D) else Color(0xFF155557)
            drawPath(Path().apply {
                moveTo(0f,h*.48f)
                cubicTo(w*.15f,h*.6f,w*.13f,h*.76f,w*.52f,h)
                lineTo(0f,h)
                close()
                moveTo(w,h*.52f)
                cubicTo(w*.88f,h*.78f,w*.9f,h*.7f,w*.64f,h)
                lineTo(w,h)
                close()
            },shore)
            repeat(4) { i ->
                val x = w * (.72f - i*.012f)
                val y = h * (.71f + .046f*i)
                drawLine(Color(0xFFFFE7B8),Offset(x-w*.05f,y),Offset(x+w*(.04f-.015f*i),y),2.dp.toPx())
            }
        }
    }
}
