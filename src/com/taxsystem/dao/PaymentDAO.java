package com.taxsystem.dao;

import com.taxsystem.db.DBConnection;
import com.taxsystem.model.Payment;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PaymentDAO {

    public List<Payment> findByUser(int userId) throws SQLException {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT p.*, i.invoice_number FROM payments p " +
                     "LEFT JOIN invoices i ON p.invoice_id = i.id " +
                     "WHERE p.user_id = ? ORDER BY p.payment_date DESC";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapPayment(rs));
            }
        }
        return list;
    }

    public Payment findById(int id) throws SQLException {
        String sql = "SELECT p.*, i.invoice_number FROM payments p " +
                     "LEFT JOIN invoices i ON p.invoice_id = i.id WHERE p.id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapPayment(rs);
            }
        }
        return null;
    }

    /** Calls stored procedure for safe payment recording with transaction */
    public String[] recordPayment(int userId, int invoiceId, java.math.BigDecimal amount,
                                   String method, String reference) throws SQLException {
        String sql = "{CALL sp_record_payment(?, ?, ?, ?, ?, ?, ?)}";
        try (Connection c = DBConnection.getInstance().getConnection();
             CallableStatement cs = c.prepareCall(sql)) {
            cs.setInt(1, userId);
            cs.setInt(2, invoiceId);
            cs.setBigDecimal(3, amount);
            cs.setString(4, method);
            cs.setString(5, reference);
            cs.registerOutParameter(6, Types.VARCHAR);  // payment_number
            cs.registerOutParameter(7, Types.VARCHAR);  // result
            cs.execute();
            return new String[]{ cs.getString(6), cs.getString(7) };
        }
    }

    public int create(Payment p) throws SQLException {
        String sql = "INSERT INTO payments(payment_number, user_id, invoice_id, tax_return_id, amount, " +
                     "payment_date, payment_method, reference_number, status, notes) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getPaymentNumber());
            ps.setInt(2, p.getUserId());
            if (p.getInvoiceId() != null) ps.setInt(3, p.getInvoiceId()); else ps.setNull(3, Types.INTEGER);
            if (p.getTaxReturnId() != null) ps.setInt(4, p.getTaxReturnId()); else ps.setNull(4, Types.INTEGER);
            ps.setBigDecimal(5, p.getAmount());
            ps.setDate(6, p.getPaymentDate());
            ps.setString(7, p.getPaymentMethod());
            ps.setString(8, p.getReferenceNumber());
            ps.setString(9, p.getStatus() != null ? p.getStatus() : "COMPLETED");
            ps.setString(10, p.getNotes());
            ps.executeUpdate();
            try (ResultSet ks = ps.getGeneratedKeys()) {
                if (ks.next()) return ks.getInt(1);
            }
        }
        return -1;
    }

    private Payment mapPayment(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(rs.getInt("id"));
        p.setPaymentNumber(rs.getString("payment_number"));
        p.setUserId(rs.getInt("user_id"));
        int invId = rs.getInt("invoice_id");
        if (!rs.wasNull()) p.setInvoiceId(invId);
        p.setInvoiceNumber(rs.getString("invoice_number"));
        int retId = rs.getInt("tax_return_id");
        if (!rs.wasNull()) p.setTaxReturnId(retId);
        p.setAmount(rs.getBigDecimal("amount"));
        p.setPaymentDate(rs.getDate("payment_date"));
        p.setPaymentMethod(rs.getString("payment_method"));
        p.setReferenceNumber(rs.getString("reference_number"));
        p.setStatus(rs.getString("status"));
        p.setNotes(rs.getString("notes"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        return p;
    }
}
