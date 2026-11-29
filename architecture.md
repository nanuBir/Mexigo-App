# Mexigo — Architecture & Product Blueprint

**Status:** Draft v1 (from reverse-engineering evidence)
**Date:** 2026-11-29
**Reference target:** Vyapar `in.android.vyapar` 32.3.1 (versionCode 735)
**Goal:** Build **Mexigo**, a professional offline-first GST billing & invoicing Android app with a green identity (`#00C853`), light/dark logos, and PDF/thermal invoice output.

> This document records what the reference app actually does (static evidence) and translates it into a clean, legally safe architecture for Mexigo. It is not a copy plan: no proprietary assets, HTML templates, copy, or code are reused.

---

## 1. Executive summary

The reference app is a mature, offline-first Indian billing suite. Its architecture is:

| Layer | What it is |
|---|---|
| UI shell | ~288 activities in `in.android.vyapar.*` (XML views, fragments, some Compose) |
| Core domain | ~26,000 R8-obfuscated Java classes in `defpackage.*` — billing, stock, ledger, GST, reports, printing |
| Shared module | `vyapar.shared.*` Kotlin + Compose Multiplatform resources |
| Add-on module | Flutter `adkrity_app` (business/CRM/catalogue flows), Dart AOT `libapp.so` |
| Persistence | SQLite: one **master DB** (`kb_companies`) + **one DB per company**, schema version **110**, FTS4 search, WorkManager for background jobs |
| Documents | PDFBox-Android + bundled HTML invoice themes; ESC/POS thermal printing |
| Integrations | Google Drive backup, GST/e-invoice/e-way bill, payment gateway/UPI/EDC, WhatsApp share, SMS/reminders |

**Recommended Mexigo stack:** native Android (Kotlin + Jetpack Compose), offline-first Room/SQLite, Hilt, WorkManager, DataStore, PdfBox-Android for PDF, ESC/POS for thermal, optional cloud sync service. A unified `documents` + `document_lines` model replaces the reference app's single wide `kb_transactions` table, which is easier to extend and test.

**MVP scope:** company/firm setup, parties, items (GST/HSN/units/stock), sale invoice, purchase, payments, credit/debit notes, ledger, stock, core reports, GSTR-1 summary/export, numbering series, PDF + thermal printing, backup/restore.

---

## 2. Reference app anatomy (evidence)

### 2.1 Identity

| Fact | Value |
|---|---|
| Package | `in.android.vyapar` |
| Version | 32.3.1 (code 735) |
| SDK | min 32, target 36 |
| Classes | 38,505 declared; 26,143 in `defpackage` (obfuscated), 534 in `in.android.vyapar` |
| Components | 288 activities, 24 receivers, 20 services, 7 providers, 6 activity-aliases |
| Permissions | 42 |
| DEX | 7 files (`classes.dex` … `classes7.dex`) |
| Native | arm64 split: `libapp.so` (Dart AOT), `libflutter.so`, `libsigner.so`, ML Kit barcode, image/surface JNI |
| Density split | `xxhdpi` only, 158 entries |

### 2.2 Modules

1. **Java/Kotlin UI shell** — activities for sale, purchase, party, item, reports, settings, printing, backup.
2. **Obfuscated core (`defpackage`)** — the real domain layer: `BizLogic.*`, `GsonModels.*`, `manufacturing.models.*`, `reports.gstr.presentation.*`, `thermalprint.ui.*`.
3. **`vyapar.shared`** — Kotlin shared data models and Compose Multiplatform resources (`assets/composeResources/vyapar.shared.generated.resources/...`), including print/PDF menu icons.
4. **Flutter `adkrity_app`** — package URIs under `main-module/`, `components/`, `constants/`, `external-utils/`; analytics/crashlytics/mixpanel wrappers are dummy implementations. This is the growth/CRM/catalogue surface, **not** core billing.
5. **Native** — Dart AOT (Flutter), PDFBox-Android, ESC/POS, ML Kit barcode, signer.

### 2.3 Storage topology

```
master DB  ──  kb_companies(company_id, company_db_name, company_name, ...)
                    │
                    └── company DB #1  ── kb_firms, kb_transactions, kb_items, kb_names, ...
                    └── company DB #2
                    └── ...

dump DB "vyapar_db_dump"  ── SqliteDumpDbHelper (DB_version=110), upload/restore
```

- `company_db_name varchar(20)` selects the per-company database.
- `kb_firms` scopes data inside a company (multi-firm / multi-GSTIN).
- Every business row carries sync/audit columns: `user_id`, `device_id`, `device_info`, `version_number`, `update_type`, `change_logs`, `view_changelog`, `audit_trail_id`, `audit_trail_group`.
- Migrations rebuild tables via `_old` copies (`kb_transactions_old`, `kb_items_old`, `kb_names_old`, `kb_lineitems_old`, `kb_bank_adjustments_old`, `kb_cheque_status_old`).
- FTS4 virtual table (`kb_fts_vtable` + `_segments`, `_segdir`, `_content`) powers item search.
- WorkManager tables (`WorkSpec`, `WorkName`, `WorkProgress`, `Dependency`, `SystemIdInfo`, `Preference`) run backup/sync/reminders.

### 2.4 Integrations observed

- **Backup:** Google Drive (`drive/v3/`, `teamDrive`, `ic_google_drive`, auto-backup duration setting) plus local dump/restore (`DUMP_DB_UPLOAD`).
- **Payments:** payment gateway tables/links, UPI intent (`upi://pay`), EDC (card last digits, initiation id, device id), cheque lifecycle, bank reconciliation.
- **Compliance:** e-invoice fields (`txn_irn_number`, `txn_einvoice_qr`, `einvoice_*`), e-way bill (`txn_eway_bill_*`), GSTR reports.
- **Messaging:** WhatsApp share/footer/header/body, SMS table + per-txn message config, payment/service reminders.

---

## 3. Feature inventory

### 3.1 Sales & purchases
- Sale invoice, purchase bill, credit note (sale return), debit note (purchase return).
- Estimate/quotation, proforma invoice, sale order, purchase order, delivery challan.
- Job work out challan, purchase job work, fixed-asset sale/purchase, cancelled sale.
- Cash-in / cash-out (payment in/out), party-to-party transfer (receivable/paid).
- Expense, other income, journal entry (received/paid), loan accounts and loan transactions.
- Bill-to-bill settlement (`kb_txn_links`, `kb_linked_transactions`, `kb_closed_link_txn_table`).
- Cheque issue/clear/bounce lifecycle, bank adjustments, cash adjustments.

### 3.2 Inventory
- Items with code, HSN/SAC, description, category, images, active flag.
- Four price points: sale, purchase, wholesale, MRP; per-item discounts; discount-on-MRP flags.
- Units + unit mappings (multi-unit), item tax type per price level.
- Stock quantity/value, min stock, location, opening stock.
- Stock adjustments (`kb_item_adjustments`), batch/expiry, serial numbers (`kb_serial_details`, `kb_serial_mapping`), stock tracking.
- Manufacturing/BOM (`def_assembly_*`), stock transfer, item-wise transactions.
- Party-specific item rates (`kb_party_item_rate`), price lists, catalogue items.

### 3.3 Parties & CRM
- Customers/suppliers with type, sub-type, customer type, group, GSTIN + verification flag, TIN, billing/shipping address, state, country.
- Party groups, multiple addresses, credit limit + enabled flag.
- Ledger, ageing (sale/purchase, by party), party report by items.
- Loyalty (`loyalty_txn`, points add/reduce, opening balance), payment/service reminders.
- App inbox, leads/tasks (CRM), catalogue/online store sync.

### 3.4 GST & compliance
- Tax codes (`kb_tax_code`: name, rate, basis, type), tax mappings, per-line tax, cess, ITC flag, reverse charge, place of supply, tax-inclusive flag.
- TDS (`txn_tds_tax_*`) and TCS (`kb_tcs_tax_rates`, `txn_tcs_tax_*`), composite scheme flag.
- GSTR-1, GSTR-2, GSTR-2B, GSTR-3B, GSTR-4, GSTR-9, GSTR-9A; GSTR transaction reports; HSN summary (`assets/hsn_data.json`).
- e-Invoice (IRN/QR) and e-Way bill fields and status.

### 3.5 Reports (observed titles)
Balance Sheet, Bank Statement, Cash Flow, Day Book, Expense Category/Item/Transaction, GST Rate, GST Report, Item Batch, Item Details, Item Report By Party, Item Serial, Itemwise Transaction, Manufacturing, Party Report by Items, Profit & Loss, Purchase Ageing/Aging (+ by Party), Purchase Report, Sale Aging (+ by Party), Sale Report, Stock Detail/Summary/Transfer, TDS Payable, TDS Receivable, Tax Rate, Tax Report, Trial Balance.

### 3.6 Documents & printing
- A4/A5/Tally invoice themes; bank details + signature sections; UPI QR; terms; extra charges; round-off.
- PDFBox-Android with LiberationSans and AFM fonts.
- Thermal ESC/POS: page size, text size, native language, copy count, extra footer lines.
- Share via WhatsApp/email/system share; print menu (PDF, share, save, print).

### 3.7 Settings (feature flags)
Observed `VYAPAR.*` keys include: `TAXENABLED`, `STOCKENABLED`, `ACCOUNTING_MODULE_ENABLED`, `BILLTOBILLENABLED`, `COMPOSITESCHEMEENABLED`, `TDS_ENABLED`, `TCSENABLED`, `SYNCENABLED`, `AUTOBACKUPENABLED`, `AUTOBACKUPDURATION`, `THERMALPRINTER{PAGESIZE,TEXTSIZE,NATIVELANG,COPYCOUNT,EXTRAFOOTERLINES}`, `TXNPDFTHEME`, `TXNPDFTHEMECOLOR`, `TXNTIMEENABLED`, `TXNREFNOENABLED`, `SHOW_ITEM_HSN_SAC_CODE_IN_LINE_ITEM`, and per-type `TXNMESSAGEENABLED.{SALE,SALERETURN,PURCHASE,PURCHASERETURN,CASHIN,CASHOUT,DELIVERYCHALLAN,ESTIMATE,ORDER,PROFORMAINVOICE,PURCHASE_ORDER,CANCELLEDINVOICE}`.

---

## 4. Data architecture (reference model)

### 4.1 Transaction types (fully recovered from the enum)

| Code | Constant | Business meaning | DB name |
|---:|---|---|---|
| 1 | `TXN_TYPE_SALE` | Sale invoice | `sale_txn` |
| 2 | `TXN_TYPE_PURCHASE` | Purchase bill | `purchase_txn` |
| 3 | `TXN_TYPE_CASHIN` | Payment in | `payment_in` |
| 4 | `TXN_TYPE_CASHOUT` | Payment out | `payment_out` |
| 7 | `TXN_TYPE_EXPENSE` | Expense | `expense_txn` |
| 21 | `TXN_TYPE_SALE_RETURN` | Credit note | `credit_note` |
| 23 | `TXN_TYPE_PURCHASE_RETURN` | Debit note | `debit_note` |
| 24 | `TXN_TYPE_SALE_ORDER` | Sale order | `order_form_txn` |
| 27 | `TXN_TYPE_ESTIMATE` | Estimate/quotation | `estimate_txn` |
| 28 | `TXN_TYPE_PURCHASE_ORDER` | Purchase order | `purchase_order_txn` |
| 29 | `TXN_TYPE_OTHER_INCOME` | Other income | `extra_income_txn` |
| 30 | `TXN_TYPE_DELIVERY_CHALLAN` | Delivery challan | `delivery_challan_txn` |
| 50 | `TXN_TYPE_PARTY_TO_PARTY_TRANSFER_RECEIVABLE` | Party-to-party received | `party_to_party_received` |
| 51 | `TXN_TYPE_PARTY_TO_PARTY_TRANSFER_PAID` | Party-to-party paid | `party_to_party_paid` |
| 60 | `TXN_TYPE_SALE_FA` | Fixed-asset sale | `sale_fa_txn` |
| 61 | `TXN_TYPE_PURCHASE_FA` | Fixed-asset purchase | `purchase_fa_txn` |
| 65 | `TXN_TYPE_CANCELLED_SALE` | Cancelled sale | `cancelled_sale_txn` |
| 67 | `TXN_TYPE_LOYALTY_ADD_POINTS` | Loyalty points added | `point_adjustment` |
| 68 | `TXN_TYPE_LOYALTY_REDUCE_POINTS` | Loyalty points reduced | `point_adjustment` |
| 70 | `TXN_TYPE_JOB_WORK_CHALLAN` | Job work out challan | `jw_out_challan` |
| 71 | `TXN_TYPE_PURCHASE_JOB_WORK` | Purchase job work | `purchase_jw` |
| 81 | `TXN_TYPE_JOURNAL_ENTRY_RECEIVED` | Journal entry received | `journal_entry_received` |
| 82 | `TXN_TYPE_JOURNAL_ENTRY_PAID` | Journal entry paid | `journal_entry_paid` |
| 83 | `TXN_TYPE_PROFORMA_INVOICE` | Proforma invoice | `proforma_invoice_txn` |
| 90 | `TXN_TYPE_LOYALTY_OPENING_BALANCE` | Loyalty opening balance | `opening_balance` |
| -1 | `TXN_TYPE_NONE` | None | — |
| -917 | `TXN_TYPE_SALE_REPEATING_FOR_FILTERS` | UI filter pseudo-type | — |

### 4.2 Table catalog (grouped)

**Company / configuration**

| Table | Purpose | Key columns |
|---|---|---|
| `kb_companies` (master) | Company registry | `company_id`, `company_db_name`, `company_name`, `company_initial_id`, `company_access_status`, `company_created_from` |
| `kb_firms` | Firms/GSTINs inside a company | `firm_id`, `firm_name`, `firm_gstin_number`, `firm_state`, `firm_address`, `firm_bank_*`, `firm_upi_*`, `firm_invoice_prefix/number`, `firm_tax_invoice_prefix/number`, `firm_estimate_prefix/number`, `firm_delivery_challan_prefix`, `firm_cash_in_prefix`, `firm_logo`, `firm_signature`, `firm_business_type/category` |
| `kb_settings` | Key/value settings (unique index on `setting_key`) | `setting_key`, `setting_value` |
| `kb_prefix` | Per-firm, per-txn-type numbering | `prefix_id`, `prefix_firm_id`, `prefix_txn_type`, `prefix_value`, `prefix_is_default` |
| `kb_paymentTypes` | Payment modes | `paymentType_id`, `paymentType_type` |
| `kb_payment_terms` | Payment terms | `payment_term_id`, `...` |
| `kb_extra_charges` | Invoice extra charges | `...` |
| `kb_tcs_tax_rates` | TCS rates | `tcs_tax_id`, `tcs_tax_name`, `tcs_tax_percentage`, `tcs_tax_nature_of_collection_id` |
| `kb_udf_fields`, `kb_udf_values` | Custom fields | `udf_field_id`, `udf_field_name`, `udf_field_type`, `udf_field_no`, `udf_txn_type`, `udf_print_on_invoice`, `udf_value` |
| `kb_custom_fields` | Legacy custom fields | `...` |
| `kb_log` | Change/audit log | `...` |
| `kb_app_inbox_msg` | In-app inbox | `...` |
| `kb_sms` | SMS log | `sms_id`, `...` |
| `kb_txn_message_config` | Per-type message templates | `txn_type`, `txn_field_id/name/value` |
| `kb_payment_gateway` | Linked gateway accounts | `paymentgateway_id`, `paymentgateway_uuid`, `paymentgateway_account_id` |
| `kb_images`, `kb_item_images` | Blobs/images | `image_id`, `image_bitmap`, `item_image_id`, `item_image_is_dirty`, `item_image_catalogue_sync_status` |

**Parties**

| Table | Purpose | Key columns |
|---|---|---|
| `kb_names` | Customers/suppliers | `name_id`, `name_type`, `name_sub_type`, `name_customer_type`, `name_group_id`, `name_business_identifier_json`, `name_gstin_number`, `name_verified_gstin`, `name_tin_number`, `name_state`, `name_country`, `name_shipping_address`, `name_shipping_pincode`, `name_is_active`, `credit_limit`, `credit_limit_enabled` |
| `kb_party_groups` | Groups | `party_group_id`, `party_group_name` |
| `kb_party_item_rate` | Party-specific prices | `party_item_rate_party_id`, `party_item_rate_item_id`, `party_item_rate_sale_price`, `party_item_rate_purchase_price` |
| `kb_address` | Multiple addresses | `address_id`, `address_type`, `address_line_1/2` |
| `loyalty_txn` | Loyalty ledger | `loyalty_amount`, `txn_id` |
| `party_item_service_reminder` | Service/payment reminders | `reminder_status`, `last_reminder_sent_date`, `frequency_of_payment_reminder` |

**Items & stock**

| Table | Purpose | Key columns |
|---|---|---|
| `kb_items` | Item master | `item_id`, `item_name`, `item_code` (unique), `item_description`, `item_hsn_sac_code`, `item_category_ids`, `item_tax_id`, `item_tax_type`, `item_tax_type_purchase`, `item_tax_type_wholesale_price`, `item_sale_unit_price`, `item_purchase_unit_price`, `item_wholesale_price`, `item_mrp`, `item_discount`, `item_discount_type`, `item_dis_on_mrp_for_sp/wp`, `item_stock_quantity`, `item_stock_value`, `item_min_stock_quantity`, `item_min_wholesale_qty`, `item_location`, `item_is_active`, `item_type`, `item_additional_cess_per_unit`, `item_ist_type` |
| `kb_item_categories` | Categories | `item_category_id`, `item_category_name` |
| `kb_item_categories_mapping` | Item↔category | `category_id`, `item_id` |
| `kb_item_units` | Units | `unit_id`, `unit_name`, `unit_short_name`, `unit_deletable`, `unit_full_name_editable` |
| `kb_item_units_mapping` | Item↔unit | `unit_mapping_id`, `...` |
| `kb_item_stock_tracking` | Batch/serial/expiry tracking | `...` |
| `kb_item_adjustments` | Stock adjustments | `item_adj_id`, `item_adj_item_id`, `item_adj_quantity`, `item_adj_type`, `item_adj_atprice`, `item_adj_description`, `item_adj_unit_id`, `item_adj_unit_mapping_id`, `item_adj_is_serialized`, `item_adj_ist_id`, `item_adj_mfg_adj_id`, `item_adj_txn_id` |
| `kb_serial_details` | Serial master | `serial_id`, `serial_item_id`, `serial_number`, `serial_current_quantity` |
| `kb_serial_mapping` | Serial↔line/adjustment | `serial_mapping_id`, `serial_mapping_serial_id`, `serial_mapping_lineitem_id`, `serial_mapping_adj_id` |
| `def_assembly_*` | BOM/manufacturing | `def_assembly_item_id`, `def_assembly_item_qty`, `def_assembly_item_unit_id`, `def_assembly_payment_type`, `def_assembly_ac_1..5` |
| `kb_catalogue_items` | Online catalogue | `catalogue_item_id`, `catalogue_item_name`, `catalogue_item_code`, `catalogue_item_sale_unit_price`, `catalogue_item_description`, `catalogue_item_category_name`, `item_catalogue_status`, `item_catalogue_stock_status` |
| `kb_fts_vtable(+_segments/_segdir/_content)` | Full-text item search | FTS4 |

**Transactions**

| Table | Purpose | Key columns |
|---|---|---|
| `kb_transactions` | Unified document header (all txn types) | `txn_id`, `txn_type`, `txn_firm_id`, `txn_name_id`, `txn_date`/`txn_time`, `txn_amount`, `txn_cash_amount`, `txn_balance_amount`, `txn_current_balance`, `txn_discount_amount/percent/type`, `txn_tax_amount/percent/id`, `txn_tax_inclusive`, `txn_round_off_amount`, `txn_invoice_prefix`, `txn_prefix_id`, `txn_ref_number_char`, `txn_po_ref_number`, `txn_return_ref_number`, `txn_due_date`, `txn_status`, `txn_payment_status`, `txn_payment_type_id`, `txn_payment_term_id`, `txn_payment_reference`, `txn_billing_address`, `txn_shipping_address`, `txn_place_of_supply`, `txn_reverse_charge`, `txn_itc_applicable`, `txn_tds_tax_id/amount`, `txn_tcs_tax_id/amount`, `txn_irn_number`, `txn_einvoice_qr`, `txn_eway_bill_number`, `txn_eway_bill_api_generated`, `txn_data_json`, `txn_custom_field`, `txn_desc`, `txn_display_name`, `txn_online_order_id`, `txn_paymentgateway_*`, `txn_links_*`, `txn_source_id`, `txn_destination_id`, `txn_sub_type`, `txn_msg_updated` |
| `kb_lineitems` | Document lines | `lineitem_id`, `lineitem_txn_id`, `item_id` (aliased `lineitem_item_id`), `quantity`, `priceperunit`, `total_amount`, `lineitem_free_quantity` (and `lineitem_free_qty`), `lineitem_unit_id`, `lineitem_unit_mapping_id`, `lineitem_discount_amount/percent/type`, `lineitem_tax_id`, `lineitem_tax_amount`, `lineitem_additional_cess`, `lineitem_itc_applicable`, `lineitem_mrp`, `lineitem_batch_number`, `lineitem_serial_number`, `lineitem_is_serialized`, `lineitem_ist_id`, `lineitem_description`, `lineitem_size`, `lineitem_count`, `lineitem_ref_id`, `lineitem_txn_po_ref_number`, `lineitem_total_amount_edited`, `lineitem_fa_cost_price`, `store_id`, `additional_details_json` |
| `txn_payment_mapping` | Payment↔document allocation | `txn_id`, `payment_id`, `amount`, `cheque_id`, `payment_reference`, `edc_*`, `sqr_txn_id` |
| `kb_cheque_status` | Cheque lifecycle | `cheque_id`, `cheque_txn_id`, `cheque_current_status`, `cheque_closed_txn_ref_id`, `cheque_close_desc` |
| `kb_txn_links` | Bill-to-bill links | `txn_links_id`, `txn_links_txn_1_id/type`, `txn_links_txn_2_id/type`, `txn_links_amount`, `txn_links_closed_txn_*` |
| `kb_linked_transactions` | Link metadata | `txn_link_id` |
| `kb_closed_link_txn_table` | Closed settlements | `...` |
| `kb_transactions_old`, `kb_lineitems_old`, `kb_names_old`, `kb_items_old`, `kb_bank_adjustments_old`, `kb_cheque_status_old` | Migration rebuild copies | Same shape as source |

**Banking & accounting**

| Table | Purpose | Key columns |
|---|---|---|
| `kb_bank_accounts` | Bank accounts | `bank_account_seq_id`, `bank_account_number`, `bank_account_ref_id`, `bank_account_type` |
| `kb_bank_adjustments` | Bank entries | `bank_adj_id`, `bank_adj_bank_id`, `bank_adj_to_bank_id`, `bank_adj_amount`, `bank_adj_type`, `bank_adj_description`, `bank_adj_image_id`, `bank_adj_pg_utr`, `bank_adj_pg_vyp_uti` |
| `kb_cash_adjustments` | Cash entries | `...` |
| `kb_adjustment_ist_mapping` | Adjustment↔IST | `...` |
| `account` | Chart of accounts | `account_id`, `account_code` (unique), `account_type`, `account_identifier` |
| `journal_entry` | Journal header | `journal_entry_id`, `journal_firm_id` |
| `journal_entry_line_items` | Journal lines (FK to `journal_entry`) | `journal_entry_id`, `account_id`, debit/credit |
| `loan_account` | Loan master | `loan_account_id`, `loan_account_name` (unique), `loan_account_type`, `loan_application_num`, `loan_desc` |
| `loan_transactions` | Loan entries | `loan_txn_id`, `loan_account_id`, `loan_txn_type` |

**GST / compliance**

| Table | Purpose | Key columns |
|---|---|---|
| `kb_tax_code` | Tax rates | `tax_code_id`, `tax_code_name` (unique), `tax_rate`, `tax_rate_type`, `tax_code_type`, `tax_basis`, `tax_enabled` |
| `kb_tax_mapping` | Tax groups | `tax_mapping_id`, `tax_mapping_group_id`, `tax_mapping_code_id` |
| `einvoice_*` | e-Invoice state | `einvoice_id`, `einvoice_status`, `einvoice_metadata` |
| e-way fields | on `kb_transactions` | `txn_eway_bill_*` |

### 4.3 Numbering

Two mechanisms coexist:

1. **Firm counters** — `firm_invoice_prefix/number`, `firm_tax_invoice_prefix/number`, `firm_estimate_prefix/number`, `firm_delivery_challan_prefix`, `firm_cash_in_prefix`.
2. **`kb_prefix`** — generic per firm + txn type series with `prefix_value` and `prefix_is_default`.

Documents store both `txn_prefix_id` and the rendered `txn_invoice_prefix` so historical numbers never change when settings change.

### 4.4 Status & lifecycle

- `txn_status` (default 1; cancelled/closed states observed via `!= 4` checks).
- `txn_payment_status` (default 1; paid/partial/unpaid).
- `cheque_current_status` with `cheque_closed_txn_ref_id` for clearing.
- `txn_current_balance` maintained for party running balance; `txn_balance_amount` for document due.

### 4.5 Custom fields and JSON

- `txn_data_json` (NOT NULL) and `txn_json` (`'{}'`) carry type-specific payloads that don't fit the wide table.
- `txn_custom_field`, `kb_udf_fields`/`kb_udf_values` add user-defined fields per txn type, optionally printed on invoice.

### 4.6 Evidence quality

- Table/column names and the txn-type enum are **observed** (DEX strings + decompiled enum `xkp`/`wkp`).
- Column semantics such as `name_type` values, `tax_rate_type` codes, and `item_type` codes are **inferred** from names/usages; treat as unknown until validated.
- No runtime DB was opened; no live traffic captured.

---

## 5. Key workflows (reference behavior)

### 5.1 Sale invoice
1. Resolve firm → next number from prefix counter (transactional).
2. Insert `kb_transactions` (`txn_type=1`, amounts, tax, addresses, status).
3. Insert `kb_lineitems` per item (qty, free qty, unit, discount, tax, batch/serial).
4. Post stock movement (item stock + `kb_item_adjustments` where needed).
5. Post party ledger effect (`txn_current_balance`) and GST buckets.
6. Record payment allocations (`txn_payment_mapping`) if paid.
7. Render PDF/thermal from stored data + theme; log message config if sending.

### 5.2 Payment
- Payment in/out is its own document (`txn_type=3/4`) plus allocations to invoices via `txn_payment_mapping` (bill-to-bill).
- Cheque payments create `kb_cheque_status`; clearing links to a closed txn.

### 5.3 Returns
- Credit/debit note references the original (`txn_return_ref_number`), reverses stock and tax, and can be settled against the invoice.

### 5.4 Manufacturing
- BOM in `def_assembly_*`; production consumes components and produces finished stock through adjustments.

### 5.5 Reports
- SQL over `kb_transactions` + `kb_lineitems` + party/item tables; GSTR reports group by tax/place of supply/HSN.

---

## 6. Document generation

- **PDF:** PdfBox-Android, LiberationSans embedded; A4/A5/Tally layouts; sections for bank details, signature, UPI QR, terms, extra charges, round-off.
- **HTML themes:** bundled theme HTML/CSS (5–14) — reference only; Mexigo will author its own templates.
- **Thermal:** ESC/POS with configurable page size, text size, native language, copies, footer lines.
- **Share:** WhatsApp (header/body/footer templates), email, system share.

---

## 7. Mexigo blueprint

### 7.1 Product principles
1. **Offline-first, sync-optional** — every write works without network.
2. **One document model** — all business documents share a header/line schema with a type discriminator.
3. **Correct money math** — integer paise or `BigDecimal`, never float for totals.
4. **Deterministic numbering** — per firm, per type, immutable once issued.
5. **Print-ready by default** — every document renders to A4 PDF and 58/80 mm thermal.
6. **Green identity** — `#00C853` primary, light/dark logos, accessible contrast.

### 7.2 Recommended stack

| Concern | Choice | Why |
|---|---|---|
| Language/UI | Kotlin + Jetpack Compose (Material 3) | Fast, modern, single-activity; matches reference's Compose direction |
| Architecture | MVVM + clean domain modules, Hilt DI | Testable, modular |
| Local DB | Room over SQLite, WAL, FTS4 | Type-safe, migrations, search |
| Prefs | DataStore | Async, typed |
| Background | WorkManager | Backup, reminders, sync |
| PDF | PdfBox-Android (Apache-2.0) | Proven on Android, no AGPL |
| Thermal | ESC/POS over Bluetooth/USB/TCP | Vendor-neutral |
| Money | `Long` paise + `BigDecimal` at boundaries | No rounding drift |
| Sync (later) | REST + idempotent op log, server Postgres | Conflict-safe |
| Crypto | SQLCipher (optional) + Android Keystore | Data at rest |
| Min SDK | 26 (or 24) | Coverage vs modern APIs |

### 7.3 Module map
```
app/            Compose UI, navigation, theming
core/model/     Money, GST types, DocumentType, Result
core/data/      Room entities, DAOs, migrations, repositories
core/domain/    Use cases: createInvoice, recordPayment, postStock, ...
feature/party/  list, detail, ledger, ageing
feature/item/   list, detail, stock, batches/serials
feature/sale/   editor, preview, share
feature/purchase/
feature/payment/
feature/report/ day book, sale/purchase, stock, party, GST
feature/settings/ firm, tax, numbering, print, backup
feature/print/  pdf renderer, escpos, templates
sync/           op log, uploader, puller (phase 3)
```

### 7.4 Proposed data model (clean-room)

**Core**
- `companies(id, name, createdAt)`
- `firms(id, companyId, name, gstin, stateCode, addressJson, bankJson, upiId, logoUri, signatureUri)`
- `numbering_series(id, firmId, docType, prefix, nextNumber, padding, resetPolicy, isDefault)`
- `settings(key, value)` (typed wrapper in code)

**Parties**
- `parties(id, firmId, type[customer|supplier|both], name, phone, email, gstin, gstinVerified, billingAddressJson, shippingAddressJson, stateCode, groupId, creditLimitPaise, creditLimitEnabled, openingBalancePaise, isActive)`
- `party_groups(id, firmId, name)`
- `party_item_prices(partyId, itemId, salePricePaise, purchasePricePaise)`

**Items**
- `items(id, firmId, name, code, description, hsnSac, categoryId, taxId, taxType, salePricePaise, purchasePricePaise, wholesalePricePaise, mrpPaise, unitId, altUnitId, conversion, stockQtyMilli, minStockMilli, openingStockMilli, isActive, imageUri)`
- `item_categories(id, firmId, name)`
- `units(id, firmId, name, shortName)`
- `batches(id, itemId, batchNo, mfgDate, expiryDate, qtyMilli, mrpPaise)`
- `serials(id, itemId, serialNo, status, batchId)`
- `stock_moves(id, firmId, itemId, batchId, serialId, docId, qtyMilli, ratePaise, type, at)`

**Documents**
- `documents(id, firmId, docType, number, seriesId, partyId, date, dueDate, status, paymentStatus, subtotalPaise, discountPaise, taxPaise, cessPaise, tdsPaise, tcsPaise, roundOffPaise, totalPaise, paidPaise, balancePaise, currency, exchangeRate, placeOfSupply, reverseCharge, notes, terms, refDocId, refNumber, irn, ewayBillNo, metaJson, createdAt, updatedAt, deletedAt)`
- `document_lines(id, docId, lineNo, itemId, description, hsnSac, qtyMilli, freeQtyMilli, unitId, ratePaise, discountPaise, discountType, taxId, taxRateBp, taxAmountPaise, cessAmountPaise, amountPaise, batchId, serialJson, itcApplicable, metaJson)`
- `payments(id, firmId, docId, direction[in|out], mode[cash|bank|upi|card|cheque], amountPaise, partyId, bankAccountId, chequeNo, chequeDate, clearedAt, reference, gatewayTxnId, metaJson)`
- `payment_allocations(id, paymentId, invoiceDocId, amountPaise)`
- `document_links(id, fromDocId, toDocId, amountPaise, kind)`
- `cheques(id, paymentId, status, clearedDocId, note)`
- `expenses` / `other_income` → represented as documents with types, plus `expense_category_id`.
- `journal_entries(id, firmId, date, narration)` + `journal_lines(id, entryId, accountId, debitPaise, creditPaise)`
- `accounts(id, firmId, code, name, type, isSystem)`

**Tax**
- `tax_rates(id, firmId, name, rateBp, type[gst|igst|cess], isActive)`
- `tax_groups(id, firmId, name)` + `tax_group_rates(groupId, taxRateId)`
- `hsn_master(code, description, defaultRateBp)` (seed from a licensed/public dataset)

**Platform**
- `attachments(id, ownerType, ownerId, uri, kind, createdAt)`
- `audit_log(id, entity, entityId, action, diffJson, userId, deviceId, at)`
- `sync_ops(id, entity, entityId, op, payloadJson, state, attempts, lastError, at)` (phase 3)
- `reminders(id, docId, kind, dueAt, state, sentAt)`

**Document type enum (Mexigo, stable codes)**

| Code | Type |
|---:|---|
| 1 | SALE |
| 2 | PURCHASE |
| 3 | PAYMENT_IN |
| 4 | PAYMENT_OUT |
| 7 | EXPENSE |
| 21 | CREDIT_NOTE |
| 23 | DEBIT_NOTE |
| 24 | SALE_ORDER |
| 27 | ESTIMATE |
| 28 | PURCHASE_ORDER |
| 29 | OTHER_INCOME |
| 30 | DELIVERY_CHALLAN |
| 50 | P2P_TRANSFER_IN |
| 51 | P2P_TRANSFER_OUT |
| 60 | FIXED_ASSET_SALE |
| 61 | FIXED_ASSET_PURCHASE |
| 65 | SALE_CANCELLED |
| 70 | JOB_WORK_OUT |
| 71 | JOB_WORK_IN |
| 81 | JOURNAL_RECEIVED |
| 82 | JOURNAL_PAID |
| 83 | PROFORMA |
| 90 | OPENING_BALANCE |

Keeping the same numeric codes as the reference is optional; it helps migration/import but is not required. If imported data is a goal, keep them.

### 7.5 Branding & design tokens

| Token | Light | Dark |
|---|---|---|
| Primary | `#00C853` | `#00E676` |
| Primary pressed | `#00A344` | `#00C853` |
| Primary container | `#E6F9ED` | `#0E3D22` |
| On primary | `#FFFFFF` | `#04150A` |
| Background | `#F6F7FB` | `#0F1117` |
| Surface | `#FFFFFF` | `#181B23` |
| Surface variant | `#EEF0F6` | `#232734` |
| Text primary | `#3F4155` | `#F3F4F8` |
| Text secondary | `#71748E` | `#B9BDCB` |
| Text tertiary | `#9198A7` | `#8A90A0` |
| Divider | `#E5E7EF` | `#2A2F3C` |
| Success | `#00C853` | `#00E676` |
| Warning | `#F5A623` | `#FFB74D` |
| Error | `#E5484D` | `#FF6B6B` |
| Info | `#2F80ED` | `#6EA8FF` |

- **Logo:** `logo_light.png` (512×512 RGBA) for light surfaces and all PDFs; `logo_dark.png` for dark surfaces. Never place light logo on dark or vice versa.
- **Typography:** Manrope or Inter; amounts use tabular figures; Hindi/regional via Noto Sans Devanagari fallback.
- **Shape:** 12 dp cards, 8 dp inputs, 999 dp pills; 16 dp screen padding; 8 dp grid.
- **Iconography:** rounded, 24 dp, 1.75 dp stroke; green only for primary actions and positive states.
- **Invoice PDF:** white background, green header rule + logo, dark text `#3F4155`, muted labels `#71748E`, green total band.

### 7.6 GST engine design

- Store rates as basis points (`rateBp = 1800` for 18%).
- Tax types: `GST` (CGST+SGST), `IGST`, `CESS`; derive intra/inter-state from firm state vs place of supply.
- Support **tax-inclusive** pricing: extract tax = `amount * rate / (100 + rate)` with half-up rounding at line level; document-level round-off line.
- Per-line: taxable value, discount, tax, cess, total; document: subtotal, discount, tax, cess, TDS/TCS, round-off, grand total.
- Reverse charge and ITC flags at line/document level.
- HSN/SAC validation and summary; GSTR-1 buckets (B2B, B2C small/large, exports, credit/debit notes), GSTR-3B summary.
- **Compliance gate:** all GST logic reviewed by a CA; e-invoice/e-way integration via a GSP in phase 3.

### 7.7 Printing

- **A4/A5 PDF:** author 3 clean templates (Classic, Modern, Minimal) as Android layout/canvas renderers or HTML→PDF with an owned engine; no copied themes.
- **Thermal 58/80 mm:** ESC/POS builder with columns, bold, double-height, QR, cut; preview screen; test print.
- **Share:** `FileProvider` + `ACTION_SEND`; WhatsApp text summary + PDF attachment.

### 7.8 Sync & backup (phase 3)
- Append-only `sync_ops` with ULID ids, per-device monotonic sequence.
- Server applies ops idempotently; conflicts resolved by document version + last-writer-wins on fields, with audit.
- Google Drive backup: encrypted `.mexigo` archive (SQLite + attachments manifest), restore validates schema version.
- Never block UI on network; sync is a background queue.

### 7.9 Security & privacy
- Optional app lock (biometric/PIN), SQLCipher for DB, encrypted backups.
- No analytics PII; invoice data stays on device unless user enables backup/sync.
- Export/delete-all flows for Play data policy.

### 7.10 Localization
- English + Hindi at launch; string resources only; number/date formatting per locale; INR default with currency field for future.

### 7.11 Performance targets
- Cold start < 2 s mid-range device; invoice save < 150 ms for 50 lines.
- 100k documents: list scroll 60 fps, report queries < 500 ms with indexes.
- Indexes: `(firmId, docType, date)`, `(partyId, date)`, `(itemId)`, `docId` on lines, FTS on item name/code.

---

## 8. Delivery plan

| Phase | Scope | Exit criteria |
|---|---|---|
| 0. Foundation (1–2 wk) | Project setup, theme/tokens, Room schema v1, navigation, CI, lint/tests | App builds, theme switch works, DB migrations tested |
| 1. Billing MVP (4–6 wk) | Firm setup, parties, items, units, tax rates, sale/purchase, payments, credit/debit notes, numbering, PDF, thermal, backup | Create/share/print a GST invoice offline; ledger and stock correct; unit + UI tests pass |
| 2. Reports & GST (3–4 wk) | Day book, sale/purchase, stock summary/detail, party statement/ageing, tax summary, GSTR-1 export | Reports reconcile with documents; CA sign-off on tax math |
| 3. Advanced (4–6 wk) | Estimates/orders/challan, bill-to-bill, batches/serials, manufacturing, multi-firm, e-invoice/e-way, gateway/UPI, reminders, sync | Feature parity for target segment; sync conflict tests |
| 4. Scale (ongoing) | Loyalty, CRM, catalogue, multi-user roles, localization, performance | Store-ready release |

**Testing:** unit tests for money/tax/numbering; DAO tests with in-memory Room; screenshot tests for templates; golden-file tests for GSTR-1 JSON; device matrix for thermal printers.

---

## 9. Risks & open questions

1. **GST correctness** — rates, rounding, place of supply, ITC, GSTR buckets need CA validation; budget review time.
2. **e-Invoice/e-Way** — requires GSP/ASP credentials and sandbox; scope in phase 3.
3. **Printing fragmentation** — thermal vendors differ; ship a test-print wizard and per-printer profiles.
4. **Licensing** — do not reuse reference assets, HTML themes, fonts, or code; author original templates. "Vyapar" is a trademark.
5. **Scope creep** — the reference app is huge (26k classes); Mexigo must ship a focused MVP first.
6. **Unknown semantics** — several enum values (`name_type`, `tax_rate_type`, `item_type`, `txn_status`) are inferred; validate against real behavior only if interoperability is required.
7. **Static-analysis limits** — no runtime capture; some DDL was reconstructed from string fragments; 95 decompile errors in one DEX.

---

## 10. Evidence appendix

| Artifact | SHA-256 |
|---|---|
| `vyapar_base.apk` | `6e93b0932ea16ab719c57eaca9c9766872058318a994ec0c9513cab2aa202fd1` |
| `split_config.arm64_v8a.apk` | `07baf9aed5b6beee2c510c0bac9fe1d86613ffbee31c8a28416a326c182cc4e1` |
| `split_config.xxhdpi.apk` | `d1d54aa8e4081157a35115f094b02cc6ab9ee45b09e59bc1dfe9b800d34da250` |
| `logo_light.png` | `a1bea0df9c45b8688f0e6b0099cd2d686f9737e9f385a16daa02a44256af52b1` |
| `logo_dark.png` | `6bee824281efe77e6f601f3027c8fad25ce441021f535210e5ac223ff6ecbbed` |

Working evidence (local, not shipped):
- `/tmp/dex/classes{,2..7}.dex` — 7 DEX files.
- `/tmp/dex_strings.txt` — 425,637 extracted strings (SQL, settings, resources).
- `/tmp/jadx3/` — decompiled `classes3.dex` (enum `xkp`/`wkp` gave the txn-type map).
- `/tmp/pkg.json`, `/tmp/allclasses.txt`, `/tmp/base_inv.json`, `/tmp/flutter_build.json`, `/tmp/dart_aot.json`.
- `/opt/jadx-cli/bin/jadx` 1.5.7; JADX MCP JAR 0.7.1 (for interactive class inspection).

**Method:** static analysis only — APK inventory, DEX string mining, targeted JADX decompilation, manifest/package inspection, Flutter AOT metadata. No app execution, no network capture, no user data.
