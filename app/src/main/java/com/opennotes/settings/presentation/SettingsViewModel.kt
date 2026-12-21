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

package com.opennotes.settings.presentation

import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opennotes.R
import com.opennotes.notes.data.repository.FileHandler
import com.opennotes.notes.domain.model.AppIcon
import com.opennotes.notes.domain.model.AppName
import com.opennotes.notes.domain.usecase.NoteUseCases
import com.opennotes.notes.domain.util.ExportResult
import com.opennotes.notes.domain.util.ImportResult
import com.opennotes.notes.domain.util.TextImportResult
import com.opennotes.settings.data.repository.DataStoreRepository
import com.opennotes.settings.domain.model.NotesLayout
import com.opennotes.settings.domain.model.Settings
import com.opennotes.settings.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val noteUseCases: NoteUseCases,
        private val dataStoreRepository: DataStoreRepository,
        private val fileHandler: FileHandler,
    ) : ViewModel() {
        val settings: StateFlow<Settings> =
            dataStoreRepository
                .getSettingsFlow()
                .onEach {
                    if (!_isLoaded.value) _isLoaded.value = true
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.Eagerly, // starts collecting immediately, not waiting for subscribers
                    initialValue = Settings(),
                )

        private val _isAppUnlocked = MutableStateFlow(false)
        val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

        fun setAppUnlocked(unlocked: Boolean) {
            _isAppUnlocked.value = unlocked
        }

        fun setAppIcon(icon: AppIcon) {
            viewModelScope.launch {
                dataStoreRepository.saveSettings(settings.value.copy(appIcon = icon))
            }
        }

        fun setAppName(name: AppName) {
            viewModelScope.launch {
                dataStoreRepository.saveSettings(settings.value.copy(appName = name))
            }
        }

        private val _isLoaded = MutableStateFlow(false)
        val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

        private val _uiEvent = Channel<UiEvent>()
        val uiEvent = _uiEvent.receiveAsFlow()

        sealed class UiEvent {
            data class ShowSnackbar(
                val message: String? = null,
                val messageResId: Int? = null,
            ) : UiEvent()

            data class OpenExportPicker(
                val suggestedFileName: String,
            ) : UiEvent()

            data class RequestBiometricAuth(
                val enable: Boolean,
            ) : UiEvent()
        }

        fun updateThemeMode(themeMode: ThemeMode) {
            val newSettings = settings.value.copy(themeMode = themeMode)
            viewModelScope.launch {
                dataStoreRepository.saveSettings(newSettings)
            }
        }

        fun updateBlackTheme(blackTheme: Boolean) {
            val newSettings = settings.value.copy(blackTheme = blackTheme)
            viewModelScope.launch {
                dataStoreRepository.saveSettings(newSettings)
            }
        }

        fun updateOpenInReadingMode(openInReadingMode: Boolean) {
            val newSettings = settings.value.copy(openInReadingMode = openInReadingMode)
            viewModelScope.launch {
                dataStoreRepository.saveSettings(newSettings)
            }
        }

        fun updateMarkdownEnabled(markdownEnabled: Boolean) {
            val newSettings = settings.value.copy(markdownEnabled = markdownEnabled)
            viewModelScope.launch {
                dataStoreRepository.saveSettings(newSettings)
            }
        }

        fun updateColorScheme(colorLong: Long) {
            val newSettings =
                settings.value.copy(
                    colorScheme = colorLong,
                    dynamicColor = if (colorLong != 0L) false else settings.value.dynamicColor,
                )
            viewModelScope.launch {
                dataStoreRepository.saveSettings(newSettings)
            }
        }

        fun updateDynamicColor(dynamicColor: Boolean) {
            val newSettings = settings.value.copy(dynamicColor = dynamicColor)
            viewModelScope.launch {
                dataStoreRepository.saveSettings(newSettings)
            }
        }

        fun onBiometricLockToggleRequest(enable: Boolean) {
            viewModelScope.launch {
                _uiEvent.send(UiEvent.RequestBiometricAuth(enable))
            }
        }

        fun onBiometricAuthSuccess(enable: Boolean) {
            viewModelScope.launch {
                dataStoreRepository.saveSettings(settings.value.copy(biometricLock = enable))
                _uiEvent.send(
                    UiEvent.ShowSnackbar(
                        messageResId = if (enable) R.string.biometric_lock_enabled else R.string.biometric_lock_disabled,
                    ),
                )
            }
        }

        fun onBiometricAuthFailed() {
            viewModelScope.launch {
                _uiEvent.send(UiEvent.ShowSnackbar(messageResId = R.string.biometric_auth_failed))
            }
        }

        fun onSecureScreenToggleRequest(enable: Boolean) {
            val newSettings = settings.value.copy(secureScreen = enable)
            viewModelScope.launch {
                dataStoreRepository.saveSettings(newSettings)
            }
        }

        fun updateNotesLayout(layout: NotesLayout) {
            val newSettings = settings.value.copy(notesLayout = layout)
            viewModelScope.launch {
                dataStoreRepository.saveSettings(newSettings)
            }
        }

        fun updateLanguage(languageTag: String) {
            val appLocale: LocaleListCompat =
                if (languageTag.isEmpty()) {
                    LocaleListCompat.getEmptyLocaleList()
                } else {
                    LocaleListCompat.forLanguageTags(languageTag)
                }
            AppCompatDelegate.setApplicationLocales(appLocale)
        }

        fun onExportClick() {
            viewModelScope.launch {
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val backupFileName = "notes_backup_$timestamp.zip"
                _uiEvent.send(UiEvent.OpenExportPicker(backupFileName))
            }
        }

        fun onExportUriSelected(fileUri: Uri) {
            viewModelScope.launch(Dispatchers.IO) {
                when (val result = noteUseCases.exportNotes(fileUri.toString())) {
                    is ExportResult.Success ->
                        _uiEvent.send(
                            UiEvent.ShowSnackbar(messageResId = R.string.notes_exported_msg),
                        )
                    is ExportResult.Error ->
                        _uiEvent.send(UiEvent.ShowSnackbar(messageResId = result.messageResId))
                }
            }
        }

        fun onImportClick(fileUri: Uri) {
            viewModelScope.launch(Dispatchers.IO) {
                val uriString = fileUri.toString()
                val mimeType = fileHandler.getMimeType(uriString)
                val displayName = fileHandler.getDisplayName(uriString)

                if (isBackupFile(mimeType, displayName)) {
                    when (val result = noteUseCases.importNotes(uriString)) {
                        is ImportResult.Success ->
                            _uiEvent.send(UiEvent.ShowSnackbar(messageResId = R.string.notes_imported_msg))
                        is ImportResult.Error ->
                            _uiEvent.send(UiEvent.ShowSnackbar(messageResId = result.messageResId))
                    }
                } else {
                    when (val result = noteUseCases.importTextNote(uriString)) {
                        is TextImportResult.Success ->
                            _uiEvent.send(UiEvent.ShowSnackbar(messageResId = R.string.note_imported_msg))
                        is TextImportResult.Error ->
                            _uiEvent.send(UiEvent.ShowSnackbar(messageResId = result.messageResId))
                    }
                }
            }
        }

        private fun isBackupFile(
            mimeType: String?,
            displayName: String?,
        ): Boolean {
            val normalizedMimeType = mimeType?.lowercase()
            val normalizedName = displayName?.lowercase().orEmpty()
            return normalizedMimeType == "application/zip" ||
                normalizedMimeType == "application/x-zip-compressed" ||
                normalizedMimeType == "application/json" ||
                normalizedName.endsWith(".zip") ||
                normalizedName.endsWith(".json")
        }
    }
