package com.policysnap.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PolicyDao {
    @Query("SELECT * FROM policy_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PolicyRecord>>

    @Query("SELECT * FROM policy_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PolicyRecord?

    @Query("SELECT * FROM policy_records WHERE UPPER(TRIM(policyNumber)) = UPPER(TRIM(:policyNumber)) LIMIT 1")
    suspend fun findByPolicyNumber(policyNumber: String): PolicyRecord?

    @Query("SELECT * FROM policy_records WHERE syncStatus != 'SYNCED' ORDER BY createdAt ASC")
    suspend fun getUnsynced(): List<PolicyRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: PolicyRecord): Long

    @Update
    suspend fun update(record: PolicyRecord)

    @Delete
    suspend fun delete(record: PolicyRecord)
}
