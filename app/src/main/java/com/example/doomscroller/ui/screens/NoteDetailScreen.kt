package com.example.doomscroller.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doomscroller.notes.FocusNote
import com.example.doomscroller.notes.FocusNoteType
import com.example.doomscroller.notes.NoteNotificationContentBuilder
import com.example.doomscroller.notes.NotesViewModel
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.shapes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NoteDetailState {
    LOADING,
    MISSING,
    LOADED
}

@Composable
fun NoteDetailScreen(
    noteId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotesViewModel = viewModel()
) {
    val note by viewModel.selectedNote.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    var isLoading by remember(noteId) { mutableStateOf(true) }

    LaunchedEffect(noteId) {
        viewModel.loadNote(noteId) { isLoading = false }
    }

    NoteDetailScreenContent(
        note = note,
        isLoading = isLoading,
        errorMessage = errorMessage,
        onBackClick = onBackClick,
        onDismissError = { viewModel.clearError() },
        onOpenAttachment = { viewModel.openAttachment(it) },
        onReviewed = { viewModel.markReviewed(noteId, onBackClick) },
        onSnooze = { viewModel.snoozeOneHour(noteId, onBackClick) },
        modifier = modifier
    )
}

@Composable
fun NoteDetailScreenContent(
    note: FocusNote?,
    isLoading: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    onDismissError: () -> Unit,
    onOpenAttachment: (FocusNote) -> Unit,
    onReviewed: () -> Unit,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val screenState = when {
        isLoading -> NoteDetailState.LOADING
        note == null -> NoteDetailState.MISSING
        else -> NoteDetailState.LOADED
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                        text = "Quick recall",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                ExpressiveStatusBadge(
                    text = "On-device",
                    tone = ExpressiveBadgeTone.Secondary
                )
            }

            AnimatedVisibility(
                visible = !errorMessage.isNullOrBlank(),
                enter = fadeIn(animationSpec = effectsSpec) + expandVertically(animationSpec = spatialSizeSpec),
                exit = fadeOut(animationSpec = effectsSpec) + shrinkVertically(animationSpec = spatialSizeSpec)
            ) {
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
                        onClick = onDismissError,
                        variant = ExpressiveButtonVariant.Outlined
                    ) {
                        ExpressiveText(text = "Dismiss")
                    }
                }
            }

            AnimatedContent(
                targetState = Pair(screenState, note),
                transitionSpec = {
                    fadeIn(animationSpec = effectsSpec) togetherWith fadeOut(animationSpec = effectsSpec)
                },
                label = "note_detail_state"
            ) { (state, currentNote) ->
                when (state) {
                    NoteDetailState.LOADING -> {
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Tonal,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Loading your saved note…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    NoteDetailState.MISSING -> {
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Standard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "This note is no longer available.",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "It may have been deleted. Return to your Recall Library to choose another note.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    NoteDetailState.LOADED -> {
                        if (currentNote != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                NoteDetailContent(
                                    note = currentNote,
                                    onOpenAttachment = { onOpenAttachment(currentNote) },
                                    onReviewed = onReviewed,
                                    onSnooze = onSnooze
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoteDetailContent(
    note: FocusNote,
    onOpenAttachment: () -> Unit,
    onReviewed: () -> Unit,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = NoteNotificationContentBuilder.build(note)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = note.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveStatusBadge(
                text = preview.typeLabel.lowercase().replaceFirstChar { it.uppercase() },
                tone = ExpressiveBadgeTone.Primary
            )
            ExpressiveStatusBadge(
                text = preview.readingTimeLabel.lowercase().replaceFirstChar { it.uppercase() },
                tone = ExpressiveBadgeTone.Neutral
            )
        }

        Text(
            text = "Saved ${formatNoteDate(note.createdAtMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ExpressiveCard(
            variant = ExpressiveCardVariant.Standard,
            style = Style {
                shape(shapes.large)
                contentPadding(20.dp)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            ExpressiveStatusBadge(
                text = if (note.type == FocusNoteType.AGENT_CONVERSATION) {
                    "Saved conversation"
                } else {
                    "Your saved material"
                },
                tone = ExpressiveBadgeTone.Tertiary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Preserve full formatting, line breaks, and URLs in full-screen note view
            Text(
                text = note.body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (note.hasAttachment) {
                Spacer(modifier = Modifier.height(16.dp))
                ExpressiveButton(
                    onClick = onOpenAttachment,
                    variant = ExpressiveButtonVariant.Tonal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AttachFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ExpressiveText(text = "Open original attachment")
                }
            }
        }

        ExpressiveCard(
            variant = ExpressiveCardVariant.Tonal,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Make this recall count",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Read the idea, connect it to something you know, then mark it as revisited. Or snooze it if now is not a good time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            ExpressiveButton(
                onClick = onReviewed,
                variant = ExpressiveButtonVariant.Primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                ExpressiveText(text = "Mark as revisited")
            }
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveButton(
                onClick = onSnooze,
                variant = ExpressiveButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Snooze,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                ExpressiveText(text = "Snooze for 1 hour")
            }
        }
    }
}

private fun formatNoteDate(timestamp: Long): String =
    SimpleDateFormat("EEE, d MMM yyyy · h:mm a", Locale.getDefault()).format(Date(timestamp))
