package com.example.gesturelauncher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val textShadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 2f), 8f)

// ───────────────────────── Home ─────────────────────────

@Composable
fun HomeScreen(onGesture: (GestureType) -> Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(10_000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onGesture(GestureType.DOUBLE_TAP) },
                    onLongPress = { onGesture(GestureType.LONG_PRESS) },
                )
            }
            .pointerInput(Unit) {
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDrag = { change, amount ->
                        change.consume()
                        dx += amount.x
                        dy += amount.y
                    },
                    onDragEnd = {
                        val threshold = 100.dp.toPx()
                        if (abs(dy) >= abs(dx) && abs(dy) > threshold) {
                            onGesture(if (dy < 0) GestureType.SWIPE_UP else GestureType.SWIPE_DOWN)
                        } else if (abs(dx) > threshold) {
                            onGesture(if (dx < 0) GestureType.SWIPE_LEFT else GestureType.SWIPE_RIGHT)
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                now.format(DateTimeFormatter.ofPattern("HH:mm")),
                color = Color.White,
                style = TextStyle(fontSize = 64.sp, fontWeight = FontWeight.Light, shadow = textShadow),
            )
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                color = Color.White,
                style = TextStyle(fontSize = 18.sp, shadow = textShadow),
            )
        }
    }
}

// ───────────────────────── Drawer ─────────────────────────

@Composable
fun DrawerScreen(
    apps: List<AppInfo>,
    onLaunch: (String) -> Unit,
    onInfo: (String) -> Unit,
    onSettings: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .systemBarsPadding()
            .imePadding()
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    filtered.firstOrNull()?.let { onLaunch(it.pkg) }
                }),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Gesture settings", tint = Color.White)
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(84.dp),
            contentPadding = PaddingValues(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(filtered, key = { it.pkg }) { app ->
                AppCell(app, onClick = { onLaunch(app.pkg) }, onLongClick = { onInfo(app.pkg) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppCell(app: AppInfo, onClick: () -> Unit, onLongClick: () -> Unit) {
    val context = LocalContext.current
    val icon = remember(app.pkg) {
        runCatching {
            context.packageManager.getApplicationIcon(app.pkg).toBitmap(144, 144).asImageBitmap()
        }.getOrNull()
    }
    Column(
        Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(52.dp))
        } else {
            Spacer(Modifier.size(52.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            app.label,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

// ───────────────────────── Settings ─────────────────────────

@Composable
fun SettingsScreen(
    apps: List<AppInfo>,
    actions: Map<GestureType, String>,
    onChange: (GestureType, String) -> Unit,
    onClose: () -> Unit,
) {
    var editing by remember { mutableStateOf<GestureType?>(null) }
    var picking by remember { mutableStateOf<GestureType?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.9f))
            .systemBarsPadding()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Gestures", color = Color.White, fontSize = 24.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Done") }
        }
        Spacer(Modifier.height(8.dp))
        GestureType.entries.forEach { g ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { editing = g }
                    .padding(vertical = 14.dp)
            ) {
                Text(g.label, color = Color.White, fontSize = 17.sp)
                Text(
                    describe(actions[g] ?: g.defaultAction, apps),
                    color = Color(0xFF9CA3AF),
                    fontSize = 14.sp,
                )
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
        }
    }

    editing?.let { g ->
        AlertDialog(
            onDismissRequest = { editing = null },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
            title = { Text(g.label) },
            text = {
                Column {
                    ACTION_OPTIONS.forEach { (key, label) ->
                        Text(
                            label,
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChange(g, key)
                                    editing = null
                                }
                                .padding(vertical = 12.dp),
                        )
                    }
                    Text(
                        "Open an app…",
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                picking = g
                                editing = null
                            }
                            .padding(vertical = 12.dp),
                    )
                }
            },
        )
    }

    picking?.let { g ->
        AlertDialog(
            onDismissRequest = { picking = null },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel") } },
            title = { Text("Choose app for ${g.label.lowercase()}") },
            text = {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(apps, key = { it.pkg }) { app ->
                        Text(
                            app.label,
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChange(g, "app:${app.pkg}")
                                    picking = null
                                }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            },
        )
    }
}
