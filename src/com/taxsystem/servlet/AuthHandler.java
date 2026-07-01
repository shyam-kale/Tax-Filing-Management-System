package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;
import com.taxsystem.util.SessionManager;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

public class AuthHandler extends BaseHandler {

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if ("/api/auth/login".equals(path) && "POST".equalsIgnoreCase(method)) {
            handleLogin(ex);
        } else if ("/api/auth/logout".equals(path) && "POST".equalsIgnoreCase(method)) {
            handleLogout(ex);
        } else if ("/api/auth/me".equals(path) && "GET".equalsIgnoreCase(method)) {
            handleMe(ex);
        } else {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found\"}");
        }
    }

    private void handleLogin(HttpExchange ex) throws IOException, SQLException {
        Map<String, String> params = RequestParser.parseBody(ex);
        String username = params.get("username");
        String password = params.get("password");

        if (username == null || password == null || username.isBlank() || password.isBlank()) {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"Username and password required\"}");
            return;
        }

        User user = userDAO.findByUsernameAndPassword(username, password);
        if (user == null) {
            auditDAO.log(null, "LOGIN_FAILED", "users", username, null, null, clientIp(ex));
            ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Invalid credentials\"}");
            return;
        }

        String token = SessionManager.createSession(user.getId(), clientIp(ex));
        userDAO.updateLastLogin(user.getId());
        auditDAO.log(user.getId(), "LOGIN", "users", String.valueOf(user.getId()), null, "login=success", clientIp(ex));

        // Set session cookie
        ex.getResponseHeaders().add("Set-Cookie",
            "token=" + token + "; Path=/; HttpOnly; SameSite=Strict; Max-Age=28800");

        String json = "{\"success\":true,\"user\":{" +
            "\"id\":" + user.getId() + "," +
            "\"username\":\"" + esc(user.getUsername()) + "\"," +
            "\"fullName\":\"" + esc(user.getFullName()) + "\"," +
            "\"role\":\"" + esc(user.getRoleName()) + "\"," +
            "\"businessName\":\"" + esc(safeStr(user.getBusinessName())) + "\"," +
            "\"email\":\"" + esc(user.getEmail()) + "\"" +
            "}}";
        ResponseUtil.sendJson(ex, 200, json);
    }

    private void handleLogout(HttpExchange ex) throws IOException, SQLException {
        String token = RequestParser.getToken(ex);
        if (token != null) {
            User user = getAuthenticatedUser(ex);
            SessionManager.invalidate(token);
            if (user != null)
                auditDAO.log(user.getId(), "LOGOUT", "sessions", null, null, null, clientIp(ex));
        }
        ex.getResponseHeaders().add("Set-Cookie", "token=; Path=/; Max-Age=0");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Logged out\"}");
    }

    private void handleMe(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) {
            ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Not authenticated\"}");
            return;
        }
        String json = "{\"success\":true,\"user\":{" +
            "\"id\":" + user.getId() + "," +
            "\"username\":\"" + esc(user.getUsername()) + "\"," +
            "\"fullName\":\"" + esc(user.getFullName()) + "\"," +
            "\"role\":\"" + esc(user.getRoleName()) + "\"," +
            "\"businessName\":\"" + esc(safeStr(user.getBusinessName())) + "\"," +
            "\"taxId\":\"" + esc(safeStr(user.getTaxId())) + "\"," +
            "\"email\":\"" + esc(user.getEmail()) + "\"," +
            "\"phone\":\"" + esc(safeStr(user.getPhone())) + "\"" +
            "}}";
        ResponseUtil.sendJson(ex, 200, json);
    }

    private String esc(String s)      { return s == null ? "" : s.replace("\"", "\\\""); }
    private String safeStr(String s)  { return s == null ? "" : s; }
}
