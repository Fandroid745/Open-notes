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
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.opennotes.notes.domain.model.Note
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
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

        /** Schedules a note's saved reminder again, for example after it is restored from trash. */
        fun scheduleReminder(note: Note) {
            val noteId = note.id ?: return
            val triggerTime = note.reminderTime ?: return
            if (triggerTime <= System.currentTimeMillis()) return

            val data =
                Data
                    .Builder()
                    .putInt("NOTE_ID", noteId)
                    .putLong("REMINDER_TIME", triggerTime)
                    .putString("NOTE_TITLE", note.title.takeIf { it.isNotBlank() } ?: "Reminder")
                    .putString("NOTE_CONTENT", note.content.takeIf { it.isNotBlank() } ?: "Open note to view details")

            note.repeatInterval?.let { data.putLong("REPEAT_INTERVAL", it) }
            note.repeatUnit?.let { data.putString("REPEAT_UNIT", it) }

            val delay = (triggerTime - System.currentTimeMillis()).coerceAtLeast(1000L)
            val workRequest =
                OneTimeWorkRequestBuilder<ReminderWorker>()
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .setInputData(data.build())
                    .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                ReminderWorker.reminderWorkName(noteId),
                ExistingWorkPolicy.REPLACE,
                workRequest,
            )
        }
    }
