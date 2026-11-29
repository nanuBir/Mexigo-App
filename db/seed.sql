-- Mexigo global seed data (no firm required).
-- Firm-scoped defaults (units, tax rates, accounts, numbering) are created by
-- FirmBootstrap when a company/firm is created, because every row needs firm_id.

INSERT INTO settings (setting_key, value, updated_at) VALUES
  ('app.schema_version',        '1',       0),
  ('app.currency',              'INR',     0),
  ('app.locale',                'en-IN',   0),
  ('app.theme',                 'system',  0),
  ('app.brand_color',           '#00C853', 0),
  ('invoice.default_theme',     'classic', 0),
  ('invoice.show_logo',         '1',       0),
  ('invoice.show_signature',    '1',       0),
  ('invoice.round_off',         '1',       0),
  ('invoice.terms',             'Goods once sold will not be taken back.', 0),
  ('tax.enabled',               '1',       0),
  ('tax.default_mode',          'exclusive', 0),
  ('stock.enabled',             '1',       0),
  ('stock.allow_negative',      '0',       0),
  ('numbering.reset',           'never',   0),
  ('payment.reminder_days',     '3',       0),
  ('backup.auto',               '1',       0),
  ('backup.drive',              '0',       0),
  ('pdf.page_size',             'A4',      0);

INSERT INTO hsn_codes (code, description, default_rate_bp) VALUES
  ('0401', 'Milk and cream',                     0),
  ('1006', 'Rice',                               0),
  ('1701', 'Cane or beet sugar',                 500),
  ('1905', 'Bread, pastry, cakes, biscuits',     1800),
  ('3004', 'Medicaments, retail packs',          1200),
  ('3401', 'Soap; organic surface-active products', 1800),
  ('4820', 'Registers, account books, note books', 1800),
  ('6109', 'T-shirts, singlets and vests, knitted', 500),
  ('7308', 'Structures of iron or steel',        1800),
  ('8471', 'Computers and data-processing units', 1800),
  ('8517', 'Telephones and smartphones',         1800),
  ('9403', 'Other furniture',                    1800),
  ('9983', 'Professional, technical and business services', 1800);
