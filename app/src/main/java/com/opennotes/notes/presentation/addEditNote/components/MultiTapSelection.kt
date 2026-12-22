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
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Adds single-tap, double-tap word selection and triple-tap paragraph selection to a text field.
 *
 * The legacy `BasicTextField` only offers long-press selection for touch input, so this
 * detector watches for successive taps and reports them itself. It never consumes events,
 * which keeps cursor placement, long-press selection and drags working as before. Mouse input
 * is skipped because Compose already handles multi-click selection for mice.
 *
 * A single tap is reported only after the double-tap timeout, so the first tap of a double
 * tap never triggers a single-tap action.
 */
internal fun Modifier.multiTapSelection(
    textLayout: () -> TextLayoutResult?,
    onSelect: (TextRange) -> Unit,
    onSingleTap: (() -> Unit)? = null,
): Modifier =
    pointerInput(Unit) {
        coroutineScope {
            val scope = this
            var tapCount = 0
            var lastTapUpTime = 0L
            var lastTapPosition = Offset.Zero
            var singleTapJob: Job? = null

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
                        change.uptimeMillis - down.uptimeMillis > viewConfiguration.longPressTimeoutMillis ->
                            canceled = true
                        change.changedToUpIgnoreConsumed() -> up = change
                        !change.pressed -> canceled = true
                        (change.position - downPosition).getDistance() > viewConfiguration.touchSlop ->
                            canceled = true
                    }
                }

                val upChange = up
                if (canceled || upChange == null) {
                    tapCount = 0
                    singleTapJob?.cancel()
                    singleTapJob = null
                    return@awaitEachGesture
                }

                val isSameTapSeries =
                    tapCount > 0 &&
                        upChange.uptimeMillis - lastTapUpTime <= viewConfiguration.doubleTapTimeoutMillis &&
                        (upChange.position - lastTapPosition).getDistance() <= viewConfiguration.touchSlop
                tapCount = if (isSameTapSeries) tapCount + 1 else 1
                lastTapUpTime = upChange.uptimeMillis
                lastTapPosition = upChange.position

                val layout = textLayout()
                val onText =
                    layout != null &&
                        layout.layoutInput.text.isNotEmpty() &&
                        layout.isPositionOnText(upChange.position, viewConfiguration.touchSlop)

                when {
                    tapCount == 2 -> {
                        singleTapJob?.cancel()
                        singleTapJob = null
                        if (onText && layout != null) {
                            val offset = layout.getOffsetForPosition(upChange.position)
                            onSelect(layout.getWordBoundary(offset))
                        }
                    }
                    tapCount >= 3 -> {
                        singleTapJob?.cancel()
                        singleTapJob = null
                        if (onText && layout != null) {
                            val offset = layout.getOffsetForPosition(upChange.position)
                            onSelect(paragraphSelectionAt(layout.layoutInput.text.text, offset))
                        }
                        tapCount = 0
                    }
                    tapCount == 1 && onSingleTap != null -> {
                        // A new tap far from the pending one is a separate single tap.
                        // Flush the pending tap instead of dropping it.
                        if (singleTapJob?.isActive == true) {
                            singleTapJob?.cancel()
                            onSingleTap()
                        }
                        val timeout = viewConfiguration.doubleTapTimeoutMillis
                        singleTapJob =
                            scope.launch {
                                delay(timeout)
                                if (tapCount == 1) {
                                    tapCount = 0
                                    onSingleTap()
                                }
                            }
                    }
                }
            }
        }
    }

private fun TextLayoutResult.isPositionOnText(
    position: Offset,
    padding: Float,
): Boolean {
    if (position.y < -padding || position.y > size.height + padding) return false
    val line = getLineForVerticalPosition(position.y)
    return position.y in (getLineTop(line) - padding)..(getLineBottom(line) + padding) &&
        position.x in (getLineLeft(line) - padding)..(getLineRight(line) + padding)
}
