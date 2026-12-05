package com.example.gesturelauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    private var screen by mutableStateOf(Screen.Home)
    private var apps by mutableStateOf(emptyList<AppInfo>())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                LauncherRoot(apps = apps, screen = screen, onScreenChange = { screen = it })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        apps = loadApps(this) // refresh after installs / uninstalls
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing the Home button always returns to the home screen
        if (intent.hasCategory(Intent.CATEGORY_HOME)) screen = Screen.Home
    }
}

@Composable
fun LauncherRoot(apps: List<AppInfo>, screen: Screen, onScreenChange: (Screen) -> Unit) {
    val context = LocalContext.current
    val change by rememberUpdatedState(onScreenChange)
    val prefs = remember { Prefs(context) }
    val actions = remember {
        mutableStateMapOf<GestureType, String>().also { m ->
            GestureType.entries.forEach { m[it] = prefs.get(it) }
        }
    }
    val runner = remember {
        ActionRunner(
            context,
            openDrawer = { change(Screen.Drawer) },
            openSettings = { change(Screen.Settings) },
        )
    }

    BackHandler(enabled = screen != Screen.Home) { change(Screen.Home) }

    when (screen) {
        Screen.Home -> HomeScreen(onGesture = { g -> runner.run(prefs.get(g)) })
        Screen.Drawer -> DrawerScreen(
            apps = apps,
            onLaunch = { pkg ->
                runner.launchApp(pkg)
                change(Screen.Home)
            },
            onInfo = { pkg -> runner.openAppInfo(pkg) },
            onSettings = { change(Screen.Settings) },
        )
        Screen.Settings -> SettingsScreen(
            apps = apps,
            actions = actions,
            onChange = { g, value ->
                prefs.set(g, value)
                actions[g] = value
            },
            onClose = { change(Screen.Home) },
        )
    }
}
