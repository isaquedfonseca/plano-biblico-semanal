package com.leiturabiblica.jw.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDao {

    @Query("SELECT * FROM reading_plans ORDER BY createdAt ASC")
    fun observeAllPlans(): Flow<List<ReadingPlanEntity>>

    @Query("SELECT * FROM reading_plans ORDER BY createdAt ASC")
    suspend fun getAllPlansOnce(): List<ReadingPlanEntity>

    @Query("SELECT * FROM reading_plans WHERE id = :planId")
    suspend fun getPlanById(planId: Long): ReadingPlanEntity?

    @Query("SELECT * FROM reading_days WHERE planId = :planId ORDER BY scheduledDateEpochDay ASC, id ASC")
    fun observeDaysForPlan(planId: Long): Flow<List<ReadingDayEntity>>

    @Query("SELECT * FROM reading_days WHERE planId = :planId ORDER BY scheduledDateEpochDay ASC, id ASC")
    suspend fun getDaysForPlanOnce(planId: Long): List<ReadingDayEntity>

    @Query("SELECT DISTINCT weekStartEpochDay FROM reading_days WHERE planId = :planId AND weekStartEpochDay IS NOT NULL")
    suspend fun getExistingWeekStartEpochDays(planId: Long): List<Long>

    @Query("SELECT * FROM reading_days WHERE isCompleted = 1")
    fun observeAllCompletedDays(): Flow<List<ReadingDayEntity>>

    @Query("SELECT * FROM reading_days WHERE TRIM(note) != '' ORDER BY scheduledDateEpochDay DESC")
    fun observeAllNotesDays(): Flow<List<ReadingDayEntity>>

    @Query("SELECT * FROM reading_days WHERE planId = :planId AND scheduledDateEpochDay = :epochDay ORDER BY id ASC")
    suspend fun getDaysForPlanOnDate(planId: Long, epochDay: Long): List<ReadingDayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: ReadingPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<ReadingDayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFetchedWeeks(weeks: List<FetchedWorkbookWeekEntity>)

    @Query("SELECT * FROM fetched_workbook_weeks ORDER BY weekStartEpochDay ASC")
    suspend fun getAllFetchedWeeksOnce(): List<FetchedWorkbookWeekEntity>

    @Query("UPDATE reading_plans SET name = :name WHERE id = :planId")
    suspend fun renamePlan(planId: Long, name: String)

    @Query("UPDATE reading_plans SET startDateEpochDay = :startDateEpochDay, endDateEpochDay = :endDateEpochDay WHERE id = :planId")
    suspend fun updatePlanDateRange(planId: Long, startDateEpochDay: Long, endDateEpochDay: Long)

    @Query("UPDATE reading_plans SET endDateEpochDay = :endDateEpochDay WHERE id = :planId")
    suspend fun updatePlanEndDate(planId: Long, endDateEpochDay: Long)

    @Query("UPDATE reading_plans SET cycleStartDayOfWeek = :cycleStartDayOfWeek, targetNextWeek = :targetNextWeek WHERE id = :planId")
    suspend fun updatePlanCycleConfig(planId: Long, cycleStartDayOfWeek: Int, targetNextWeek: Boolean)

    @Query("DELETE FROM reading_plans WHERE id = :planId")
    suspend fun deletePlan(planId: Long)

    @Query("UPDATE reading_days SET isCompleted = :completed, completedDateEpochDay = :completedDateEpochDay WHERE id = :dayId")
    suspend fun updateCompletion(dayId: Long, completed: Boolean, completedDateEpochDay: Long?)

    @Query("UPDATE reading_days SET note = :note, noteUpdatedAt = :updatedAt WHERE id = :dayId")
    suspend fun updateNote(dayId: Long, note: String, updatedAt: Long?)

    @Query("DELETE FROM reading_days WHERE planId = :planId AND isCompleted = 0")
    suspend fun deleteUncompletedDaysForPlan(planId: Long)

    @Transaction
    suspend fun replaceUncompletedDays(
        planId: Long,
        newDays: List<ReadingDayEntity>,
        newEndDateEpochDay: Long
    ) {
        deleteUncompletedDaysForPlan(planId)
        if (newDays.isNotEmpty()) {
            insertDays(newDays)
        }
        updatePlanEndDate(planId, newEndDateEpochDay)
    }

    @Transaction
    suspend fun replaceUncompletedDaysWithCycle(
        planId: Long,
        cycleStartDayOfWeek: Int,
        targetNextWeek: Boolean,
        newDays: List<ReadingDayEntity>,
        newStartDateEpochDay: Long,
        newEndDateEpochDay: Long
    ) {
        deleteUncompletedDaysForPlan(planId)
        if (newDays.isNotEmpty()) {
            insertDays(newDays)
        }
        updatePlanCycleConfig(planId, cycleStartDayOfWeek, targetNextWeek)
        updatePlanDateRange(planId, newStartDateEpochDay, newEndDateEpochDay)
    }
}
