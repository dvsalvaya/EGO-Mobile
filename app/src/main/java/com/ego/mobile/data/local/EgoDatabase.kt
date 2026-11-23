package com.ego.mobile.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ego.mobile.data.local.dao.HabitDao
import com.ego.mobile.data.local.dao.HabitOccurrenceDao
import com.ego.mobile.data.local.dao.HaircareDao
import com.ego.mobile.data.local.dao.TaskDao
import com.ego.mobile.data.local.dao.TrainingModelDao
import com.ego.mobile.data.local.dao.TrainingModelExerciseDao
import com.ego.mobile.data.local.dao.WorkoutDao
import com.ego.mobile.data.local.entity.HabitEntity
import com.ego.mobile.data.local.entity.HabitPlanEntity
import com.ego.mobile.domain.model.habitZone
import java.time.LocalDate
import com.ego.mobile.data.local.entity.HabitOccurrenceEntity
import com.ego.mobile.data.local.entity.TaskEntity
import com.ego.mobile.data.local.entity.WorkoutExerciseEntity
import com.ego.mobile.data.local.entity.WorkoutSessionEntity
import com.ego.mobile.data.local.entity.HaircareRoutineEntity
import com.ego.mobile.data.local.entity.HaircareOccurrenceEntity
import com.ego.mobile.data.local.entity.TrainingModelEntity
import com.ego.mobile.data.local.entity.TrainingModelExerciseEntity

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `habit_occurrences` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`habitId` INTEGER NOT NULL, " +
                "`dateCivil` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`completedAt` INTEGER, " +
                "`notes` TEXT, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_occurrences_habitId_dateCivil` ON `habit_occurrences` (`habitId`, `dateCivil`)"
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tasks` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`description` TEXT, " +
                "`dueAt` INTEGER, " +
                "`status` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "`completedAt` INTEGER)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_status` ON `tasks` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dueAt` ON `tasks` (`dueAt`)")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `workout_sessions` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`startedAt` INTEGER NOT NULL, " +
                "`endedAt` INTEGER, " +
                "`status` TEXT NOT NULL, " +
                "`notes` TEXT)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_status` ON `workout_sessions` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_startedAt` ON `workout_sessions` (`startedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `workout_exercises` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`sessionId` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`orderIndex` INTEGER NOT NULL, " +
                "`setsCount` INTEGER NOT NULL, " +
                "`reps` TEXT, " +
                "`weightKg` REAL, " +
                "`notes` TEXT, " +
                "FOREIGN KEY(`sessionId`) REFERENCES `workout_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_exercises_sessionId` ON `workout_exercises` (`sessionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_exercises_sessionId_orderIndex` ON `workout_exercises` (`sessionId`, `orderIndex`)")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `haircare_routines` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `source` TEXT NOT NULL, `description` TEXT, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `haircare_occurrences` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `routineId` INTEGER NOT NULL, " +
                "`stepType` TEXT NOT NULL, `stepTitle` TEXT NOT NULL, `scheduledDate` TEXT NOT NULL, " +
                "`executedAt` INTEGER, `status` TEXT NOT NULL, `notes` TEXT, `orderIndex` INTEGER NOT NULL, " +
                "FOREIGN KEY(`routineId`) REFERENCES `haircare_routines`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_haircare_occurrences_routineId` " +
                "ON `haircare_occurrences` (`routineId`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_haircare_occurrences_scheduledDate` " +
                "ON `haircare_occurrences` (`scheduledDate`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_haircare_occurrences_status` " +
                "ON `haircare_occurrences` (`status`)"
        )
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `training_models` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_training_models_name` ON `training_models` (`name`)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `training_models_exercises` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`modelId` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`orderIndex` INTEGER NOT NULL, " +
                "`setsCount` INTEGER NOT NULL, " +
                "`reps` TEXT, " +
                "`weightKg` REAL, " +
                "`notes` TEXT, " +
                "FOREIGN KEY(`modelId`) REFERENCES `training_models`(`id`) " +
                "ON UPDATE CASCADE ON DELETE CASCADE)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_training_models_exercises_modelId` " +
                "ON `training_models_exercises` (`modelId`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_training_models_exercises_modelId_orderIndex` " +
                "ON `training_models_exercises` (`modelId`, `orderIndex`)"
        )
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `workout_sessions` ADD COLUMN `pausedAt` INTEGER")
        db.execSQL("ALTER TABLE `workout_sessions` ADD COLUMN `pausedDurationMillis` INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE habit_plans (habitId INTEGER NOT NULL, effectiveFrom TEXT NOT NULL, " +
                "frequency TEXT NOT NULL, status TEXT NOT NULL, PRIMARY KEY(habitId, effectiveFrom), " +
                "FOREIGN KEY(habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        // Version 7 recorded facts, but did not record when each frequency became effective.
        db.execSQL(
            "INSERT INTO habit_plans (habitId, effectiveFrom, frequency, status) " +
                "SELECT id, ?, frequency, status FROM habits",
            arrayOf(LocalDate.now(habitZone).toString()),
        )
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM workout_exercises")
        db.execSQL("DELETE FROM workout_sessions")
        db.execSQL("CREATE TABLE workout_sets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "exerciseId INTEGER NOT NULL, position INTEGER NOT NULL, weightKg REAL, reps INTEGER, completed INTEGER NOT NULL, " +
            "FOREIGN KEY(exerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE UNIQUE INDEX index_workout_sets_exerciseId_position ON workout_sets(exerciseId, position)")
    }
}

@Database(
    entities = [
        HabitEntity::class,
        HabitPlanEntity::class,
        HabitOccurrenceEntity::class,
        TaskEntity::class,
        WorkoutSessionEntity::class,
        WorkoutExerciseEntity::class,
        com.ego.mobile.data.local.entity.WorkoutSetEntity::class,
        HaircareRoutineEntity::class,
        HaircareOccurrenceEntity::class,
        TrainingModelEntity::class,
        TrainingModelExerciseEntity::class,
    ],
    version = 9,
    exportSchema = true,
)
abstract class EgoDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitOccurrenceDao(): HabitOccurrenceDao
    abstract fun taskDao(): TaskDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun haircareDao(): HaircareDao
    abstract fun trainingModelDao(): TrainingModelDao
    abstract fun trainingModelExerciseDao(): TrainingModelExerciseDao
}
