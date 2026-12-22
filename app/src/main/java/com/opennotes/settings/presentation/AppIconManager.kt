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

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.opennotes.notes.domain.model.AppIcon
import com.opennotes.notes.domain.model.AppName
import com.opennotes.notes.domain.model.launcherAliasComponentClass

object AppIconManager {
    fun setLauncherAppearance(
        context: Context,
        activeIcon: AppIcon,
        activeName: AppName,
    ) {
        val packageManager = context.packageManager
        val activeComponent =
            ComponentName(context, launcherAliasComponentClass(activeIcon, activeName))

        // Enable the selected alias first so there is never a moment with no launcher entry.
        packageManager.setComponentEnabledSetting(
            activeComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )

        for (icon in AppIcon.entries) {
            for (name in AppName.entries) {
                if (icon == activeIcon && name == activeName) continue
                packageManager.setComponentEnabledSetting(
                    ComponentName(context, launcherAliasComponentClass(icon, name)),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }

        // Legacy alias from before the Default icon was renamed.
        packageManager.setComponentEnabledSetting(
            ComponentName(context, LEGACY_ORANGE_ALIAS),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }

    private const val LEGACY_ORANGE_ALIAS = "com.opennotes.featureNode.presentation.MainActivityOrange"
}
