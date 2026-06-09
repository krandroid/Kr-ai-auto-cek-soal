package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GradingDao {
    @Query("SELECT * FROM grading_records ORDER BY id DESC")
    fun getAllRecords(): Flow<List<GradingRecord>>

    @Query("SELECT * FROM grading_records WHERE studentName LIKE :searchQuery OR subjectName LIKE :searchQuery ORDER BY id DESC")
    fun searchRecords(searchQuery: String): Flow<List<GradingRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: GradingRecord): Long

    @Delete
    suspend fun deleteRecord(record: GradingRecord)

    @Query("DELETE FROM grading_records")
    suspend fun clearAll()
}
