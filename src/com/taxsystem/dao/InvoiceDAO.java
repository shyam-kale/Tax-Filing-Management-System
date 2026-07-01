package com.taxsystem.dao;

import com.taxsystem.db.DBConnection;
import com.taxsystem.model.Invoice;
import com.taxsystem.model.InvoiceItem;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class InvoiceDAO {

    public List<Invoice> findByUser(int userId) throws SQLException {
        List<Invoice> list = new ArrayList<>();
        String sql = "SELECT i.*, c.company_name FROM invoices i " +
                     "JOIN clients c ON i.client_id = c.id " +
                     "WHERE i.user_id = ? ORDER BY i.invoice_date DESC";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapInvoice(rs));
            }
        }
        return list;
    }

    public Invoice findById(int id) throws SQLException {
        String sql = "SELECT i.*, c.company_name FROM invoices i " +
                     "JOIN clients c ON i.client_id = c.id WHERE i.id = ?";
        Invoice inv = null;
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) inv = mapInvoice(rs);
            }
        }
        if (inv != null) {
            inv.setItems(findItems(id));
        }
        return inv;
    }

    public List<InvoiceItem> findItems(int invoiceId) throws SQLException {
        List<InvoiceItem> items = new ArrayList<>();
        String sql = "SELECT ii.*, tc.name AS tax_cat_name FROM invoice_items ii " +
                     "LEFT JOIN tax_categories tc ON ii.tax_category_id = tc.id " +
                     "WHERE ii.invoice_id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) items.add(mapItem(rs));
            }
        }
        return items;
    }

    public int create(Invoice inv) throws SQLException {
        String sql = "INSERT INTO invoices(invoice_number, user_id, client_id, invoice_date, due_date, discount_amount, status, notes) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getInstance().getConnection()) {
            conn.setAutoCommit(false);
            try {
                int invId;
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, inv.getInvoiceNumber());
                    ps.setInt(2, inv.getUserId());
                    ps.setInt(3, inv.getClientId());
                    ps.setDate(4, inv.getInvoiceDate());
                    ps.setDate(5, inv.getDueDate());
                    ps.setBigDecimal(6, inv.getDiscountAmount());
                    ps.setString(7, inv.getStatus() != null ? inv.getStatus() : "DRAFT");
                    ps.setString(8, inv.getNotes());
                    ps.executeUpdate();
                    try (ResultSet ks = ps.getGeneratedKeys()) {
                        ks.next();
                        invId = ks.getInt(1);
                    }
                }
                // Insert items one by one (triggers fire per row; batch + transaction causes conflict)
                String itemSql = "INSERT INTO invoice_items(invoice_id, description, quantity, unit_price, tax_category_id, tax_rate, tax_amount, line_total) " +
                                 "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ips = conn.prepareStatement(itemSql)) {
                    for (InvoiceItem item : inv.getItems()) {
                        item.calculate();
                        ips.setInt(1, invId);
                        ips.setString(2, item.getDescription());
                        ips.setBigDecimal(3, item.getQuantity());
                        ips.setBigDecimal(4, item.getUnitPrice());
                        if (item.getTaxCategoryId() > 0)
                            ips.setInt(5, item.getTaxCategoryId());
                        else
                            ips.setNull(5, Types.INTEGER);
                        ips.setBigDecimal(6, item.getTaxRate());
                        ips.setBigDecimal(7, item.getTaxAmount());
                        ips.setBigDecimal(8, item.getLineTotal());
                        ips.executeUpdate();  // one at a time — triggers fire safely
                    }
                }
                conn.commit();
                return invId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void updateStatus(int id, String status) throws SQLException {
        String sql = "UPDATE invoices SET status = ?, updated_at = NOW() WHERE id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void markOverdue() throws SQLException {
        String sql = "UPDATE invoices SET status='OVERDUE' WHERE due_date < CURDATE() AND status='SENT'";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    public List<Invoice> findAll() throws SQLException {
        List<Invoice> list = new ArrayList<>();
        String sql = "SELECT i.*, c.company_name FROM invoices i JOIN clients c ON i.client_id = c.id ORDER BY i.created_at DESC";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapInvoice(rs));
        }
        return list;
    }

    private Invoice mapInvoice(ResultSet rs) throws SQLException {
        Invoice inv = new Invoice();
        inv.setId(rs.getInt("id"));
        inv.setInvoiceNumber(rs.getString("invoice_number"));
        inv.setUserId(rs.getInt("user_id"));
        inv.setClientId(rs.getInt("client_id"));
        inv.setClientName(rs.getString("company_name"));
        inv.setInvoiceDate(rs.getDate("invoice_date"));
        inv.setDueDate(rs.getDate("due_date"));
        inv.setSubtotal(rs.getBigDecimal("subtotal"));
        inv.setTaxAmount(rs.getBigDecimal("tax_amount"));
        inv.setDiscountAmount(rs.getBigDecimal("discount_amount"));
        inv.setTotalAmount(rs.getBigDecimal("total_amount"));
        inv.setStatus(rs.getString("status"));
        inv.setNotes(rs.getString("notes"));
        inv.setCreatedAt(rs.getTimestamp("created_at"));
        return inv;
    }

    private InvoiceItem mapItem(ResultSet rs) throws SQLException {
        InvoiceItem it = new InvoiceItem();
        it.setId(rs.getInt("id"));
        it.setInvoiceId(rs.getInt("invoice_id"));
        it.setDescription(rs.getString("description"));
        it.setQuantity(rs.getBigDecimal("quantity"));
        it.setUnitPrice(rs.getBigDecimal("unit_price"));
        it.setTaxCategoryId(rs.getInt("tax_category_id"));
        it.setTaxCategoryName(rs.getString("tax_cat_name"));
        it.setTaxRate(rs.getBigDecimal("tax_rate"));
        it.setTaxAmount(rs.getBigDecimal("tax_amount"));
        it.setLineTotal(rs.getBigDecimal("line_total"));
        return it;
    }
}
