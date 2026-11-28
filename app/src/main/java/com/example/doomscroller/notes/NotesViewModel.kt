package com.example.doomscroller.notes

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NotesRepository(application)
    private val scheduler = NoteReminderScheduler(application)

    private val _notes = MutableStateFlow<List<FocusNote>>(emptyList())
    val notes: StateFlow<List<FocusNote>> = _notes

    private val _selectedNote = MutableStateFlow<FocusNote?>(null)
    val selectedNote: StateFlow<FocusNote?> = _selectedNote

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            _notes.value = repository.getAllNotes()
        }
    }

    fun loadNote(noteId: String, onLoaded: (() -> Unit)? = null) {
        _selectedNote.value = null
        if (!NoteNotificationActionPolicy.isValidNoteId(noteId)) {
            onLoaded?.invoke()
            return
        }
        viewModelScope.launch {
            _selectedNote.value = withContext(Dispatchers.IO) {
                repository.getNote(noteId)
            }
            onLoaded?.invoke()
        }
    }

    fun addTextNote(title: String, body: String, reminderAtMillis: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val note = repository.createTextNote(title, body, reminderAtMillis)
                scheduler.schedule(note)
                _notes.value = repository.getAllNotes()
                _errorMessage.value = null
            }.onFailure {
                _errorMessage.value = it.message ?: "Could not save this note."
            }
        }
    }

    fun importDocument(uri: Uri, reminderAtMillis: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val note = repository.importDocument(uri, reminderAtMillis)
                scheduler.schedule(note)
                _notes.value = repository.getAllNotes()
                _errorMessage.value = null
            }.onFailure {
                _errorMessage.value = it.message ?: "Could not import this file."
            }
        }
    }

    fun markReviewed(noteId: String, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.markReviewed(noteId)
                scheduler.cancel(noteId)
                NoteNotificationCenter.cancel(getApplication(), noteId)
                _notes.value = repository.getAllNotes()
                _selectedNote.value = repository.getNote(noteId)
            }
            onComplete?.invoke()
        }
    }

    fun snoozeOneHour(noteId: String, onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val reminderAt = NoteNotificationActionPolicy.nextReminderTime(
                        NoteNotificationAction.SNOOZE_1H,
                        System.currentTimeMillis()
                    ) ?: return@withContext
                    val updated = repository.snoozeNote(noteId, reminderAt)
                        ?: return@withContext
                    scheduler.schedule(updated)
                    NoteNotificationCenter.cancel(getApplication(), noteId)
                    _notes.value = repository.getAllNotes()
                    _selectedNote.value = updated
                }
            }.onSuccess {
                onComplete?.invoke()
            }.onFailure {
                _errorMessage.value = it.message ?: "Could not snooze this reminder."
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            scheduler.cancel(noteId)
            repository.deleteNote(noteId)
            NoteNotificationCenter.cancel(getApplication(), noteId)
            _notes.value = repository.getAllNotes()
            if (_selectedNote.value?.id == noteId) _selectedNote.value = null
        }
    }

    fun openAttachment(note: FocusNote) {
        // FileProvider and ACTION_VIEW are invoked directly from the user's tap on the UI thread.
        if (!repository.openAttachment(note)) {
            _errorMessage.value = "No compatible app could open this attachment."
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
