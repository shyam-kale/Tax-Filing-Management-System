package com.taxsystem.dao;

import com.taxsystem.db.DBConnection;
import com.taxsystem.model.TaxReturn;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TaxReturnDAO {

    public List<TaxReturn> findByUser(int userId) throws SQLException {
        List<TaxReturn> list = new ArrayList<>();
        String sql = "SELECT tr.*, tp.period_name FROM tax_returns tr " +
                     "JOIN tax_periods tp ON tr.period_id = tp.id " +
                     "WHERE tr.user_id = ? ORDER BY tr.created_at DESC";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapReturn(rs));
            }
        }
        return list;
    }

    public TaxReturn findById(int id) throws SQLException {
        String sql = "SELECT tr.*, tp.period_name FROM tax_returns tr " +
                     "JOIN tax_periods tp ON tr.period_id = tp.id WHERE tr.id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapReturn(rs);
            }
        }
        return null;
    }

    public int create(TaxReturn tr) throws SQLException {
        String seq = generateReturnNumber();
        String sql = "INSERT INTO tax_returns(return_number, user_id, period_id, total_income, total_expenses, " +
                     "taxable_income, tax_liability, tax_paid, tax_due, status, notes) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, seq);
            ps.setInt(2, tr.getUserId());
            ps.setInt(3, tr.getPeriodId());
            ps.setBigDecimal(4, tr.getTotalIncome());
            ps.setBigDecimal(5, tr.getTotalExpenses());
            ps.setBigDecimal(6, tr.getTaxableIncome());
            ps.setBigDecimal(7, tr.getTaxLiability());
            ps.setBigDecimal(8, tr.getTaxPaid());
            ps.setBigDecimal(9, tr.getTaxDue());
            ps.setString(10, tr.getStatus() != null ? tr.getStatus() : "DRAFT");
            ps.setString(11, tr.getNotes());
            ps.executeUpdate();
            try (ResultSet ks = ps.getGeneratedKeys()) {
                if (ks.next()) { tr.setReturnNumber(seq); return ks.getInt(1); }
            }
        }
        return -1;
    }

    public void update(TaxReturn tr) throws SQLException {
        String sql = "UPDATE tax_returns SET total_income=?, total_expenses=?, taxable_income=?, " +
                     "tax_liability=?, tax_paid=?, tax_due=?, status=?, notes=?, updated_at=NOW() WHERE id=?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, tr.getTotalIncome());
            ps.setBigDecimal(2, tr.getTotalExpenses());
            ps.setBigDecimal(3, tr.getTaxableIncome());
            ps.setBigDecimal(4, tr.getTaxLiability());
            ps.setBigDecimal(5, tr.getTaxPaid());
            ps.setBigDecimal(6, tr.getTaxDue());
            ps.setString(7, tr.getStatus());
            ps.setString(8, tr.getNotes());
            ps.setInt(9, tr.getId());
            ps.executeUpdate();
        }
    }

    public String submitReturn(int returnId, int userId) throws SQLException {
        String sql = "{CALL sp_submit_tax_return(?, ?, ?)}";
        try (Connection c = DBConnection.getInstance().getConnection();
             CallableStatement cs = c.prepareCall(sql)) {
            cs.setInt(1, returnId);
            cs.setInt(2, userId);
            cs.registerOutParameter(3, Types.VARCHAR);
            cs.execute();
            return cs.getString(3);
        }
    }

    private String generateReturnNumber() throws SQLException {
        String sql = "SELECT COUNT(*)+1 AS seq FROM tax_returns";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return "RTN-" + java.time.Year.now().getValue() + "-" + String.format("%06d", rs.getInt("seq"));
            }
        }
        return "RTN-" + System.currentTimeMillis();
    }

    private TaxReturn mapReturn(ResultSet rs) throws SQLException {
        TaxReturn tr = new TaxReturn();
        tr.setId(rs.getInt("id"));
        tr.setReturnNumber(rs.getString("return_number"));
        tr.setUserId(rs.getInt("user_id"));
        tr.setPeriodId(rs.getInt("period_id"));
        tr.setPeriodName(rs.getString("period_name"));
        tr.setTotalIncome(rs.getBigDecimal("total_income"));
        tr.setTotalExpenses(rs.getBigDecimal("total_expenses"));
        tr.setTaxableIncome(rs.getBigDecimal("taxable_income"));
        tr.setTaxLiability(rs.getBigDecimal("tax_liability"));
        tr.setTaxPaid(rs.getBigDecimal("tax_paid"));
        tr.setTaxDue(rs.getBigDecimal("tax_due"));
        tr.setStatus(rs.getString("status"));
        tr.setSubmissionDate(rs.getTimestamp("submission_date"));
        tr.setNotes(rs.getString("notes"));
        tr.setCreatedAt(rs.getTimestamp("created_at"));
        return tr;
    }
}
