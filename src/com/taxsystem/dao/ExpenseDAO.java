package com.taxsystem.dao;

import com.taxsystem.db.DBConnection;
import com.taxsystem.model.Expense;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExpenseDAO {

    public List<Expense> findByUser(int userId) throws SQLException {
        List<Expense> list = new ArrayList<>();
        String sql = "SELECT e.*, ec.name AS cat_name FROM expenses e " +
                     "JOIN expense_categories ec ON e.category_id = ec.id " +
                     "WHERE e.user_id = ? ORDER BY e.expense_date DESC";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapExpense(rs));
            }
        }
        return list;
    }

    public Expense findById(int id) throws SQLException {
        String sql = "SELECT e.*, ec.name AS cat_name FROM expenses e " +
                     "JOIN expense_categories ec ON e.category_id = ec.id WHERE e.id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapExpense(rs);
            }
        }
        return null;
    }

    public int create(Expense e) throws SQLException {
        String sql = "INSERT INTO expenses(user_id, category_id, description, amount, tax_amount, expense_date, reference_number) " +
                     "VALUES (?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, e.getUserId());
            ps.setInt(2, e.getCategoryId());
            ps.setString(3, e.getDescription());
            ps.setBigDecimal(4, e.getAmount());
            ps.setBigDecimal(5, e.getTaxAmount());
            ps.setDate(6, e.getExpenseDate());
            ps.setString(7, e.getReferenceNumber());
            ps.executeUpdate();
            try (ResultSet ks = ps.getGeneratedKeys()) {
                if (ks.next()) return ks.getInt(1);
            }
        }
        return -1;
    }

    public void update(Expense e) throws SQLException {
        String sql = "UPDATE expenses SET category_id=?, description=?, amount=?, tax_amount=?, expense_date=?, reference_number=? WHERE id=?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, e.getCategoryId());
            ps.setString(2, e.getDescription());
            ps.setBigDecimal(3, e.getAmount());
            ps.setBigDecimal(4, e.getTaxAmount());
            ps.setDate(5, e.getExpenseDate());
            ps.setString(6, e.getReferenceNumber());
            ps.setInt(7, e.getId());
            ps.executeUpdate();
        }
    }

    public void approve(int id) throws SQLException {
        String sql = "UPDATE expenses SET is_approved=1 WHERE id=?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM expenses WHERE id=?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public List<Object[]> getCategories() throws SQLException {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT id, name FROM expense_categories ORDER BY name";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(new Object[]{rs.getInt("id"), rs.getString("name")});
        }
        return list;
    }

    private Expense mapExpense(ResultSet rs) throws SQLException {
        Expense e = new Expense();
        e.setId(rs.getInt("id"));
        e.setUserId(rs.getInt("user_id"));
        e.setCategoryId(rs.getInt("category_id"));
        e.setCategoryName(rs.getString("cat_name"));
        e.setDescription(rs.getString("description"));
        e.setAmount(rs.getBigDecimal("amount"));
        e.setTaxAmount(rs.getBigDecimal("tax_amount"));
        e.setExpenseDate(rs.getDate("expense_date"));
        e.setReferenceNumber(rs.getString("reference_number"));
        e.setApproved(rs.getInt("is_approved") == 1);
        e.setCreatedAt(rs.getTimestamp("created_at"));
        return e;
    }
}
