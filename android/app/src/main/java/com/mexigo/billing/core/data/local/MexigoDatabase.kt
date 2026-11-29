package com.mexigo.billing.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.DatabaseView
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.mexigo.billing.core.data.local.dao.*
import com.mexigo.billing.core.data.local.entity.*
import com.mexigo.billing.core.data.local.entity.Unit

@DatabaseView(
    viewName = "v_party_outstanding",
    value = """
        SELECT 
            firm_id,
            party_id,
            SUM(CASE WHEN doc_type IN (1, 23, 60) AND status = 'issued' THEN total_paise ELSE 0 END) AS billed_paise,
            SUM(paid_paise) AS paid_paise,
            SUM(balance_paise) AS balance_paise
        FROM documents
        WHERE deleted_at IS NULL AND party_id IS NOT NULL
        GROUP BY firm_id, party_id
    """
)
data class PartyOutstandingView(
    val firm_id: Long,
    val party_id: Long,
    val billed_paise: Long,
    val paid_paise: Long,
    val balance_paise: Long,
)

@DatabaseView(
    viewName = "v_item_stock",
    value = """
        SELECT 
            item_id,
            firm_id,
            SUM(CASE WHEN kind IN ('opening', 'purchase', 'sale_return', 'transfer_in', 'manufacture_in', 'adjustment') THEN qty_milli ELSE -qty_milli END) AS stock_milli
        FROM stock_moves
        GROUP BY item_id, firm_id
    """
)
data class ItemStockView(
    val item_id: Long,
    val firm_id: Long,
    val stock_milli: Long,
)

@Database(
    entities = [
        Company::class,
        Firm::class,
        NumberingSeries::class,
        Setting::class,
        PartyGroup::class,
        Party::class,
        ItemCategory::class,
        Unit::class,
        TaxRate::class,
        Item::class,
        ItemUnit::class,
        PartyItemPrice::class,
        Batch::class,
        Serial::class,
        Document::class,
        DocumentLine::class,
        BankAccount::class,
        Payment::class,
        PaymentAllocation::class,
        Cheque::class,
        Account::class,
        JournalEntry::class,
        JournalLine::class,
        ExpenseCategory::class,
        StockMove::class,
        Attachment::class,
        Reminder::class,
        AuditLog::class,
        SyncOpEntity::class,
        HsnCode::class
    ],
    views = [
        PartyOutstandingView::class,
        ItemStockView::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MexigoDatabase : RoomDatabase() {

    abstract fun companyDao(): CompanyDao
    abstract fun firmDao(): FirmDao
    abstract fun numberingSeriesDao(): NumberingSeriesDao
    abstract fun settingDao(): SettingDao
    abstract fun partyGroupDao(): PartyGroupDao
    abstract fun partyDao(): PartyDao
    abstract fun partyItemPriceDao(): PartyItemPriceDao
    abstract fun itemCategoryDao(): ItemCategoryDao
    abstract fun unitDao(): UnitDao
    abstract fun taxRateDao(): TaxRateDao
    abstract fun itemDao(): ItemDao
    abstract fun itemUnitDao(): ItemUnitDao
    abstract fun batchDao(): BatchDao
    abstract fun serialDao(): SerialDao
    abstract fun expenseCategoryDao(): ExpenseCategoryDao
    abstract fun bankAccountDao(): BankAccountDao
    abstract fun hsnDao(): HsnDao
    abstract fun documentDao(): DocumentDao
    abstract fun paymentDao(): PaymentDao
    abstract fun chequeDao(): ChequeDao
    abstract fun stockDao(): StockDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun reminderDao(): ReminderDao
    abstract fun auditDao(): AuditDao
    abstract fun syncDao(): SyncDao

    companion object {
        @Volatile
        private var INSTANCE: MexigoDatabase? = null

        fun getDatabase(context: Context): MexigoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MexigoDatabase::class.java,
                    "mexigo.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
