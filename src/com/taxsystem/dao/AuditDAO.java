package com.taxsystem.dao;

import com.taxsystem.db.DBConnection;
import com.taxsystem.model.AuditLog;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuditDAO {

    public void log(Integer userId, String action, String table, String recordId,
                    String oldVals, String newVals, String ip) {
        String sql = "INSERT INTO audit_logs(user_id, action, table_name, record_id, old_values, new_values, ip_address) VALUES (?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) ps.setInt(1, userId); else ps.setNull(1, Types.INTEGER);
            ps.setString(2, action);
            ps.setString(3, table);
            ps.setString(4, recordId);
            ps.setString(5, oldVals);
            ps.setString(6, newVals);
            ps.setString(7, ip);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[AuditDAO] Failed to write audit log: " + e.getMessage());
        }
    }

    public List<AuditLog> findRecent(int limit) throws SQLException {
        List<AuditLog> list = new ArrayList<>();
        String sql = "SELECT al.*, u.username FROM audit_logs al " +
                     "LEFT JOIN users u ON al.user_id = u.id " +
                     "ORDER BY al.timestamp DESC LIMIT ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapLog(rs));
            }
        }
        return list;
    }

    public List<AuditLog> findByUser(int userId, int limit) throws SQLException {
        List<AuditLog> list = new ArrayList<>();
        String sql = "SELECT al.*, u.username FROM audit_logs al " +
                     "LEFT JOIN users u ON al.user_id = u.id " +
                     "WHERE al.user_id = ? ORDER BY al.timestamp DESC LIMIT ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapLog(rs));
            }
        }
        return list;
    }

    private AuditLog mapLog(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setId(rs.getLong("id"));
        int uid = rs.getInt("user_id");
        if (!rs.wasNull()) log.setUserId(uid);
        log.setUsername(rs.getString("username"));
        log.setAction(rs.getString("action"));
        log.setTableName(rs.getString("table_name"));
        log.setRecordId(rs.getString("record_id"));
        log.setOldValues(rs.getString("old_values"));
        log.setNewValues(rs.getString("new_values"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setTimestamp(rs.getTimestamp("timestamp"));
        return log;
    }
}
