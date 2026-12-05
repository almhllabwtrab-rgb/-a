package com.lawfirm.manager.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cases")
data class CaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caseNumber: String,
    val caseType: String,
    val court: String,
    val circuit: String,
    val clientName: String,
    val opponentName: String,
    val clientRole: String,
    val agreedFee: Double = 0.0,
    val notes: String = "",
    val isClosed: Boolean = false,
    val deadlineDate: Long? = null,
    val deadlineLabel: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sessions",
    foreignKeys = [ForeignKey(CaseEntity::class, ["id"], ["caseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("caseId"), Index("date")]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caseId: Long,
    val date: Long,
    val timeText: String = "",
    val happened: String = "",
    val requiredNext: String = ""
)

@Entity(
    tableName = "payments",
    foreignKeys = [ForeignKey(CaseEntity::class, ["id"], ["caseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("caseId")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caseId: Long,
    val amount: Double,
    val date: Long,
    val note: String = ""
)

@Entity(
    tableName = "documents",
    foreignKeys = [ForeignKey(CaseEntity::class, ["id"], ["caseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("caseId")]
)
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caseId: Long,
    val category: String,
    val name: String,
    val relPath: String,
    val mime: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** Projection: a hearing joined with its case + what was required from the previous session. */
data class HearingRow(
    val sessionId: Long,
    val caseId: Long,
    val date: Long,
    val timeText: String,
    val happened: String,
    val requiredNext: String,
    val caseNumber: String,
    val caseType: String,
    val court: String,
    val circuit: String,
    val clientName: String,
    val opponentName: String,
    val prevRequired: String?
)

data class LedgerRow(
    val caseId: Long,
    val caseNumber: String,
    val clientName: String,
    val agreed: Double,
    val received: Double
) {
    val remaining: Double get() = agreed - received
}
