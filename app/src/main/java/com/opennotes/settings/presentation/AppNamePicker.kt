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

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.opennotes.R
import com.opennotes.notes.domain.model.AppName

@Composable
fun AppNamePicker(
    currentName: AppName,
    onNameChange: (AppName) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }
    var pendingName by remember { mutableStateOf<AppName?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SettingItem(
            title = stringResource(R.string.app_name_title),
            subtitle = stringResource(currentName.titleRes()),
            icon = Icons.Default.TextFields,
            onClick = { isExpanded = !isExpanded },
            trailing = {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.expand_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            isFirst = false,
            isLast = !isExpanded,
        )

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(animationSpec = tween(300)),
            exit = shrinkVertically(animationSpec = tween(300)),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    AppName.entries.forEach { name ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (currentName != name) {
                                            pendingName = name
                                        }
                                    }.padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = currentName == name,
                                onClick = null,
                                colors =
                                    RadioButtonDefaults.colors(
                                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(name.titleRes()),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingName != null) {
        AlertDialog(
            onDismissRequest = { pendingName = null },
            title = { Text(stringResource(R.string.app_name_change_title)) },
            text = {
                Text(stringResource(R.string.app_name_change_message))
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingName?.let { onNameChange(it) }
                    pendingName = null
                }) {
                    Text(stringResource(R.string.app_name_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingName = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@StringRes
private fun AppName.titleRes(): Int =
    when (this) {
        AppName.DEFAULT -> R.string.app_name
        AppName.NOTES -> R.string.app_name_notes
        AppName.NOTEPAD -> R.string.app_name_notepad
    }
