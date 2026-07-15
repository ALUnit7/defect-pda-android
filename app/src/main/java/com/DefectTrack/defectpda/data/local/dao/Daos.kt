package com.DefectTrack.defectpda.data.local.dao

import androidx.room.*
import com.DefectTrack.defectpda.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions WHERE lineId = :lineId ORDER BY startTime DESC")
    fun getSessionsByLine(lineId: String): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE lineId = :lineId AND status = 'IN_PROGRESS' LIMIT 1")
    suspend fun getActiveSession(lineId: String): SessionEntity?

    @Upsert suspend fun upsert(session: SessionEntity)
    @Update suspend fun update(session: SessionEntity)
}

@Dao
interface CarrierMappingDao {
    @Query("SELECT * FROM carrier_mappings WHERE sessionId = :sessionId")
    fun getMappingsBySession(sessionId: String): Flow<List<CarrierMappingEntity>>

    @Query("SELECT * FROM carrier_mappings WHERE sessionId = :sessionId AND carrierNo = :carrierNo LIMIT 1")
    suspend fun findByCarrierNo(sessionId: String, carrierNo: String): CarrierMappingEntity?

    @Upsert suspend fun upsert(mapping: CarrierMappingEntity)
    @Delete suspend fun delete(mapping: CarrierMappingEntity)
}

@Dao
interface QuantityReportDao {
    @Query("SELECT * FROM quantity_reports WHERE sessionId = :sessionId")
    fun getReportsBySession(sessionId: String): Flow<List<QuantityReportEntity>>

    @Upsert suspend fun upsert(report: QuantityReportEntity)
    @Update suspend fun update(report: QuantityReportEntity)
}

@Dao
interface ExceptionDao {
    @Query("SELECT * FROM exceptions WHERE status = 'PENDING' OR status = 'HANDLING' ORDER BY occurredAt DESC")
    fun getPendingExceptions(): Flow<List<ExceptionEntity>>

    @Query("SELECT * FROM exceptions ORDER BY occurredAt DESC LIMIT 100")
    fun getAllExceptions(): Flow<List<ExceptionEntity>>

    @Upsert suspend fun upsert(exception: ExceptionEntity)
    @Update suspend fun update(exception: ExceptionEntity)
}

@Dao
interface PendingOperationDao {
    @Query("SELECT * FROM pending_operations WHERE status = 'PENDING' ORDER BY createdAt ASC")
    suspend fun getPending(): List<PendingOperationEntity>

    @Query("SELECT * FROM pending_operations WHERE status = 'PENDING' ORDER BY createdAt ASC")
    suspend fun findUnsynced(): List<PendingOperationEntity>

    @Query("UPDATE pending_operations SET status = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Insert suspend fun insert(op: PendingOperationEntity)
    @Update suspend fun update(op: PendingOperationEntity)
    @Delete suspend fun delete(op: PendingOperationEntity)
}
