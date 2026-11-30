package com.taskflow.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.taskflow.app.R
import com.taskflow.app.data.Priority
import com.taskflow.app.util.formatDate
import com.taskflow.app.util.formatTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

private fun defaultDeadline(): Long =
    LocalDate.now().plusDays(1).atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** Create ([homeworkId] = -1) or edit homework. Editing also offers Delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(vm: TaskFlowViewModel, homeworkId: Long, onDone: () -> Unit) {
    val isNew = homeworkId == -1L
    val locale = LocalContext.current.resources.configuration.locales[0]
    val zone = remember { ZoneId.systemDefault() }

    var loaded by rememberSaveable { mutableStateOf(isNew) }
    var subject by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableIntStateOf(Priority.MEDIUM) }
    var deadline by rememberSaveable { mutableLongStateOf(defaultDeadline()) }

    var showErrors by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // When editing, fill the form from the database once.
    LaunchedEffect(homeworkId) {
        if (!loaded) {
            vm.load(homeworkId)?.let {
                subject = it.subject
                title = it.title
                description = it.description
                priority = it.priority
                deadline = it.deadline
            }
            loaded = true
        }
    }

    val deadlineTime = Instant.ofEpochMilli(deadline).atZone(zone).toLocalDateTime()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Text(stringResource(if (isNew) R.string.edit_title_new else R.string.edit_title_edit))
                },
                navigationIcon = { BackButton(onDone) },
                actions = {
                    if (!isNew) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text(stringResource(R.string.field_subject)) },
                singleLine = true,
                isError = showErrors && subject.isBlank(),
                supportingText = { if (showErrors && subject.isBlank()) Text(stringResource(R.string.required)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.field_title)) },
                singleLine = true,
                isError = showErrors && title.isBlank(),
                supportingText = { if (showErrors && title.isBlank()) Text(stringResource(R.string.required)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.field_description)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.field_deadline), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                    Text(formatDate(deadline, locale))
                }
                OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                    Text(formatTime(deadlineTime.hour, deadlineTime.minute))
                }
            }

            Text(stringResource(R.string.field_priority), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Priority.LOW, Priority.MEDIUM, Priority.HIGH).forEach { value ->
                    FilterChip(
                        selected = priority == value,
                        onClick = { priority = value },
                        label = { Text(priorityLabel(value)) }
                    )
                }
            }

            Button(
                onClick = {
                    if (subject.isBlank() || title.isBlank()) {
                        showErrors = true
                    } else {
                        vm.save(homeworkId, subject, title, description, deadline, priority)
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.save)) }
        }
    }

    if (showDatePicker) {
        // The date picker works in UTC midnight, so convert carefully to and from local time.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = deadlineTime.toLocalDate()
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { picked ->
                        val date = Instant.ofEpochMilli(picked).atZone(ZoneOffset.UTC).toLocalDate()
                        deadline = LocalDateTime.of(date, deadlineTime.toLocalTime())
                            .atZone(zone).toInstant().toEpochMilli()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (showTimePicker) {
        TimeDialog(
            initialHour = deadlineTime.hour,
            initialMinute = deadlineTime.minute,
            onConfirm = { hour, minute ->
                deadline = LocalDateTime.of(deadlineTime.toLocalDate(), java.time.LocalTime.of(hour, minute))
                    .atZone(zone).toInstant().toEpochMilli()
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(homeworkId)
                    showDeleteDialog = false
                    onDone()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
