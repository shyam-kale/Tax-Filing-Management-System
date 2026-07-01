package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.taxsystem.dao.AuditDAO;
import com.taxsystem.dao.UserDAO;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;
import com.taxsystem.util.SessionManager;

import java.io.IOException;
import java.sql.SQLException;

public abstract class BaseHandler implements HttpHandler {

    protected final UserDAO userDAO   = new UserDAO();
    protected final AuditDAO auditDAO = new AuditDAO();

    @Override
    public void handle(HttpExchange ex) throws IOException {
        // Handle CORS preflight
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
            ex.sendResponseHeaders(204, -1);
            return;
        }
        try {
            process(ex);
        } catch (Exception e) {
            e.printStackTrace();
            try { ResponseUtil.sendJson(ex, 500, "{\"success\":false,\"message\":\"Internal server error\"}"); }
            catch (IOException ignored) {}
        }
    }

    protected abstract void process(HttpExchange ex) throws IOException, SQLException;

    protected User getAuthenticatedUser(HttpExchange ex) throws SQLException {
        String token = RequestParser.getToken(ex);
        if (token == null) return null;
        Integer userId = SessionManager.getUserIdFromToken(token);
        if (userId == null) return null;
        return userDAO.findById(userId);
    }

    protected boolean requireAuth(HttpExchange ex) throws IOException, SQLException {
        User u = getAuthenticatedUser(ex);
        if (u == null) {
            ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}");
            return false;
        }
        return true;
    }

    protected String clientIp(HttpExchange ex) {
        String forwarded = ex.getRequestHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null) return forwarded.split(",")[0].trim();
        return ex.getRemoteAddress().getAddress().getHostAddress();
    }
}
