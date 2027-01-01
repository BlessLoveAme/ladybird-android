package org.ladybird.androidport

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    private lateinit var browser: Browser
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        browser = Browser(this, savedInstanceState)
        if (savedInstanceState == null && intent.action == Intent.ACTION_VIEW) {
            intent.dataString?.takeIf(::isHttps)?.let(browser.tab::navigate)
        }
        val folds = WindowInfoTracker.getOrCreate(this).windowLayoutInfo(this).map { info ->
            info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull {
                it.isSeparating || it.occlusionType == FoldingFeature.OcclusionType.FULL
            }
        }
        setContent {
            val fold by folds.collectAsStateWithLifecycle(null)
            val options = browser.options
            val dark = options.night()
            val base = if (dark) darkColorScheme(
                primary = Color(0xFF8CDAC3), surface = Color(0xFF0D2026),
                surfaceVariant = Color(0xFF1B353A), onSurface = Color(0xFFE4F6EF),
                onSurfaceVariant = Color(0xFFB2CFCB), onPrimary = Color(0xFF103731)
            ) else lightColorScheme(
                primary = Color(0xFF196F65), surface = Color(0xFFF0F6F3),
                surfaceVariant = Color(0xFFDFECE7), onSurface = Color(0xFF163C3E),
                onSurfaceVariant = Color(0xFF476365)
            )
            val raw = if (options.hue.length == 6) Color(android.graphics.Color.parseColor("#" + options.hue)) else base.primary
            val accent = when {
                dark && raw.luminance() < .36f -> lerp(raw, Color.White, .58f)
                !dark && raw.luminance() > .27f -> lerp(raw, Color.Black, .52f)
                else -> raw
            }
            val colors = base.copy(primary = accent,
                onPrimary = if (accent.luminance() > .25f) Color.Black else Color.White,
                surface = lerp(if (dark) Color(0xFF101419) else Color.White, raw, if (dark) .09f else .045f),
                surfaceVariant = lerp(if (dark) Color(0xFF20252B) else Color.White, raw, .15f))
            val secure = browser.tab.isPrivate
            SideEffect {
                val flag = WindowManager.LayoutParams.FLAG_SECURE
                if (secure) window.addFlags(flag) else window.clearFlags(flag)
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            MaterialTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize()) { BrowserScreen(browser, fold) }
            }
        }
    }

    override fun onPause() {
        browser.tab.view?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        browser.tab.view?.onResume()
    }

    override fun onSaveInstanceState(state: Bundle) {
        browser.save(state)
        super.onSaveInstanceState(state)
    }

    override fun onDestroy() {
        browser.endPrivateSession()
        browser.tabs.forEach { it.release() }
        super.onDestroy()
    }
}

private fun Modifier.pane(p: Pane) = absoluteOffset(p.x.dp, p.y.dp).size(p.width.dp, p.height.dp)

@Composable
internal fun BrowserScreen(browser: Browser, fold: FoldingFeature?) {
    val tab = browser.tab
    var settings by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current.density
    val focus = LocalFocusManager.current
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()
        .onGloballyPositioned { origin = it.positionInWindow() }) {
        val split = fold?.let {
            val h = it.orientation == FoldingFeature.Orientation.HORIZONTAL
            val r = it.bounds
            Split(h, (if (h) r.top - origin.y else r.left - origin.x) / density,
                (if (h) r.bottom - origin.y else r.right - origin.x) / density)
        }
        val plan = layout(maxWidth.value, maxHeight.value, split)
        val modal = expanded && plan.library == null
        BackHandler(settings || modal || tab.url.isNotBlank() || browser.tabs.size > 1) {
            focus.clearFocus()
            when {
                settings -> settings = false
                modal -> expanded = false
                tab.url.isNotBlank() -> tab.previous()
                else -> browser.close(browser.selected)
            }
        }
        if (!settings && !modal) Column(Modifier.pane(plan.content)) {
            Address(tab, browser.options) { focus.clearFocus(); settings = true }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when {
                    tab.url.isEmpty() -> Home(browser.options, tab.isPrivate)
                    tab.failed -> Column(Modifier.align(Alignment.Center).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Не удалось открыть страницу")
                        TextButton(onClick = { tab.navigate(tab.url) }) { Text("Повторить") }
                    }
                    else -> key(tab) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context ->
                                FrameLayout(context).apply {
                                    val web = tab.renderer()
                                    (web.parent as? android.view.ViewGroup)?.removeView(web)
                                    addView(web, -1, -1)
                                    web.onResume()
                                }
                            },
                            onRelease = { frame ->
                                if (tab.view?.parent === frame) tab.view?.onPause()
                                frame.removeAllViews()
                            },
                            update = {}
                        )
                    }
                }
                if (tab.progress < 100 && !tab.failed) {
                    LinearProgressIndicator(progress = { tab.progress / 100f }, modifier = Modifier.fillMaxWidth())
                }
            }
            if (!plan.tabletop) Controls(browser, plan.library == null) {
                focus.clearFocus()
                expanded = true
            }
        }
        if (settings) {
            Box(Modifier.pane(plan.content)) { Settings(browser) { settings = false } }
        }
        val side = plan.library ?: if (modal && !settings) plan.content else null
        if (side != null) {
            Column(Modifier.pane(side).background(MaterialTheme.colorScheme.surface)) {
                if (plan.tabletop) Controls(browser, false) {}
                Library(browser, modal) {
                    settings = false
                    focus.clearFocus()
                    expanded = false
                }
            }
        }
    }
}

@Composable
private fun Action(icon: ImageVector, label: String, enabled: Boolean = true, run: () -> Unit) {
    IconButton(onClick = run, enabled = enabled) { Icon(icon, contentDescription = label) }
}

@Composable
private fun Address(tab: Tab, options: Options, settings: () -> Unit) {
    val focus = LocalFocusManager.current
    var editing by remember(tab) { mutableStateOf(false) }
    var value by remember(tab) { mutableStateOf("") }
    var invalid by remember(tab) { mutableStateOf(false) }
    fun submit() {
        val target = destination(value, options.search)
        invalid = target == null
        if (target != null) {
            focus.clearFocus()
            tab.navigate(target)
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
        .clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        verticalAlignment = Alignment.CenterVertically) {
        if (tab.isPrivate) Icon(Icons.Default.Lock, "Инкогнито", Modifier.padding(start = 14.dp).size(20.dp),
            tint = MaterialTheme.colorScheme.primary)
        else Icon(Icons.Default.Search, null, Modifier.padding(start = 14.dp).size(19.dp))
        BasicTextField(
            value = if (editing) value else tab.url,
            onValueChange = { value = it; invalid = false },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { submit() }),
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp).heightIn(min = 48.dp)
                .semantics { contentDescription = "Адрес или поиск" }
                .onFocusChanged {
                    if (it.isFocused && !editing) value = tab.url
                    editing = it.isFocused
                    invalid = false
                },
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if ((if (editing) value else tab.url).isBlank())
                        Text("Адрес или поиск", color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    field()
                }
            }
        )
        if (editing) {
            if (value.isNotBlank()) Action(Icons.Default.Clear, "Очистить") { value = "" }
            Action(Icons.AutoMirrored.Filled.ArrowForward, "Перейти") { submit() }
        } else if (tab.progress < 100) Action(Icons.Default.Close, "Остановить") { tab.view?.stopLoading() }
        else Action(Icons.Default.Refresh, "Обновить", tab.url.isNotBlank()) {
            if (tab.failed) tab.navigate(tab.url) else tab.view?.reload()
        }
        if (!editing) Action(Icons.Default.Settings, "Настройки") { settings() }
    }
    if (invalid) Text("Введите HTTPS-адрес или поисковый запрос", color = MaterialTheme.colorScheme.error)
}

@Composable
private fun Controls(browser: Browser, compact: Boolean, open: () -> Unit) {
    val tab = browser.tab
    Row(Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
        Action(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tab.url.isNotBlank()) { tab.previous() }
        Action(Icons.AutoMirrored.Filled.ArrowForward, "Вперёд", tab.forward) { tab.view?.goForward() }
        Action(Icons.Default.Home, "Домой") { tab.home() }
        if (tab.isPrivate) Action(Icons.Default.Close, "Закрыть инкогнито") { browser.close(browser.selected) }
        else IconButton(onClick = { browser.toggle(tab.url) }, enabled = tab.url.isNotBlank()) {
            val saved = tab.url in browser.stars
            Icon(Icons.Default.Star, if (saved) "Удалить из закладок" else "В закладки",
                tint = if (saved) MaterialTheme.colorScheme.primary else LocalContentColor.current.copy(alpha = .45f))
        }
        if (compact) IconButton(onClick = open, modifier = Modifier.semantics { contentDescription = "Все вкладки" }) {
            Text(browser.tabs.size.toString(), Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary,
                RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 2.dp))
        }
        Action(Icons.Default.Add, "Новая вкладка", browser.tabs.size < 12) { browser.add() }
    }
}

@Composable
private fun Library(browser: Browser, modal: Boolean, dismiss: () -> Unit) {
    var saved by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { saved = false }, modifier = Modifier.weight(1f)) {
            Text("Вкладки", color = if (!saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = { saved = true }, modifier = Modifier.weight(1f)) {
            Text("Закладки", color = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (modal) Action(Icons.Default.Close, "Свернуть") { dismiss() }
    }
    LazyColumn(Modifier.padding(horizontal = 8.dp)) {
        if (saved) {
            if (browser.stars.isEmpty()) item { Text("Здесь появятся закладки", Modifier.padding(16.dp)) }
            itemsIndexed(browser.stars) { _, url ->
                Entry(url, false, { browser.tab.navigate(url); dismiss() }) { browser.toggle(url) }
            }
        } else {
            itemsIndexed(browser.tabs) { i, item ->
                Entry(if (item.isPrivate) "Инкогнито" else item.title.ifBlank { item.url.ifBlank { "Новая вкладка" } }, i == browser.selected,
                    { browser.selected = i; dismiss() }) { browser.close(i) }
            }
            item {
                TextButton(onClick = { browser.add(privateTab = false); dismiss() }, enabled = browser.tabs.size < 12) {
                    Icon(Icons.Default.Add, null)
                    Text(if (browser.tabs.size >= 12) "Лимит вкладок — 12" else "Новая вкладка")
                }
            }
            item {
                TextButton(onClick = { browser.add(privateTab = true); dismiss() },
                    enabled = PrivateSession.supported && browser.tabs.size < 12) {
                    Icon(Icons.Default.Lock, null)
                    Text(" Инкогнито")
                }
            }
        }
    }
}

@Composable
private fun Entry(label: String, active: Boolean, select: () -> Unit, close: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(if (active) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f).clickable(onClick = select).padding(14.dp),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Action(Icons.Default.Close, "Убрать") { close() }
    }
}
