package com.taskflow.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.taskflow.app.reminder.ReminderNotifier
import com.taskflow.app.ui.TaskFlowRoot
import com.taskflow.app.util.LocaleHelper

class MainActivity : ComponentActivity() {
    // Becomes true when the user taps the nightly notification.
    private val openReview = mutableStateOf(false)

    // Applies the language chosen in Settings (English / Bahasa Indonesia).
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openReview.value = savedInstanceState == null &&
            intent.getBooleanExtra(ReminderNotifier.EXTRA_OPEN_REVIEW, false)
        setContent {
            TaskFlowRoot(openReview)
        }
    }

    // The app was already open when the notification was tapped.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(ReminderNotifier.EXTRA_OPEN_REVIEW, false)) {
            openReview.value = true
        }
    }
}
