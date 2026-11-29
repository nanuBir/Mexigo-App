package com.mexigo.billing.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mexigo.billing.core.model.AccountType
import com.mexigo.billing.core.model.AttachmentOwner
import com.mexigo.billing.core.model.ChequeStatus
import com.mexigo.billing.core.model.DocStatus
import com.mexigo.billing.core.model.DocType
import com.mexigo.billing.core.model.PartyType
import com.mexigo.billing.core.model.PaymentDirection
import com.mexigo.billing.core.model.PaymentMode
import com.mexigo.billing.core.model.PaymentStatus
import com.mexigo.billing.core.model.ReminderKind
import com.mexigo.billing.core.model.ReminderState
import com.mexigo.billing.core.model.ResetPolicy
import com.mexigo.billing.core.model.StockMoveKind
import com.mexigo.billing.core.model.SyncOp
import com.mexigo.billing.core.model.SyncState
import com.mexigo.billing.core.model.TaxKind

/**
 * Room entities mirror schema.sql 1:1 (snake_case properties, no name mapping).
 * Partial indexes and read-model views live in SchemaExtras; CHECK constraints
 * exist only in schema.sql and are enforced by the write path in BillingRepository.
 * Regenerate with tools/gen_entities.py; do not hand-edit.
 */
@Entity(
    tableName = "companies",
    indices = [
        Index(value = ["uid"], unique = true)
    ]
)
data class Company(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val name: String,
    val owner_name: String?,
    val phone: String?,
    val email: String?,
    val created_at: Long,
    val updated_at: Long,
    val deleted_at: Long?
)

@Entity(
    tableName = "firms",
    foreignKeys = [
        ForeignKey(entity = Company::class, parentColumns = ["id"], childColumns = ["company_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["company_id", "name"], unique = true)
    ]
)
data class Firm(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val company_id: Long,
    val name: String,
    val legal_name: String?,
    val gstin: String?,
    @ColumnInfo(defaultValue = "0") val gstin_verified: Long,
    val pan: String?,
    @ColumnInfo(defaultValue = "''") val state_code: String,
    val address_line1: String?,
    val address_line2: String?,
    val city: String?,
    val pincode: String?,
    val phone: String?,
    val phone_secondary: String?,
    val email: String?,
    val website: String?,
    val bank_name: String?,
    val bank_account_no: String?,
    val bank_ifsc: String?,
    val bank_branch: String?,
    val upi_id: String?,
    val logo_uri: String?,
    val signature_uri: String?,
    @ColumnInfo(defaultValue = "0") val business_type: Long,
    @ColumnInfo(defaultValue = "0") val is_default: Long,
    val created_at: Long,
    val updated_at: Long,
    val deleted_at: Long?
)

@Entity(
    tableName = "numbering_series",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "doc_type", "prefix"], unique = true)
    ]
)
data class NumberingSeries(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val doc_type: DocType,
    @ColumnInfo(defaultValue = "''") val prefix: String,
    @ColumnInfo(defaultValue = "1") val next_number: Long,
    @ColumnInfo(defaultValue = "0") val padding: Long,
    @ColumnInfo(defaultValue = "'never'") val reset_policy: ResetPolicy,
    val last_reset_period: String?,
    @ColumnInfo(defaultValue = "1") val is_default: Long,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "settings"
)
data class Setting(
    @PrimaryKey val setting_key: String,
    val value: String,
    val updated_at: Long
)

@Entity(
    tableName = "party_groups",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "name"], unique = true)
    ]
)
data class PartyGroup(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val name: String,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "parties",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = PartyGroup::class, parentColumns = ["id"], childColumns = ["group_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "phone"], unique = false)
    ]
)
data class Party(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    @ColumnInfo(defaultValue = "'customer'") val party_type: PartyType,
    val name: String,
    val phone: String?,
    val email: String?,
    val gstin: String?,
    @ColumnInfo(defaultValue = "0") val gstin_verified: Long,
    val pan: String?,
    val group_id: Long?,
    val billing_address: String?,
    val shipping_address: String?,
    val state_code: String?,
    @ColumnInfo(defaultValue = "'IN'") val country_code: String,
    @ColumnInfo(defaultValue = "0") val credit_limit_paise: Long,
    @ColumnInfo(defaultValue = "0") val credit_limit_enabled: Long,
    @ColumnInfo(defaultValue = "0") val opening_balance_paise: Long,
    @ColumnInfo(defaultValue = "1") val opening_is_receivable: Long,
    @ColumnInfo(defaultValue = "1") val is_active: Long,
    val notes: String?,
    @ColumnInfo(defaultValue = "'{}'") val meta_json: String,
    val created_at: Long,
    val updated_at: Long,
    val deleted_at: Long?
)

@Entity(
    tableName = "item_categories",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ItemCategory::class, parentColumns = ["id"], childColumns = ["parent_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "name"], unique = true)
    ]
)
data class ItemCategory(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val parent_id: Long?,
    val name: String,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "units",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "short_name"], unique = true)
    ]
)
data class Unit(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val name: String,
    val short_name: String,
    @ColumnInfo(defaultValue = "1") val allow_decimal: Long,
    @ColumnInfo(defaultValue = "0") val is_system: Long,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "tax_rates",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "name"], unique = true)
    ]
)
data class TaxRate(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val name: String,
    val rate_bp: Long,
    @ColumnInfo(defaultValue = "'GST'") val kind: TaxKind,
    @ColumnInfo(defaultValue = "1") val is_active: Long,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "items",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ItemCategory::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Unit::class, parentColumns = ["id"], childColumns = ["base_unit_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = TaxRate::class, parentColumns = ["id"], childColumns = ["tax_rate_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true)
    ]
)
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val name: String,
    val code: String?,
    val description: String?,
    val hsn_sac: String?,
    val category_id: Long?,
    val base_unit_id: Long?,
    val tax_rate_id: Long?,
    @ColumnInfo(defaultValue = "0") val sale_price_paise: Long,
    @ColumnInfo(defaultValue = "0") val purchase_price_paise: Long,
    val wholesale_price_paise: Long?,
    val mrp_paise: Long?,
    @ColumnInfo(defaultValue = "0") val sale_discount_bp: Long,
    @ColumnInfo(defaultValue = "0") val tax_inclusive: Long,
    @ColumnInfo(defaultValue = "1") val track_stock: Long,
    @ColumnInfo(defaultValue = "0") val track_batches: Long,
    @ColumnInfo(defaultValue = "0") val track_serials: Long,
    @ColumnInfo(defaultValue = "0") val opening_stock_milli: Long,
    @ColumnInfo(defaultValue = "0") val opening_rate_paise: Long,
    @ColumnInfo(defaultValue = "0") val min_stock_milli: Long,
    val location: String?,
    @ColumnInfo(defaultValue = "1") val is_active: Long,
    val image_uri: String?,
    @ColumnInfo(defaultValue = "'{}'") val meta_json: String,
    val created_at: Long,
    val updated_at: Long,
    val deleted_at: Long?
)

@Entity(
    tableName = "item_units",
    foreignKeys = [
        ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["item_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Unit::class, parentColumns = ["id"], childColumns = ["unit_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["item_id", "unit_id"], unique = true)
    ]
)
data class ItemUnit(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val item_id: Long,
    val unit_id: Long,
    @ColumnInfo(defaultValue = "1000") val factor_milli: Long,
    @ColumnInfo(defaultValue = "0") val is_base: Long
)

@Entity(
    tableName = "party_item_prices",
    primaryKeys = ["party_id", "item_id"],
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Party::class, parentColumns = ["id"], childColumns = ["party_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["item_id"], onDelete = ForeignKey.CASCADE)
    ]
)
data class PartyItemPrice(
    val firm_id: Long,
    val party_id: Long,
    val item_id: Long,
    @ColumnInfo(defaultValue = "0") val price_paise: Long,
    @ColumnInfo(defaultValue = "0") val discount_bp: Long,
    val updated_at: Long
)

@Entity(
    tableName = "batches",
    foreignKeys = [
        ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["item_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["item_id", "batch_no"], unique = true)
    ]
)
data class Batch(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val item_id: Long,
    val batch_no: String,
    val mfg_date: Long?,
    val expiry_date: Long?,
    val mrp_paise: Long?,
    @ColumnInfo(defaultValue = "0") val opening_qty_milli: Long,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "serials",
    foreignKeys = [
        ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["item_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Batch::class, parentColumns = ["id"], childColumns = ["batch_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["item_id", "serial_no"], unique = true)
    ]
)
data class Serial(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val item_id: Long,
    val batch_id: Long?,
    val serial_no: String,
    @ColumnInfo(defaultValue = "'in_stock'") val status: String,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = NumberingSeries::class, parentColumns = ["id"], childColumns = ["series_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Party::class, parentColumns = ["id"], childColumns = ["party_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["ref_doc_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "doc_type", "doc_number"], unique = true),
        Index(value = ["firm_id", "doc_type", "doc_date"], unique = false),
        Index(value = ["firm_id", "party_id", "doc_date"], unique = false)
    ]
)
data class Document(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val doc_type: DocType,
    val series_id: Long?,
    val doc_number: String,
    val party_id: Long?,
    val doc_date: Long,
    val due_date: Long?,
    @ColumnInfo(defaultValue = "'draft'") val status: DocStatus,
    @ColumnInfo(defaultValue = "'unpaid'") val payment_status: PaymentStatus,
    @ColumnInfo(defaultValue = "0") val subtotal_paise: Long,
    @ColumnInfo(defaultValue = "0") val discount_paise: Long,
    @ColumnInfo(defaultValue = "0") val taxable_paise: Long,
    @ColumnInfo(defaultValue = "0") val tax_paise: Long,
    @ColumnInfo(defaultValue = "0") val cess_paise: Long,
    @ColumnInfo(defaultValue = "0") val tds_paise: Long,
    @ColumnInfo(defaultValue = "0") val tcs_paise: Long,
    @ColumnInfo(defaultValue = "0") val round_off_paise: Long,
    @ColumnInfo(defaultValue = "0") val total_paise: Long,
    @ColumnInfo(defaultValue = "0") val paid_paise: Long,
    @ColumnInfo(defaultValue = "0") val balance_paise: Long,
    @ColumnInfo(defaultValue = "0") val tax_inclusive: Long,
    @ColumnInfo(defaultValue = "0") val reverse_charge: Long,
    val place_of_supply: String?,
    @ColumnInfo(defaultValue = "'INR'") val currency: String,
    @ColumnInfo(defaultValue = "1000000") val exchange_rate_micro: Long,
    val ref_doc_id: Long?,
    val ref_number: String?,
    val notes: String?,
    val terms: String?,
    @ColumnInfo(defaultValue = "'{}'") val meta_json: String,
    val created_by: Long?,
    val created_at: Long,
    val updated_at: Long,
    val deleted_at: Long?
)

@Entity(
    tableName = "document_lines",
    foreignKeys = [
        ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["doc_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["item_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = ItemCategory::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Unit::class, parentColumns = ["id"], childColumns = ["unit_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Batch::class, parentColumns = ["id"], childColumns = ["batch_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["doc_id", "line_no"], unique = true),
        Index(value = ["item_id"], unique = false)
    ]
)
data class DocumentLine(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val doc_id: Long,
    val line_no: Long,
    val item_id: Long?,
    @ColumnInfo(defaultValue = "''") val item_name: String,
    val description: String?,
    val hsn_sac: String?,
    val category_id: Long?,
    val unit_id: Long?,
    @ColumnInfo(defaultValue = "0") val qty_milli: Long,
    @ColumnInfo(defaultValue = "0") val free_qty_milli: Long,
    @ColumnInfo(defaultValue = "0") val rate_paise: Long,
    @ColumnInfo(defaultValue = "0") val gross_paise: Long,
    val discount_bp: Long?,
    @ColumnInfo(defaultValue = "0") val discount_paise: Long,
    @ColumnInfo(defaultValue = "0") val taxable_paise: Long,
    @ColumnInfo(defaultValue = "0") val tax_rate_bp: Long,
    @ColumnInfo(defaultValue = "0") val cgst_paise: Long,
    @ColumnInfo(defaultValue = "0") val sgst_paise: Long,
    @ColumnInfo(defaultValue = "0") val igst_paise: Long,
    @ColumnInfo(defaultValue = "0") val cess_paise: Long,
    @ColumnInfo(defaultValue = "0") val tax_paise: Long,
    @ColumnInfo(defaultValue = "0") val total_paise: Long,
    @ColumnInfo(defaultValue = "1") val itc_applicable: Long,
    val batch_id: Long?,
    val serial_json: String?,
    @ColumnInfo(defaultValue = "'{}'") val meta_json: String,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "bank_accounts",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true)
    ]
)
data class BankAccount(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val name: String,
    val account_no: String?,
    val ifsc: String?,
    val branch: String?,
    @ColumnInfo(defaultValue = "0") val opening_balance_paise: Long,
    @ColumnInfo(defaultValue = "0") val is_default: Long,
    val created_at: Long,
    val updated_at: Long,
    val deleted_at: Long?
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["doc_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Party::class, parentColumns = ["id"], childColumns = ["party_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = BankAccount::class, parentColumns = ["id"], childColumns = ["bank_account_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["doc_id"], unique = true),
        Index(value = ["firm_id", "party_id"], unique = false)
    ]
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val doc_id: Long,
    val party_id: Long?,
    val direction: PaymentDirection,
    val mode: PaymentMode,
    val amount_paise: Long,
    val bank_account_id: Long?,
    val reference: String?,
    val gateway_txn_id: String?,
    @ColumnInfo(defaultValue = "'{}'") val meta_json: String,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "payment_allocations",
    foreignKeys = [
        ForeignKey(entity = Payment::class, parentColumns = ["id"], childColumns = ["payment_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["invoice_doc_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["payment_id", "invoice_doc_id"], unique = true),
        Index(value = ["invoice_doc_id"], unique = false)
    ]
)
data class PaymentAllocation(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val payment_id: Long,
    val invoice_doc_id: Long,
    val amount_paise: Long
)

@Entity(
    tableName = "cheques",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Payment::class, parentColumns = ["id"], childColumns = ["payment_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["cleared_doc_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "status", "cheque_date"], unique = false)
    ]
)
data class Cheque(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val payment_id: Long?,
    val direction: PaymentDirection,
    val cheque_no: String,
    val cheque_date: Long,
    val bank_name: String?,
    val amount_paise: Long,
    @ColumnInfo(defaultValue = "'issued'") val status: ChequeStatus,
    val cleared_doc_id: Long?,
    val note: String?,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "accounts",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["parent_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "name"], unique = true)
    ]
)
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val parent_id: Long?,
    val code: String?,
    val name: String,
    val type: AccountType,
    @ColumnInfo(defaultValue = "0") val is_system: Long,
    @ColumnInfo(defaultValue = "1") val is_active: Long,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["doc_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true)
    ]
)
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val doc_id: Long?,
    val entry_date: Long,
    val narration: String?,
    val created_at: Long,
    val updated_at: Long,
    val deleted_at: Long?
)

@Entity(
    tableName = "journal_lines",
    foreignKeys = [
        ForeignKey(entity = JournalEntry::class, parentColumns = ["id"], childColumns = ["entry_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["account_id"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["entry_id", "line_no"], unique = true),
        Index(value = ["account_id"], unique = false)
    ]
)
data class JournalLine(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val entry_id: Long,
    val account_id: Long,
    val line_no: Long,
    @ColumnInfo(defaultValue = "0") val debit_paise: Long,
    @ColumnInfo(defaultValue = "0") val credit_paise: Long,
    val narration: String?
)

@Entity(
    tableName = "expense_categories",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["firm_id", "name"], unique = true)
    ]
)
data class ExpenseCategory(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val name: String,
    @ColumnInfo(defaultValue = "1") val is_active: Long,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "stock_moves",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["item_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Batch::class, parentColumns = ["id"], childColumns = ["batch_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Serial::class, parentColumns = ["id"], childColumns = ["serial_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["doc_id"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = DocumentLine::class, parentColumns = ["id"], childColumns = ["doc_line_id"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["item_id", "moved_at"], unique = false)
    ]
)
data class StockMove(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val item_id: Long,
    val batch_id: Long?,
    val serial_id: Long?,
    val doc_id: Long?,
    val doc_line_id: Long?,
    val kind: StockMoveKind,
    val qty_milli: Long,
    @ColumnInfo(defaultValue = "0") val rate_paise: Long,
    val moved_at: Long,
    val created_at: Long
)

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["owner_type", "owner_id"], unique = false)
    ]
)
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val owner_type: AttachmentOwner,
    val owner_id: Long,
    val uri: String,
    val mime: String?,
    val kind: String?,
    val created_at: Long
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Document::class, parentColumns = ["id"], childColumns = ["doc_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["state", "due_at"], unique = false)
    ]
)
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val doc_id: Long?,
    @ColumnInfo(defaultValue = "'payment'") val kind: ReminderKind,
    val due_at: Long,
    @ColumnInfo(defaultValue = "'pending'") val state: ReminderState,
    val sent_at: Long?,
    val note: String?,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "audit_log",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["entity", "entity_id"], unique = false)
    ]
)
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val firm_id: Long,
    val entity: String,
    val entity_id: Long,
    val action: String,
    val diff_json: String?,
    val at: Long
)

@Entity(
    tableName = "sync_ops",
    foreignKeys = [
        ForeignKey(entity = Firm::class, parentColumns = ["id"], childColumns = ["firm_id"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index(value = ["uid"], unique = true),
        Index(value = ["state", "created_at"], unique = false)
    ]
)
data class SyncOpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val uid: String,
    val firm_id: Long,
    val entity: String,
    val entity_uid: String,
    val op: SyncOp,
    val payload_json: String,
    @ColumnInfo(defaultValue = "'pending'") val state: SyncState,
    @ColumnInfo(defaultValue = "0") val attempts: Long,
    val last_error: String?,
    val created_at: Long,
    val updated_at: Long
)

@Entity(
    tableName = "hsn_codes"
)
data class HsnCode(
    @PrimaryKey val code: String,
    val description: String,
    @ColumnInfo(defaultValue = "0") val default_rate_bp: Long
)
