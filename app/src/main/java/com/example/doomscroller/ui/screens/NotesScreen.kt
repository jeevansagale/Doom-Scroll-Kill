package com.example.doomscroller.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doomscroller.notes.FocusNote
import com.example.doomscroller.notes.NotesViewModel
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveFilterChip
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class NoteFilter(val label: String) {
    ALL("All"),
    TO_REVIEW("To review"),
    REVIEWED("Reviewed")
}

@Composable
fun NotesScreen(
    onBackClick: () -> Unit,
    onNoteClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: NotesViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) { viewModel.refresh() }
    val notes by viewModel.notes.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var permissionRevision by remember { mutableIntStateOf(0) }
    var reminderAt by remember { mutableLongStateOf(defaultReminderTime()) }
    var selectedPresetDays by remember { mutableStateOf<Int?>(1) }
    var selectedFilter by remember { mutableStateOf(NoteFilter.ALL) }
    var pendingDeleteNote by remember { mutableStateOf<FocusNote?>(null) }

    val notificationPermissionGranted = remember(permissionRevision) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    val notificationsEnabled = remember(permissionRevision) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val canScheduleNotifications = notificationPermissionGranted && notificationsEnabled

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionRevision++ }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionRevision++
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val documentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importDocument(uri, reminderAt)
        }
    }

    fun requestNotificationAccess(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return false
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
            return false
        }
        return true
    }

    fun chooseReminderDateAndTime() {
        val current = Calendar.getInstance().apply { timeInMillis = reminderAt }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val selectedDate = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        selectedDate.set(Calendar.HOUR_OF_DAY, hour)
                        selectedDate.set(Calendar.MINUTE, minute)
                        selectedDate.set(Calendar.SECOND, 0)
                        selectedDate.set(Calendar.MILLISECOND, 0)
                        reminderAt = selectedDate.timeInMillis
                        selectedPresetDays = null
                    },
                    current.get(Calendar.HOUR_OF_DAY),
                    current.get(Calendar.MINUTE),
                    false
                ).show()
            },
            current.get(Calendar.YEAR),
            current.get(Calendar.MONTH),
            current.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis()
        }.show()
    }

    fun setQuickReminder(daysFromNow: Int) {
        selectedPresetDays = daysFromNow
        reminderAt = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysFromNow)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    NotesContent(
        notes = notes,
        title = title,
        body = body,
        reminderAtMillis = reminderAt,
        selectedPresetDays = selectedPresetDays,
        canScheduleNotifications = canScheduleNotifications,
        errorMessage = errorMessage,
        selectedFilter = selectedFilter,
        pendingDeleteNote = pendingDeleteNote,
        onTitleChange = { title = it },
        onBodyChange = { body = it },
        onFilterChange = { selectedFilter = it },
        onImportDocumentClick = {
            documentLauncher.launch(arrayOf("text/*", "application/json", "application/pdf", "image/*"))
        },
        onQuickReminderClick = { setQuickReminder(it) },
        onChooseDateTimeClick = { chooseReminderDateAndTime() },
        onSaveNoteClick = {
            viewModel.addTextNote(title, body, reminderAt) {
                title = ""
                body = ""
            }
        },
        onEnableNotificationsClick = { requestNotificationAccess() },
        onDismissErrorClick = { viewModel.clearError() },
        onOpenAttachment = { viewModel.openAttachment(it) },
        onOpenQuickRead = onNoteClick,
        onMarkReviewed = { viewModel.markReviewed(it) },
        onRequestDelete = { pendingDeleteNote = it },
        onConfirmDelete = { target ->
            viewModel.deleteNote(target.id)
            pendingDeleteNote = null
        },
        onDismissDelete = { pendingDeleteNote = null },
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
fun NotesContent(
    notes: List<FocusNote>,
    title: String,
    body: String,
    reminderAtMillis: Long,
    selectedPresetDays: Int?,
    canScheduleNotifications: Boolean,
    errorMessage: String?,
    selectedFilter: NoteFilter = NoteFilter.ALL,
    pendingDeleteNote: FocusNote? = null,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onFilterChange: (NoteFilter) -> Unit = {},
    onImportDocumentClick: () -> Unit,
    onQuickReminderClick: (Int) -> Unit,
    onChooseDateTimeClick: () -> Unit,
    onSaveNoteClick: () -> Unit,
    onEnableNotificationsClick: () -> Unit,
    onDismissErrorClick: () -> Unit,
    onOpenAttachment: (FocusNote) -> Unit,
    onOpenQuickRead: (String) -> Unit,
    onMarkReviewed: (String) -> Unit,
    onRequestDelete: (FocusNote) -> Unit,
    onConfirmDelete: (FocusNote) -> Unit,
    onDismissDelete: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val filteredNotes = remember(notes, selectedFilter) {
        when (selectedFilter) {
            NoteFilter.ALL -> notes
            NoteFilter.TO_REVIEW -> notes.filter { !it.isReviewed }
            NoteFilter.REVIEWED -> notes.filter { it.isReviewed }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveIconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Recall library",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    ExpressiveStatusBadge(
                        text = "${notes.count { !it.isReviewed }} active",
                        tone = ExpressiveBadgeTone.Primary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Keep the useful things. Return to them on purpose.",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Save agent conversations, study notes, PDFs, and photos of handwritten pages. Everything stays on this device until you schedule a review.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Tonal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveStatusBadge(
                        text = "Capture a note",
                        tone = ExpressiveBadgeTone.Primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = title,
                        onValueChange = onTitleChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Title") },
                        placeholder = { Text("e.g. CUDA matrix multiplication") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = body,
                        onValueChange = onBodyChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
                        label = { Text("Paste text or an agent conversation") },
                        placeholder = { Text("What do you want to remember and revisit?") },
                        minLines = 4,
                        maxLines = 8,
                        shape = MaterialTheme.shapes.small
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    ExpressiveButton(
                        onClick = onImportDocumentClick,
                        variant = ExpressiveButtonVariant.Outlined,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AttachFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        ExpressiveText(text = "Import TXT, MD, JSON, PDF, or image")
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Remind me",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Android may deliver reminders shortly after the selected time due to battery and background scheduling policies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatReminder(reminderAtMillis),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveFilterChip(
                            selected = selectedPresetDays == 1,
                            onClick = { onQuickReminderClick(1) },
                            label = "Tomorrow",
                            modifier = Modifier.weight(1f)
                        )
                        ExpressiveFilterChip(
                            selected = selectedPresetDays == 3,
                            onClick = { onQuickReminderClick(3) },
                            label = "+3 days",
                            modifier = Modifier.weight(1f)
                        )
                        ExpressiveFilterChip(
                            selected = selectedPresetDays == 7,
                            onClick = { onQuickReminderClick(7) },
                            label = "Next week",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    ExpressiveButton(
                        onClick = onChooseDateTimeClick,
                        variant = ExpressiveButtonVariant.Outlined,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExpressiveText(text = "Choose date & time")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ExpressiveButton(
                        onClick = onSaveNoteClick,
                        variant = ExpressiveButtonVariant.Primary,
                        enabled = body.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExpressiveText(text = "Save note & schedule reminder")
                    }

                    AnimatedVisibility(
                        visible = !canScheduleNotifications,
                        enter = fadeIn(animationSpec = effectsSpec) + expandVertically(animationSpec = spatialSizeSpec),
                        exit = fadeOut(animationSpec = effectsSpec) + shrinkVertically(animationSpec = spatialSizeSpec)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ExpressiveCard(
                                variant = ExpressiveCardVariant.Alert,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Notes can still be saved. Enable notifications to receive scheduled reminders.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                ExpressiveButton(
                                    onClick = onEnableNotificationsClick,
                                    variant = ExpressiveButtonVariant.Primary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ExpressiveText(text = "Enable notifications")
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !errorMessage.isNullOrBlank(),
                        enter = fadeIn(animationSpec = effectsSpec) + expandVertically(animationSpec = spatialSizeSpec),
                        exit = fadeOut(animationSpec = effectsSpec) + shrinkVertically(animationSpec = spatialSizeSpec)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ExpressiveCard(
                                variant = ExpressiveCardVariant.Alert,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                ExpressiveButton(
                                    onClick = onDismissErrorClick,
                                    variant = ExpressiveButtonVariant.Outlined
                                ) {
                                    ExpressiveText(text = "Dismiss")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Your saved notes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ExpressiveStatusBadge(
                            text = "${notes.size} total",
                            tone = ExpressiveBadgeTone.Neutral
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoteFilter.entries.forEach { filter ->
                            ExpressiveFilterChip(
                                selected = selectedFilter == filter,
                                onClick = { onFilterChange(filter) },
                                label = filter.label,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                item {
                    ExpressiveCard(
                        variant = ExpressiveCardVariant.Standard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (notes.isEmpty()) {
                                "Nothing saved yet. Capture one useful idea and schedule its return."
                            } else {
                                "No notes match the \"${selectedFilter.label}\" filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        onOpenAttachment = { onOpenAttachment(note) },
                        onOpenQuickRead = { onOpenQuickRead(note.id) },
                        onReviewed = { onMarkReviewed(note.id) },
                        onDelete = { onRequestDelete(note) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        pendingDeleteNote?.let { target ->
            AlertDialog(
                onDismissRequest = onDismissDelete,
                shape = MaterialTheme.shapes.largeIncreased,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                title = {
                    Text(
                        text = "Delete note?",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                text = {
                    Text(
                        text = "Permanently delete \"${target.title}\" and any attached local file? Its scheduled reminder will also be cancelled.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    ExpressiveButton(
                        onClick = { onConfirmDelete(target) },
                        variant = ExpressiveButtonVariant.Destructive
                    ) {
                        ExpressiveText(text = "Delete")
                    }
                },
                dismissButton = {
                    ExpressiveButton(
                        onClick = onDismissDelete,
                        variant = ExpressiveButtonVariant.Outlined
                    ) {
                        ExpressiveText(text = "Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: FocusNote,
    onOpenAttachment: () -> Unit,
    onOpenQuickRead: () -> Unit,
    onReviewed: () -> Unit,
    onDelete: () -> Unit
) {
    ExpressiveCard(
        variant = if (note.isReviewed) ExpressiveCardVariant.Tonal else ExpressiveCardVariant.Standard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = note.title,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            ExpressiveStatusBadge(
                text = if (note.isReviewed) "Reviewed" else "To review",
                tone = if (note.isReviewed) ExpressiveBadgeTone.Positive else ExpressiveBadgeTone.Caution
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = note.body.take(220),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (note.isReviewed) {
                "Reviewed ${formatReminder(note.reviewedAtMillis ?: note.createdAtMillis)}"
            } else {
                "Reminder · ${formatReminder(note.reminderAtMillis)}"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        if (note.hasAttachment) {
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveButton(
                onClick = onOpenAttachment,
                variant = ExpressiveButtonVariant.Tonal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.AttachFile,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                ExpressiveText(text = "Open attachment")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        ExpressiveButton(
            onClick = onOpenQuickRead,
            variant = ExpressiveButtonVariant.Tonal,
            modifier = Modifier.fillMaxWidth()
        ) {
            ExpressiveText(text = "Open quick read")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!note.isReviewed) {
                ExpressiveButton(
                    onClick = onReviewed,
                    variant = ExpressiveButtonVariant.Primary,
                    modifier = Modifier.weight(1f)
                ) {
                    ExpressiveText(text = "Mark revisited")
                }
            }
            ExpressiveButton(
                onClick = onDelete,
                variant = ExpressiveButtonVariant.Outlined,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                ExpressiveText(text = "Delete")
            }
        }
    }
}

private fun defaultReminderTime(): Long = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, 1)
    set(Calendar.HOUR_OF_DAY, 9)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun formatReminder(timestamp: Long): String =
    SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(Date(timestamp))
