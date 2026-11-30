package com.taskflow.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taskflow.app.R
import com.taskflow.app.reminder.ReminderNotifier
import com.taskflow.app.reminder.ReminderScheduler
import com.taskflow.app.util.findActivity
import com.taskflow.app.util.formatTime
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: TaskFlowViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pictureVersion by vm.backgroundVersion.collectAsStateWithLifecycle()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setBackgroundImage(uri)
    }
    val backgrounds = listOf(
        "espada" to R.string.bg_espada,
        "image" to R.string.bg_image,
        "plain" to R.string.bg_plain
    )

    var notificationsAllowed by remember { mutableStateOf(true) }
    var exactAllowed by remember { mutableStateOf(true) }
    var showTimeDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    // Re-check permissions every time the user returns from the system settings.
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        exactAllowed = ReminderScheduler.canScheduleExact(context)
        ReminderScheduler.schedule(context)
        onPauseOrDispose { }
    }

    val languages = listOf(
        "system" to R.string.lang_system,
        "en" to R.string.lang_en,
        "id" to R.string.lang_id
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = { BackButton(onBack) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!notificationsAllowed) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.perm_notif_title), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.perm_notif_body), style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openNotificationSettings(context)
                            }
                        }) { Text(stringResource(R.string.perm_allow)) }
                    }
                }
            }

            if (settings.reminderEnabled && !exactAllowed) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.perm_exact_body), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { openExactAlarmSettings(context) }) {
                            Text(stringResource(R.string.perm_exact_action))
                        }
                    }
                }
            }

            // ---- Nightly reminder ----
            SectionTitle(stringResource(R.string.settings_reminder))
            SwitchRow(
                title = stringResource(R.string.settings_reminder),
                subtitle = stringResource(R.string.settings_reminder_desc),
                checked = settings.reminderEnabled,
                onChange = { enabled -> vm.updateSettings { it.copy(reminderEnabled = enabled) } }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.settings_time), style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(onClick = { showTimeDialog = true }, enabled = settings.reminderEnabled) {
                    Text(formatTime(settings.hour, settings.minute))
                }
            }

            // ---- Language ----
            SectionTitle(stringResource(R.string.settings_language), Modifier.padding(top = 8.dp))
            languages.forEach { (code, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = settings.language == code,
                            role = Role.RadioButton,
                            onClick = {
                                if (settings.language != code) {
                                    vm.updateSettings { it.copy(language = code) }
                                    ReminderNotifier.createChannel(context) // channel name in the new language
                                    context.findActivity()?.recreate()       // redraw the UI in the new language
                                }
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = settings.language == code, onClick = null)
                    Text(stringResource(label), modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp))
                }
            }

            // ---- Appearance ----
            SectionTitle(stringResource(R.string.settings_appearance), Modifier.padding(top = 8.dp))
            backgrounds.forEach { (code, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = settings.background == code,
                            role = Role.RadioButton,
                            onClick = {
                                if (code == "image" && pictureVersion == 0) {
                                    // No picture yet: let the user choose one first.
                                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                } else {
                                    vm.updateSettings { it.copy(background = code) }
                                }
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = settings.background == code, onClick = null)
                    Text(stringResource(label), modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text(stringResource(R.string.bg_choose_image)) }
                if (pictureVersion > 0) {
                    OutlinedButton(onClick = { vm.removeBackgroundImage() }) {
                        Text(stringResource(R.string.bg_remove_image))
                    }
                }
            }
            SwitchRow(
                title = stringResource(R.string.settings_show_rank),
                subtitle = null,
                checked = settings.showRank,
                onChange = { show -> vm.updateSettings { it.copy(showRank = show) } }
            )
            if (settings.showRank) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.settings_rank), style = MaterialTheme.typography.bodyLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = {
                            vm.updateSettings { it.copy(rank = (it.rank - 1).coerceAtLeast(0)) }
                        }) { Text("-") }
                        Text(settings.rank.toString(), style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = {
                            vm.updateSettings { it.copy(rank = (it.rank + 1).coerceAtMost(10)) }
                        }) { Text("+") }
                    }
                }
            }

            // ---- Notification preferences ----
            SectionTitle(stringResource(R.string.settings_notifications), Modifier.padding(top = 8.dp))
            SwitchRow(
                title = stringResource(R.string.settings_show_titles),
                subtitle = null,
                checked = settings.showTitles,
                onChange = { show -> vm.updateSettings { it.copy(showTitles = show) } }
            )
            OutlinedButton(onClick = { openNotificationSettings(context) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_system_notif))
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val sent = ReminderNotifier.notifyIfPending(context.applicationContext, force = true)
                        if (!sent) {
                            Toast.makeText(context, R.string.test_not_sent, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.test_notification)) }
        }
    }

    if (showTimeDialog) {
        TimeDialog(
            initialHour = settings.hour,
            initialMinute = settings.minute,
            onConfirm = { hour, minute ->
                vm.updateSettings { it.copy(hour = hour, minute = minute) }
                showTimeDialog = false
            },
            onDismiss = { showTimeDialog = false }
        )
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.padding(start = 12.dp))
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    context.startActivity(intent)
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        context.startActivity(intent)
    }
}
