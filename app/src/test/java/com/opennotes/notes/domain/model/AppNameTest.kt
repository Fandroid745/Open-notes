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

import org.junit.Assert.assertEquals
import org.junit.Test

class AppNameTest {
    @Test
    fun launcherAliasComponentClassUsesExpectedSuffixes() {
        assertEquals(
            "com.opennotes.featureNode.presentation.MainActivityDefault",
            launcherAliasComponentClass(AppIcon.DEFAULT, AppName.DEFAULT),
        )
        assertEquals(
            "com.opennotes.featureNode.presentation.MainActivityDefaultNotes",
            launcherAliasComponentClass(AppIcon.DEFAULT, AppName.NOTES),
        )
        assertEquals(
            "com.opennotes.featureNode.presentation.MainActivityDeepPurpleNotepad",
            launcherAliasComponentClass(AppIcon.DEEP_PURPLE, AppName.NOTEPAD),
        )
    }

    @Test
    fun everyIconAndNameCombinationHasUniqueAlias() {
        val aliases =
            AppIcon.entries.flatMap { icon ->
                AppName.entries.map { name ->
                    launcherAliasComponentClass(icon, name)
                }
            }

        assertEquals(AppIcon.entries.size * AppName.entries.size, aliases.size)
        assertEquals(aliases.size, aliases.toSet().size)
    }
}
