package com.example.doomscroller.notes

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NotesRepository(application)
    private val scheduler = NoteReminderScheduler(application)

    private val _notes = MutableStateFlow<List<FocusNote>>(emptyList())
    val notes: StateFlow<List<FocusNote>> = _notes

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

    fun markReviewed(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markReviewed(noteId)
            scheduler.cancel(noteId)
            _notes.value = repository.getAllNotes()
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            scheduler.cancel(noteId)
            repository.deleteNote(noteId)
            _notes.value = repository.getAllNotes()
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
