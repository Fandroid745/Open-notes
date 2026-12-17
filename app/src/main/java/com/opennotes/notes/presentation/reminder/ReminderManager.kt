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

package com.opennotes.notes.presentation.reminder

import android.app.NotificationManager
import android.content.Context
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun cancelReminders(noteIds: Collection<Int>) {
            if (noteIds.isEmpty()) return

            val workManager = WorkManager.getInstance(context)
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            noteIds.distinct().forEach { noteId ->
                workManager.cancelUniqueWork(ReminderWorker.reminderWorkName(noteId))
                notificationManager?.cancel(noteId)
            }
        }
    }
