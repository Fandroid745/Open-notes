/*
 *
 *  *  Copyright (c) 2026 Dhanush Sugganahalli <dhanush41230@gmail.com>
 *  *
 *  *  This program is free software; you can redistribute it and/or modify it under
 *  *  the terms of the GNU General Public License as published by the Free Software
 *  *  Foundation; either version 3 of the License, or (at your option) any later
 *  *  version.
 *  *
 *  *  This program is distributed in the hope that it will be useful, but WITHOUT ANY
 *  *  WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 *  *  PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *  *
 *  *  You should have received a copy of the GNU General Public License along with
 *  *  this program.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

package com.opennotes.notes.presentation.addEditNote

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.opennotes.R
import com.opennotes.notes.data.repository.FileHandler
import com.opennotes.notes.domain.model.Note
import com.opennotes.notes.domain.usecase.NoteUseCases
import com.opennotes.notes.presentation.reminder.ReminderWorker
import com.opennotes.ui.theme.NoteColorPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class AddEditNoteViewModel
    @Inject
    constructor(
        private val noteUseCases: NoteUseCases,
        private val fileHandler: FileHandler,
        private val savedStateHandle: SavedStateHandle,
        private val application: Application,
    ) : ViewModel() {
        private val _noteTitle =
            mutableStateOf(
                NoteTextFieldState(
                    text = savedStateHandle.get<String>("title") ?: "",
                    hint = R.string.enter_title_hint,
                ),
            )
        val noteTitle: State<NoteTextFieldState> = _noteTitle

        private val _noteContent =
            mutableStateOf(
                NoteTextFieldState(
                    text = savedStateHandle.get<String>("content") ?: "",
                    hint = R.string.enter_content_hint,
                ),
            )
        val noteContent: State<NoteTextFieldState> = _noteContent

        private val _noteColor =
            mutableIntStateOf(
                savedStateHandle.get<Int>("color") ?: NoteColorPalette.Light.first().toArgb(),
            )
        val noteColor: State<Int> = _noteColor

        private val _hasUnsavedChanges = mutableStateOf(false)
        val hasUnsavedChanges: State<Boolean> = _hasUnsavedChanges

        private val _noteTimestamp = mutableStateOf<Long?>(null)
        val noteTimestamp: State<Long?> = _noteTimestamp

        private val _noteReminderTime = mutableStateOf<Long?>(null)
        val noteReminderTime: State<Long?> = _noteReminderTime

        private val _noteRepeatInterval = mutableStateOf<Long?>(null)
        val noteRepeatInterval: State<Long?> = _noteRepeatInterval

        private val _noteRepeatUnit = mutableStateOf<String?>(null)
        val noteRepeatUnit: State<String?> = _noteRepeatUnit

        private val _eventFlow = Channel<UiEvent>(Channel.BUFFERED)
        val eventFlow = _eventFlow.receiveAsFlow()

        private var currentNoteId: Int? = null
        private var currentIsPinned: Boolean = false
        private var autoSaveJob: Job? = null
        private var isNoteUnavailable = false
        private var isAutoSavePaused = false
        private val saveMutex = Mutex()

        // Track if reminder was manually changed in this session to prevent overwrite from DB fetch
        private var isReminderDirty = false

        private sealed interface SaveResult {
            data class Success(
                val noteId: Int,
            ) : SaveResult

            data object NotFound : SaveResult

            data object Error : SaveResult
        }

        private fun triggerAutoSave() {
            if (isNoteUnavailable || isAutoSavePaused) return
            autoSaveJob?.cancel()
            autoSaveJob =
                viewModelScope.launch {
                    delay(1000L)
                    if (isAutoSavePaused || isNoteUnavailable) return@launch
                    when (saveNoteInternal()) {
                        SaveResult.NotFound -> markNoteUnavailable()
                        else -> Unit
                    }
                }
        }

        private suspend fun markNoteUnavailable() {
            if (isNoteUnavailable) return

            isNoteUnavailable = true
            autoSaveJob = null
            _eventFlow.send(UiEvent.NoteUnavailable)
        }

        private fun scheduleReminderWork(
            noteId: Int,
            triggerTime: Long,
            repeatInterval: Long? = null,
            repeatUnit: String? = null,
        ) {
            val now = System.currentTimeMillis()
            val delay = (triggerTime - now).coerceAtLeast(1000L)

            val data =
                Data
                    .Builder()
                    .putInt("NOTE_ID", noteId)
                    .putLong("REMINDER_TIME", triggerTime)
                    .putString("NOTE_TITLE", noteTitle.value.text.takeIf { it.isNotBlank() } ?: "Reminder")
                    .putString("NOTE_CONTENT", noteContent.value.text.takeIf { it.isNotBlank() } ?: "Open note to view details")

            repeatInterval?.let { data.putLong("REPEAT_INTERVAL", it) }
            repeatUnit?.let { data.putString("REPEAT_UNIT", it) }

            val workRequest =
                OneTimeWorkRequestBuilder<ReminderWorker>()
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .setInputData(data.build())
                    .build()

            WorkManager.getInstance(application).enqueueUniqueWork(
                ReminderWorker.reminderWorkName(noteId),
                ExistingWorkPolicy.REPLACE,
                workRequest,
            )
        }

        private fun calculateNextTriggerTime(
            currentTime: Long,
            interval: Long,
            unit: String,
        ): Long {
            val calendar = Calendar.getInstance().apply { timeInMillis = currentTime }
            val now = System.currentTimeMillis()

            var safetyBreak = 0
            while (calendar.timeInMillis <= now && safetyBreak < 100) {
                when (unit) {
                    "MINUTES" -> calendar.add(Calendar.MINUTE, interval.toInt())
                    "HOURS" -> calendar.add(Calendar.HOUR_OF_DAY, interval.toInt())
                    "DAYS" -> calendar.add(Calendar.DAY_OF_YEAR, interval.toInt())
                    "WEEKS" -> calendar.add(Calendar.WEEK_OF_YEAR, interval.toInt())
                    "MONTHS" -> calendar.add(Calendar.MONTH, interval.toInt())
                    "YEARS" -> calendar.add(Calendar.YEAR, interval.toInt())
                    else -> {
                        calendar.add(Calendar.DAY_OF_YEAR, interval.toInt())
                        break
                    }
                }
                safetyBreak++
            }
            return calendar.timeInMillis
        }

        private fun cancelReminderWork(noteId: Int) {
            WorkManager.getInstance(application).cancelUniqueWork(ReminderWorker.reminderWorkName(noteId))
        }

        private suspend fun saveNoteInternal(): SaveResult =
            saveMutex.withLock {
                val title = noteTitle.value.text
                val content = noteContent.value.text
                val color = noteColor.value
                if (title.isBlank() && content.isBlank()) {
                    return@withLock SaveResult.Error
                }
                try {
                    val now = System.currentTimeMillis()
                    val createdAt = _noteTimestamp.value ?: now

                    // If reminder hasn't been changed manually, check if worker updated it in DB
                    var reminderTime = noteReminderTime.value
                    var repeatInterval = noteRepeatInterval.value
                    var repeatUnit = noteRepeatUnit.value

                    if (!isReminderDirty && currentNoteId != null) {
                        noteUseCases.getNote(currentNoteId!!)?.let { dbNote ->
                            if (dbNote.reminderTime != reminderTime) {
                                reminderTime = dbNote.reminderTime
                                repeatInterval = dbNote.repeatInterval
                                repeatUnit = dbNote.repeatUnit
                                _noteReminderTime.value = reminderTime
                                _noteRepeatInterval.value = repeatInterval
                                _noteRepeatUnit.value = repeatUnit
                            }
                        }
                    }

                    val existingNoteId = currentNoteId
                    val note =
                        Note(
                            title = title,
                            content = content,
                            color = color,
                            createdAt = createdAt,
                            updatedAt = now,
                            isPinned = currentIsPinned,
                            reminderTime = reminderTime,
                            repeatInterval = repeatInterval,
                            repeatUnit = repeatUnit,
                            id = existingNoteId,
                        )

                    val result =
                        if (existingNoteId == null) {
                            val insertedId = noteUseCases.addNote(note)
                            currentNoteId = insertedId
                            _noteTimestamp.value = createdAt
                            SaveResult.Success(insertedId)
                        } else {
                            val didUpdate =
                                if (isReminderDirty) {
                                    noteUseCases.updateNote(note)
                                } else {
                                    noteUseCases.updateNote.updateContent(note)
                                }
                            if (didUpdate) {
                                SaveResult.Success(existingNoteId)
                            } else {
                                SaveResult.NotFound
                            }
                        }

                    if (result is SaveResult.Success) {
                        isReminderDirty = false
                        // Only mark clean if no newer edits arrived while the write was in flight.
                        if (_noteTitle.value.text == title &&
                            _noteContent.value.text == content &&
                            _noteColor.intValue == color
                        ) {
                            _hasUnsavedChanges.value = false
                        }
                    }
                    result
                } catch (e: Exception) {
                    e.printStackTrace()
                    SaveResult.Error
                }
            }

        init {
            savedStateHandle.get<Int>("noteId")?.let { noteId ->
                if (noteId != -1) {
                    viewModelScope.launch {
                        val note = noteUseCases.getNote(noteId)
                        if (note == null) {
                            isNoteUnavailable = true
                            _eventFlow.send(UiEvent.NoteUnavailable)
                        } else {
                            currentNoteId = note.id
                            currentIsPinned = note.isPinned
                            _noteTimestamp.value = note.createdAt
                            _noteReminderTime.value = note.reminderTime
                            _noteRepeatInterval.value = note.repeatInterval
                            _noteRepeatUnit.value = note.repeatUnit
                            if (savedStateHandle.get<String>("title") == null) {
                                _noteTitle.value =
                                    noteTitle.value.copy(
                                        text = note.title,
                                        isHintVisible = false,
                                    )
                                _noteContent.value =
                                    noteContent.value.copy(
                                        text = note.content,
                                        isHintVisible = false,
                                    )

                                if (savedStateHandle.get<Int>("color") == null) {
                                    _noteColor.intValue = note.color
                                }

                                savedStateHandle["title"] = note.title
                                savedStateHandle["content"] = note.content
                                savedStateHandle["color"] = note.color
                            }
                        }
                    }
                }
            }
        }

        fun applyDefaultColor(isDarkTheme: Boolean) {
            if (_noteColor.intValue == NoteColorPalette.Light.first().toArgb()) {
                _noteColor.intValue =
                    if (isDarkTheme) {
                        NoteColorPalette.Dark.first().toArgb()
                    } else {
                        NoteColorPalette.Light.first().toArgb()
                    }
            }
        }

        fun onEvent(event: AddEditNoteEvent) {
            when (event) {
                is AddEditNoteEvent.EnteredTitle -> {
                    _noteTitle.value = noteTitle.value.copy(text = event.value)
                    savedStateHandle["title"] = event.value
                    _hasUnsavedChanges.value = true
                    triggerAutoSave()
                }
                is AddEditNoteEvent.ChangeTitleFocus -> {
                    _noteTitle.value =
                        noteTitle.value.copy(
                            isHintVisible = !event.focusState.isFocused && _noteTitle.value.text.isBlank(),
                        )
                }
                is AddEditNoteEvent.EnteredContent -> {
                    _noteContent.value = _noteContent.value.copy(text = event.value)
                    savedStateHandle["content"] = event.value
                    _hasUnsavedChanges.value = true
                    triggerAutoSave()
                }
                is AddEditNoteEvent.ChangeColor -> {
                    _noteColor.intValue = event.color
                    savedStateHandle["color"] = event.color
                    _hasUnsavedChanges.value = true
                    triggerAutoSave()
                }
                is AddEditNoteEvent.SaveNote -> {
                    isAutoSavePaused = false
                    autoSaveJob?.cancel()
                    viewModelScope.launch {
                        if (isNoteUnavailable) {
                            _eventFlow.send(UiEvent.NoteUnavailable)
                            return@launch
                        }
                        if (noteTitle.value.text.isBlank() && noteContent.value.text.isBlank()) {
                            _eventFlow.send(UiEvent.SavedNote(saved = false))
                            return@launch
                        }
                        when (val result = saveNoteInternal()) {
                            is SaveResult.Success -> _eventFlow.send(UiEvent.SavedNote(saved = true))
                            SaveResult.NotFound -> markNoteUnavailable()
                            SaveResult.Error -> {
                                _eventFlow.send(
                                    UiEvent.ShowSnackbar(
                                        messageResId = R.string.error_save_note,
                                    ),
                                )
                            }
                        }
                    }
                }
                is AddEditNoteEvent.DiscardAndExit -> {
                    isAutoSavePaused = false
                    autoSaveJob?.cancel()
                    _hasUnsavedChanges.value = false
                    viewModelScope.launch { _eventFlow.send(UiEvent.SavedNote(saved = false)) }
                }
                is AddEditNoteEvent.PauseAutoSave -> {
                    isAutoSavePaused = true
                    autoSaveJob?.cancel()
                }
                is AddEditNoteEvent.ResumeAutoSave -> {
                    isAutoSavePaused = false
                    if (_hasUnsavedChanges.value) {
                        triggerAutoSave()
                    }
                }
                is AddEditNoteEvent.ChangeContentFocus -> {
                    _noteContent.value =
                        _noteContent.value.copy(
                            isHintVisible = !event.focusState.isFocused && _noteContent.value.text.isBlank(),
                        )
                }
                is AddEditNoteEvent.InsertImage -> {
                    viewModelScope.launch {
                        try {
                            val localPath = fileHandler.saveImageToInternalStorage(event.uriString)
                            if (localPath != null) {
                                _eventFlow.send(UiEvent.ImageInserted(localPath))
                            } else {
                                _eventFlow.send(UiEvent.ShowSnackbar(messageResId = R.string.error_insert_image))
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            _eventFlow.send(UiEvent.ShowSnackbar(messageResId = R.string.error_insert_image))
                        }
                    }
                }
                is AddEditNoteEvent.SetReminder -> {
                    viewModelScope.launch {
                        autoSaveJob?.cancel()
                        if (isNoteUnavailable) {
                            _eventFlow.send(UiEvent.NoteUnavailable)
                            return@launch
                        }
                        var finalTimestamp = event.timestamp
                        val now = System.currentTimeMillis()

                        if (finalTimestamp != null && finalTimestamp <= now) {
                            if (event.repeatInterval != null && event.repeatInterval > 0 && event.repeatUnit != null) {
                                finalTimestamp = calculateNextTriggerTime(finalTimestamp, event.repeatInterval, event.repeatUnit)
                            }
                        }

                        _noteReminderTime.value = finalTimestamp
                        _noteRepeatInterval.value = event.repeatInterval
                        _noteRepeatUnit.value = event.repeatUnit

                        isReminderDirty = true

                        when (val result = saveNoteInternal()) {
                            is SaveResult.Success -> {
                                val noteId = result.noteId
                                if (finalTimestamp != null) {
                                    scheduleReminderWork(noteId, finalTimestamp, event.repeatInterval, event.repeatUnit)
                                    _eventFlow.send(UiEvent.ShowSnackbar(messageResId = R.string.reminder_set_successfully))
                                } else {
                                    cancelReminderWork(noteId)
                                    _eventFlow.send(UiEvent.ShowSnackbar(messageResId = R.string.reminder_removed))
                                }
                            }
                            SaveResult.NotFound -> markNoteUnavailable()
                            SaveResult.Error -> {
                                _eventFlow.send(UiEvent.ShowSnackbar(messageResId = R.string.error_invalid_note))
                            }
                        }
                    }
                }
            }
        }

        sealed class UiEvent {
            data class ShowSnackbar(
                val message: String? = null,
                val messageResId: Int? = null,
            ) : UiEvent()

            data class SavedNote(
                val saved: Boolean,
            ) : UiEvent()

            object NoteUnavailable : UiEvent()

            data class ImageInserted(
                val localPath: String,
            ) : UiEvent()
        }
    }
