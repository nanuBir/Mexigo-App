package com.mexigo.billing.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mexigo.billing.core.data.local.entity.BankAccount
import com.mexigo.billing.core.data.local.entity.Batch
import com.mexigo.billing.core.data.local.entity.Company
import com.mexigo.billing.core.data.local.entity.ExpenseCategory
import com.mexigo.billing.core.data.local.entity.Firm
import com.mexigo.billing.core.data.local.entity.HsnCode
import com.mexigo.billing.core.data.local.entity.Item
import com.mexigo.billing.core.data.local.entity.ItemCategory
import com.mexigo.billing.core.data.local.entity.ItemUnit
import com.mexigo.billing.core.data.local.entity.NumberingSeries
import com.mexigo.billing.core.data.local.entity.Party
import com.mexigo.billing.core.data.local.entity.PartyGroup
import com.mexigo.billing.core.data.local.entity.PartyItemPrice
import com.mexigo.billing.core.data.local.entity.Serial
import com.mexigo.billing.core.data.local.entity.Setting
import com.mexigo.billing.core.data.local.entity.TaxRate
import com.mexigo.billing.core.data.local.entity.Unit
import com.mexigo.billing.core.model.DocType
import kotlinx.coroutines.flow.Flow

data class PartyOutstanding(
    val firm_id: Long,
    val party_id: Long,
    val billed_paise: Long,
    val paid_paise: Long,
    val balance_paise: Long,
)

data class ItemStock(
    val item_id: Long,
    val firm_id: Long,
    val stock_milli: Long,
)

@Dao
interface CompanyDao {
    @Insert suspend fun insert(company: Company): Long
    @Update suspend fun update(company: Company)
    @Query("SELECT * FROM companies WHERE deleted_at IS NULL ORDER BY name")
    fun observeAll(): Flow<List<Company>>
    @Query("SELECT * FROM companies WHERE id = :id") suspend fun byId(id: Long): Company?
}

@Dao
interface FirmDao {
    @Insert suspend fun insert(firm: Firm): Long
    @Update suspend fun update(firm: Firm)
    @Query("SELECT * FROM firms WHERE deleted_at IS NULL ORDER BY is_default DESC, name")
    fun observeAll(): Flow<List<Firm>>
    @Query("SELECT * FROM firms WHERE id = :id") suspend fun byId(id: Long): Firm?
    @Query("SELECT * FROM firms WHERE deleted_at IS NULL AND is_default = 1 LIMIT 1")
    suspend fun default(): Firm?
    @Query("UPDATE firms SET is_default = 0 WHERE company_id = :companyId")
    suspend fun clearDefault(companyId: Long)
    @Query("UPDATE firms SET is_default = 1 WHERE id = :id")
    suspend fun markDefault(id: Long)
    @Query("UPDATE firms SET deleted_at = :at, updated_at = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long)
}

@Dao
interface NumberingSeriesDao {
    @Insert suspend fun insert(series: NumberingSeries): Long
    @Update suspend fun update(series: NumberingSeries)
    @Query("SELECT * FROM numbering_series WHERE firm_id = :firmId AND doc_type = :docType AND is_default = 1 LIMIT 1")
    suspend fun default(firmId: Long, docType: DocType): NumberingSeries?
    @Query("SELECT * FROM numbering_series WHERE firm_id = :firmId ORDER BY doc_type")
    fun observeForFirm(firmId: Long): Flow<List<NumberingSeries>>
}

@Dao
interface SettingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(setting: Setting)
    @Query("SELECT value FROM settings WHERE setting_key = :key") suspend fun get(key: String): String?
    @Query("SELECT value FROM settings WHERE setting_key = :key") fun observe(key: String): Flow<String?>
}

@Dao
interface PartyGroupDao {
    @Insert suspend fun insert(group: PartyGroup): Long
    @Query("SELECT * FROM party_groups WHERE firm_id = :firmId ORDER BY name")
    fun observeForFirm(firmId: Long): Flow<List<PartyGroup>>
}

@Dao
interface PartyDao {
    @Insert suspend fun insert(party: Party): Long
    @Update suspend fun update(party: Party)
    @Query("SELECT * FROM parties WHERE id = :id") suspend fun byId(id: Long): Party?
    @Query(
        """
        SELECT * FROM parties
        WHERE firm_id = :firmId AND deleted_at IS NULL
          AND (:query = '' OR name LIKE '%' || :query || '%'
               OR phone LIKE '%' || :query || '%'
               OR gstin LIKE '%' || :query || '%')
        ORDER BY name
        """,
    )
    fun search(firmId: Long, query: String): Flow<List<Party>>
    @Query("UPDATE parties SET deleted_at = :at, updated_at = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long)
    @Query("SELECT * FROM v_party_outstanding WHERE firm_id = :firmId AND party_id = :partyId")
    suspend fun outstanding(firmId: Long, partyId: Long): PartyOutstanding?
}

@Dao
interface PartyItemPriceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(price: PartyItemPrice)
    @Query("SELECT * FROM party_item_prices WHERE party_id = :partyId AND item_id = :itemId")
    suspend fun find(partyId: Long, itemId: Long): PartyItemPrice?
}

@Dao
interface ItemCategoryDao {
    @Insert suspend fun insert(category: ItemCategory): Long
    @Query("SELECT * FROM item_categories WHERE firm_id = :firmId ORDER BY name")
    fun observeForFirm(firmId: Long): Flow<List<ItemCategory>>
}

@Dao
interface UnitDao {
    @Insert suspend fun insert(unit: Unit): Long
    @Query("SELECT * FROM units WHERE firm_id = :firmId ORDER BY name")
    fun observeForFirm(firmId: Long): Flow<List<Unit>>
    @Query("SELECT * FROM units WHERE firm_id = :firmId AND short_name = :shortName LIMIT 1")
    suspend fun byShortName(firmId: Long, shortName: String): Unit?
}

@Dao
interface TaxRateDao {
    @Insert suspend fun insert(rate: TaxRate): Long
    @Query("SELECT * FROM tax_rates WHERE firm_id = :firmId AND is_active = 1 ORDER BY rate_bp")
    fun observeForFirm(firmId: Long): Flow<List<TaxRate>>
}

@Dao
interface ItemDao {
    @Insert suspend fun insert(item: Item): Long
    @Update suspend fun update(item: Item)
    @Query("SELECT * FROM items WHERE id = :id") suspend fun byId(id: Long): Item?
    @Query(
        """
        SELECT * FROM items
        WHERE firm_id = :firmId AND deleted_at IS NULL
          AND (:query = '' OR name LIKE '%' || :query || '%'
               OR code LIKE '%' || :query || '%'
               OR hsn_sac LIKE '%' || :query || '%')
        ORDER BY name
        """,
    )
    fun search(firmId: Long, query: String): Flow<List<Item>>
    @Query("SELECT * FROM v_item_stock WHERE item_id = :itemId") suspend fun stock(itemId: Long): ItemStock?
    @Query(
        """
        SELECT i.* FROM items i
        JOIN v_item_stock s ON s.item_id = i.id
        WHERE i.firm_id = :firmId AND i.deleted_at IS NULL AND i.track_stock = 1
          AND i.min_stock_milli > 0 AND s.stock_milli <= i.min_stock_milli
        ORDER BY i.name
        """,
    )
    fun lowStock(firmId: Long): Flow<List<Item>>
    @Query("UPDATE items SET deleted_at = :at, updated_at = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long)
}

@Dao
interface ItemUnitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(unit: ItemUnit): Long
    @Query("SELECT * FROM item_units WHERE item_id = :itemId")
    suspend fun forItem(itemId: Long): List<ItemUnit>
}

@Dao
interface BatchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(batch: Batch): Long
    @Query("SELECT * FROM batches WHERE item_id = :itemId ORDER BY expiry_date")
    suspend fun forItem(itemId: Long): List<Batch>
}

@Dao
interface SerialDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(serial: Serial): Long
    @Query("SELECT * FROM serials WHERE item_id = :itemId AND status = 'in_stock' ORDER BY serial_no")
    suspend fun available(itemId: Long): List<Serial>
}

@Dao
interface ExpenseCategoryDao {
    @Insert suspend fun insert(category: ExpenseCategory): Long
    @Query("SELECT * FROM expense_categories WHERE firm_id = :firmId AND is_active = 1 ORDER BY name")
    fun observeForFirm(firmId: Long): Flow<List<ExpenseCategory>>
}

@Dao
interface BankAccountDao {
    @Insert suspend fun insert(account: BankAccount): Long
    @Query("SELECT * FROM bank_accounts WHERE firm_id = :firmId AND deleted_at IS NULL ORDER BY is_default DESC, name")
    fun observeForFirm(firmId: Long): Flow<List<BankAccount>>
}

@Dao
interface HsnDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(code: HsnCode)
    @Query("SELECT * FROM hsn_codes WHERE code LIKE :query || '%' OR description LIKE '%' || :query || '%' LIMIT 50")
    suspend fun search(query: String): List<HsnCode>
}
