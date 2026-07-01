package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class UserHandler extends BaseHandler {

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}"); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if ("/api/users".equals(path)) {
            if (!user.isAdmin()) { ResponseUtil.sendJson(ex, 403, "{\"success\":false,\"message\":\"Admin only\"}"); return; }
            if ("GET".equalsIgnoreCase(method))  listUsers(ex, user);
            else if ("POST".equalsIgnoreCase(method)) createUser(ex, user);
        } else if (path.matches("/api/users/\\d+")) {
            int id = Integer.parseInt(path.replaceAll(".*/", ""));
            if ("GET".equalsIgnoreCase(method))    getUser(ex, user, id);
            else if ("PUT".equalsIgnoreCase(method))    updateUser(ex, user, id);
            else if ("DELETE".equalsIgnoreCase(method)) toggleUser(ex, user, id);
        } else if ("/api/roles".equals(path)) {
            listRoles(ex);
        } else {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found\"}");
        }
    }

    private void listUsers(HttpExchange ex, User actor) throws IOException, SQLException {
        List<User> users = userDAO.findAll();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < users.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(userToJson(users.get(i)));
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private void getUser(HttpExchange ex, User actor, int id) throws IOException, SQLException {
        // Users can view their own profile; admins can view any
        if (!actor.isAdmin() && actor.getId() != id) {
            ResponseUtil.sendJson(ex, 403, "{\"success\":false,\"message\":\"Forbidden\"}"); return;
        }
        User u = userDAO.findById(id);
        if (u == null) { ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"User not found\"}"); return; }
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + userToJson(u) + "}");
    }

    private void createUser(HttpExchange ex, User actor) throws IOException, SQLException {
        Map<String, String> p = RequestParser.parseBody(ex);
        if (p.get("username") == null || p.get("password") == null || p.get("email") == null) {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"username, password, email required\"}"); return;
        }
        User u = new User();
        u.setUsername(p.get("username"));
        u.setPasswordHash(p.get("password")); // raw — hashed by SHA2 in SQL
        u.setEmail(p.get("email"));
        u.setFullName(p.getOrDefault("fullName", p.get("username")));
        u.setRoleId(Integer.parseInt(p.getOrDefault("roleId", "4")));
        u.setBusinessName(p.getOrDefault("businessName", ""));
        u.setTaxId(p.getOrDefault("taxId", ""));
        u.setPhone(p.getOrDefault("phone", ""));
        u.setAddress(p.getOrDefault("address", ""));
        int newId = userDAO.create(u);
        auditDAO.log(actor.getId(), "CREATE_USER", "users", String.valueOf(newId), null, "username=" + u.getUsername(), clientIp(ex));
        ResponseUtil.sendJson(ex, 201, "{\"success\":true,\"id\":" + newId + "}");
    }

    private void updateUser(HttpExchange ex, User actor, int id) throws IOException, SQLException {
        if (!actor.isAdmin() && actor.getId() != id) {
            ResponseUtil.sendJson(ex, 403, "{\"success\":false,\"message\":\"Forbidden\"}"); return;
        }
        User existing = userDAO.findById(id);
        if (existing == null) { ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"User not found\"}"); return; }
        Map<String, String> p = RequestParser.parseBody(ex);
        if (p.containsKey("email"))        existing.setEmail(p.get("email"));
        if (p.containsKey("fullName"))     existing.setFullName(p.get("fullName"));
        if (p.containsKey("businessName")) existing.setBusinessName(p.get("businessName"));
        if (p.containsKey("taxId"))        existing.setTaxId(p.get("taxId"));
        if (p.containsKey("phone"))        existing.setPhone(p.get("phone"));
        if (p.containsKey("address"))      existing.setAddress(p.get("address"));
        if (actor.isAdmin() && p.containsKey("roleId")) existing.setRoleId(Integer.parseInt(p.get("roleId")));
        userDAO.update(existing);
        auditDAO.log(actor.getId(), "UPDATE_USER", "users", String.valueOf(id), null, null, clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"User updated\"}");
    }

    private void toggleUser(HttpExchange ex, User actor, int id) throws IOException, SQLException {
        if (!actor.isAdmin()) { ResponseUtil.sendJson(ex, 403, "{\"success\":false,\"message\":\"Admin only\"}"); return; }
        User existing = userDAO.findById(id);
        if (existing == null) { ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"User not found\"}"); return; }
        boolean newState = !existing.isActive();
        userDAO.setActive(id, newState);
        auditDAO.log(actor.getId(), newState ? "ACTIVATE_USER" : "DEACTIVATE_USER", "users", String.valueOf(id), null, null, clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"User " + (newState ? "activated" : "deactivated") + "\"}");
    }

    private void listRoles(HttpExchange ex) throws IOException, SQLException {
        StringBuilder sb = new StringBuilder("[");
        try (java.sql.Connection c = com.taxsystem.db.DBConnection.getInstance().getConnection();
             java.sql.PreparedStatement ps = c.prepareStatement("SELECT id, name FROM roles ORDER BY id");
             java.sql.ResultSet rs = ps.executeQuery()) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                sb.append("{\"id\":").append(rs.getInt("id")).append(",\"name\":\"").append(esc(rs.getString("name"))).append("\"}");
                first = false;
            }
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private String userToJson(User u) {
        return "{" +
            "\"id\":"           + u.getId()   + "," +
            "\"username\":\""   + esc(u.getUsername())   + "\"," +
            "\"email\":\""      + esc(u.getEmail())      + "\"," +
            "\"fullName\":\""   + esc(u.getFullName())   + "\"," +
            "\"roleName\":\""   + esc(u.getRoleName())   + "\"," +
            "\"roleId\":"       + u.getRoleId()           + "," +
            "\"businessName\":\"" + esc(safeStr(u.getBusinessName())) + "\"," +
            "\"taxId\":\""      + esc(safeStr(u.getTaxId()))    + "\"," +
            "\"phone\":\""      + esc(safeStr(u.getPhone()))    + "\"," +
            "\"isActive\":"     + u.isActive()           + "," +
            "\"lastLogin\":"    + (u.getLastLogin() != null ? "\"" + u.getLastLogin() + "\"" : "null") + "," +
            "\"createdAt\":\""  + u.getCreatedAt() + "\"" +
            "}";
    }

    private String esc(String s)     { return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private String safeStr(String s) { return s == null ? "" : s; }
}
