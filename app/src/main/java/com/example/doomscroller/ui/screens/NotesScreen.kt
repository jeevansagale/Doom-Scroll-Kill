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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doomscroller.notes.FocusNote
import com.example.doomscroller.notes.NotesViewModel
import com.example.doomscroller.ui.theme.BauhausBlack
import com.example.doomscroller.ui.theme.BauhausBlue
import com.example.doomscroller.ui.theme.BauhausCanvas
import com.example.doomscroller.ui.theme.BauhausMuted
import com.example.doomscroller.ui.theme.BauhausRed
import com.example.doomscroller.ui.theme.BauhausYellow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
            if (event == Lifecycle.Event.ON_RESUME) permissionRevision++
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
        reminderAt = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysFromNow)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BauhausCanvas)
            .safeDrawingPadding()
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
                Button(
                    onClick = onBackClick,
                    colors = ButtonDefaults.buttonColors(containerColor = BauhausBlack),
                    shape = RoundedCornerShape(0.dp)
                ) {
                    Text("BACK", color = Color.White, fontWeight = FontWeight.Black)
                }
                Text(
                    text = "RECALL LIBRARY",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = BauhausBlack
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Keep the useful things. Return to them on purpose.",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = BauhausBlack
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Save agent conversations, study notes, PDFs, and photos of handwritten pages. Doomscroller will bring them back when you schedule a review.",
                style = MaterialTheme.typography.bodyMedium.copy(color = BauhausBlack.copy(alpha = 0.78f))
            )
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(2.dp, BauhausBlack), RoundedCornerShape(0.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CAPTURE A NOTE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = BauhausBlue
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Title") },
                        placeholder = { Text("e.g. CUDA matrix multiplication") },
                        singleLine = true,
                        shape = RoundedCornerShape(0.dp),
                        colors = noteFieldColors()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
                        label = { Text("Paste text or an agent conversation") },
                        placeholder = { Text("What do you want to remember and revisit?") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(0.dp),
                        colors = noteFieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            documentLauncher.launch(arrayOf("text/*", "application/json", "application/pdf", "image/*"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(1.5.dp, BauhausBlack),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BauhausMuted,
                            contentColor = BauhausBlack
                        )
                    ) {
                        Text("IMPORT TXT / MARKDOWN / PDF / IMAGE", fontWeight = FontWeight.Black)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "REMIND ME",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = BauhausBlack
                    )
                    Text(
                        text = "Android may deliver reminders shortly after the selected time due to battery and background scheduling policies.",
                        style = MaterialTheme.typography.bodySmall.copy(color = BauhausBlack.copy(alpha = 0.65f))
                    )
                    Text(
                        text = formatReminder(reminderAt),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BauhausRed
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickScheduleButton("Tomorrow", Modifier.weight(1f)) { setQuickReminder(1) }
                        QuickScheduleButton("+3 days", Modifier.weight(1f)) { setQuickReminder(3) }
                        QuickScheduleButton("Next week", Modifier.weight(1f)) { setQuickReminder(7) }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { chooseReminderDateAndTime() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BauhausCanvas,
                            contentColor = BauhausBlack
                        ),
                        border = BorderStroke(1.dp, BauhausBlack)
                    ) {
                        Text("CHOOSE DATE & TIME", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            viewModel.addTextNote(title, body, reminderAt)
                            title = ""
                            body = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = body.isNotBlank(),
                        shape = RoundedCornerShape(0.dp),
                        border = BorderStroke(2.dp, BauhausBlack),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BauhausRed,
                            contentColor = Color.White,
                            disabledContainerColor = BauhausMuted,
                            disabledContentColor = BauhausBlack.copy(alpha = 0.45f)
                        )
                    ) {
                        Text("SAVE NOTE + SCHEDULE REMINDER", fontWeight = FontWeight.Black)
                    }

                    if (!canScheduleNotifications) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Notes can still be saved. Enable notifications to receive their scheduled reminders.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = BauhausRed,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Button(
                            onClick = { requestNotificationAccess() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BauhausBlack)
                        ) {
                            Text("ENABLE NOTIFICATIONS", color = Color.White, fontWeight = FontWeight.Black)
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = BauhausRed,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Button(
                            onClick = { viewModel.clearError() },
                            colors = ButtonDefaults.buttonColors(containerColor = BauhausCanvas),
                            shape = RoundedCornerShape(0.dp)
                        ) {
                            Text("DISMISS", color = BauhausBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "YOUR SAVED NOTES",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = BauhausBlack
                )
                Text(
                    text = "${notes.count { !it.isReviewed }} ACTIVE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = BauhausBlue
                )
            }
        }

        if (notes.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nothing saved yet. Capture one useful idea and schedule its return.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = BauhausBlack.copy(alpha = 0.7f))
                    )
                }
            }
        } else {
            items(notes, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    onOpenAttachment = { viewModel.openAttachment(note) },
                    onOpenQuickRead = { onNoteClick(note.id) },
                    onReviewed = { viewModel.markReviewed(note.id) },
                    onDelete = { viewModel.deleteNote(note.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun QuickScheduleButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(0.dp),
        border = BorderStroke(1.dp, BauhausBlack),
        colors = ButtonDefaults.buttonColors(
            containerColor = BauhausYellow,
            contentColor = BauhausBlack
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Text(label, fontWeight = FontWeight.Black, fontSize = 11.sp)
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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.5.dp, BauhausBlack), RoundedCornerShape(0.dp)),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (note.isReviewed) BauhausMuted else Color.White
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = note.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = BauhausBlack
                )
                Text(
                    text = if (note.isReviewed) "REVIEWED" else "TO REVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (note.isReviewed) BauhausBlue else BauhausRed,
                        fontWeight = FontWeight.Black
                    )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = note.body.take(220),
                style = MaterialTheme.typography.bodySmall.copy(color = BauhausBlack.copy(alpha = 0.78f))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (note.isReviewed) {
                    "Reviewed ${formatReminder(note.reviewedAtMillis ?: note.createdAtMillis)}"
                } else {
                    "REMINDER • ${formatReminder(note.reminderAtMillis)}"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = BauhausBlue
            )
            if (note.hasAttachment) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenAttachment,
                    shape = RoundedCornerShape(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BauhausYellow, contentColor = BauhausBlack)
                ) {
                    Text("OPEN ATTACHMENT", fontWeight = FontWeight.Black)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onOpenQuickRead,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(0.dp),
                border = BorderStroke(1.dp, BauhausBlack),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BauhausYellow,
                    contentColor = BauhausBlack
                )
            ) {
                Text("OPEN QUICK READ", fontWeight = FontWeight.Black)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!note.isReviewed) {
                    Button(
                        onClick = onReviewed,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BauhausBlack)
                    ) {
                        Text("MARK REVISITED", color = Color.White, fontWeight = FontWeight.Black)
                    }
                }
                Button(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BauhausCanvas),
                    border = BorderStroke(1.dp, BauhausBlack)
                ) {
                    Text("DELETE", color = BauhausBlack, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun noteFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = BauhausBlack,
    unfocusedBorderColor = BauhausBlack.copy(alpha = 0.45f),
    focusedLabelColor = BauhausBlue,
    cursorColor = BauhausRed,
    focusedTextColor = BauhausBlack,
    unfocusedTextColor = BauhausBlack
)

private fun defaultReminderTime(): Long = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, 1)
    set(Calendar.HOUR_OF_DAY, 9)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun formatReminder(timestamp: Long): String =
    SimpleDateFormat("EEE, d MMM • h:mm a", Locale.getDefault()).format(Date(timestamp))
