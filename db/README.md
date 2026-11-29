# Mexigo data layer

`schema.sql` is the canonical SQLite DDL for Mexigo v1 (31 tables, 3 read-model
views). `seed.sql` holds global seed rows only. Firm-scoped defaults are created
by `FirmBootstrap` when a company is created, because every business row is
firm-scoped.

## Units of measure

| Concept | Storage | Example |
|---|---|---|
| Money | `INTEGER` paise | ₹1,234.56 → `123456` |
| Quantity | `INTEGER` milli-units | 2.5 kg → `2500` |
| Tax rate / discount | `INTEGER` basis points | 18% → `1800`, 2.5% → `250` |
| Timestamps | `INTEGER` epoch millis (UTC) | `1767225600000` |
| Exchange rate | `INTEGER` micro | 1.0 → `1000000` |

Never use floating point for money or quantity. `Money` and `TaxCalculator`
centralise all rounding (half-up, away from zero).

## Document model

All vouchers live in `documents` + `document_lines`:

* `doc_type` codes are stable and shared with the reference analysis (1 sale,
  2 purchase, 3 payment in, 4 payment out, 7 expense, 21 credit note, 23 debit
  note, 24 sale order, 27 estimate, 28 purchase order, 29 other income,
  30 delivery challan, 50/51 party-to-party, 60/61 fixed asset, 65 cancelled
  sale, 67/68 loyalty, 70/71 job work, 81/82 journal, 83 proforma, 90 loyalty
  opening).
* `status`: `draft → issued → (cancelled | closed)`. Cancelling is a status
  change plus reversing stock moves; rows are never hard-deleted.
* `payment_status` is derived from allocations: `unpaid`, `partial`, `paid`,
  `overpaid`.
* `balance_paise = total_paise - paid_paise` is stored for cheap list queries
  and must be recomputed inside the same transaction that writes allocations.

### Stock sign convention

`DocType.stockSign` drives the ledger: sale −1, purchase +1, credit note +1,
debit note −1, everything else 0. Orders, estimates, challans and proformas do
not move stock in v1. Opening stock stays on `items.opening_stock_milli`;
`stock_moves` records only post-opening movements. `v_item_stock` adds both.

### Numbering

`numbering_series` holds one default series per `(firm, doc_type)`. Allocation
happens inside the write transaction: optionally reset for a new year/month,
then `next_number` is incremented and formatted as `prefix + zero-padded n`.
A unique index guarantees a single default series per firm and document type.

## GST maths

`TaxCalculator` is pure and unit-tested:

1. `gross = round(rate × qty)`
2. line discount (percent wins over amount when both are set), capped at gross
3. inclusive prices are backed out: `taxable = round(net × 10000 / (10000 + rateBp))`
4. document-level discount is allocated across lines by taxable value using the
   largest-remainder method, then each line's tax is recomputed on the reduced
   taxable value (this is what keeps GSTR-1 line totals consistent)
5. intra-state splits tax into CGST/SGST (`cgst = tax / 2`, `sgst = tax − cgst`);
   inter-state puts it all in IGST
6. round-off is applied only at document level to the nearest rupee

## Schema and Room

Room entities mirror the SQL column names 1:1 (snake_case properties) so the
mapping stays mechanical. Two things Room cannot express are installed
idempotently by `SchemaExtras` on every open:

* partial unique indexes (`ux_items_firm_code`, `ux_firms_default`,
  `ux_bank_default`, `ux_series_default`)
* the three read-model views

Once the Gradle project builds, enable `room.schemaLocation` and treat the
exported JSON as the migration source of truth; keep `schema.sql` in sync for
SQL-level tooling and tests.

## Verify

```bash
python3 - <<'PY'
import sqlite3
c = sqlite3.connect(':memory:')
c.executescript(open('db/schema.sql').read())
c.executescript(open('db/seed.sql').read())
print(c.execute('pragma integrity_check').fetchone())
print(c.execute('pragma foreign_key_check').fetchall())
PY
```

## Migrations

Every schema change bumps `PRAGMA user_version` and adds a `Migration(n, n+1)`
that preserves data. Never edit a shipped migration. Destructive fallback is
allowed only for `draft` rows; issued documents must survive upgrades.
