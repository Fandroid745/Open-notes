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

package com.opennotes.notes.presentation.addEditNote.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import kotlinx.coroutines.launch

@Composable
fun TransParentHintTextField(
    text: String,
    hint: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
    textStyle: TextStyle = TextStyle(),
    singleLine: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onSingleTap: (() -> Unit)? = null,
    onFocusChange: (FocusState) -> Unit,
    focusRequester: FocusRequester,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val currentOnSingleTap by rememberUpdatedState(onSingleTap)
    val tapScope = rememberCoroutineScope()

    BasicTextField(
        value = text,
        onValueChange = onValueChange,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        textStyle = textStyle,
        cursorBrush = SolidColor(textStyle.color),
        interactionSource = interactionSource,
        modifier =
            modifier
                .focusRequester(focusRequester)
                .onFocusChanged(onFocusChange)
                .singleTapGesture(enabled = onSingleTap != null) {
                    tapScope.launch {
                        withFrameNanos { }
                        currentOnSingleTap?.invoke()
                    }
                },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier,
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = hint,
                        style = textStyle,
                        color = Color.DarkGray,
                    )
                }

                innerTextField()
            }
        },
    )
}

@Composable
fun TransParentHintTextField(
    textFieldValue: TextFieldValue,
    hint: String,
    modifier: Modifier = Modifier,
    onValueChange: (TextFieldValue) -> Unit,
    textStyle: TextStyle = TextStyle(),
    singleLine: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onSingleTap: (() -> Unit)? = null,
    onFocusChange: (FocusState) -> Unit,
    focusRequester: FocusRequester,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val currentOnSingleTap by rememberUpdatedState(onSingleTap)
    val tapScope = rememberCoroutineScope()
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val currentValue by rememberUpdatedState(textFieldValue)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    BasicTextField(
        value = textFieldValue,
        onValueChange = onValueChange,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        textStyle = textStyle,
        cursorBrush = SolidColor(textStyle.color),
        interactionSource = interactionSource,
        onTextLayout = { textLayoutResult = it },
        modifier =
            modifier
                .focusRequester(focusRequester)
                .onFocusChanged(onFocusChange)
                .multiTapSelection(
                    textLayout = { textLayoutResult },
                    onSelect = { range ->
                        currentOnValueChange(currentValue.copy(selection = range))
                    },
                ).singleTapGesture(enabled = onSingleTap != null) {
                    tapScope.launch {
                        withFrameNanos { }
                        currentOnSingleTap?.invoke()
                    }
                },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier,
            ) {
                if (textFieldValue.text.isEmpty()) {
                    Text(
                        text = hint,
                        style = textStyle,
                        color = Color.DarkGray,
                    )
                }

                innerTextField()
            }
        },
    )
}

/**
 * Reports a completed short tap without consuming any events, so the text field keeps handling
 * cursor placement, long press selection and scrolling exactly as before.
 */
private fun Modifier.singleTapGesture(
    enabled: Boolean,
    onTap: () -> Unit,
): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(Unit) {
            var lastTapUpTime = 0L
            var lastTapPosition = Offset.Zero

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val downPosition = down.position
                var up: PointerInputChange? = null
                var canceled = false

                while (up == null && !canceled) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    when {
                        change == null -> canceled = true
                        change.changedToUpIgnoreConsumed() -> up = change
                        !change.pressed -> canceled = true
                        (change.position - downPosition).getDistance() > viewConfiguration.touchSlop -> canceled = true
                        change.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis -> canceled = true
                    }
                }

                val upChange = up
                if (canceled || upChange == null) return@awaitEachGesture

                // The second tap of a double tap drives word selection, don't act on it twice.
                val isSecondTapOfDoubleTap =
                    upChange.uptimeMillis - lastTapUpTime <= viewConfiguration.doubleTapTimeoutMillis &&
                        (upChange.position - lastTapPosition).getDistance() <= viewConfiguration.touchSlop
                if (isSecondTapOfDoubleTap) return@awaitEachGesture

                lastTapUpTime = upChange.uptimeMillis
                lastTapPosition = upChange.position
                onTap()
            }
        }
    }
