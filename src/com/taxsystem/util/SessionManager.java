package com.taxsystem.util;

import com.taxsystem.db.DBConnection;
import com.taxsystem.model.User;

import java.security.SecureRandom;
import java.sql.*;
import java.util.Base64;

/**
 * Token-based session management stored in MySQL sessions table.
 */
public class SessionManager {

    private static final int SESSION_HOURS = 8;
    private static final SecureRandom RNG  = new SecureRandom();

    public static String createSession(int userId, String ip) throws SQLException {
        // Clean expired sessions first
        cleanExpired();
        // Generate cryptographically random token
        byte[] bytes = new byte[32];
        RNG.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        String sql = "INSERT INTO sessions(id, user_id, expires_at, ip_address) VALUES (?, ?, DATE_ADD(NOW(), INTERVAL ? HOUR), ?)";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, token);
            ps.setInt(2, userId);
            ps.setInt(3, SESSION_HOURS);
            ps.setString(4, ip);
            ps.executeUpdate();
        }
        return token;
    }

    public static Integer getUserIdFromToken(String token) throws SQLException {
        if (token == null || token.isBlank()) return null;
        String sql = "SELECT user_id FROM sessions WHERE id = ? AND expires_at > NOW()";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("user_id");
            }
        }
        return null;
    }

    public static void invalidate(String token) throws SQLException {
        String sql = "DELETE FROM sessions WHERE id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, token);
            ps.executeUpdate();
        }
    }

    private static void cleanExpired() {
        String sql = "DELETE FROM sessions WHERE expires_at < NOW()";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }
}
