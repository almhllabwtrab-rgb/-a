package com.lawfirm.manager.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CaseDao {
    @Query("SELECT * FROM cases ORDER BY isClosed ASC, createdAt DESC")
    fun observeAll(): Flow<List<CaseEntity>>

    @Query("SELECT * FROM cases WHERE id = :id")
    fun observe(id: Long): Flow<CaseEntity?>

    @Query("SELECT * FROM cases WHERE id = :id")
    suspend fun get(id: Long): CaseEntity?

    @Query("SELECT COUNT(*) FROM cases WHERE isClosed = 0")
    fun observeActiveCount(): Flow<Int>

    @Insert
    suspend fun insert(c: CaseEntity): Long

    @Update
    suspend fun update(c: CaseEntity)

    @Delete
    suspend fun delete(c: CaseEntity)

    @Query("UPDATE cases SET deadlineDate = :date, deadlineLabel = :label WHERE id = :id")
    suspend fun setDeadline(id: Long, date: Long?, label: String?)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions WHERE caseId = :caseId ORDER BY date DESC, id DESC")
    fun observeForCase(caseId: Long): Flow<List<SessionEntity>>

    @Upsert
    suspend fun upsert(s: SessionEntity)

    @Delete
    suspend fun delete(s: SessionEntity)

    @Query(
        """
        SELECT s.id AS sessionId, s.caseId AS caseId, s.date AS date, s.timeText AS timeText,
               s.happened AS happened, s.requiredNext AS requiredNext,
               c.caseNumber AS caseNumber, c.caseType AS caseType, c.court AS court,
               c.circuit AS circuit, c.clientName AS clientName, c.opponentName AS opponentName,
               (SELECT p.requiredNext FROM sessions p
                 WHERE p.caseId = s.caseId AND p.date < s.date
                 ORDER BY p.date DESC, p.id DESC LIMIT 1) AS prevRequired
        FROM sessions s INNER JOIN cases c ON c.id = s.caseId
        WHERE s.date >= :from AND s.date < :to
        ORDER BY s.date ASC, s.timeText ASC
        """
    )
    fun observeHearings(from: Long, to: Long): Flow<List<HearingRow>>
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE caseId = :caseId ORDER BY date DESC, id DESC")
    fun observeForCase(caseId: Long): Flow<List<PaymentEntity>>

    @Insert
    suspend fun insert(p: PaymentEntity)

    @Delete
    suspend fun delete(p: PaymentEntity)

    @Query(
        """
        SELECT c.id AS caseId, c.caseNumber AS caseNumber, c.clientName AS clientName,
               c.agreedFee AS agreed,
               COALESCE((SELECT SUM(p.amount) FROM payments p WHERE p.caseId = c.id), 0) AS received
        FROM cases c ORDER BY c.createdAt DESC
        """
    )
    fun observeLedger(): Flow<List<LedgerRow>>
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE caseId = :caseId ORDER BY createdAt DESC")
    fun observeForCase(caseId: Long): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE caseId = :caseId")
    suspend fun listForCase(caseId: Long): List<DocumentEntity>

    @Insert
    suspend fun insert(d: DocumentEntity)

    @Delete
    suspend fun delete(d: DocumentEntity)
}
