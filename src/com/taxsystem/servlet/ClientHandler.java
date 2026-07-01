package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.dao.ClientDAO;
import com.taxsystem.model.Client;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class ClientHandler extends BaseHandler {

    private final ClientDAO clientDAO = new ClientDAO();

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}"); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if ("/api/clients".equals(path)) {
            if ("GET".equalsIgnoreCase(method))  listClients(ex, user);
            else if ("POST".equalsIgnoreCase(method)) createClient(ex, user);
        } else if (path.matches("/api/clients/\\d+")) {
            int id = Integer.parseInt(path.replaceAll(".*/", ""));
            if ("GET".equalsIgnoreCase(method))    getClient(ex, user, id);
            else if ("PUT".equalsIgnoreCase(method))    updateClient(ex, user, id);
            else if ("DELETE".equalsIgnoreCase(method)) deleteClient(ex, user, id);
        } else {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found\"}");
        }
    }

    private void listClients(HttpExchange ex, User user) throws IOException, SQLException {
        List<Client> clients = clientDAO.findByUser(user.getId());
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < clients.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(clientToJson(clients.get(i)));
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private void getClient(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Client cl = clientDAO.findById(id);
        if (cl == null || cl.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Client not found\"}"); return;
        }
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + clientToJson(cl) + "}");
    }

    private void createClient(HttpExchange ex, User user) throws IOException, SQLException {
        Map<String, String> p = RequestParser.parseBody(ex);
        if (p.get("companyName") == null || p.get("companyName").isBlank()) {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"companyName required\"}"); return;
        }
        Client cl = new Client();
        cl.setUserId(user.getId());
        cl.setCompanyName(p.get("companyName"));
        cl.setContactName(p.getOrDefault("contactName", ""));
        cl.setEmail(p.getOrDefault("email", ""));
        cl.setPhone(p.getOrDefault("phone", ""));
        cl.setAddress(p.getOrDefault("address", ""));
        cl.setTaxId(p.getOrDefault("taxId", ""));
        cl.setGstNumber(p.getOrDefault("gstNumber", ""));
        cl.setPanNumber(p.getOrDefault("panNumber", ""));
        int newId = clientDAO.create(cl);
        auditDAO.log(user.getId(), "CREATE_CLIENT", "clients", String.valueOf(newId), null, "company=" + cl.getCompanyName(), clientIp(ex));
        ResponseUtil.sendJson(ex, 201, "{\"success\":true,\"id\":" + newId + "}");
    }

    private void updateClient(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Client existing = clientDAO.findById(id);
        if (existing == null || existing.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Client not found\"}"); return;
        }
        Map<String, String> p = RequestParser.parseBody(ex);
        existing.setCompanyName(p.getOrDefault("companyName", existing.getCompanyName()));
        existing.setContactName(p.getOrDefault("contactName", existing.getContactName()));
        existing.setEmail(p.getOrDefault("email", existing.getEmail()));
        existing.setPhone(p.getOrDefault("phone", existing.getPhone()));
        existing.setAddress(p.getOrDefault("address", existing.getAddress()));
        existing.setTaxId(p.getOrDefault("taxId", existing.getTaxId()));
        existing.setGstNumber(p.getOrDefault("gstNumber", existing.getGstNumber()));
        existing.setPanNumber(p.getOrDefault("panNumber", existing.getPanNumber()));
        clientDAO.update(existing);
        auditDAO.log(user.getId(), "UPDATE_CLIENT", "clients", String.valueOf(id), null, null, clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Client updated\"}");
    }

    private void deleteClient(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Client existing = clientDAO.findById(id);
        if (existing == null || existing.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Client not found\"}"); return;
        }
        clientDAO.delete(id);
        auditDAO.log(user.getId(), "DELETE_CLIENT", "clients", String.valueOf(id), null, null, clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Client deleted\"}");
    }

    private String clientToJson(Client cl) {
        return "{" +
            "\"id\":"          + cl.getId() + "," +
            "\"companyName\":\"" + esc(cl.getCompanyName()) + "\"," +
            "\"contactName\":\"" + esc(safeStr(cl.getContactName())) + "\"," +
            "\"email\":\""     + esc(safeStr(cl.getEmail())) + "\"," +
            "\"phone\":\""     + esc(safeStr(cl.getPhone())) + "\"," +
            "\"address\":\""   + esc(safeStr(cl.getAddress())) + "\"," +
            "\"taxId\":\""     + esc(safeStr(cl.getTaxId())) + "\"," +
            "\"gstNumber\":\"" + esc(safeStr(cl.getGstNumber())) + "\"," +
            "\"panNumber\":\"" + esc(safeStr(cl.getPanNumber())) + "\"" +
            "}";
    }

    private String esc(String s)     { return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private String safeStr(String s) { return s == null ? "" : s; }
}
