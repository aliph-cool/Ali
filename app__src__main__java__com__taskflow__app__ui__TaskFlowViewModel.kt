package com.taskflow.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.TaskFlowApp
import com.taskflow.app.data.AppSettings
import com.taskflow.app.data.Homework
import com.taskflow.app.data.SettingsStore
import com.taskflow.app.reminder.ReminderNotifier
import com.taskflow.app.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/** Holds the data the screens show and the actions they can trigger. */
class TaskFlowViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = (app as TaskFlowApp).database.homeworkDao()
    private val store = SettingsStore(app)

    val pending: StateFlow<List<Homework>> =
        dao.observePending().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completed: StateFlow<List<Homework>> =
        dao.observeCompleted().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _settings = MutableStateFlow(store.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    // ---- custom background picture (copied into the app's private storage) ----
    private val backgroundFile = File(app.filesDir, "background.jpg")
    private val _backgroundVersion = MutableStateFlow(if (backgroundFile.exists()) 1 else 0)

    /** Changes every time the picture changes, so the UI knows to reload it. 0 = no picture. */
    val backgroundVersion: StateFlow<Int> = _backgroundVersion.asStateFlow()

    fun setBackgroundImage(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        try {
            val resolver = app.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            // Shrink big photos while decoding so the picture uses little memory.
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > 1280) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            if (bitmap != null) {
                backgroundFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                bitmap.recycle()
                _backgroundVersion.value = _backgroundVersion.value + 1
                updateSettings { it.copy(background = "image") }
            }
        } catch (e: Exception) {
            // Unreadable picture: keep the current background.
        }
    }

    fun removeBackgroundImage() {
        backgroundFile.delete()
        _backgroundVersion.value = 0
        if (_settings.value.background == "image") updateSettings { it.copy(background = "espada") }
    }

    suspend fun load(id: Long): Homework? = dao.getById(id)

    /** Creates new homework when [id] is -1, otherwise updates the existing one. */
    fun save(
        id: Long,
        subject: String,
        title: String,
        description: String,
        deadline: Long,
        priority: Int
    ) = viewModelScope.launch {
        if (id == -1L) {
            dao.insert(
                Homework(
                    subject = subject.trim(),
                    title = title.trim(),
                    description = description.trim(),
                    deadline = deadline,
                    priority = priority
                )
            )
        } else {
            dao.getById(id)?.let {
                dao.update(
                    it.copy(
                        subject = subject.trim(),
                        title = title.trim(),
                        description = description.trim(),
                        deadline = deadline,
                        priority = priority
                    )
                )
            }
        }
    }

    fun complete(id: Long) = viewModelScope.launch {
        dao.setCompleted(id, true, System.currentTimeMillis())
        clearNotificationIfNothingPending()
    }

    fun restore(id: Long) = viewModelScope.launch {
        dao.setCompleted(id, false, null)
    }

    fun delete(id: Long) = viewModelScope.launch {
        dao.deleteById(id)
        clearNotificationIfNothingPending()
    }

    fun updateSettings(change: (AppSettings) -> AppSettings) {
        val updated = change(_settings.value)
        _settings.value = updated
        store.save(updated)
        ReminderScheduler.schedule(app) // apply a new time / on-off switch immediately
    }

    private suspend fun clearNotificationIfNothingPending() {
        if (dao.getPending().isEmpty()) {
            NotificationManagerCompat.from(app).cancel(ReminderNotifier.NOTIFICATION_ID)
        }
    }
}
