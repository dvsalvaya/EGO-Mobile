package com.ego.mobile.data.local.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.File

class HistoryGoalPreferencesTest {
    @Test
    fun factoryReturnsSameDataStoreForRepeatedCalls() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertSame(
            DataStoreHistoryGoalPreferences.create(context),
            DataStoreHistoryGoalPreferences.create(context),
        )
    }

    @Test
    fun defaultsTo80_writes_emitsAndReadsAfterReopening() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.preferencesDataStoreFile("history_goal_test_${System.nanoTime()}")
        val firstJob = SupervisorJob()
        val firstScope = CoroutineScope(firstJob + Dispatchers.IO)
        val firstPreferences = DataStoreHistoryGoalPreferences(
            PreferenceDataStoreFactory.create(scope = firstScope) { file },
        )

        try {
            assertEquals(80, firstPreferences.goalPercentage.first())

            firstPreferences.setGoalPercentage(70)
            assertEquals(70, firstPreferences.goalPercentage.first())
        } finally {
            firstJob.cancelAndJoin()
        }

        val secondJob = SupervisorJob()
        val secondScope = CoroutineScope(secondJob + Dispatchers.IO)
        try {
            val reopenedPreferences = DataStoreHistoryGoalPreferences(
                PreferenceDataStoreFactory.create(scope = secondScope) { file },
            )
            assertEquals(70, reopenedPreferences.goalPercentage.first())
        } finally {
            secondJob.cancelAndJoin()
            File(file.path).delete()
        }
    }
}
