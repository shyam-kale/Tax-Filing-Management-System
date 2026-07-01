package com.taxsystem.dao;

import com.taxsystem.db.DBConnection;
import com.taxsystem.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public User findByUsernameAndPassword(String username, String password) throws SQLException {
        String sql = "SELECT u.*, r.name AS role_name FROM users u " +
                     "JOIN roles r ON u.role_id = r.id " +
                     "WHERE u.username = ? AND u.password_hash = SHA2(?, 256) AND u.is_active = 1";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapUser(rs);
            }
        }
        return null;
    }

    public User findById(int id) throws SQLException {
        String sql = "SELECT u.*, r.name AS role_name FROM users u " +
                     "JOIN roles r ON u.role_id = r.id WHERE u.id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapUser(rs);
            }
        }
        return null;
    }

    public List<User> findAll() throws SQLException {
        List<User> list = new ArrayList<>();
        String sql = "SELECT u.*, r.name AS role_name FROM users u JOIN roles r ON u.role_id = r.id ORDER BY u.created_at DESC";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapUser(rs));
        }
        return list;
    }

    public int create(User u) throws SQLException {
        String sql = "INSERT INTO users(username, password_hash, email, full_name, role_id, business_name, tax_id, phone, address) " +
                     "VALUES (?, SHA2(?, 256), ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());  // raw password passed here
            ps.setString(3, u.getEmail());
            ps.setString(4, u.getFullName());
            ps.setInt(5, u.getRoleId());
            ps.setString(6, u.getBusinessName());
            ps.setString(7, u.getTaxId());
            ps.setString(8, u.getPhone());
            ps.setString(9, u.getAddress());
            ps.executeUpdate();
            try (ResultSet ks = ps.getGeneratedKeys()) {
                if (ks.next()) return ks.getInt(1);
            }
        }
        return -1;
    }

    public void update(User u) throws SQLException {
        String sql = "UPDATE users SET email=?, full_name=?, business_name=?, tax_id=?, phone=?, address=?, role_id=? WHERE id=?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getEmail());
            ps.setString(2, u.getFullName());
            ps.setString(3, u.getBusinessName());
            ps.setString(4, u.getTaxId());
            ps.setString(5, u.getPhone());
            ps.setString(6, u.getAddress());
            ps.setInt(7, u.getRoleId());
            ps.setInt(8, u.getId());
            ps.executeUpdate();
        }
    }

    public void updateLastLogin(int userId) throws SQLException {
        String sql = "UPDATE users SET last_login = NOW() WHERE id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    public void setActive(int userId, boolean active) throws SQLException {
        String sql = "UPDATE users SET is_active = ? WHERE id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setEmail(rs.getString("email"));
        u.setFullName(rs.getString("full_name"));
        u.setRoleId(rs.getInt("role_id"));
        u.setRoleName(rs.getString("role_name"));
        u.setBusinessName(rs.getString("business_name"));
        u.setTaxId(rs.getString("tax_id"));
        u.setPhone(rs.getString("phone"));
        u.setAddress(rs.getString("address"));
        u.setActive(rs.getInt("is_active") == 1);
        u.setLastLogin(rs.getTimestamp("last_login"));
        u.setCreatedAt(rs.getTimestamp("created_at"));
        return u;
    }
}
