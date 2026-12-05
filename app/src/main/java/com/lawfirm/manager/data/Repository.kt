package com.lawfirm.manager.data

import kotlinx.coroutines.flow.Flow

class CaseRepository(private val db: AppDatabase) {
    private val cases = db.caseDao()
    private val sessions = db.sessionDao()
    private val payments = db.paymentDao()
    private val documents = db.documentDao()

    val allCases: Flow<List<CaseEntity>> = cases.observeAll()
    val activeCount: Flow<Int> = cases.observeActiveCount()
    val ledger: Flow<List<LedgerRow>> = payments.observeLedger()

    fun case(id: Long) = cases.observe(id)
    suspend fun getCase(id: Long) = cases.get(id)
    suspend fun saveCase(c: CaseEntity): Long =
        if (c.id == 0L) cases.insert(c) else { cases.update(c); c.id }
    suspend fun deleteCase(c: CaseEntity) = cases.delete(c)
    suspend fun setDeadline(id: Long, date: Long?, label: String?) = cases.setDeadline(id, date, label)

    fun sessions(caseId: Long) = sessions.observeForCase(caseId)
    suspend fun saveSession(s: SessionEntity) = sessions.upsert(s)
    suspend fun deleteSession(s: SessionEntity) = sessions.delete(s)
    fun hearings(from: Long, to: Long) = sessions.observeHearings(from, to)

    fun payments(caseId: Long) = payments.observeForCase(caseId)
    suspend fun addPayment(p: PaymentEntity) = payments.insert(p)
    suspend fun deletePayment(p: PaymentEntity) = payments.delete(p)

    fun documents(caseId: Long) = documents.observeForCase(caseId)
    suspend fun documentsOf(caseId: Long) = documents.listForCase(caseId)
    suspend fun addDocument(d: DocumentEntity) = documents.insert(d)
    suspend fun deleteDocument(d: DocumentEntity) = documents.delete(d)
}
