package com.mexigo.billing.core.data.local

import androidx.room.TypeConverter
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
import com.mexigo.billing.core.model.toEnumOr

class Converters {

    @TypeConverter fun docTypeToInt(value: DocType): Int = value.code
    @TypeConverter fun intToDocType(value: Int): DocType = DocType.fromCode(value)

    @TypeConverter fun docStatusToString(value: DocStatus): String = value.name.lowercase()
    @TypeConverter fun stringToDocStatus(value: String): DocStatus = value.toEnumOr(DocStatus.DRAFT)

    @TypeConverter fun paymentStatusToString(value: PaymentStatus): String = value.name.lowercase()
    @TypeConverter fun stringToPaymentStatus(value: String): PaymentStatus = value.toEnumOr(PaymentStatus.UNPAID)

    @TypeConverter fun partyTypeToString(value: PartyType): String = value.name.lowercase()
    @TypeConverter fun stringToPartyType(value: String): PartyType = value.toEnumOr(PartyType.CUSTOMER)

    @TypeConverter fun paymentModeToString(value: PaymentMode): String = value.name.lowercase()
    @TypeConverter fun stringToPaymentMode(value: String): PaymentMode = value.toEnumOr(PaymentMode.CASH)

    @TypeConverter fun directionToString(value: PaymentDirection): String = value.name.lowercase()
    @TypeConverter fun stringToDirection(value: String): PaymentDirection = value.toEnumOr(PaymentDirection.IN)

    @TypeConverter fun chequeStatusToString(value: ChequeStatus): String = value.name.lowercase()
    @TypeConverter fun stringToChequeStatus(value: String): ChequeStatus = value.toEnumOr(ChequeStatus.ISSUED)

    @TypeConverter fun accountTypeToString(value: AccountType): String = value.name.lowercase()
    @TypeConverter fun stringToAccountType(value: String): AccountType = value.toEnumOr(AccountType.EXPENSE)

    @TypeConverter fun stockKindToString(value: StockMoveKind): String = value.name.lowercase()
    @TypeConverter fun stringToStockKind(value: String): StockMoveKind = value.toEnumOr(StockMoveKind.ADJUSTMENT)

    @TypeConverter fun reminderKindToString(value: ReminderKind): String = value.name.lowercase()
    @TypeConverter fun stringToReminderKind(value: String): ReminderKind = value.toEnumOr(ReminderKind.PAYMENT)

    @TypeConverter fun reminderStateToString(value: ReminderState): String = value.name.lowercase()
    @TypeConverter fun stringToReminderState(value: String): ReminderState = value.toEnumOr(ReminderState.PENDING)

    @TypeConverter fun syncStateToString(value: SyncState): String = value.name.lowercase()
    @TypeConverter fun stringToSyncState(value: String): SyncState = value.toEnumOr(SyncState.PENDING)

    @TypeConverter fun syncOpToString(value: SyncOp): String = value.name.lowercase()
    @TypeConverter fun stringToSyncOp(value: String): SyncOp = value.toEnumOr(SyncOp.INSERT)

    @TypeConverter fun resetPolicyToString(value: ResetPolicy): String = value.name.lowercase()
    @TypeConverter fun stringToResetPolicy(value: String): ResetPolicy = value.toEnumOr(ResetPolicy.NEVER)

    @TypeConverter fun taxKindToString(value: TaxKind): String = value.name
    @TypeConverter fun stringToTaxKind(value: String): TaxKind = value.toEnumOr(TaxKind.GST)

    @TypeConverter fun attachmentOwnerToString(value: AttachmentOwner): String = value.name.lowercase()
    @TypeConverter fun stringToAttachmentOwner(value: String): AttachmentOwner = value.toEnumOr(AttachmentOwner.DOCUMENT)
}
