#!/usr/bin/env python3
"""Generate Room entities from db/schema.sql.

Run from the repository root:  python3 tools/gen_entities.py
The schema is the source of truth for names, nullability, defaults, foreign
keys and indices. Enum-typed columns are listed in ENUM_COLUMNS below.
"""
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCHEMA = os.path.join(ROOT, "db", "schema.sql")
OUT = os.path.join(
    ROOT, "android", "app", "src", "main", "java", "com", "mexigo",
    "core", "data", "local", "entity", "Entities.kt",
)

NAMES = {
    "companies": "Company", "firms": "Firm", "numbering_series": "NumberingSeries",
    "settings": "Setting", "party_groups": "PartyGroup", "parties": "Party",
    "item_categories": "ItemCategory", "units": "Unit", "tax_rates": "TaxRate",
    "items": "Item", "item_units": "ItemUnit", "party_item_prices": "PartyItemPrice",
    "batches": "Batch", "serials": "Serial", "documents": "Document",
    "document_lines": "DocumentLine", "bank_accounts": "BankAccount",
    "payments": "Payment", "payment_allocations": "PaymentAllocation",
    "cheques": "Cheque", "accounts": "Account", "journal_entries": "JournalEntry",
    "journal_lines": "JournalLine", "expense_categories": "ExpenseCategory",
    "stock_moves": "StockMove", "attachments": "Attachment", "reminders": "Reminder",
    "audit_log": "AuditLog", "sync_ops": "SyncOpEntity", "hsn_codes": "HsnCode",
}

ENUM_COLUMNS = {
    ("parties", "party_type"): "PartyType",
    ("numbering_series", "doc_type"): "DocType",
    ("numbering_series", "reset_policy"): "ResetPolicy",
    ("tax_rates", "kind"): "TaxKind",
    ("documents", "doc_type"): "DocType",
    ("documents", "status"): "DocStatus",
    ("documents", "payment_status"): "PaymentStatus",
    ("payments", "direction"): "PaymentDirection",
    ("payments", "mode"): "PaymentMode",
    ("cheques", "direction"): "PaymentDirection",
    ("cheques", "status"): "ChequeStatus",
    ("accounts", "type"): "AccountType",
    ("stock_moves", "kind"): "StockMoveKind",
    ("reminders", "kind"): "ReminderKind",
    ("reminders", "state"): "ReminderState",
    ("sync_ops", "op"): "SyncOp",
    ("sync_ops", "state"): "SyncState",
    ("attachments", "owner_type"): "AttachmentOwner",
}

KT = {"INTEGER": "Long", "TEXT": "String", "REAL": "Double"}
ON_DELETE = {
    "CASCADE": "ForeignKey.CASCADE", "RESTRICT": "ForeignKey.RESTRICT",
    "SET NULL": "ForeignKey.SET_NULL", "NO ACTION": "ForeignKey.NO_ACTION",
    None: "ForeignKey.NO_ACTION",
}


def parse(schema: str):
    schema = re.sub(r"--[^\n]*", "", schema)
    tables = {}
    for m in re.finditer(r"CREATE TABLE (\w+) \((.*?)\n\);", schema, re.S):
        tname, body = m.group(1), m.group(2)
        cols, fks, pk = [], [], None
        for raw in body.split("\n"):
            line = raw.strip().rstrip(",")
            if not line:
                continue
            if line.startswith("FOREIGN KEY"):
                fm = re.match(
                    r"FOREIGN KEY \((\w+)\) REFERENCES (\w+)\((\w+)\)"
                    r"(?: ON DELETE (CASCADE|RESTRICT|SET NULL|NO ACTION))?", line)
                fks.append((fm.group(1), fm.group(2), fm.group(3), fm.group(4)))
                continue
            if line.startswith("CHECK"):
                continue
            if line.startswith("PRIMARY KEY"):
                pk = re.findall(r"\w+", line)[2:]
                continue
            cm = re.match(r"(\w+)\s+(INTEGER|TEXT|REAL)\b(.*)$", line)
            name, typ, rest = cm.group(1), cm.group(2), cm.group(3)
            notnull = "NOT NULL" in rest
            is_pk = "PRIMARY KEY" in rest
            dm = re.search(r"DEFAULT\s+('[^']*'|[-\w.]+)", rest)
            rm = re.search(
                r"REFERENCES\s+(\w+)\((\w+)\)"
                r"(?:\s+ON DELETE\s+(CASCADE|RESTRICT|SET NULL|NO ACTION))?", rest)
            if rm:
                fks.append((name, rm.group(1), rm.group(2), rm.group(3)))
            cols.append({
                "name": name, "typ": typ, "notnull": notnull or is_pk,
                "pk": is_pk, "auto": "AUTOINCREMENT" in rest,
                "default": dm.group(1) if dm else None,
            })
        tables[tname] = {"cols": cols, "fks": fks, "pk": pk}

    indexes = {}
    for m in re.finditer(
            r"CREATE (UNIQUE )?INDEX (\w+) ON (\w+)\(([^)]*)\)( WHERE [^;]*)?;", schema):
        uniq, tname, cols, where = m.group(1), m.group(3), m.group(4), m.group(5)
        if where:
            continue
        indexes.setdefault(tname, []).append(
            ([c.strip() for c in cols.split(",")], bool(uniq)))
    return tables, indexes


def render(tables, indexes) -> str:
    out = [
        "package com.mexigo.core.data.local.entity",
        "",
        "import androidx.room.ColumnInfo",
        "import androidx.room.Entity",
        "import androidx.room.ForeignKey",
        "import androidx.room.Index",
        "import androidx.room.PrimaryKey",
        "import com.mexigo.core.model.AccountType",
        "import com.mexigo.core.model.AttachmentOwner",
        "import com.mexigo.core.model.ChequeStatus",
        "import com.mexigo.core.model.DocStatus",
        "import com.mexigo.core.model.DocType",
        "import com.mexigo.core.model.PartyType",
        "import com.mexigo.core.model.PaymentDirection",
        "import com.mexigo.core.model.PaymentMode",
        "import com.mexigo.core.model.PaymentStatus",
        "import com.mexigo.core.model.ReminderKind",
        "import com.mexigo.core.model.ReminderState",
        "import com.mexigo.core.model.ResetPolicy",
        "import com.mexigo.core.model.StockMoveKind",
        "import com.mexigo.core.model.SyncOp",
        "import com.mexigo.core.model.SyncState",
        "import com.mexigo.core.model.TaxKind",
        "",
        "/**",
        " * Room entities mirror schema.sql 1:1 (snake_case properties, no name mapping).",
        " * Partial indexes and read-model views live in SchemaExtras; CHECK constraints",
        " * exist only in schema.sql and are enforced by the write path in BillingRepository.",
        " * Regenerate with tools/gen_entities.py; do not hand-edit.",
        " */",
    ]
    for tname, t in tables.items():
        cls = NAMES[tname]
        parts = [f'tableName = "{tname}"']
        if t["pk"] and len(t["pk"]) > 1:
            keys = ", ".join(f'"{p}"' for p in t["pk"])
            parts.append(f"primaryKeys = [{keys}]")
        if t["fks"]:
            lines = []
            for child, parent, pcol, ondel in t["fks"]:
                lines.append(
                    f'        ForeignKey(entity = {NAMES[parent]}::class, '
                    f'parentColumns = ["{pcol}"], childColumns = ["{child}"], '
                    f'onDelete = {ON_DELETE[ondel]})')
            parts.append("foreignKeys = [\n" + ",\n".join(lines) + "\n    ]")
        idx = [
            f'        Index(value = [{", ".join(chr(34) + c + chr(34) for c in cols)}], '
            f'unique = {str(uniq).lower()})'
            for cols, uniq in indexes.get(tname, [])
        ]
        if idx:
            parts.append("indices = [\n" + ",\n".join(idx) + "\n    ]")
        out.append("@Entity(\n    " + ",\n    ".join(parts) + "\n)")
        out.append(f"data class {cls}(")
        props = []
        for c in t["cols"]:
            kt = ENUM_COLUMNS.get((tname, c["name"]), KT[c["typ"]])
            kt += "" if c["notnull"] else "?"
            ann = []
            if c["pk"] and not (t["pk"] and len(t["pk"]) > 1):
                ann.append("@PrimaryKey(autoGenerate = true)" if c["auto"] else "@PrimaryKey")
            if c["default"] is not None:
                ann.append(f'@ColumnInfo(defaultValue = "{c["default"]}")')
            ann.append(f'val {c["name"]}: {kt}')
            props.append("    " + " ".join(ann))
        out.append(",\n".join(props))
        out.append(")\n")
    return "\n".join(out)


def main():
    tables, indexes = parse(open(SCHEMA).read())
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    open(OUT, "w").write(render(tables, indexes))
    print(f"wrote {len(tables)} entities to {OUT}")


if __name__ == "__main__":
    main()
