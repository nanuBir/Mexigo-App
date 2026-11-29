package com.mexigo.billing.core.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.mexigo.billing.core.data.local.entity.Attachment
import com.mexigo.billing.core.data.local.entity.AuditLog
import com.mexigo.billing.core.data.local.entity.Cheque
import com.mexigo.billing.core.data.local.entity.Document
import com.mexigo.billing.core.data.local.entity.DocumentLine
import com.mexigo.billing.core.data.local.entity.Payment
import com.mexigo.billing.core.data.local.entity.PaymentAllocation
import com.mexigo.billing.core.data.local.entity.Reminder
import com.mexigo.billing.core.data.local.entity.StockMove
import com.mexigo.billing.core.data.local.entity.SyncOpEntity
import com.mexigo.billing.core.model.DocStatus
import com.mexigo.billing.core.model.DocType
import com.mexigo.billing.core.model.PaymentStatus
import kotlinx.coroutines.flow.Flow

data class DocumentWithLines(
    @Embedded val document: Document,
    @Relation(parentColumn = "id", entityColumn = "doc_id")
    val lines: List<DocumentLine>,
)

data class DayBookRow(
    val id: Long,
    val doc_type: DocType,
    val doc_number: String,
    val doc_date: Long,
    val party_name: String?,
    val total_paise: Long,
    val paid_paise: Long,
    val balance_paise: Long,
    val status: DocStatus,
    val payment_status: PaymentStatus,
)

@Dao
interface DocumentDao {
    @Insert suspend fun insert(document: Document): Long
    @Insert suspend fun insertLines(lines: List<DocumentLine>)
    @Query("SELECT * FROM documents WHERE id = :id") suspend fun byId(id: Long): Document?

    @Transaction
    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun byIdWithLines(id: Long): DocumentWithLines?

    @Query(
        """
        SELECT * FROM documents
        WHERE firm_id = :firmId AND doc_type = :docType AND deleted_at IS NULL
        ORDER BY doc_date DESC, id DESC
        """,
    )
    fun observeByType(firmId: Long, docType: DocType): Flow<List<Document>>

    @Query(
        """
        SELECT d.id, d.doc_type, d.doc_number, d.doc_date, p.name AS party_name,
               d.total_paise, d.paid_paise, d.balance_paise, d.status, d.payment_status
        FROM documents d
        LEFT JOIN parties p ON p.id = d.party_id
        WHERE d.firm_id = :firmId AND d.deleted_at IS NULL
          AND d.doc_date BETWEEN :from AND :to
        ORDER BY d.doc_date DESC, d.id DESC
        """,
    )
    fun dayBook(firmId: Long, from: Long, to: Long): Flow<List<DayBookRow>>

    @Query(
        """
        SELECT COALESCE(SUM(balance_paise), 0) FROM documents
        WHERE firm_id = :firmId AND party_id = :partyId
          AND status = 'issued' AND deleted_at IS NULL
          AND doc_type IN (1, 2, 21, 23, 60, 61)
        """,
    )
    suspend fun outstandingForParty(firmId: Long, partyId: Long): Long

    @Query("UPDATE documents SET status = :status, updated_at = :at WHERE id = :id")
    suspend fun setStatus(id: Long, status: DocStatus, at: Long)

    @Query(
        """
        UPDATE documents SET
          paid_paise = COALESCE((SELECT SUM(a.amount_paise) FROM payment_allocations a
                                 WHERE a.invoice_doc_id = documents.id), 0),
          balance_paise = total_paise - COALESCE((SELECT SUM(a.amount_paise) FROM payment_allocations a
                                                  WHERE a.invoice_doc_id = documents.id), 0),
          payment_status = CASE
            WHEN COALESCE((SELECT SUM(a.amount_paise) FROM payment_allocations a
                           WHERE a.invoice_doc_id = documents.id), 0) = 0 THEN 'unpaid'
            WHEN COALESCE((SELECT SUM(a.amount_paise) FROM payment_allocations a
                           WHERE a.invoice_doc_id = documents.id), 0) < total_paise THEN 'partial'
            WHEN COALESCE((SELECT SUM(a.amount_paise) FROM payment_allocations a
                           WHERE a.invoice_doc_id = documents.id), 0) = total_paise THEN 'paid'
            ELSE 'overpaid'
          END,
          updated_at = :at
        WHERE id = :docId
        """,
    )
    suspend fun recomputePayment(docId: Long, at: Long)

    @Query(
        """
        SELECT d.* FROM documents d
        JOIN parties p ON p.id = d.party_id
        WHERE d.firm_id = :firmId AND d.deleted_at IS NULL
          AND (d.doc_number LIKE '%' || :query || '%' OR p.name LIKE '%' || :query || '%')
        ORDER BY d.doc_date DESC, d.id DESC
        LIMIT :limit
        """,
    )
    suspend fun search(firmId: Long, query: String, limit: Int = 50): List<Document>
}

@Dao
interface PaymentDao {
    @Insert suspend fun insert(payment: Payment): Long
    @Insert suspend fun insertAllocations(allocations: List<PaymentAllocation>)
    @Query("SELECT * FROM payments WHERE doc_id = :docId") suspend fun byDocument(docId: Long): Payment?
    @Query("SELECT * FROM payment_allocations WHERE payment_id = :paymentId")
    suspend fun allocations(paymentId: Long): List<PaymentAllocation>
    @Query("DELETE FROM payment_allocations WHERE payment_id = :paymentId")
    suspend fun clearAllocations(paymentId: Long)
    @Query("SELECT COALESCE(SUM(amount_paise), 0) FROM payment_allocations WHERE invoice_doc_id = :docId")
    suspend fun allocatedTo(docId: Long): Long
    @Query("SELECT * FROM payments WHERE firm_id = :firmId ORDER BY created_at DESC LIMIT :limit")
    fun recent(firmId: Long, limit: Int = 50): Flow<List<Payment>>
}

@Dao
interface ChequeDao {
    @Insert suspend fun insert(cheque: Cheque): Long
    @Query("SELECT * FROM cheques WHERE firm_id = :firmId AND status = :status ORDER BY cheque_date")
    fun byStatus(firmId: Long, status: String): Flow<List<Cheque>>
    @Query("UPDATE cheques SET status = :status, updated_at = :at WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, at: Long)
}

@Dao
interface StockDao {
    @Insert suspend fun insert(move: StockMove): Long
    @Insert suspend fun insertAll(moves: List<StockMove>)
    @Query("SELECT * FROM stock_moves WHERE doc_id = :docId") suspend fun forDocument(docId: Long): List<StockMove>
    @Query("SELECT * FROM stock_moves WHERE item_id = :itemId ORDER BY moved_at DESC, id DESC LIMIT :limit")
    suspend fun history(itemId: Long, limit: Int = 100): List<StockMove>
}

@Dao
interface AttachmentDao {
    @Insert suspend fun insert(attachment: Attachment): Long
    @Query("SELECT * FROM attachments WHERE owner_type = :ownerType AND owner_id = :ownerId")
    suspend fun forOwner(ownerType: String, ownerId: Long): List<Attachment>
}

@Dao
interface ReminderDao {
    @Insert suspend fun insert(reminder: Reminder): Long
    @Query("SELECT * FROM reminders WHERE state = 'pending' AND due_at <= :now ORDER BY due_at")
    suspend fun due(now: Long): List<Reminder>
    @Query("UPDATE reminders SET state = 'sent', sent_at = :at, updated_at = :at WHERE id = :id")
    suspend fun markSent(id: Long, at: Long)
}

@Dao
interface AuditDao {
    @Insert suspend fun insert(entry: AuditLog): Long
    @Query("SELECT * FROM audit_log WHERE entity = :entity AND entity_id = :entityId ORDER BY at DESC")
    suspend fun forEntity(entity: String, entityId: Long): List<AuditLog>
}

@Dao
interface SyncDao {
    @Insert suspend fun insert(op: SyncOpEntity): Long
    @Query("SELECT * FROM sync_ops WHERE state = 'pending' ORDER BY created_at LIMIT :limit")
    suspend fun pending(limit: Int = 100): List<SyncOpEntity>
    @Query("UPDATE sync_ops SET state = :state, attempts = attempts + 1, last_error = :error, updated_at = :at WHERE id = :id")
    suspend fun mark(id: Long, state: String, error: String?, at: Long)
}
