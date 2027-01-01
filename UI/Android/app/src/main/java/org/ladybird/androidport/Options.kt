package org.ladybird.androidport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.io.File

internal class Options(context: Context) {
    private val prefs = context.getSharedPreferences("mira", Context.MODE_PRIVATE)
    val dir = context.filesDir
    var theme by mutableStateOf(prefs.getString("theme", "Система")!!)
    var hue by mutableStateOf(prefs.getString("hue", "")!!)
    var wallpaper by mutableStateOf(prefs.getString("wall", "Озеро")!!)
    var symbol by mutableStateOf(prefs.getString("symbol", "Mira")!!)
    var search by mutableStateOf(prefs.getString("search", "DuckDuckGo")!!)
    var clock by mutableStateOf(prefs.getBoolean("clock", true))
    var date by mutableStateOf(prefs.getBoolean("date", true))
    var scripts by mutableStateOf(prefs.getBoolean("scripts", true))
    var revision by mutableIntStateOf(0)
    fun save() {
        prefs.edit().putString("theme", theme).putString("hue", hue)
            .putString("wall", wallpaper).putString("symbol", symbol)
            .putString("search", search).putBoolean("clock", clock)
            .putBoolean("date", date).putBoolean("scripts", scripts).apply()
    }
    fun resetStyle() {
        theme = "Система"
        hue = ""
        wallpaper = "Озеро"
        symbol = "Mira"
        date = true
        clock = true
        File(dir,"wall.jpg").delete()
        File(dir,"symbol.png").delete()
        revision++
        save()
    }
}

@Composable
internal fun Options.night() = when (theme) {
    "Тёмная" -> true
    "Светлая" -> false
    else -> isSystemInDarkTheme()
}

@Composable
internal fun Options.bitmap(name: String): ImageBitmap? {
    var photo by remember(name, revision) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(name, revision) {
        photo = withContext(Dispatchers.IO) {
            val file = File(dir, name)
            if (file.isFile) BitmapFactory.decodeFile(file.path)?.asImageBitmap() else null
        }
    }
    return photo
}

@Composable
internal fun Brand(options: Options, privateTab: Boolean) {
    val mod = Modifier.size(34.dp)
    when {
        privateTab -> Icon(Icons.Default.Lock, null, mod)
        options.symbol == "Фото" -> options.bitmap("symbol.png")?.let {
            Image(it, null, mod, contentScale = ContentScale.Crop)
        }
        options.symbol == "Звезда" -> Icon(Icons.Default.Star, null, mod, tint = MaterialTheme.colorScheme.primary)
        options.symbol == "Сердце" -> Icon(Icons.Default.Favorite, null, mod, tint = MaterialTheme.colorScheme.primary)
        else -> Image(painterResource(R.drawable.ic_port), null, mod)
    }
}

private fun importImage(context: Context, uri: Uri, logo: Boolean) {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val max = if (logo) 256 else 1920
        val ratio = minOf(1f, max.toFloat() / maxOf(info.size.width, info.size.height))
        decoder.setTargetSize((info.size.width * ratio).toInt().coerceAtLeast(1),
            (info.size.height * ratio).toInt().coerceAtLeast(1))
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    val dest = AtomicFile(File(context.filesDir, if (logo) "symbol.png" else "wall.jpg"))
    val out = dest.startWrite()
    try {
        check(bitmap.compress(if (logo) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 90, out))
        dest.finishWrite(out)
    } catch (e: Exception) {
        dest.failWrite(out)
        throw e
    } finally {
        bitmap.recycle()
    }
}

@Composable
private fun ImportButton(browser: Browser, logo: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val options = browser.options
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                withContext(Dispatchers.IO) { importImage(context, uri, logo) }
                if (logo) options.symbol = "Фото" else options.wallpaper = "Фото"
                options.revision++
                options.save()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Toast.makeText(context, "Не удалось открыть изображение", Toast.LENGTH_SHORT).show()
            } finally { busy = false }
        }
    }
    TextButton(enabled = !busy, onClick = { picker.launch("image/*") }) {
        Text(if (logo) "Свой значок…" else "Выбрать фото…")
    }
}

@Composable
private fun Choices(label: String, selected: String, values: List<String>, change: (String) -> Unit) {
    Text(label, style = MaterialTheme.typography.titleSmall)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        values.forEach { value ->
            FilterChip(selected == value, { change(value) }, label = { Text(value) })
        }
    }
}

@Composable
private fun Toggle(label: String, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(enabled, onCheckedChange = change)
    }
}

@Composable
internal fun Settings(browser: Browser, dismiss: () -> Unit) {
    val o = browser.options
    var hex by remember { mutableStateOf(o.hue) }
    val palette = listOf("196F65","515BC1","813BB9","B53663","AB510E","41823E")
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Настройки", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = dismiss) { Icon(Icons.Default.Close, "Готово") }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { browser.add(privateTab = true); dismiss() },
                enabled = PrivateSession.supported && browser.tabs.size < 12) {
                Icon(Icons.Default.Lock, null)
                Text("  Вкладка инкогнито")
            }
            if (!PrivateSession.supported) Text("Для изоляции вкладок обновите Android System WebView.")
            if (browser.tabs.any { it.isPrivate }) {
                TextButton(onClick = { browser.endPrivateSession(); dismiss() }) { Text("Закрыть все инкогнито") }
            }
            Text("Приватные вкладки разделяют отдельный сеанс. После закрытия последней вкладки сеанс завершается. Сайты и провайдер по-прежнему видят обращения.",
                style = MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            Choices("Оформление", o.theme, listOf("Система","Светлая","Тёмная")) { o.theme = it; o.save() }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                palette.forEach { color ->
                    IconButton(onClick = { hex = color; o.hue = color; o.save() },
                        modifier = Modifier.semantics { contentDescription = "#$color" }) {
                        Box(Modifier.size(34.dp).background(Color(android.graphics.Color.parseColor("#$color")), CircleShape),
                            contentAlignment = Alignment.Center) {
                            if (o.hue == color) Icon(Icons.Default.Check, null, tint = Color.White)
                        }
                    }
                }
            }
            OutlinedTextField(value = hex, onValueChange = { input ->
                hex = input.removePrefix("#").uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                if (hex.length == 6 || hex.isEmpty()) { o.hue = hex; o.save() }
            }, prefix = { Text("#") }, label = { Text("Свой цвет · RRGGBB") },
                isError = hex.length in 1..5, singleLine = true, modifier = Modifier.fillMaxWidth())
            Choices("Обои", o.wallpaper, listOf("Озеро","Сияние","Без рисунка")) { o.wallpaper = it; o.save() }
            if (o.wallpaper == "Фото") o.bitmap("wall.jpg")?.let {
                Image(it, "Обои", Modifier.fillMaxWidth().height(92.dp), contentScale = ContentScale.Crop)
            }
            ImportButton(browser, false)
            Choices("Значок новой вкладки", o.symbol, listOf("Mira","Звезда","Сердце")) { o.symbol = it; o.save() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Brand(o, false)
                ImportButton(browser, true)
            }
            Toggle("Часы", o.clock) { o.clock = it; o.save() }
            Toggle("Дата", o.date) { o.date = it; o.save() }
            TextButton(onClick = { hex = ""; o.resetStyle() }) { Text("Сбросить оформление") }
            HorizontalDivider()
            Choices("Поиск", o.search, listOf("DuckDuckGo","Google","Яндекс")) { o.search = it; o.save() }
            Toggle("JavaScript", o.scripts) { enabled ->
                o.scripts = enabled
                o.save()
                browser.tabs.forEach { it.view?.settings?.javaScriptEnabled = enabled }
            }
            Text("Mira 0.2 · Android System WebView", style = MaterialTheme.typography.bodySmall)
        }
    }
}
