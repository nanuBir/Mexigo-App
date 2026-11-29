-- Mexigo local schema v1 (SQLite 3.18+ / Room)
-- Conventions:
--   * money is INTEGER paise (1 rupee = 100)
--   * quantity is INTEGER milli-units (1 piece = 1000, 0.001 precision)
--   * tax rates / discounts are INTEGER basis points (18% = 1800)
--   * timestamps are INTEGER epoch millis (UTC)
--   * every business row is firm-scoped; firm_id is never NULL
--   * documents are soft-deleted (deleted_at), lines cascade on hard delete

PRAGMA foreign_keys = ON;

-- ---------------------------------------------------------------------------
-- Company / firm
-- ---------------------------------------------------------------------------
CREATE TABLE companies (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    uid           TEXT    NOT NULL,
    name          TEXT    NOT NULL,
    owner_name    TEXT,
    phone         TEXT,
    email         TEXT,
    created_at    INTEGER NOT NULL,
    updated_at    INTEGER NOT NULL,
    deleted_at    INTEGER
);
CREATE UNIQUE INDEX index_companies_uid ON companies(uid);

CREATE TABLE firms (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    uid               TEXT    NOT NULL,
    company_id        INTEGER NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    name              TEXT    NOT NULL,
    legal_name        TEXT,
    gstin             TEXT,
    gstin_verified    INTEGER NOT NULL DEFAULT 0 CHECK (gstin_verified IN (0, 1)),
    pan               TEXT,
    state_code        TEXT    NOT NULL DEFAULT '',
    address_line1     TEXT,
    address_line2     TEXT,
    city              TEXT,
    pincode           TEXT,
    phone             TEXT,
    phone_secondary   TEXT,
    email             TEXT,
    website           TEXT,
    bank_name         TEXT,
    bank_account_no   TEXT,
    bank_ifsc         TEXT,
    bank_branch       TEXT,
    upi_id            TEXT,
    logo_uri          TEXT,
    signature_uri     TEXT,
    business_type     INTEGER NOT NULL DEFAULT 0,
    is_default        INTEGER NOT NULL DEFAULT 0 CHECK (is_default IN (0, 1)),
    created_at        INTEGER NOT NULL,
    updated_at        INTEGER NOT NULL,
    deleted_at        INTEGER
);
CREATE UNIQUE INDEX index_firms_uid ON firms(uid);
CREATE UNIQUE INDEX index_firms_company_id_name ON firms(company_id, name);
CREATE UNIQUE INDEX ux_firms_default ON firms(company_id) WHERE is_default = 1 AND deleted_at IS NULL;

CREATE TABLE numbering_series (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    uid                TEXT    NOT NULL,
    firm_id            INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    doc_type           INTEGER NOT NULL,
    prefix             TEXT    NOT NULL DEFAULT '',
    next_number        INTEGER NOT NULL DEFAULT 1 CHECK (next_number >= 1),
    padding            INTEGER NOT NULL DEFAULT 0 CHECK (padding BETWEEN 0 AND 12),
    reset_policy       TEXT    NOT NULL DEFAULT 'never' CHECK (reset_policy IN ('never', 'yearly', 'monthly')),
    last_reset_period  TEXT,
    is_default         INTEGER NOT NULL DEFAULT 1 CHECK (is_default IN (0, 1)),
    created_at         INTEGER NOT NULL,
    updated_at         INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_numbering_series_uid ON numbering_series(uid);
CREATE UNIQUE INDEX index_numbering_series_firm_id_doc_type_prefix ON numbering_series(firm_id, doc_type, prefix);
CREATE UNIQUE INDEX ux_series_default ON numbering_series(firm_id, doc_type) WHERE is_default = 1;

CREATE TABLE settings (
    setting_key  TEXT    PRIMARY KEY,
    value        TEXT    NOT NULL,
    updated_at   INTEGER NOT NULL
);

-- ---------------------------------------------------------------------------
-- Parties
-- ---------------------------------------------------------------------------
CREATE TABLE party_groups (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    name        TEXT    NOT NULL,
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_party_groups_uid ON party_groups(uid);
CREATE UNIQUE INDEX index_party_groups_firm_id_name ON party_groups(firm_id, name);

CREATE TABLE parties (
    id                        INTEGER PRIMARY KEY AUTOINCREMENT,
    uid                       TEXT    NOT NULL,
    firm_id                   INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    party_type                TEXT    NOT NULL DEFAULT 'customer' CHECK (party_type IN ('customer', 'supplier', 'both')),
    name                      TEXT    NOT NULL,
    phone                     TEXT,
    email                     TEXT,
    gstin                     TEXT,
    gstin_verified            INTEGER NOT NULL DEFAULT 0 CHECK (gstin_verified IN (0, 1)),
    pan                       TEXT,
    group_id                  INTEGER REFERENCES party_groups(id) ON DELETE SET NULL,
    billing_address           TEXT,
    shipping_address          TEXT,
    state_code                TEXT,
    country_code              TEXT    NOT NULL DEFAULT 'IN',
    credit_limit_paise        INTEGER NOT NULL DEFAULT 0 CHECK (credit_limit_paise >= 0),
    credit_limit_enabled      INTEGER NOT NULL DEFAULT 0 CHECK (credit_limit_enabled IN (0, 1)),
    opening_balance_paise     INTEGER NOT NULL DEFAULT 0,
    opening_is_receivable     INTEGER NOT NULL DEFAULT 1 CHECK (opening_is_receivable IN (0, 1)),
    is_active                 INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    notes                     TEXT,
    meta_json                 TEXT    NOT NULL DEFAULT '{}',
    created_at                INTEGER NOT NULL,
    updated_at                INTEGER NOT NULL,
    deleted_at                INTEGER
);
CREATE UNIQUE INDEX index_parties_uid ON parties(uid);
CREATE INDEX ix_parties_firm_name  ON parties(firm_id, name);
CREATE INDEX ix_parties_firm_phone ON parties(firm_id, phone);
CREATE INDEX ix_parties_group      ON parties(group_id);

-- ---------------------------------------------------------------------------
-- Catalogue
-- ---------------------------------------------------------------------------
CREATE TABLE item_categories (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    parent_id   INTEGER REFERENCES item_categories(id) ON DELETE SET NULL,
    name        TEXT    NOT NULL,
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_item_categories_uid ON item_categories(uid);
CREATE UNIQUE INDEX index_item_categories_firm_id_name ON item_categories(firm_id, name);

CREATE TABLE units (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    uid            TEXT    NOT NULL,
    firm_id        INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    name           TEXT    NOT NULL,
    short_name     TEXT    NOT NULL,
    allow_decimal  INTEGER NOT NULL DEFAULT 1 CHECK (allow_decimal IN (0, 1)),
    is_system      INTEGER NOT NULL DEFAULT 0 CHECK (is_system IN (0, 1)),
    created_at     INTEGER NOT NULL,
    updated_at     INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_units_uid ON units(uid);
CREATE UNIQUE INDEX index_units_firm_id_short_name ON units(firm_id, short_name);

CREATE TABLE tax_rates (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    name        TEXT    NOT NULL,
    rate_bp     INTEGER NOT NULL CHECK (rate_bp >= 0),
    kind        TEXT    NOT NULL DEFAULT 'GST' CHECK (kind IN ('GST', 'CESS')),
    is_active   INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_tax_rates_uid ON tax_rates(uid);
CREATE UNIQUE INDEX index_tax_rates_firm_id_name ON tax_rates(firm_id, name);

CREATE TABLE items (
    id                    INTEGER PRIMARY KEY AUTOINCREMENT,
    uid                   TEXT    NOT NULL,
    firm_id               INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    name                  TEXT    NOT NULL,
    code                  TEXT,
    description           TEXT,
    hsn_sac               TEXT,
    category_id           INTEGER REFERENCES item_categories(id) ON DELETE SET NULL,
    base_unit_id          INTEGER REFERENCES units(id) ON DELETE SET NULL,
    tax_rate_id           INTEGER REFERENCES tax_rates(id) ON DELETE SET NULL,
    sale_price_paise      INTEGER NOT NULL DEFAULT 0 CHECK (sale_price_paise >= 0),
    purchase_price_paise  INTEGER NOT NULL DEFAULT 0 CHECK (purchase_price_paise >= 0),
    wholesale_price_paise INTEGER CHECK (wholesale_price_paise >= 0),
    mrp_paise             INTEGER CHECK (mrp_paise >= 0),
    sale_discount_bp      INTEGER NOT NULL DEFAULT 0 CHECK (sale_discount_bp BETWEEN 0 AND 10000),
    tax_inclusive         INTEGER NOT NULL DEFAULT 0 CHECK (tax_inclusive IN (0, 1)),
    track_stock           INTEGER NOT NULL DEFAULT 1 CHECK (track_stock IN (0, 1)),
    track_batches         INTEGER NOT NULL DEFAULT 0 CHECK (track_batches IN (0, 1)),
    track_serials         INTEGER NOT NULL DEFAULT 0 CHECK (track_serials IN (0, 1)),
    opening_stock_milli   INTEGER NOT NULL DEFAULT 0,
    opening_rate_paise    INTEGER NOT NULL DEFAULT 0 CHECK (opening_rate_paise >= 0),
    min_stock_milli       INTEGER NOT NULL DEFAULT 0,
    location              TEXT,
    is_active             INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    image_uri             TEXT,
    meta_json             TEXT    NOT NULL DEFAULT '{}',
    created_at            INTEGER NOT NULL,
    updated_at            INTEGER NOT NULL,
    deleted_at            INTEGER
);
CREATE UNIQUE INDEX index_items_uid ON items(uid);
CREATE UNIQUE INDEX ux_items_firm_code ON items(firm_id, code) WHERE code IS NOT NULL;
CREATE INDEX ix_items_firm_name   ON items(firm_id, name);
CREATE INDEX ix_items_category    ON items(category_id);
CREATE INDEX ix_items_hsn         ON items(firm_id, hsn_sac);

CREATE TABLE item_units (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    item_id      INTEGER NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    unit_id      INTEGER NOT NULL REFERENCES units(id) ON DELETE CASCADE,
    factor_milli INTEGER NOT NULL DEFAULT 1000 CHECK (factor_milli > 0),
    is_base      INTEGER NOT NULL DEFAULT 0 CHECK (is_base IN (0, 1))
);
CREATE UNIQUE INDEX index_item_units_item_id_unit_id ON item_units(item_id, unit_id);

CREATE TABLE party_item_prices (
    firm_id       INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    party_id      INTEGER NOT NULL REFERENCES parties(id) ON DELETE CASCADE,
    item_id       INTEGER NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    price_paise   INTEGER NOT NULL DEFAULT 0,
    discount_bp   INTEGER NOT NULL DEFAULT 0,
    updated_at    INTEGER NOT NULL,
    PRIMARY KEY (party_id, item_id)
);

CREATE TABLE batches (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    uid               TEXT    NOT NULL,
    item_id           INTEGER NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    batch_no          TEXT    NOT NULL,
    mfg_date          INTEGER,
    expiry_date       INTEGER,
    mrp_paise         INTEGER CHECK (mrp_paise >= 0),
    opening_qty_milli INTEGER NOT NULL DEFAULT 0,
    created_at        INTEGER NOT NULL,
    updated_at        INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_batches_uid ON batches(uid);
CREATE UNIQUE INDEX index_batches_item_id_batch_no ON batches(item_id, batch_no);

CREATE TABLE serials (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    item_id     INTEGER NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    batch_id    INTEGER REFERENCES batches(id) ON DELETE SET NULL,
    serial_no   TEXT    NOT NULL,
    status      TEXT    NOT NULL DEFAULT 'in_stock' CHECK (status IN ('in_stock', 'sold', 'returned', 'damaged')),
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_serials_uid ON serials(uid);
CREATE UNIQUE INDEX index_serials_item_id_serial_no ON serials(item_id, serial_no);

-- ---------------------------------------------------------------------------
-- Documents (all vouchers share one table)
-- ---------------------------------------------------------------------------
CREATE TABLE documents (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    uid                 TEXT    NOT NULL,
    firm_id             INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    doc_type            INTEGER NOT NULL CHECK (doc_type IN (1, 2, 3, 4, 7, 21, 23, 24, 27, 28, 29, 30, 50, 51, 60, 61, 65, 70, 71, 81, 82, 83, 90)),
    series_id           INTEGER REFERENCES numbering_series(id) ON DELETE SET NULL,
    doc_number          TEXT    NOT NULL,
    party_id            INTEGER REFERENCES parties(id) ON DELETE SET NULL,
    doc_date            INTEGER NOT NULL,
    due_date            INTEGER,
    status              TEXT    NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'issued', 'cancelled', 'closed')),
    payment_status      TEXT    NOT NULL DEFAULT 'unpaid' CHECK (payment_status IN ('unpaid', 'partial', 'paid', 'overpaid')),
    subtotal_paise      INTEGER NOT NULL DEFAULT 0,
    discount_paise      INTEGER NOT NULL DEFAULT 0,
    taxable_paise       INTEGER NOT NULL DEFAULT 0,
    tax_paise           INTEGER NOT NULL DEFAULT 0,
    cess_paise          INTEGER NOT NULL DEFAULT 0,
    tds_paise           INTEGER NOT NULL DEFAULT 0,
    tcs_paise           INTEGER NOT NULL DEFAULT 0,
    round_off_paise     INTEGER NOT NULL DEFAULT 0,
    total_paise         INTEGER NOT NULL DEFAULT 0,
    paid_paise          INTEGER NOT NULL DEFAULT 0,
    balance_paise       INTEGER NOT NULL DEFAULT 0,
    tax_inclusive       INTEGER NOT NULL DEFAULT 0 CHECK (tax_inclusive IN (0, 1)),
    reverse_charge      INTEGER NOT NULL DEFAULT 0 CHECK (reverse_charge IN (0, 1)),
    place_of_supply     TEXT,
    currency            TEXT    NOT NULL DEFAULT 'INR',
    exchange_rate_micro INTEGER NOT NULL DEFAULT 1000000 CHECK (exchange_rate_micro > 0),
    ref_doc_id          INTEGER REFERENCES documents(id) ON DELETE SET NULL,
    ref_number          TEXT,
    notes               TEXT,
    terms               TEXT,
    meta_json           TEXT    NOT NULL DEFAULT '{}',
    created_by          INTEGER,
    created_at          INTEGER NOT NULL,
    updated_at          INTEGER NOT NULL,
    deleted_at          INTEGER
);
CREATE UNIQUE INDEX index_documents_uid ON documents(uid);
CREATE UNIQUE INDEX index_documents_firm_id_doc_type_doc_number ON documents(firm_id, doc_type, doc_number);
CREATE INDEX ix_documents_firm_type_date ON documents(firm_id, doc_type, doc_date);
CREATE INDEX ix_documents_firm_party_date ON documents(firm_id, party_id, doc_date);
CREATE INDEX ix_documents_ref             ON documents(ref_doc_id);
CREATE INDEX ix_documents_status          ON documents(firm_id, status, doc_date);

CREATE TABLE document_lines (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    uid                 TEXT    NOT NULL,
    doc_id              INTEGER NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    line_no             INTEGER NOT NULL CHECK (line_no >= 1),
    item_id             INTEGER REFERENCES items(id) ON DELETE SET NULL,
    item_name           TEXT    NOT NULL DEFAULT '',
    description         TEXT,
    hsn_sac             TEXT,
    category_id         INTEGER REFERENCES item_categories(id) ON DELETE SET NULL,
    unit_id             INTEGER REFERENCES units(id) ON DELETE SET NULL,
    qty_milli           INTEGER NOT NULL DEFAULT 0,
    free_qty_milli      INTEGER NOT NULL DEFAULT 0 CHECK (free_qty_milli >= 0),
    rate_paise          INTEGER NOT NULL DEFAULT 0,
    gross_paise         INTEGER NOT NULL DEFAULT 0,
    discount_bp         INTEGER CHECK (discount_bp BETWEEN 0 AND 10000),
    discount_paise      INTEGER NOT NULL DEFAULT 0,
    taxable_paise       INTEGER NOT NULL DEFAULT 0,
    tax_rate_bp         INTEGER NOT NULL DEFAULT 0 CHECK (tax_rate_bp >= 0),
    cgst_paise          INTEGER NOT NULL DEFAULT 0,
    sgst_paise          INTEGER NOT NULL DEFAULT 0,
    igst_paise          INTEGER NOT NULL DEFAULT 0,
    cess_paise          INTEGER NOT NULL DEFAULT 0,
    tax_paise           INTEGER NOT NULL DEFAULT 0,
    total_paise         INTEGER NOT NULL DEFAULT 0,
    itc_applicable      INTEGER NOT NULL DEFAULT 1 CHECK (itc_applicable IN (0, 1)),
    batch_id            INTEGER REFERENCES batches(id) ON DELETE SET NULL,
    serial_json         TEXT,
    meta_json           TEXT    NOT NULL DEFAULT '{}',
    created_at          INTEGER NOT NULL,
    updated_at          INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_document_lines_uid ON document_lines(uid);
CREATE UNIQUE INDEX index_document_lines_doc_id_line_no ON document_lines(doc_id, line_no);
CREATE INDEX ix_lines_doc  ON document_lines(doc_id);
CREATE INDEX ix_lines_item ON document_lines(item_id);

-- ---------------------------------------------------------------------------
-- Payments, cheques, banking
-- ---------------------------------------------------------------------------
CREATE TABLE bank_accounts (
    id                     INTEGER PRIMARY KEY AUTOINCREMENT,
    uid                    TEXT    NOT NULL,
    firm_id                INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    name                   TEXT    NOT NULL,
    account_no             TEXT,
    ifsc                   TEXT,
    branch                 TEXT,
    opening_balance_paise  INTEGER NOT NULL DEFAULT 0,
    is_default             INTEGER NOT NULL DEFAULT 0 CHECK (is_default IN (0, 1)),
    created_at             INTEGER NOT NULL,
    updated_at             INTEGER NOT NULL,
    deleted_at             INTEGER
);
CREATE UNIQUE INDEX index_bank_accounts_uid ON bank_accounts(uid);
CREATE UNIQUE INDEX ux_bank_default ON bank_accounts(firm_id) WHERE is_default = 1 AND deleted_at IS NULL;

CREATE TABLE payments (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    uid              TEXT    NOT NULL,
    firm_id          INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    doc_id           INTEGER NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    party_id         INTEGER REFERENCES parties(id) ON DELETE SET NULL,
    direction        TEXT    NOT NULL CHECK (direction IN ('in', 'out')),
    mode             TEXT    NOT NULL CHECK (mode IN ('cash', 'bank', 'upi', 'card', 'cheque', 'credit', 'other')),
    amount_paise     INTEGER NOT NULL CHECK (amount_paise > 0),
    bank_account_id  INTEGER REFERENCES bank_accounts(id) ON DELETE SET NULL,
    reference        TEXT,
    gateway_txn_id   TEXT,
    meta_json        TEXT    NOT NULL DEFAULT '{}',
    created_at       INTEGER NOT NULL,
    updated_at       INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_payments_uid ON payments(uid);
CREATE UNIQUE INDEX index_payments_doc_id ON payments(doc_id);
CREATE INDEX ix_payments_party ON payments(firm_id, party_id);

CREATE TABLE payment_allocations (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    payment_id      INTEGER NOT NULL REFERENCES payments(id) ON DELETE CASCADE,
    invoice_doc_id  INTEGER NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    amount_paise    INTEGER NOT NULL CHECK (amount_paise > 0)
);
CREATE UNIQUE INDEX index_payment_allocations_payment_id_invoice_doc_id ON payment_allocations(payment_id, invoice_doc_id);
CREATE INDEX ix_alloc_invoice ON payment_allocations(invoice_doc_id);

CREATE TABLE cheques (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    uid            TEXT    NOT NULL,
    firm_id        INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    payment_id     INTEGER REFERENCES payments(id) ON DELETE SET NULL,
    direction      TEXT    NOT NULL CHECK (direction IN ('in', 'out')),
    cheque_no      TEXT    NOT NULL,
    cheque_date    INTEGER NOT NULL,
    bank_name      TEXT,
    amount_paise   INTEGER NOT NULL CHECK (amount_paise > 0),
    status         TEXT    NOT NULL DEFAULT 'issued' CHECK (status IN ('issued', 'deposited', 'cleared', 'bounced', 'cancelled')),
    cleared_doc_id INTEGER REFERENCES documents(id) ON DELETE SET NULL,
    note           TEXT,
    created_at     INTEGER NOT NULL,
    updated_at     INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_cheques_uid ON cheques(uid);
CREATE INDEX ix_cheques_status ON cheques(firm_id, status, cheque_date);

-- ---------------------------------------------------------------------------
-- Accounting
-- ---------------------------------------------------------------------------
CREATE TABLE accounts (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    parent_id   INTEGER REFERENCES accounts(id) ON DELETE SET NULL,
    code        TEXT,
    name        TEXT    NOT NULL,
    type        TEXT    NOT NULL CHECK (type IN ('asset', 'liability', 'equity', 'income', 'expense')),
    is_system   INTEGER NOT NULL DEFAULT 0 CHECK (is_system IN (0, 1)),
    is_active   INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_accounts_uid ON accounts(uid);
CREATE UNIQUE INDEX index_accounts_firm_id_name ON accounts(firm_id, name);

CREATE TABLE journal_entries (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    doc_id      INTEGER REFERENCES documents(id) ON DELETE SET NULL,
    entry_date  INTEGER NOT NULL,
    narration   TEXT,
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL,
    deleted_at  INTEGER
);
CREATE UNIQUE INDEX index_journal_entries_uid ON journal_entries(uid);

CREATE TABLE journal_lines (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id      INTEGER NOT NULL REFERENCES journal_entries(id) ON DELETE CASCADE,
    account_id    INTEGER NOT NULL REFERENCES accounts(id) ON DELETE RESTRICT,
    line_no       INTEGER NOT NULL CHECK (line_no >= 1),
    debit_paise   INTEGER NOT NULL DEFAULT 0 CHECK (debit_paise >= 0),
    credit_paise  INTEGER NOT NULL DEFAULT 0 CHECK (credit_paise >= 0),
    narration     TEXT,
    CHECK ((debit_paise > 0 AND credit_paise = 0) OR (credit_paise > 0 AND debit_paise = 0))
);
CREATE UNIQUE INDEX index_journal_lines_entry_id_line_no ON journal_lines(entry_id, line_no);
CREATE INDEX ix_journal_lines_account ON journal_lines(account_id);

CREATE TABLE expense_categories (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    name        TEXT    NOT NULL,
    is_active   INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_expense_categories_uid ON expense_categories(uid);
CREATE UNIQUE INDEX index_expense_categories_firm_id_name ON expense_categories(firm_id, name);

-- ---------------------------------------------------------------------------
-- Stock ledger
-- ---------------------------------------------------------------------------
CREATE TABLE stock_moves (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    uid           TEXT    NOT NULL,
    firm_id       INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    item_id       INTEGER NOT NULL REFERENCES items(id) ON DELETE CASCADE,
    batch_id      INTEGER REFERENCES batches(id) ON DELETE SET NULL,
    serial_id     INTEGER REFERENCES serials(id) ON DELETE SET NULL,
    doc_id        INTEGER REFERENCES documents(id) ON DELETE SET NULL,
    doc_line_id   INTEGER REFERENCES document_lines(id) ON DELETE SET NULL,
    kind          TEXT    NOT NULL CHECK (kind IN ('opening', 'sale', 'purchase', 'sale_return', 'purchase_return', 'adjustment', 'manufacture_in', 'manufacture_out', 'transfer_in', 'transfer_out', 'damage')),
    qty_milli     INTEGER NOT NULL,
    rate_paise    INTEGER NOT NULL DEFAULT 0,
    moved_at      INTEGER NOT NULL,
    created_at    INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_stock_moves_uid ON stock_moves(uid);
CREATE INDEX ix_stock_item_at ON stock_moves(item_id, moved_at);
CREATE INDEX ix_stock_doc     ON stock_moves(doc_id);

-- ---------------------------------------------------------------------------
-- Cross-cutting
-- ---------------------------------------------------------------------------
CREATE TABLE attachments (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    owner_type  TEXT    NOT NULL CHECK (owner_type IN ('document', 'party', 'item', 'firm')),
    owner_id    INTEGER NOT NULL,
    uri         TEXT    NOT NULL,
    mime        TEXT,
    kind        TEXT,
    created_at  INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_attachments_uid ON attachments(uid);
CREATE INDEX ix_attachments_owner ON attachments(owner_type, owner_id);

CREATE TABLE reminders (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    uid         TEXT    NOT NULL,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    doc_id      INTEGER REFERENCES documents(id) ON DELETE CASCADE,
    kind        TEXT    NOT NULL DEFAULT 'payment' CHECK (kind IN ('payment', 'service', 'custom')),
    due_at      INTEGER NOT NULL,
    state       TEXT    NOT NULL DEFAULT 'pending' CHECK (state IN ('pending', 'sent', 'dismissed')),
    sent_at     INTEGER,
    note        TEXT,
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_reminders_uid ON reminders(uid);
CREATE INDEX ix_reminders_due ON reminders(state, due_at);

CREATE TABLE audit_log (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    firm_id     INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    entity      TEXT    NOT NULL,
    entity_id   INTEGER NOT NULL,
    action      TEXT    NOT NULL,
    diff_json   TEXT,
    at          INTEGER NOT NULL
);
CREATE INDEX ix_audit_entity ON audit_log(entity, entity_id);

CREATE TABLE sync_ops (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    uid          TEXT    NOT NULL,
    firm_id      INTEGER NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
    entity       TEXT    NOT NULL,
    entity_uid   TEXT    NOT NULL,
    op           TEXT    NOT NULL CHECK (op IN ('insert', 'update', 'delete')),
    payload_json TEXT    NOT NULL,
    state        TEXT    NOT NULL DEFAULT 'pending' CHECK (state IN ('pending', 'inflight', 'done', 'failed')),
    attempts     INTEGER NOT NULL DEFAULT 0,
    last_error   TEXT,
    created_at   INTEGER NOT NULL,
    updated_at   INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_sync_ops_uid ON sync_ops(uid);
CREATE INDEX ix_sync_state ON sync_ops(state, created_at);

CREATE TABLE hsn_codes (
    code            TEXT    PRIMARY KEY,
    description     TEXT    NOT NULL,
    default_rate_bp INTEGER NOT NULL DEFAULT 0
);

-- ---------------------------------------------------------------------------
-- Read models
-- ---------------------------------------------------------------------------
CREATE VIEW v_item_stock AS
SELECT i.id AS item_id,
       i.firm_id AS firm_id,
       i.opening_stock_milli + COALESCE(SUM(m.qty_milli), 0) AS stock_milli
FROM items i
LEFT JOIN stock_moves m ON m.item_id = i.id
WHERE i.deleted_at IS NULL
GROUP BY i.id;

CREATE VIEW v_party_outstanding AS
SELECT d.firm_id,
       d.party_id,
       SUM(d.total_paise)   AS billed_paise,
       SUM(d.paid_paise)    AS paid_paise,
       SUM(d.balance_paise) AS balance_paise
FROM documents d
WHERE d.party_id IS NOT NULL
  AND d.status = 'issued'
  AND d.deleted_at IS NULL
  AND d.doc_type IN (1, 2, 21, 23, 60, 61)
GROUP BY d.firm_id, d.party_id;

CREATE VIEW v_gst_summary AS
SELECT d.firm_id,
       strftime('%Y-%m', d.doc_date / 1000, 'unixepoch') AS period,
       d.doc_type,
       l.tax_rate_bp,
       SUM(l.taxable_paise) AS taxable_paise,
       SUM(l.cgst_paise)    AS cgst_paise,
       SUM(l.sgst_paise)    AS sgst_paise,
       SUM(l.igst_paise)    AS igst_paise,
       SUM(l.cess_paise)    AS cess_paise,
       SUM(l.total_paise)   AS total_paise
FROM document_lines l
JOIN documents d ON d.id = l.doc_id
WHERE d.status = 'issued' AND d.deleted_at IS NULL
GROUP BY d.firm_id, period, d.doc_type, l.tax_rate_bp;

PRAGMA user_version = 1;
