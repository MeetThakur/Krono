package com.meet11.krono.data.repository

import com.meet11.krono.data.preferences.PreferencesManager
import com.meet11.krono.data.preferences.StreakSettings
import com.meet11.krono.domain.model.DailyGoal
import com.meet11.krono.domain.model.combinePractice
import com.meet11.krono.domain.model.currentStreak
import com.meet11.krono.domain.model.logByHand
import com.meet11.krono.domain.model.longestStreak
import com.meet11.krono.domain.model.Profile
import com.meet11.krono.domain.repository.StreakRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import com.meet11.krono.core.ui.tickerFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StreakRepositoryImpl @Inject constructor(
    private val preferencesManager: PreferencesManager
) : StreakRepository {

    // java.time formatters are immutable/thread-safe (SimpleDateFormat in a singleton was not).
    private val keyFormat = DateTimeFormatter.ISO_LOCAL_DATE
    private val writeLock = Mutex()

    private fun keyOf(date: LocalDate): String = keyFormat.format(date)

    override fun getDailyGoal(): Flow<DailyGoal> {
        return combine(preferencesManager.streakSettings, tickerFlow()) { settings, _ ->
            val today = LocalDate.now()
            val history = settings.combined()
            val solvedToday = history[today] ?: 0
            val target = settings.dailyGoal.coerceAtLeast(1)
            // Derive the streak from history on every read so a missed day breaks it
            // immediately, instead of showing the value cached at the last solve.
            DailyGoal(
                currentStreak = currentStreak(history, today),
                bestStreak = maxOf(settings.bestStreak, longestStreak(history)),
                targetProblems = target,
                solvedToday = solvedToday,
                isCompleted = solvedToday >= target,
                progressRatio = (solvedToday.toFloat() / target).coerceIn(0f, 1f),
                history = history,
                countedToday = settings.autoHistory.values.sumOf { it[keyOf(today)] ?: 0 }
            )
        }.distinctUntilChanged().flowOn(Dispatchers.Default)
    }

    private fun StreakSettings.combined() = combinePractice(dailyHistory, autoHistory.values)

    override suspend fun recordManualSolve(dateKey: String?) = adjustToday(dateKey, +1)

    override suspend fun undoManualSolve(dateKey: String?) = adjustToday(dateKey, -1)

    private suspend fun adjustToday(dateKey: String?, delta: Int) = writeLock.withLock {
        val key = keyOf(dateKey?.let(LocalDate::parse) ?: LocalDate.now())
        val settings = preferencesManager.streakSettings.first()
        val history = settings.dailyHistory.toMutableMap()
        val manual = history[key] ?: 0
        val next = if (delta > 0) logByHand(manual, settings.autoHistory.values.sumOf { it[key] ?: 0 }) else (manual - 1).coerceAtLeast(0)
        if (next == 0) history.remove(key) else history[key] = next

        // Prune entries older than a year so the JSON blob doesn't grow forever.
        val cutoff = keyOf(LocalDate.now().minusDays(400))
        history.keys.removeAll { it < cutoff }

        val streak = currentStreak(settings.copy(dailyHistory = history).combined(), LocalDate.now())
        val best = if (delta > 0) maxOf(settings.bestStreak, streak) else settings.bestStreak
        preferencesManager.updateStreak(streak, best, history, key)
    }

    override suspend fun setDailyGoalTarget(target: Int) {
        preferencesManager.setDailyGoal(target.coerceIn(1, 999))
    }

    override suspend fun syncStreakWithProfiles(profiles: List<Profile>) = writeLock.withLock {
        val settings = preferencesManager.streakSettings.first()
        val streak = currentStreak(settings.combined(), LocalDate.now())
        preferencesManager.updateStreak(streak, maxOf(settings.bestStreak, streak), settings.dailyHistory, settings.lastActiveDate)
    }
}
