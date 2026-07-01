package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.db.DBConnection;
import com.taxsystem.model.User;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.sql.*;

public class TaxCategoryHandler extends BaseHandler {

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}"); return; }

        String path = ex.getRequestURI().getPath();
        if ("/api/tax-categories".equals(path) && "GET".equalsIgnoreCase(ex.getRequestMethod())) {
            listCategories(ex);
        } else {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found\"}");
        }
    }

    private void listCategories(HttpExchange ex) throws IOException, SQLException {
        StringBuilder sb = new StringBuilder("[");
        String sql = "SELECT id, name, code, rate FROM tax_categories WHERE is_active=1 ORDER BY rate";
        try (Connection c = DBConnection.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                sb.append("{\"id\":").append(rs.getInt("id"))
                  .append(",\"name\":\"").append(esc(rs.getString("name")))
                  .append("\",\"code\":\"").append(esc(rs.getString("code")))
                  .append("\",\"rate\":").append(rs.getDouble("rate")).append("}");
                first = false;
            }
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private String esc(String s) { return s == null ? "" : s.replace("\\","\\\\").replace("\"","\\\""); }
}
