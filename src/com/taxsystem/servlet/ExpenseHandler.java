package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.dao.ExpenseDAO;
import com.taxsystem.model.Expense;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class ExpenseHandler extends BaseHandler {

    private final ExpenseDAO expenseDAO = new ExpenseDAO();

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}"); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if ("/api/expenses".equals(path)) {
            if ("GET".equalsIgnoreCase(method))   listExpenses(ex, user);
            else if ("POST".equalsIgnoreCase(method))  createExpense(ex, user);
        } else if (path.matches("/api/expenses/\\d+")) {
            int id = Integer.parseInt(path.replaceAll(".*/", ""));
            if ("GET".equalsIgnoreCase(method))    getExpense(ex, user, id);
            else if ("PUT".equalsIgnoreCase(method))    updateExpense(ex, user, id);
            else if ("DELETE".equalsIgnoreCase(method)) deleteExpense(ex, user, id);
        } else if (path.matches("/api/expenses/\\d+/approve")) {
            int id = Integer.parseInt(path.replaceAll("/api/expenses/(\\d+)/approve", "$1"));
            approveExpense(ex, user, id);
        } else if ("/api/expense-categories".equals(path)) {
            listCategories(ex);
        } else {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found\"}");
        }
    }

    private void listExpenses(HttpExchange ex, User user) throws IOException, SQLException {
        List<Expense> expenses = expenseDAO.findByUser(user.getId());
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < expenses.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(expenseToJson(expenses.get(i)));
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private void getExpense(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Expense e = expenseDAO.findById(id);
        if (e == null || e.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Expense not found\"}"); return;
        }
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + expenseToJson(e) + "}");
    }

    private void createExpense(HttpExchange ex, User user) throws IOException, SQLException {
        Map<String, String> p = RequestParser.parseBody(ex);
        if (p.get("description") == null || p.get("amount") == null || p.get("expenseDate") == null || p.get("categoryId") == null) {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"description, amount, expenseDate, categoryId required\"}"); return;
        }
        Expense e = new Expense();
        e.setUserId(user.getId());
        e.setCategoryId(Integer.parseInt(p.get("categoryId")));
        e.setDescription(p.get("description"));
        e.setAmount(new BigDecimal(p.get("amount")));
        e.setTaxAmount(new BigDecimal(p.getOrDefault("taxAmount", "0")));
        e.setExpenseDate(Date.valueOf(p.get("expenseDate")));
        e.setReferenceNumber(p.getOrDefault("referenceNumber", ""));
        int newId = expenseDAO.create(e);
        auditDAO.log(user.getId(), "CREATE_EXPENSE", "expenses", String.valueOf(newId), null, "amount=" + e.getAmount(), clientIp(ex));
        ResponseUtil.sendJson(ex, 201, "{\"success\":true,\"id\":" + newId + "}");
    }

    private void updateExpense(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Expense existing = expenseDAO.findById(id);
        if (existing == null || existing.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Expense not found\"}"); return;
        }
        Map<String, String> p = RequestParser.parseBody(ex);
        if (p.containsKey("categoryId"))     existing.setCategoryId(Integer.parseInt(p.get("categoryId")));
        if (p.containsKey("description"))    existing.setDescription(p.get("description"));
        if (p.containsKey("amount"))         existing.setAmount(new BigDecimal(p.get("amount")));
        if (p.containsKey("taxAmount"))      existing.setTaxAmount(new BigDecimal(p.get("taxAmount")));
        if (p.containsKey("expenseDate"))    existing.setExpenseDate(Date.valueOf(p.get("expenseDate")));
        if (p.containsKey("referenceNumber")) existing.setReferenceNumber(p.get("referenceNumber"));
        expenseDAO.update(existing);
        auditDAO.log(user.getId(), "UPDATE_EXPENSE", "expenses", String.valueOf(id), null, null, clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Expense updated\"}");
    }

    private void deleteExpense(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Expense existing = expenseDAO.findById(id);
        if (existing == null || existing.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Expense not found\"}"); return;
        }
        expenseDAO.delete(id);
        auditDAO.log(user.getId(), "DELETE_EXPENSE", "expenses", String.valueOf(id), null, null, clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Expense deleted\"}");
    }

    private void approveExpense(HttpExchange ex, User user, int id) throws IOException, SQLException {
        if (!user.isManager() && !user.isAdmin()) {
            ResponseUtil.sendJson(ex, 403, "{\"success\":false,\"message\":\"Insufficient permissions\"}"); return;
        }
        expenseDAO.approve(id);
        auditDAO.log(user.getId(), "APPROVE_EXPENSE", "expenses", String.valueOf(id), null, "approved=true", clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Expense approved\"}");
    }

    private void listCategories(HttpExchange ex) throws IOException, SQLException {
        List<Object[]> cats = expenseDAO.getCategories();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < cats.size(); i++) {
            if (i > 0) sb.append(",");
            Object[] cat = cats.get(i);
            sb.append("{\"id\":").append(cat[0]).append(",\"name\":\"").append(esc(cat[1].toString())).append("\"}");
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private String expenseToJson(Expense e) {
        return "{" +
            "\"id\":"            + e.getId() + "," +
            "\"categoryId\":"    + e.getCategoryId() + "," +
            "\"categoryName\":\"" + esc(safeStr(e.getCategoryName())) + "\"," +
            "\"description\":\"" + esc(e.getDescription()) + "\"," +
            "\"amount\":"        + e.getAmount() + "," +
            "\"taxAmount\":"     + e.getTaxAmount() + "," +
            "\"expenseDate\":\"" + e.getExpenseDate() + "\"," +
            "\"referenceNumber\":\"" + esc(safeStr(e.getReferenceNumber())) + "\"," +
            "\"isApproved\":"    + e.isApproved() +
            "}";
    }

    private String esc(String s)     { return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private String safeStr(String s) { return s == null ? "" : s; }
}
