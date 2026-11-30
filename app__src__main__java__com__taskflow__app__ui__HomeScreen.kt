package com.taskflow.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import com.taskflow.app.util.completionStreak
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taskflow.app.R
import com.taskflow.app.util.isUrgent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: TaskFlowViewModel,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onReview: () -> Unit,
    onArchive: () -> Unit,
    onSettings: () -> Unit
) {
    val pending by vm.pending.collectAsStateWithLifecycle()
    val completed by vm.completed.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val now = rememberNow()
    val streak = remember(completed) { completionStreak(completed.mapNotNull { it.completedAt }) }
    val urgentCount = pending.count { it.isUrgent(now) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                        if (settings.showRank) {
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    settings.rank.toString(),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Black,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_homework)) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Summary numbers
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(stringResource(R.string.stat_pending), pending.size, Modifier.weight(1f))
                    StatCard(stringResource(R.string.stat_urgent), urgentCount, Modifier.weight(1f), highlight = urgentCount > 0)
                    StatCard(stringResource(R.string.stat_completed), completed.size, Modifier.weight(1f))
                }
            }

            if (pending.size + completed.size > 0) {
                item {
                    val total = pending.size + completed.size
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                stringResource(R.string.progress_done, completed.size, total),
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (streak > 0) {
                                Text(
                                    stringResource(R.string.streak_days, streak),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { completed.size / total.toFloat() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (pending.isNotEmpty()) {
                item {
                    FilledTonalButton(onClick = onReview, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.open_night_review))
                    }
                }
            }

            // Upcoming / pending homework, closest deadline first
            item { SectionTitle(stringResource(R.string.section_upcoming), Modifier.padding(top = 6.dp)) }
            if (pending.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.empty_pending),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(pending, key = { it.id }) { homework ->
                    HomeworkCard(homework, now, onClick = { onEdit(homework.id) }) {
                        IconButton(onClick = { vm.complete(homework.id) }) {
                            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.done))
                        }
                    }
                }
            }

            // Recently completed
            if (completed.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionTitle(stringResource(R.string.section_recent_completed), Modifier.weight(1f))
                        TextButton(onClick = onArchive) { Text(stringResource(R.string.view_archive)) }
                    }
                }
                items(completed.take(3), key = { "done-${it.id}" }) { homework ->
                    Text(
                        "${homework.subject}: ${homework.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: Int, modifier: Modifier = Modifier, highlight: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) scheme.errorContainer else scheme.surfaceVariant,
            contentColor = if (highlight) scheme.onErrorContainer else scheme.onSurfaceVariant
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
