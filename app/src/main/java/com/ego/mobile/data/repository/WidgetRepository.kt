package com.ego.mobile.data.repository

import androidx.room.withTransaction
import com.ego.mobile.data.local.EgoDatabase
import com.ego.mobile.data.local.mapper.toDomain
import com.ego.mobile.domain.model.habitZone
import com.ego.mobile.domain.usecase.widgetDay
import java.time.Clock
import java.time.LocalDate

class WidgetRepository(private val db: EgoDatabase, private val clock: Clock = Clock.system(habitZone)) {
    suspend fun readDay() = db.withTransaction {
        val date = LocalDate.now(clock.withZone(habitZone))
        val start = date.atStartOfDay(habitZone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(habitZone).toInstant().toEpochMilli()
        widgetDay(date, db.habitDao().readCalendars().map { it.toCalendar() },
            db.taskDao().readWidgetTasks(start, end).map { it.toDomain() },
            db.haircareDao().readDay(date.toString()).map { it.toDomain() },
            db.workoutDao().getActiveSessionSync()?.toDomain())
    }

    suspend fun complete(id: Long, date: LocalDate) =
        HabitRepositoryImpl(db.habitDao(), habitOccurrenceDao = db.habitOccurrenceDao(), clock = clock)
            .completeFromWidget(id, date)
}
