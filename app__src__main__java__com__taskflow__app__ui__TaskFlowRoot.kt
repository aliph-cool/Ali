package com.taskflow.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.taskflow.app.data.SettingsStore
import com.taskflow.app.util.findActivity

/** Theme + background + screen navigation: home, review, edit, archive, settings. */
@Composable
fun TaskFlowRoot(openReview: MutableState<Boolean>, vm: TaskFlowViewModel = viewModel()) {
    val context = LocalContext.current
    val nav = rememberNavController()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val pictureVersion by vm.backgroundVersion.collectAsStateWithLifecycle()

    // Scene and picture backgrounds are dark, so the app uses its dark colors over them.
    val forceDark = settings.background != "plain"

    // Keep the status / navigation bar icons readable over the chosen background.
    LaunchedEffect(forceDark) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (forceDark) SystemBarStyle.dark(transparent) else SystemBarStyle.auto(transparent, transparent)
        (context.findActivity() as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = style,
            navigationBarStyle = style
        )
    }

    // Ask for notification permission once, on the first launch (Android 13+ only).
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val store = SettingsStore(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !store.askedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            store.askedNotificationPermission = true
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Notification tapped -> jump to Night Review.
    LaunchedEffect(openReview.value) {
        if (openReview.value) {
            nav.navigate("review") { launchSingleTop = true }
            openReview.value = false
        }
    }

    TaskFlowTheme(forceDark = forceDark) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            Box(Modifier.fillMaxSize()) {
                AppBackdrop(settings, pictureVersion)
                NavHost(navController = nav, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            vm = vm,
                            onAdd = { nav.navigate("edit/-1") },
                            onEdit = { id -> nav.navigate("edit/$id") },
                            onReview = { nav.navigate("review") { launchSingleTop = true } },
                            onArchive = { nav.navigate("archive") },
                            onSettings = { nav.navigate("settings") }
                        )
                    }
                    composable("review") {
                        ReviewScreen(vm, onBack = { nav.popBackStack() }, onEdit = { id -> nav.navigate("edit/$id") })
                    }
                    composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                        EditScreen(vm, entry.arguments?.getLong("id") ?: -1L, onDone = { nav.popBackStack() })
                    }
                    composable("archive") { ArchiveScreen(vm, onBack = { nav.popBackStack() }) }
                    composable("settings") { SettingsScreen(vm, onBack = { nav.popBackStack() }) }
                }
            }
        }
    }
}
