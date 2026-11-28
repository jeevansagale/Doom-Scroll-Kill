package com.example.doomscroller.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doomscroller.notes.FocusNote
import com.example.doomscroller.notes.FocusNoteType
import com.example.doomscroller.notes.NoteNotificationContentBuilder
import com.example.doomscroller.notes.NotesViewModel
import com.example.doomscroller.ui.theme.BauhausBlack
import com.example.doomscroller.ui.theme.BauhausBlue
import com.example.doomscroller.ui.theme.BauhausCanvas
import com.example.doomscroller.ui.theme.BauhausMuted
import com.example.doomscroller.ui.theme.BauhausRed
import com.example.doomscroller.ui.theme.BauhausYellow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoteDetailScreen(
    noteId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotesViewModel = viewModel()
) {
    val note by viewModel.selectedNote.collectAsState()
    var isLoading by remember(noteId) { mutableStateOf(true) }

    LaunchedEffect(noteId) {
        viewModel.loadNote(noteId) { isLoading = false }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BauhausCanvas)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onBackClick,
                shape = RoundedCornerShape(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BauhausBlack)
            ) {
                Text("BACK", color = Color.White, fontWeight = FontWeight.Black)
            }
            Text(
                text = "QUICK RECALL",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = BauhausRed,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
            )
        }

        when {
            isLoading -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, BauhausBlack, RoundedCornerShape(0.dp)),
                    shape = RoundedCornerShape(0.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = BauhausBlue)
                        Text("Loading your saved note…", color = BauhausBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }
            note == null -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, BauhausBlack, RoundedCornerShape(0.dp)),
                    shape = RoundedCornerShape(0.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "This note is no longer available.",
                            color = BauhausBlack,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "It may have been deleted. Return to your Recall Library to choose another note.",
                            color = BauhausBlack.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            else -> {
                val currentNote = note!!
                NoteDetailContent(
                    note = currentNote,
                    onOpenAttachment = { viewModel.openAttachment(currentNote) },
                    onReviewed = { viewModel.markReviewed(noteId, onBackClick) },
                    onSnooze = { viewModel.snoozeOneHour(noteId, onBackClick) }
                )
            }
        }
    }
}

@Composable
private fun NoteDetailContent(
    note: FocusNote,
    onOpenAttachment: () -> Unit,
    onReviewed: () -> Unit,
    onSnooze: () -> Unit
) {
    val preview = NoteNotificationContentBuilder.build(note)

    Text(
        text = note.title,
        style = MaterialTheme.typography.headlineMedium.copy(
            color = BauhausBlack,
            fontWeight = FontWeight.Black
        )
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = preview.typeLabel,
            color = BauhausBlue,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black)
        )
        Text(
            text = "• ${preview.readingTimeLabel}",
            color = BauhausBlack.copy(alpha = 0.65f),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
    }
    Text(
        text = "Saved ${formatNoteDate(note.createdAtMillis)}",
        color = BauhausBlack.copy(alpha = 0.65f),
        style = MaterialTheme.typography.bodySmall
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, BauhausBlack, RoundedCornerShape(0.dp)),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = if (note.type.name == "AGENT_CONVERSATION") "SAVED CONVERSATION" else "YOUR SAVED MATERIAL",
                color = BauhausRed,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            val readableBody = if (note.type == FocusNoteType.TEXT) {
                note.body
            } else {
                NoteNotificationContentBuilder.cleanMarkdown(note.body)
            }
            Text(
                text = readableBody,
                color = BauhausBlack,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)
            )
            if (note.hasAttachment) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onOpenAttachment,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BauhausYellow,
                        contentColor = BauhausBlack
                    )
                ) {
                    Text("OPEN ORIGINAL ATTACHMENT", fontWeight = FontWeight.Black)
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = BauhausMuted)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "MAKE THIS RECALL COUNT",
                color = BauhausBlack,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Read the idea, connect it to something you know, then mark it as revisited. Or snooze it if now is not a good time.",
                color = BauhausBlack.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onReviewed,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BauhausBlack)
            ) {
                Text("MARK AS REVISITED", color = Color.White, fontWeight = FontWeight.Black)
            }
            Button(
                onClick = onSnooze,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BauhausCanvas,
                    contentColor = BauhausBlack
                )
            ) {
                Text("SNOOZE FOR 1 HOUR", fontWeight = FontWeight.Black)
            }
        }
    }
}

private fun formatNoteDate(timestamp: Long): String =
    SimpleDateFormat("EEE, d MMM yyyy • h:mm a", Locale.getDefault()).format(Date(timestamp))
