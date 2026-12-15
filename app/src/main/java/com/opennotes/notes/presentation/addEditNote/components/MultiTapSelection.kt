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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange

/**
 * Adds double-tap word selection and triple-tap paragraph selection to a text field.
 *
 * The legacy `BasicTextField` only offers long-press selection for touch input, so this
 * detector watches for successive taps and applies the selection itself. It never consumes
 * events, which keeps cursor placement, long-press selection and drags working as before.
 * Mouse input is skipped because Compose already handles multi-click selection for mice.
 */
internal fun Modifier.multiTapSelection(
    textLayout: () -> TextLayoutResult?,
    onSelect: (TextRange) -> Unit,
): Modifier =
    pointerInput(Unit) {
        var tapCount = 0
        var lastTapUpTime = 0L
        var lastTapPosition = Offset.Zero

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type == PointerType.Mouse) return@awaitEachGesture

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
                    (change.position - downPosition).getDistance() > viewConfiguration.touchSlop ->
                        canceled = true
                    change.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis ->
                        canceled = true
                }
            }

            val upChange = up
            if (canceled || upChange == null) {
                tapCount = 0
                return@awaitEachGesture
            }

            val isSameTapSeries =
                tapCount > 0 &&
                    upChange.uptimeMillis - lastTapUpTime <= viewConfiguration.doubleTapTimeoutMillis &&
                    (upChange.position - lastTapPosition).getDistance() <= viewConfiguration.touchSlop
            tapCount = if (isSameTapSeries) tapCount + 1 else 1
            lastTapUpTime = upChange.uptimeMillis
            lastTapPosition = upChange.position

            val layout = textLayout() ?: return@awaitEachGesture
            if (layout.layoutInput.text.isEmpty() || !layout.isPositionOnText(upChange.position)) {
                return@awaitEachGesture
            }

            val offset = layout.getOffsetForPosition(upChange.position)
            when {
                tapCount == 2 -> onSelect(layout.getWordBoundary(offset))
                tapCount >= 3 -> {
                    onSelect(paragraphSelectionAt(layout.layoutInput.text.text, offset))
                    tapCount = 0
                }
            }
        }
    }

private fun TextLayoutResult.isPositionOnText(position: Offset): Boolean {
    val line = getLineForVerticalPosition(position.y)
    return position.y in getLineTop(line)..getLineBottom(line) &&
        position.x in getLineLeft(line)..getLineRight(line)
}
