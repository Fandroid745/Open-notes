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

package com.opennotes.notes.domain.model

/**
 * Launcher label presets. Each preset has its own activity aliases so the launcher entry
 * can be renamed at runtime. [DEFAULT] keeps the legacy alias names without a suffix.
 */
enum class AppName(
    val aliasSuffix: String,
) {
    DEFAULT(""),
    NOTES("Notes"),
    NOTEPAD("Notepad"),
}

private const val MAIN_ACTIVITY_ALIAS_PREFIX = "com.opennotes.featureNode.presentation.MainActivity"

/** Component class of the launcher alias for the given icon and label preset. */
fun launcherAliasComponentClass(
    icon: AppIcon,
    name: AppName,
): String = "$MAIN_ACTIVITY_ALIAS_PREFIX${icon.aliasSuffix}${name.aliasSuffix}"
