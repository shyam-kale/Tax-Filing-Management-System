package com.taxsystem.dao;

import com.taxsystem.db.DBConnection;
import com.taxsystem.model.Client;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClientDAO {

    public List<Client> findByUser(int userId) throws SQLException {
        List<Client> list = new ArrayList<>();
        String sql = "SELECT * FROM clients WHERE user_id = ? AND is_active = 1 ORDER BY company_name";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapClient(rs));
            }
        }
        return list;
    }

    public Client findById(int id) throws SQLException {
        String sql = "SELECT * FROM clients WHERE id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapClient(rs);
            }
        }
        return null;
    }

    public int create(Client cl) throws SQLException {
        String sql = "INSERT INTO clients(user_id, company_name, contact_name, email, phone, address, tax_id, gst_number, pan_number) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cl.getUserId());
            ps.setString(2, cl.getCompanyName());
            ps.setString(3, cl.getContactName());
            ps.setString(4, cl.getEmail());
            ps.setString(5, cl.getPhone());
            ps.setString(6, cl.getAddress());
            ps.setString(7, cl.getTaxId());
            ps.setString(8, cl.getGstNumber());
            ps.setString(9, cl.getPanNumber());
            ps.executeUpdate();
            try (ResultSet ks = ps.getGeneratedKeys()) {
                if (ks.next()) return ks.getInt(1);
            }
        }
        return -1;
    }

    public void update(Client cl) throws SQLException {
        String sql = "UPDATE clients SET company_name=?, contact_name=?, email=?, phone=?, address=?, tax_id=?, gst_number=?, pan_number=? WHERE id=?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cl.getCompanyName());
            ps.setString(2, cl.getContactName());
            ps.setString(3, cl.getEmail());
            ps.setString(4, cl.getPhone());
            ps.setString(5, cl.getAddress());
            ps.setString(6, cl.getTaxId());
            ps.setString(7, cl.getGstNumber());
            ps.setString(8, cl.getPanNumber());
            ps.setInt(9, cl.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "UPDATE clients SET is_active = 0 WHERE id = ?";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Client mapClient(ResultSet rs) throws SQLException {
        Client cl = new Client();
        cl.setId(rs.getInt("id"));
        cl.setUserId(rs.getInt("user_id"));
        cl.setCompanyName(rs.getString("company_name"));
        cl.setContactName(rs.getString("contact_name"));
        cl.setEmail(rs.getString("email"));
        cl.setPhone(rs.getString("phone"));
        cl.setAddress(rs.getString("address"));
        cl.setTaxId(rs.getString("tax_id"));
        cl.setGstNumber(rs.getString("gst_number"));
        cl.setPanNumber(rs.getString("pan_number"));
        cl.setActive(rs.getInt("is_active") == 1);
        cl.setCreatedAt(rs.getTimestamp("created_at"));
        return cl;
    }
}
