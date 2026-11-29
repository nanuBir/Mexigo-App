package com.mexigo.billing.core.model

/**
 * Stable voucher codes. Codes come from the reference application analysis and
 * must never be renumbered; they are persisted in `documents.doc_type`.
 */
enum class DocType(
    val code: Int,
    val label: String,
    val stockSign: Int,
    val isPayment: Boolean,
    val requiresParty: Boolean,
) {
    NONE(-1, "None", 0, false, false),
    SALE(1, "Sale", -1, false, true),
    PURCHASE(2, "Purchase", 1, false, true),
    PAYMENT_IN(3, "Payment In", 0, true, true),
    PAYMENT_OUT(4, "Payment Out", 0, true, true),
    EXPENSE(7, "Expense", 0, false, false),
    CREDIT_NOTE(21, "Credit Note", 1, false, true),
    DEBIT_NOTE(23, "Debit Note", -1, false, true),
    SALE_ORDER(24, "Sale Order", 0, false, true),
    ESTIMATE(27, "Estimate", 0, false, true),
    PURCHASE_ORDER(28, "Purchase Order", 0, false, true),
    OTHER_INCOME(29, "Other Income", 0, false, false),
    DELIVERY_CHALLAN(30, "Delivery Challan", 0, false, true),
    P2P_RECEIVABLE(50, "Party to Party Transfer (Receivable)", 0, true, true),
    P2P_PAID(51, "Party to Party Transfer (Paid)", 0, true, true),
    SALE_FIXED_ASSET(60, "Sale of Fixed Asset", -1, false, true),
    PURCHASE_FIXED_ASSET(61, "Purchase of Fixed Asset", 1, false, true),
    CANCELLED_SALE(65, "Cancelled Sale", 0, false, true),
    LOYALTY_ADD(67, "Loyalty Points Added", 0, false, false),
    LOYALTY_REDEEM(68, "Loyalty Points Redeemed", 0, false, false),
    JOB_WORK_CHALLAN(70, "Job Work Challan", 0, false, true),
    PURCHASE_JOB_WORK(71, "Purchase Job Work", 1, false, true),
    JOURNAL_RECEIVED(81, "Journal Entry (Received)", 0, false, false),
    JOURNAL_PAID(82, "Journal Entry (Paid)", 0, false, false),
    PROFORMA(83, "Proforma Invoice", 0, false, true),
    LOYALTY_OPENING(90, "Loyalty Opening Balance", 0, false, false);

    val affectsStock: Boolean get() = stockSign != 0

    companion object {
        private val byCode: Map<Int, DocType> = values().associateBy { it.code }

        fun fromCode(code: Int): DocType = byCode[code] ?: NONE
    }
}

enum class DocStatus { DRAFT, ISSUED, CANCELLED, CLOSED }

enum class PaymentStatus { UNPAID, PARTIAL, PAID, OVERPAID }

enum class PartyType { CUSTOMER, SUPPLIER, BOTH }

enum class PaymentMode { CASH, BANK, UPI, CARD, CHEQUE, CREDIT, OTHER }

enum class PaymentDirection { IN, OUT }

enum class ChequeStatus { ISSUED, DEPOSITED, CLEARED, BOUNCED, CANCELLED }

enum class AccountType { ASSET, LIABILITY, EQUITY, INCOME, EXPENSE }

enum class StockMoveKind {
    OPENING, SALE, PURCHASE, SALE_RETURN, PURCHASE_RETURN, ADJUSTMENT,
    MANUFACTURE_IN, MANUFACTURE_OUT, TRANSFER_IN, TRANSFER_OUT, DAMAGE,
}

enum class ReminderKind { PAYMENT, SERVICE, CUSTOM }

enum class ReminderState { PENDING, SENT, DISMISSED }

enum class SyncState { PENDING, INFLIGHT, DONE, FAILED }

enum class SyncOp { INSERT, UPDATE, DELETE }

enum class ResetPolicy { NEVER, YEARLY, MONTHLY }

enum class TaxKind { GST, CESS }

enum class AttachmentOwner { DOCUMENT, PARTY, ITEM, FIRM }

internal fun String.toSqlEnum(): String = lowercase()

internal inline fun <reified E : Enum<E>> String.toEnumOr(default: E): E =
    enumValues<E>().firstOrNull { it.name.equals(this, ignoreCase = true) } ?: default
