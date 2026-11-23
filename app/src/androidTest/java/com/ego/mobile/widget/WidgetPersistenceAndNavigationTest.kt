package com.ego.mobile.widget

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ego.mobile.data.local.EgoDatabase
import com.ego.mobile.data.local.entity.HabitEntity
import com.ego.mobile.data.local.entity.HabitPlanEntity
import com.ego.mobile.data.local.entity.HaircareOccurrenceEntity
import com.ego.mobile.data.local.entity.HaircareRoutineEntity
import com.ego.mobile.data.local.entity.TaskEntity
import com.ego.mobile.data.local.entity.WorkoutSessionEntity
import com.ego.mobile.data.repository.HabitRepositoryImpl
import com.ego.mobile.data.repository.WidgetRepository
import com.ego.mobile.domain.model.*
import com.ego.mobile.domain.usecase.WidgetKind
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class WidgetPersistenceAndNavigationTest {

    private lateinit var db: EgoDatabase
    private val fixedDate = LocalDate.of(2026, 11, 22)
    private val fixedClock = Clock.fixed(
        fixedDate.atTime(10, 0).atZone(habitZone).toInstant(),
        habitZone,
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, EgoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun ac04_concurrentWidgetCompletionsProduceSingleRecord() = runTest {
        val now = fixedClock.millis()
        val habitId = db.habitDao().insert(
            HabitEntity(
                name = "Beber água",
                description = null,
                frequency = "DAILY",
                status = "ACTIVE",
                createdAt = now,
                updatedAt = now,
            ),
        )
        db.habitDao().putPlan(
            HabitPlanEntity(
                habitId = habitId,
                effectiveFrom = "2026-11-01",
                frequency = "DAILY",
                status = "ACTIVE",
            ),
        )

        val repo = WidgetRepository(db, fixedClock)

        // Simula dois toques simultâneos de conclusão rápida (ex: duas instâncias de widget)
        val jobs = (1..2).map {
            async { repo.complete(habitId, fixedDate) }
        }
        val results = jobs.awaitAll()

        // Pelo menos um tem sucesso
        assertTrue(results.any { it.isSuccess })

        // No banco deve existir exatamente uma ocorrência no histórico
        val occurrence = db.habitOccurrenceDao().getByHabitAndDate(habitId, fixedDate.toString())
        assertNotNull(occurrence)
        assertEquals("COMPLETED", occurrence?.status)
        assertEquals(fixedDate.toString(), occurrence?.dateCivil)

        // Desfazer pelos detalhes restaura o estado pendente
        val habitRepo = HabitRepositoryImpl(db.habitDao(), habitOccurrenceDao = db.habitOccurrenceDao(), clock = fixedClock)
        val undoResult = habitRepo.correctOccurrence(habitId, fixedDate, completed = false)
        assertTrue(undoResult.isSuccess)

        val afterUndo = db.habitOccurrenceDao().getByHabitAndDate(habitId, fixedDate.toString())
        assertNotNull(afterUndo)
        assertEquals("SKIPPED", afterUndo?.status)
    }

    @Test
    fun ac07_staleActionFromYesterdayIsRejectedByWidget() = runTest {
        val now = fixedClock.millis()
        val habitId = db.habitDao().insert(
            HabitEntity(
                name = "Treinar",
                description = null,
                frequency = "DAILY",
                status = "ACTIVE",
                createdAt = now,
                updatedAt = now,
            ),
        )
        db.habitDao().putPlan(
            HabitPlanEntity(
                habitId = habitId,
                effectiveFrom = "2026-11-01",
                frequency = "DAILY",
                status = "ACTIVE",
            ),
        )

        val nextDayClock = Clock.fixed(
            fixedDate.plusDays(1).atTime(10, 0).atZone(habitZone).toInstant(),
            habitZone,
        )
        val repoOnNextDay = WidgetRepository(db, nextDayClock)

        // Toque antigo com a data de ontem enviado hoje
        val result = repoOnNextDay.complete(habitId, fixedDate)
        assertTrue("Ação obsoleta de ontem deve falhar", result.isFailure)

        // Nenhuma ocorrência deve ser criada para a data de ontem
        val occurrence = db.habitOccurrenceDao().getByHabitAndDate(habitId, fixedDate.toString())
        assertNull(occurrence)
    }

    @Test
    fun ac02_readDayMatchesSpecScenarioWithWorkoutAndHaircare() = runTest {
        val now = fixedClock.millis()
        val dateStr = fixedDate.toString()

        // 2 hábitos previstos já concluídos
        for (i in 1..2) {
            val hId = db.habitDao().insert(
                HabitEntity(name = "Hábito $i", description = null, frequency = "DAILY", status = "ACTIVE", createdAt = now, updatedAt = now),
            )
            db.habitDao().putPlan(HabitPlanEntity(hId, "2026-11-01", "DAILY", "ACTIVE"))
            db.habitOccurrenceDao().insert(
                com.ego.mobile.data.local.entity.HabitOccurrenceEntity(
                    habitId = hId, dateCivil = dateStr, status = "COMPLETED", completedAt = now, createdAt = now, updatedAt = now,
                ),
            )
        }

        // 1 tarefa para hoje (pendente)
        db.taskDao().insert(
            TaskEntity(
                title = "Tarefa de hoje",
                description = null,
                dueAt = fixedDate.atTime(15, 0).atZone(habitZone).toInstant().toEpochMilli(),
                status = "OPEN",
                createdAt = now,
                updatedAt = now,
                completedAt = null,
            ),
        )

        // 1 hidratação prevista para hoje (pendente)
        val routineId = db.haircareDao().insertRoutine(
            HaircareRoutineEntity(name = "Cronograma", source = "PRESET", createdAt = now, updatedAt = now),
        )
        val hairId = db.haircareDao().insertOccurrence(
            HaircareOccurrenceEntity(
                routineId = routineId,
                stepType = "HIDRATACAO",
                stepTitle = "Hidratação",
                scheduledDate = dateStr,
                status = "PENDING",
                orderIndex = 1,
            ),
        )

        // Sessão de treino ativa
        db.workoutDao().insertSession(
            WorkoutSessionEntity(
                title = "Treino A",
                startedAt = now,
                status = "IN_PROGRESS",
            ),
        )

        val repo = WidgetRepository(db, fixedClock)
        val daySummary = repo.readDay()

        // Fração deve ser 2/4 (treino fica fora da contagem)
        assertEquals(2, daySummary.done)
        assertEquals(4, daySummary.total)
        assertNotNull(daySummary.workout)
        assertEquals("Treino A", daySummary.workout?.title)
        assertEquals("Treino", daySummary.highlight.category)
        assertEquals("Continuar treino", daySummary.highlight.actionText)

        // Concluir a hidratação avança para 3/4
        val hairOccurrence = db.haircareDao().getOccurrenceById(hairId)!!
        db.haircareDao().updateOccurrence(
            hairOccurrence.copy(status = "COMPLETED", executedAt = now),
        )

        val updatedSummary = repo.readDay()
        assertEquals(3, updatedSummary.done)
        assertEquals(4, updatedSummary.total)
    }

    @Test
    fun ac05_haircareRescheduleAndConfirmation() = runTest {
        val now = fixedClock.millis()
        val routineId = db.haircareDao().insertRoutine(
            HaircareRoutineEntity(name = "Cronograma", source = "PRESET", createdAt = now, updatedAt = now),
        )
        val hairId = db.haircareDao().insertOccurrence(
            HaircareOccurrenceEntity(
                routineId = routineId,
                stepType = "HIDRATACAO",
                stepTitle = "Hidratação",
                scheduledDate = fixedDate.toString(),
                status = "PENDING",
                orderIndex = 1,
            ),
        )

        val repo = WidgetRepository(db, fixedClock)
        val before = repo.readDay()
        assertEquals(1, before.items.count { it.kind == WidgetKind.HAIR })

        // Reagendar para amanhã retira da lista de hoje
        val occ = db.haircareDao().getOccurrenceById(hairId)!!
        db.haircareDao().updateOccurrence(occ.copy(scheduledDate = fixedDate.plusDays(1).toString()))

        val after = repo.readDay()
        assertEquals(0, after.items.count { it.kind == WidgetKind.HAIR })
    }
}
