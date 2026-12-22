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

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.opennotes.R
import com.opennotes.notes.presentation.addEditNote.components.FormatToolbar
import com.opennotes.notes.presentation.addEditNote.components.ReminderDialog
import com.opennotes.notes.presentation.addEditNote.components.markdown.MarkdownField
import com.opennotes.notes.presentation.addEditNote.components.markdown.MarkdownFormatter
import com.opennotes.notes.presentation.addEditNote.components.markdown.continueChecklistOnEnter
import com.opennotes.notes.presentation.addEditNote.components.markdown.findChecklistMarkerAt
import com.opennotes.notes.presentation.addEditNote.components.markdown.toggleChecklistMarker
import com.opennotes.notes.presentation.util.NOTE_SAVED_RESULT
import com.opennotes.notes.presentation.util.formatToDateTime
import com.opennotes.settings.presentation.CustomColorDialog
import com.opennotes.ui.theme.NoteColorPalette
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditNoteScreen(
    navController: NavController,
    noteColor: Int?,
    isDarkTheme: Boolean,
    startInReadingMode: Boolean = false,
    markdownEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    viewModel: AddEditNoteViewModel = hiltViewModel(),
) {
    val titleState = viewModel.noteTitle.value
    val contentState = viewModel.noteContent.value
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    var isPreviewMode by remember { mutableStateOf(startInReadingMode) }
    var showMenu by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    val undoHistory = remember { EditorUndoHistory() }

    var contentTextFieldValue by remember {
        mutableStateOf(
            TextFieldValue(text = contentState.text),
        )
    }

    var titleTextFieldValue by remember {
        mutableStateOf(TextFieldValue(text = titleState.text))
    }

    fun currentEditorSnapshot() =
        EditorSnapshot(
            title = viewModel.noteTitle.value.text,
            content = contentTextFieldValue,
        )

    fun restoreEditorSnapshot(snapshot: EditorSnapshot) {
        contentTextFieldValue = snapshot.content
        titleTextFieldValue = TextFieldValue(text = snapshot.title)
        if (viewModel.noteTitle.value.text != snapshot.title) {
            viewModel.onEvent(AddEditNoteEvent.EnteredTitle(snapshot.title))
        }
        if (viewModel.noteContent.value.text != snapshot.content.text) {
            viewModel.onEvent(AddEditNoteEvent.EnteredContent(snapshot.content.text))
        }
    }

    fun onUndo() {
        undoHistory.undo(currentEditorSnapshot())?.let(::restoreEditorSnapshot)
    }

    fun onRedo() {
        undoHistory.redo(currentEditorSnapshot())?.let(::restoreEditorSnapshot)
    }

    fun requestExit() {
        val title = viewModel.noteTitle.value.text
        val content = viewModel.noteContent.value.text
        val hasSomethingToSave = title.isNotBlank() || content.isNotBlank()
        if (viewModel.hasUnsavedChanges.value && hasSomethingToSave) {
            // Hold off auto-save so the note isn't written while the user is deciding.
            viewModel.onEvent(AddEditNoteEvent.PauseAutoSave)
            showExitDialog = true
        } else {
            viewModel.onEvent(AddEditNoteEvent.SaveNote)
        }
    }

    val photoPickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
            onResult = { uri ->
                uri?.let {
                    viewModel.onEvent(AddEditNoteEvent.InsertImage(it.toString()))
                }
            },
        )

    val resolvedColorInt =
        remember(noteColor, viewModel.noteColor.value) {
            noteColor ?: viewModel.noteColor.value
        }

    val noteBackgroundAnimatable = remember { Animatable(Color(resolvedColorInt)) }

    val backgroundColor = noteBackgroundAnimatable.value

    val contentColor =
        if (backgroundColor.luminance() < 0.5f) {
            Color.White
        } else {
            Color.Black
        }

    val noteColors =
        if (isDarkTheme) {
            NoteColorPalette.Dark
        } else {
            NoteColorPalette.Light
        }

    val contentFocusRequester = remember { FocusRequester() }
    val titleFocusRequester = remember { FocusRequester() }

    val interactionSource = remember { MutableInteractionSource() }

    val scope = rememberCoroutineScope()

    var showColorPicker by remember { mutableStateOf(false) }
    var showCustomColorDialog by remember { mutableStateOf(false) }
    val isEditingMode = !isPreviewMode

    Box(modifier = modifier) {
        LaunchedEffect(contentState.text) {
            if (contentState.text != contentTextFieldValue.text) {
                contentTextFieldValue = contentTextFieldValue.copy(text = contentState.text)
            }
        }

        LaunchedEffect(titleState.text) {
            if (titleState.text != titleTextFieldValue.text) {
                titleTextFieldValue =
                    TextFieldValue(
                        text = titleState.text,
                        selection = TextRange(titleState.text.length),
                    )
            }
        }

        LaunchedEffect(resolvedColorInt) {
            noteBackgroundAnimatable.animateTo(Color(resolvedColorInt))
        }

        LaunchedEffect(isDarkTheme) {
            viewModel.applyDefaultColor(isDarkTheme)
        }

        LaunchedEffect(key1 = true) {
            viewModel.eventFlow.collectLatest { event ->
                when (event) {
                    is AddEditNoteViewModel.UiEvent.ShowSnackbar -> {
                        val message =
                            event.message ?: event.messageResId?.let { context.getString(it) }
                                ?: "Unknown error"
                        snackbarHostState.showSnackbar(message = message)
                    }

                    is AddEditNoteViewModel.UiEvent.SavedNote -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (event.saved) {
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set(NOTE_SAVED_RESULT, true)
                        }
                        navController.navigateUp()
                    }

                    is AddEditNoteViewModel.UiEvent.NoteUnavailable -> {
                        navController.navigateUp()
                    }

                    is AddEditNoteViewModel.UiEvent.ImageInserted -> {
                        undoHistory.recordBeforeChange(
                            EditorUndoHistory.Field.CONTENT,
                            currentEditorSnapshot(),
                            forceNewStep = true,
                        )
                        val currentText = viewModel.noteContent.value.text
                        val newText =
                            if (currentText.isBlank()) {
                                "!(${event.localPath})\n"
                            } else {
                                "$currentText\n\n!(${event.localPath})\n"
                            }
                        contentTextFieldValue = contentTextFieldValue.copy(text = newText)
                        viewModel.onEvent(AddEditNoteEvent.EnteredContent(newText))
                    }
                }
            }
        }

        BackHandler {
            requestExit()
        }

        Scaffold(
            modifier = Modifier.imePadding(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = backgroundColor,
            topBar = {
                TopAppBar(
                    title = { Text("") },
                    navigationIcon = {
                        IconButton(onClick = { requestExit() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.go_back_desc),
                                tint = contentColor,
                            )
                        }
                    },
                    actions = {
                        FilledIconButton(
                            onClick = {
                                isPreviewMode = !isPreviewMode
                                if (isPreviewMode) {
                                    showColorPicker = false
                                    showCustomColorDialog = false
                                }
                            },
                            colors =
                                IconButtonDefaults.filledIconButtonColors(
                                    containerColor = contentColor.copy(alpha = 0.15f),
                                    contentColor = contentColor,
                                ),
                        ) {
                            Icon(
                                imageVector = if (isPreviewMode) Icons.Default.Visibility else Icons.Default.Edit,
                                contentDescription = if (isPreviewMode) stringResource(R.string.reading_mode_desc) else stringResource(R.string.editing_mode_desc),
                                tint = contentColor,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = { showReminderDialog = true },
                            colors =
                                IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (viewModel.noteReminderTime.value != null) contentColor.copy(alpha = 0.3f) else contentColor.copy(alpha = 0.15f),
                                    contentColor = contentColor,
                                ),
                        ) {
                            Icon(
                                imageVector = if (viewModel.noteReminderTime.value != null) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                                contentDescription = stringResource(R.string.set_reminder_desc),
                                tint = contentColor,
                            )
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                        ),
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier.background(Color.Transparent),
                ) {
                    if (isEditingMode && markdownEnabled) {
                        FormatToolbar(
                            contentColor = contentColor,
                            onFormatClick = { format ->
                                undoHistory.recordBeforeChange(
                                    EditorUndoHistory.Field.CONTENT,
                                    currentEditorSnapshot(),
                                    forceNewStep = true,
                                )
                                contentTextFieldValue = MarkdownFormatter.injectMarkdown(format, contentTextFieldValue)
                                viewModel.onEvent(AddEditNoteEvent.EnteredContent(contentTextFieldValue.text))
                            },
                        )
                    }
                    BottomAppBar(
                        containerColor = Color.Transparent,
                        contentColor = contentColor,
                    ) {
                        if (isEditingMode) {
                            FilledIconButton(
                                onClick = { showColorPicker = true },
                                colors =
                                    IconButtonDefaults.filledIconButtonColors(
                                        containerColor = contentColor.copy(alpha = 0.15f),
                                        contentColor = contentColor,
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = stringResource(R.string.change_color_desc),
                                    tint = contentColor,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            FilledIconButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                colors =
                                    IconButtonDefaults.filledIconButtonColors(
                                        containerColor = contentColor.copy(alpha = 0.15f),
                                        contentColor = contentColor,
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = stringResource(R.string.add_image_desc),
                                    tint = contentColor,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        FilledIconButton(
                            onClick = { onUndo() },
                            enabled = undoHistory.canUndo,
                            colors =
                                IconButtonDefaults.filledIconButtonColors(
                                    containerColor = contentColor.copy(alpha = 0.15f),
                                    contentColor = contentColor,
                                    disabledContainerColor = contentColor.copy(alpha = 0.08f),
                                    disabledContentColor = contentColor.copy(alpha = 0.38f),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.undo_label),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        FilledIconButton(
                            onClick = { onRedo() },
                            enabled = undoHistory.canRedo,
                            colors =
                                IconButtonDefaults.filledIconButtonColors(
                                    containerColor = contentColor.copy(alpha = 0.15f),
                                    contentColor = contentColor,
                                    disabledContainerColor = contentColor.copy(alpha = 0.08f),
                                    disabledContentColor = contentColor.copy(alpha = 0.38f),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = stringResource(R.string.redo_label),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Box {
                            FilledIconButton(
                                onClick = { showMenu = true },
                                colors =
                                    IconButtonDefaults.filledIconButtonColors(
                                        containerColor = contentColor.copy(alpha = 0.15f),
                                        contentColor = contentColor,
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.more_options_desc),
                                    tint = contentColor,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.note_info)) },
                                    onClick = {
                                        showMenu = false
                                        showInfoDialog = true
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.share_note)) },
                                    onClick = {
                                        showMenu = false
                                        val sendIntent =
                                            Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TITLE, titleState.text)
                                                putExtra(Intent.EXTRA_TEXT, "${titleState.text}\n\n${contentState.text}")
                                                type = "text/plain"
                                            }
                                        val shareIntent = Intent.createChooser(sendIntent, "Share note via")
                                        context.startActivity(shareIntent)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            },
        ) { paddingValues ->
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalTextSelectionColors provides
                    TextSelectionColors(
                        handleColor = contentColor,
                        backgroundColor = contentColor.copy(alpha = 0.4f),
                    ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (isEditingMode) {
                                    contentFocusRequester.requestFocus()
                                }
                            }.padding(paddingValues)
                            .consumeWindowInsets(paddingValues)
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                            ).padding(16.dp),
                ) {
                    Spacer(modifier = Modifier.height(16.dp))

                    MarkdownField(
                        titleTextFieldValue = titleTextFieldValue,
                        contentTextFieldValue = contentTextFieldValue,
                        contentColor = contentColor,
                        isPreviewMode = isPreviewMode,
                        markdownEnabled = markdownEnabled,
                        interactionSource = interactionSource,
                        contentFocusRequester = contentFocusRequester,
                        titleFocusRequester = titleFocusRequester,
                        onTitleChange = { newValue ->
                            if (newValue.text != titleTextFieldValue.text) {
                                undoHistory.recordBeforeChange(
                                    EditorUndoHistory.Field.TITLE,
                                    currentEditorSnapshot(),
                                )
                                viewModel.onEvent(AddEditNoteEvent.EnteredTitle(newValue.text))
                            }
                            titleTextFieldValue = newValue
                        },
                        onTitleFocusChange = { viewModel.onEvent(AddEditNoteEvent.ChangeTitleFocus(it)) },
                        onContentChange = { newValue ->
                            if (newValue.text == contentTextFieldValue.text) {
                                // Selection or cursor move only: keep it out of undo and saves.
                                contentTextFieldValue = newValue
                            } else {
                                val adjusted =
                                    if (markdownEnabled) {
                                        continueChecklistOnEnter(
                                            previous = contentTextFieldValue,
                                            current = newValue,
                                        )
                                    } else {
                                        newValue
                                    }
                                undoHistory.recordBeforeChange(
                                    EditorUndoHistory.Field.CONTENT,
                                    currentEditorSnapshot(),
                                )
                                contentTextFieldValue = adjusted
                                viewModel.onEvent(AddEditNoteEvent.EnteredContent(adjusted.text))
                            }
                        },
                        onContentTap = {
                            val value = contentTextFieldValue
                            val marker = findChecklistMarkerAt(value.text, value.selection)
                            if (marker != null) {
                                val updated = toggleChecklistMarker(value, marker)
                                undoHistory.recordBeforeChange(
                                    EditorUndoHistory.Field.CONTENT,
                                    currentEditorSnapshot(),
                                    forceNewStep = true,
                                )
                                contentTextFieldValue = updated
                                viewModel.onEvent(AddEditNoteEvent.EnteredContent(updated.text))
                            }
                        },
                        onContentFocusChange = {
                            viewModel.onEvent(
                                AddEditNoteEvent.ChangeContentFocus(
                                    it,
                                ),
                            )
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                    )
                }
            }
        }

        if (showColorPicker) {
            ModalBottomSheet(
                onDismissRequest = { showColorPicker = false },
                containerColor = backgroundColor,
            ) {
                Text(
                    text = stringResource(R.string.color_label),
                    style =
                        MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )

                LazyRow(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(contentColor.copy(alpha = 0.1f))
                                    .clickable {
                                        showColorPicker = false
                                        showCustomColorDialog = true
                                    },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.custom_color),
                                tint = contentColor,
                            )
                        }
                    }

                    items(noteColors) { color ->
                        val colorInt = remember(color) { color.toArgb() }
                        val isSelected = viewModel.noteColor.value == colorInt
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.2f else 1f,
                            animationSpec =
                                spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            label = "scale",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }.shadow(if (isSelected) 8.dp else 4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 0.dp,
                                        color = if (isSelected) contentColor else Color.Transparent,
                                        shape = CircleShape,
                                    ).clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true),
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        scope.launch {
                                            noteBackgroundAnimatable.animateTo(
                                                targetValue = Color(colorInt),
                                                animationSpec = tween(durationMillis = 500),
                                            )
                                        }
                                        viewModel.onEvent(AddEditNoteEvent.ChangeColor(colorInt))
                                    },
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.selected_desc),
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showInfoDialog) {
            val createdAt = viewModel.noteTimestamp.value
            val dateString =
                remember(createdAt) {
                    createdAt?.formatToDateTime() ?: "Not saved yet"
                }
            val wordCount =
                remember(contentState.text) {
                    contentState.text
                        .split("\\s+".toRegex())
                        .filter { it.isNotBlank() }
                        .size
                }
            val charCount =
                remember(contentState.text) {
                    contentState.text.length
                }
            AlertDialog(
                onDismissRequest = { showInfoDialog = false },
                title = { Text(text = stringResource(R.string.note_info)) },
                text = {
                    Column {
                        Text(text = stringResource(R.string.created_label, dateString), style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = stringResource(R.string.words_label, wordCount), style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = stringResource(R.string.characters_label, charCount), style = MaterialTheme.typography.bodyMedium)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showInfoDialog = false }) {
                        Text(stringResource(R.string.ok), color = MaterialTheme.colorScheme.primary)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            )
        }
        if (showReminderDialog) {
            ReminderDialog(
                reminderTime = viewModel.noteReminderTime.value,
                repeatInterval = viewModel.noteRepeatInterval.value,
                repeatUnit = viewModel.noteRepeatUnit.value,
                onReminderSet = { time, interval, unit ->
                    viewModel.onEvent(AddEditNoteEvent.SetReminder(time, interval, unit))
                },
                onDismiss = { showReminderDialog = false },
                backgroundColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (showCustomColorDialog) {
            CustomColorDialog(
                initialColor = backgroundColor,
                onConfirm = { color ->
                    val colorInt = color.toArgb()
                    scope.launch {
                        noteBackgroundAnimatable.animateTo(
                            targetValue = Color(colorInt),
                            animationSpec = tween(durationMillis = 500),
                        )
                    }
                    viewModel.onEvent(AddEditNoteEvent.ChangeColor(colorInt))
                    showCustomColorDialog = false
                    showColorPicker = false
                },
                onDismiss = { showCustomColorDialog = false },
            )
        }

        if (showExitDialog) {
            AlertDialog(
                onDismissRequest = {
                    showExitDialog = false
                    viewModel.onEvent(AddEditNoteEvent.ResumeAutoSave)
                },
                title = { Text(text = stringResource(R.string.unsaved_changes_title)) },
                text = { Text(text = stringResource(R.string.unsaved_changes_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showExitDialog = false
                            viewModel.onEvent(AddEditNoteEvent.SaveNote)
                        },
                    ) {
                        Text(stringResource(R.string.save), color = MaterialTheme.colorScheme.primary)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showExitDialog = false
                            viewModel.onEvent(AddEditNoteEvent.DiscardAndExit)
                        },
                    ) {
                        Text(stringResource(R.string.discard_changes))
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            )
        }
    }
}
