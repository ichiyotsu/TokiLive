package com.ichiyotsu.tokilive

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

private enum class LiveDestination(val title: String, val icon: String) {
    Live("直播", "live_tv"), Stats("直播间数据", "bar_chart"), Settings("设置", "settings"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokiApp(vm: LiveViewModel, initialTab: Int = 0) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, LiveDestination.entries.lastIndex)) }
    val savedDestinations = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val destination = LiveDestination.entries[tab]
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val expanded = maxWidth >= TokiSpacing.expandedWindow
        Row(Modifier.fillMaxSize()) {
            if (expanded) NavigationRail(windowInsets = NavigationRailDefaults.windowInsets) {
                LiveDestination.entries.forEachIndexed { index, item ->
                    NavigationRailItem(
                        selected = tab == index, onClick = { tab = index },
                        icon = { Symbol(item.icon) }, label = { Text(item.title) },
                    )
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                topBar = { TopAppBar(title = { Text(destination.title) }) },
                bottomBar = {
                    if (!expanded) NavigationBar {
                        LiveDestination.entries.forEachIndexed { index, item ->
                            NavigationBarItem(
                                selected = tab == index, onClick = { tab = index },
                                icon = { Symbol(item.icon) }, label = { Text(item.title) },
                            )
                        }
                    }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        savedDestinations.SaveableStateProvider(destination.name) {
                            when (destination) {
                                LiveDestination.Live -> LiveScreen(vm, 0.dp, TokiSpacing.contentGap)
                                LiveDestination.Stats -> StatsScreen(vm, 0.dp, TokiSpacing.contentGap)
                                LiveDestination.Settings -> SettingsScreen(vm, 0.dp, TokiSpacing.contentGap)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(vm: LiveViewModel, topPadding: Dp, bottomPadding: Dp) {
    val status by vm.client.status.collectAsState()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val canJump by remember { derivedStateOf { list.canScrollForward } }
    var followNewest by rememberSaveable { mutableStateOf(true) }
    val newest = vm.messages.lastOrNull()?.id
    LaunchedEffect(newest, followNewest) {
        if (newest != null && followNewest) list.scrollToItem(vm.messages.size + 1)
    }
    Box(Modifier.fillMaxSize()) {
        val dragged by list.interactionSource.collectIsDraggedAsState()
        LaunchedEffect(dragged, list.canScrollForward) {
            if (dragged) followNewest = !list.canScrollForward
            else if (!list.canScrollForward) followNewest = true
        }
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(
                start = TokiSpacing.pageMargin, end = TokiSpacing.pageMargin,
                top = topPadding + TokiSpacing.sm,
                bottom = bottomPadding + if (canJump && !followNewest) 56.dp else 0.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "room") { RoomCard(vm, status) }
            item(key = "gap") { Spacer(Modifier.height(TokiSpacing.sm)) }
            items(vm.messages, key = { it.id }) { m -> Box(Modifier.animateItem()) { MsgCard(m) } }
        }
        if (canJump && !followNewest && newest != null) {
            FilledTonalButton(
                onClick = { followNewest = true; scope.launch { list.scrollToItem(vm.messages.size + 1) } },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = TokiSpacing.pageMargin, bottom = bottomPadding),
            ) { Text("回到最新弹幕") }
        }
    }

}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoomCard(vm: LiveViewModel, status: String) {
    Surface(shape = TokiCardShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(TokiSpacing.xl), verticalArrangement = Arrangement.spacedBy(TokiSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(vm.room, { vm.room = it.filter(Char::isDigit) }, Modifier.weight(1f), label = { Text("房间号") }, singleLine = true, shape = RoundedCornerShape(16.dp),
                    leadingIcon = { Symbol("live_tv") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !vm.connected)
                Button(
                    onClick = { vm.toggle() },
                    enabled = vm.connected || vm.room.isNotBlank(),
                    shapes = ButtonDefaults.shapes(),
                ) { Text(if (vm.connected) "断开" else "连接") }
            }
            if (vm.connected && status.startsWith("正在")) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            Text(
                if (vm.connected) "房间 ${vm.room} · $status" else "填写房间号连接直播，也可以先预览示例弹幕。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (!vm.connected) TextButton(onClick = vm::demo) { Text("预览示例弹幕") }
        }
    }
}

// ---------- 卡片：灵动岛式分组，间距统一 ----------
@Composable
private fun MedalChip(name: String, level: Int, dim: Boolean = false) {
    val c = TokiLiveChatColors
    val bg = if (dim) c.medalBgDim else c.medalBg; val lv = if (dim) c.medalLevelBgDim else c.medalLevelBg; val fg = if (dim) c.medalFgDim else c.medalFg
    Row(Modifier.clip(CircleShape).background(bg).border(2.dp, lv, CircleShape).padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TokiSpacing.sm)) {
        Text(name, color = fg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text("lv.$level", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.clip(CircleShape).background(lv).padding(horizontal = TokiSpacing.sm, vertical = 2.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MsgCard(m: LiveMsg) {
    val cs = MaterialTheme.colorScheme
    val (bg, line, fg) = when (m.type) {
        "superchat" -> Triple(cs.primary, cs.primary, cs.onPrimary)
        "guard" -> Triple(cs.primaryContainer, cs.primary, cs.onPrimaryContainer)
        "gift" -> Triple(TokiLiveChatColors.giftBg, TokiLiveChatColors.giftLine, TokiLiveChatColors.giftFg)
        "enter" -> Triple(cs.surface, cs.onSurface, cs.onSurface)
        "follow", "like", "share" -> Triple(cs.tertiaryContainer, cs.tertiaryContainer, cs.onTertiaryContainer)
        else -> Triple(cs.surfaceContainerHighest, cs.outlineVariant, cs.onSurface)
    }
    // 长消息用全 App 定死的卡片形状 28dp；短消息的圆形是聊天气泡例外，
    // 纵向内边距 12dp 也是气泡密度例外（卡片标准是 24dp），不是漏改。
    val shape = if (m.type == "superchat" || m.emote != null || m.text.length > 18) TokiCardShape else CircleShape
    Surface(shape = shape, color = bg, contentColor = fg, border = BorderStroke(if (m.type == "danmaku") 1.dp else 2.dp, line)) {
        Column(Modifier.padding(horizontal = TokiSpacing.xl, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                if (m.type == "like") Symbol("thumb_up", filled = true, size = 20.dp)
                if (m.type == "share") Symbol("share", filled = true, size = 20.dp)
                Text(m.uname, style = MaterialTheme.typography.labelLargeEmphasized, color = fg.copy(alpha = if (m.type == "danmaku") .62f else 1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                m.medalName?.let { MedalChip(it, m.medalLevel, dim = m.type == "gift" || m.type == "guard") }
                if (m.guard > 0 && m.type == "danmaku") Box(Modifier.size(20.dp).clip(CircleShape).background(TokiLiveChatColors.guardRed), contentAlignment = Alignment.Center) { Text("舰", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                when (m.type) {
                    "superchat" -> { Spacer(Modifier.weight(1f)); Text("+${m.price}", style = MaterialTheme.typography.titleMediumEmphasized) }
                    "danmaku" -> if (m.emote == null && m.text.length <= 18) Text(m.text, style = MaterialTheme.typography.bodyLargeEmphasized)
                    "gift" -> { Text("${m.action}了", color = fg.copy(.7f), style = MaterialTheme.typography.bodyLarge); Text("${m.gift} ×${m.num}", style = MaterialTheme.typography.bodyLargeEmphasized)
                        m.icon?.takeIf { it.isNotEmpty() }?.let { AsyncImage(it, null, Modifier.size(20.dp)) } }
                    "guard" -> { Text("开通了", color = cs.primary, style = MaterialTheme.typography.bodyLarge); Text("${m.gift} ${m.num} 个月", style = MaterialTheme.typography.bodyLargeEmphasized) }
                    else -> Text(m.action, style = MaterialTheme.typography.bodyLargeEmphasized)
                }
            }
            if (m.type == "superchat" || (m.type == "danmaku" && m.emote == null && m.text.length > 18)) Text(m.text, style = MaterialTheme.typography.bodyLargeEmphasized)
            m.emote?.let { AsyncImage(it, null, Modifier.height(56.dp).padding(start = 8.dp)) }
        }
    }
}

// ---------- 数据 ----------
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: LiveViewModel, topPadding: Dp, bottomPadding: Dp) {
    val st by vm.client.stats.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = TokiSpacing.pageMargin).padding(top = topPadding + TokiSpacing.sm, bottom = bottomPadding), verticalArrangement = Arrangement.spacedBy(TokiSpacing.lg)) {
        val cs = MaterialTheme.colorScheme
        if (vm.demoMode) Text("示例数据", style = MaterialTheme.typography.labelLarge)
        listOf(Triple("本场点赞", st.likes, "favorite"), Triple("弹幕", st.danmaku, "chat_bubble"), Triple("当前在线", st.online, "group")).forEachIndexed { i, (label, v, ic) ->
            val (c, on) = listOf(cs.primaryContainer to cs.onPrimaryContainer, cs.secondaryContainer to cs.onSecondaryContainer, cs.tertiaryContainer to cs.onTertiaryContainer)[i]
            Surface(shape = TokiCardShape, color = c, contentColor = on, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(TokiSpacing.xl), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TokiSpacing.lg)) {
                    Surface(shape = CircleShape, color = on, modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) { Symbol(ic, filled = true, tint = c, size = 24.dp) }
                    }
                    Column { Text(label, style = MaterialTheme.typography.titleMedium)
                        Text("%,d".format(v), style = MaterialTheme.typography.headlineLarge) }
                }
            }
        }
        if (st.watched.isNotEmpty()) Text(st.watched, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------- 设置 ----------
/** 设置分组：surface 阶梯上的实色容器。 */
@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = TokiSpacing.sm),
        shape = TokiCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) { content() }
}

/** 设置行：64dp 高，20dp 主色图标，标题 titleMedium 粗体 + 可选的 bodyMedium 说明。 */
@Composable
private fun SettingRow(icon: String, title: String, note: String? = null, trailing: @Composable () -> Unit = {}, onClick: (() -> Unit)? = null) {
    val supporting: (@Composable () -> Unit)? = if (note == null) null else { { Text(note) } }
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting,
        leadingContent = { Symbol(icon, size = 20.dp, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(vm: LiveViewModel, topPadding: Dp, bottomPadding: Dp) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = TokiSpacing.pageMargin).padding(top = topPadding + TokiSpacing.sm, bottom = bottomPadding)) {
        SectionTitle("账号")
        SettingsGroup {
            SettingRow("qr_code_scanner", if (vm.loggedIn) "已登录" else "扫码登录", "登录后可显示完整用户名", trailing = { if (vm.loggedIn) TextButton({ vm.logout() }) { Text("退出") } }, onClick = { if (!vm.loggedIn) vm.startQr() })
        }
        SectionTitle("外观")
        SettingsGroup {
            var expanded by remember { mutableStateOf(false) }
            val labels = listOf("系统", "浅色", "深色")
            SettingRow("dark_mode", "主题", trailing = {
                Box {
                    TextButton(onClick = { expanded = true }) { Text(labels.getOrElse(vm.themeMode) { labels.first() }) }
                    DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                        labels.forEachIndexed { index, label ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                leadingIcon = if (vm.themeMode == index) ({ Symbol("check") }) else null,
                                onClick = { vm.themeMode = index; vm.save(); expanded = false },
                            )
                        }
                    }
                }
            })
            SettingRow("palette", "动态取色", "跟随系统壁纸颜色（Material You）", trailing = { Switch(vm.dynamicColor, { vm.dynamicColor = it; vm.save() }, thumbContent = { if (vm.dynamicColor) Symbol("check", size = 16.dp) }) })
        }
        SectionTitle("显示的消息")
        SettingsGroup {
            listOf("danmaku" to ("弹幕" to "chat"), "gift" to ("礼物" to "redeem"), "superchat" to ("醒目留言" to "paid"), "guard" to ("上舰" to "military_tech"),
                "enter" to ("进场" to "login"), "follow" to ("关注" to "person_add"), "like" to ("点赞" to "thumb_up")).forEach { (k, v) ->
                SettingRow(v.second, v.first, trailing = { Switch(vm.show[k] != false, { vm.show[k] = it; vm.save() }) })
            }
        }
        SectionTitle("关于")
        SettingsGroup {
            Column(Modifier.padding(TokiSpacing.xl), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("com.ichiyotsu.tokilive", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        SectionTitle("更新")
        Text("Test.2 测试版，请从 TokiLive 的 Test 发布页手动更新。", style = MaterialTheme.typography.bodyMedium)
    }
    vm.qr?.let { url ->
        val bmp = remember(url) { val m = QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 512, 512); Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888).apply { for (x in 0 until 512) for (y in 0 until 512) setPixel(x, y, if (m[x, y]) -0x1000000 else -1) } }
        AlertDialog(onDismissRequest = { vm.qr = null }, confirmButton = { TextButton({ vm.qr = null }) { Text("关闭") } }, icon = { Symbol("qr_code_2") }, title = { Text("扫码登录") },
            text = { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) { Image(bmp.asImageBitmap(), null, Modifier.size(220.dp).clip(RoundedCornerShape(16.dp))); Spacer(Modifier.height(12.dp)); Text(vm.qrText) } })
    }
}

@Composable
private fun UpdateCard(vm: LiveViewModel) {
    Card(shape = TokiCardShape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(TokiSpacing.xl), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(vm.updateMessage, style = MaterialTheme.typography.bodyMedium)
            Text("公开的 GitHub Releases。核对 SHA-256、包名和签名后，打开系统安装界面。", style = MaterialTheme.typography.bodySmall)
            if (vm.updateProgress >= 0) LinearProgressIndicator(progress = { vm.updateProgress / 100f }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ vm.checkUpdate() }, enabled = !vm.updateBusy, shapes = ButtonDefaults.shapes(), modifier = Modifier.height(56.dp)) { Text("检查更新", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                if (vm.updateReady) Button({ vm.installUpdate() }, enabled = !vm.updateBusy, shapes = ButtonDefaults.shapes(), modifier = Modifier.height(56.dp)) { Text("安装", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
