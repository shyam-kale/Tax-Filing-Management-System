-- ============================================================
-- SEED DATA
-- ============================================================
USE tax_filing_system;

-- Roles
INSERT IGNORE INTO roles(name, description) VALUES
('ADMIN',      'System administrator with full access'),
('ACCOUNTANT', 'Manages financials, invoices, and tax returns'),
('MANAGER',    'Reviews reports and approves expenses'),
('VIEWER',     'Read-only access to reports');

-- Default Admin user (password: Admin@123)
-- SHA-256 of "Admin@123" = a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3
-- We store a simple SHA2 hash; real apps use bcrypt (handled in Java layer)
INSERT IGNORE INTO users(username, password_hash, email, full_name, role_id, business_name, tax_id, is_active)
VALUES ('admin', SHA2('Admin@123', 256), 'admin@taxsystem.com', 'System Administrator', 1, 'TaxSystem Corp', 'ADMIN-001', 1);

INSERT IGNORE INTO users(username, password_hash, email, full_name, role_id, business_name, tax_id, is_active)
VALUES ('accountant1', SHA2('Acc@1234', 256), 'accountant@taxsystem.com', 'John Accountant', 2, 'ABC Enterprises', 'TAX-20001', 1);

INSERT IGNORE INTO users(username, password_hash, email, full_name, role_id, business_name, tax_id, is_active)
VALUES ('manager1', SHA2('Mgr@1234', 256), 'manager@taxsystem.com', 'Sarah Manager', 3, 'ABC Enterprises', 'TAX-20001', 1);

-- Tax Categories (GST slabs)
INSERT IGNORE INTO tax_categories(name, code, rate, description) VALUES
('Exempt',    'GST-0',   0.00,  'GST Exempt items'),
('GST 5%',    'GST-5',   5.00,  'Essential goods and services'),
('GST 12%',   'GST-12',  12.00, 'Standard goods'),
('GST 18%',   'GST-18',  18.00, 'Standard services and goods'),
('GST 28%',   'GST-28',  28.00, 'Luxury goods');

-- Expense Categories
INSERT IGNORE INTO expense_categories(name, description, is_tax_deductible) VALUES
('Office Supplies',     'Pens, paper, stationery',        1),
('Travel',              'Business travel expenses',        1),
('Software',            'SaaS subscriptions and licenses', 1),
('Utilities',           'Electricity, internet, water',    1),
('Salaries',            'Employee wages',                  1),
('Marketing',           'Ads and promotions',              1),
('Rent',                'Office rent',                     1),
('Miscellaneous',       'Other expenses',                  0);

-- Tax Periods (Quarterly)
INSERT IGNORE INTO tax_periods(period_name, start_date, end_date, filing_deadline, tax_year, quarter) VALUES
('Q1 FY2025', '2025-01-01', '2025-03-31', '2025-04-30', 2025, 1),
('Q2 FY2025', '2025-04-01', '2025-06-30', '2025-07-31', 2025, 2),
('Q3 FY2025', '2025-07-01', '2025-09-30', '2025-10-31', 2025, 3),
('Q4 FY2025', '2025-10-01', '2025-12-31', '2026-01-31', 2025, 4),
('Q1 FY2026', '2026-01-01', '2026-03-31', '2026-04-30', 2026, 1),
('Q2 FY2026', '2026-04-01', '2026-06-30', '2026-07-31', 2026, 2);
