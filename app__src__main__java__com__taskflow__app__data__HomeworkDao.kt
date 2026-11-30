package com.taskflow.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeworkDao {

    // Flows re-emit automatically whenever the table changes, so the UI stays up to date.
    @Query("SELECT * FROM homework WHERE completed = 0 ORDER BY deadline ASC")
    fun observePending(): Flow<List<Homework>>

    @Query("SELECT * FROM homework WHERE completed = 1 ORDER BY completedAt DESC")
    fun observeCompleted(): Flow<List<Homework>>

    /** One-shot read used by the reminder (it runs without any screen open). */
    @Query("SELECT * FROM homework WHERE completed = 0 ORDER BY deadline ASC")
    suspend fun getPending(): List<Homework>

    @Query("SELECT * FROM homework WHERE id = :id")
    suspend fun getById(id: Long): Homework?

    @Insert
    suspend fun insert(homework: Homework): Long

    @Update
    suspend fun update(homework: Homework)

    @Query("DELETE FROM homework WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE homework SET completed = :completed, completedAt = :completedAt WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, completedAt: Long?)
}
