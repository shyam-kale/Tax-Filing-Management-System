-- ============================================================
-- STORED PROCEDURES & TRIGGERS
-- ============================================================
USE tax_filing_system;

-- Drop existing procedures and triggers (safe re-run)
DROP PROCEDURE IF EXISTS sp_calculate_invoice_totals;
DROP PROCEDURE IF EXISTS sp_submit_tax_return;
DROP PROCEDURE IF EXISTS sp_record_payment;
DROP PROCEDURE IF EXISTS sp_financial_summary;

DROP TRIGGER IF EXISTS trg_invoice_item_after_insert;
DROP TRIGGER IF EXISTS trg_invoice_item_after_update;
DROP TRIGGER IF EXISTS trg_invoice_item_after_delete;
DROP TRIGGER IF EXISTS trg_invoice_audit;
DROP TRIGGER IF EXISTS trg_payment_audit;

DELIMITER $$

-- ============================================================
-- PROCEDURE: Calculate Invoice Totals
-- NOTE: NO transaction here — called from triggers, which
--       cannot contain explicit COMMIT/ROLLBACK.
-- ============================================================
CREATE PROCEDURE sp_calculate_invoice_totals(IN p_invoice_id INT)
BEGIN
    DECLARE v_subtotal   DECIMAL(15,2) DEFAULT 0;
    DECLARE v_tax_amount DECIMAL(15,2) DEFAULT 0;

    SELECT
        IFNULL(SUM(quantity * unit_price), 0),
        IFNULL(SUM(tax_amount), 0)
    INTO v_subtotal, v_tax_amount
    FROM invoice_items
    WHERE invoice_id = p_invoice_id;

    UPDATE invoices
    SET subtotal     = v_subtotal,
        tax_amount   = v_tax_amount,
        total_amount = v_subtotal + v_tax_amount - IFNULL(discount_amount, 0),
        updated_at   = NOW()
    WHERE id = p_invoice_id;
END$$

-- ============================================================
-- PROCEDURE: Submit Tax Return (has its own transaction)
-- ============================================================
CREATE PROCEDURE sp_submit_tax_return(
    IN  p_return_id  INT,
    IN  p_user_id    INT,
    OUT p_result     VARCHAR(100)
)
BEGIN
    DECLARE v_status  VARCHAR(20);
    DECLARE v_user_id INT;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_result = 'ERROR: Transaction failed';
    END;

    START TRANSACTION;

    SELECT status, user_id INTO v_status, v_user_id
    FROM tax_returns WHERE id = p_return_id FOR UPDATE;

    IF v_user_id != p_user_id THEN
        ROLLBACK;
        SET p_result = 'ERROR: Unauthorized';
    ELSEIF v_status NOT IN ('DRAFT','AMENDED') THEN
        ROLLBACK;
        SET p_result = CONCAT('ERROR: Cannot submit a return in status ', IFNULL(v_status,'UNKNOWN'));
    ELSE
        UPDATE tax_returns
        SET status          = 'SUBMITTED',
            submission_date = NOW(),
            updated_at      = NOW()
        WHERE id = p_return_id;

        INSERT INTO audit_logs(user_id, action, table_name, record_id, new_values)
        VALUES (p_user_id, 'SUBMIT_TAX_RETURN', 'tax_returns', p_return_id, 'status=SUBMITTED');

        COMMIT;
        SET p_result = 'SUCCESS';
    END IF;
END$$

-- ============================================================
-- PROCEDURE: Record Payment (has its own transaction)
-- ============================================================
CREATE PROCEDURE sp_record_payment(
    IN  p_user_id        INT,
    IN  p_invoice_id     INT,
    IN  p_amount         DECIMAL(15,2),
    IN  p_method         VARCHAR(50),
    IN  p_reference      VARCHAR(100),
    OUT p_payment_number VARCHAR(50),
    OUT p_result         VARCHAR(100)
)
BEGIN
    DECLARE v_invoice_total DECIMAL(15,2);
    DECLARE v_already_paid  DECIMAL(15,2);
    DECLARE v_seq           INT;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_result = 'ERROR: Transaction failed';
    END;

    START TRANSACTION;

    SELECT total_amount INTO v_invoice_total
    FROM invoices
    WHERE id = p_invoice_id AND user_id = p_user_id FOR UPDATE;

    IF v_invoice_total IS NULL THEN
        ROLLBACK;
        SET p_result = 'ERROR: Invoice not found';
    ELSE
        SELECT IFNULL(SUM(amount), 0) INTO v_already_paid
        FROM payments
        WHERE invoice_id = p_invoice_id AND status = 'COMPLETED';

        IF (v_already_paid + p_amount) > v_invoice_total THEN
            ROLLBACK;
            SET p_result = 'ERROR: Payment exceeds invoice total';
        ELSE
            SELECT COUNT(*) + 1 INTO v_seq FROM payments WHERE user_id = p_user_id;
            SET p_payment_number = CONCAT('PAY-', YEAR(NOW()), '-', LPAD(v_seq, 6, '0'));

            INSERT INTO payments(payment_number, user_id, invoice_id, amount, payment_date,
                                 payment_method, reference_number, status)
            VALUES (p_payment_number, p_user_id, p_invoice_id, p_amount, CURDATE(),
                    p_method, p_reference, 'COMPLETED');

            IF (v_already_paid + p_amount) >= v_invoice_total THEN
                UPDATE invoices SET status = 'PAID', updated_at = NOW()
                WHERE id = p_invoice_id;
            END IF;

            COMMIT;
            SET p_result = 'SUCCESS';
        END IF;
    END IF;
END$$

-- ============================================================
-- PROCEDURE: Generate Financial Summary
-- ============================================================
CREATE PROCEDURE sp_financial_summary(
    IN p_user_id    INT,
    IN p_start_date DATE,
    IN p_end_date   DATE
)
BEGIN
    SELECT 'INCOME' AS category, IFNULL(SUM(i.total_amount), 0) AS amount
    FROM invoices i
    WHERE i.user_id = p_user_id AND i.status = 'PAID'
      AND i.invoice_date BETWEEN p_start_date AND p_end_date

    UNION ALL

    SELECT 'EXPENSES', IFNULL(SUM(e.amount), 0)
    FROM expenses e
    WHERE e.user_id = p_user_id
      AND e.expense_date BETWEEN p_start_date AND p_end_date

    UNION ALL

    SELECT 'TAX_COLLECTED', IFNULL(SUM(i.tax_amount), 0)
    FROM invoices i
    WHERE i.user_id = p_user_id AND i.status = 'PAID'
      AND i.invoice_date BETWEEN p_start_date AND p_end_date

    UNION ALL

    SELECT 'PAYMENTS_MADE', IFNULL(SUM(p.amount), 0)
    FROM payments p
    WHERE p.user_id = p_user_id AND p.status = 'COMPLETED'
      AND p.payment_date BETWEEN p_start_date AND p_end_date;
END$$

DELIMITER ;

-- ============================================================
-- TRIGGERS
-- NOTE: Triggers cannot use explicit COMMIT/ROLLBACK.
--       sp_calculate_invoice_totals has NO transaction block.
-- ============================================================

DELIMITER $$

CREATE TRIGGER trg_invoice_item_after_insert
AFTER INSERT ON invoice_items
FOR EACH ROW
BEGIN
    CALL sp_calculate_invoice_totals(NEW.invoice_id);
END$$

CREATE TRIGGER trg_invoice_item_after_update
AFTER UPDATE ON invoice_items
FOR EACH ROW
BEGIN
    CALL sp_calculate_invoice_totals(NEW.invoice_id);
END$$

CREATE TRIGGER trg_invoice_item_after_delete
AFTER DELETE ON invoice_items
FOR EACH ROW
BEGIN
    CALL sp_calculate_invoice_totals(OLD.invoice_id);
END$$

CREATE TRIGGER trg_invoice_audit
AFTER UPDATE ON invoices
FOR EACH ROW
BEGIN
    IF OLD.status != NEW.status THEN
        INSERT INTO audit_logs(user_id, action, table_name, record_id, old_values, new_values)
        VALUES (NEW.user_id, 'STATUS_CHANGE', 'invoices', NEW.id,
                CONCAT('status=', OLD.status), CONCAT('status=', NEW.status));
    END IF;
END$$

CREATE TRIGGER trg_payment_audit
AFTER INSERT ON payments
FOR EACH ROW
BEGIN
    INSERT INTO audit_logs(user_id, action, table_name, record_id, new_values)
    VALUES (NEW.user_id, 'PAYMENT_RECORDED', 'payments', NEW.id,
            CONCAT('amount=', NEW.amount, ',method=', NEW.payment_method));
END$$

DELIMITER ;
