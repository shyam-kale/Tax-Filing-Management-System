package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.dao.TaxReturnDAO;
import com.taxsystem.model.TaxReturn;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class TaxReturnHandler extends BaseHandler {

    private final TaxReturnDAO taxReturnDAO = new TaxReturnDAO();

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}"); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if ("/api/tax-returns".equals(path)) {
            if ("GET".equalsIgnoreCase(method))  listReturns(ex, user);
            else if ("POST".equalsIgnoreCase(method)) createReturn(ex, user);
        } else if (path.matches("/api/tax-returns/\\d+")) {
            int id = Integer.parseInt(path.replaceAll(".*/", ""));
            if ("GET".equalsIgnoreCase(method))     getReturn(ex, user, id);
            else if ("PUT".equalsIgnoreCase(method)) updateReturn(ex, user, id);
        } else if (path.matches("/api/tax-returns/\\d+/submit")) {
            int id = Integer.parseInt(path.replaceAll("/api/tax-returns/(\\d+)/submit", "$1"));
            submitReturn(ex, user, id);
        } else if ("/api/tax-periods".equals(path)) {
            listPeriods(ex);
        } else {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found\"}");
        }
    }

    private void listReturns(HttpExchange ex, User user) throws IOException, SQLException {
        List<TaxReturn> returns = taxReturnDAO.findByUser(user.getId());
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < returns.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(returnToJson(returns.get(i)));
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private void getReturn(HttpExchange ex, User user, int id) throws IOException, SQLException {
        TaxReturn tr = taxReturnDAO.findById(id);
        if (tr == null || tr.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Tax return not found\"}"); return;
        }
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + returnToJson(tr) + "}");
    }

    private void createReturn(HttpExchange ex, User user) throws IOException, SQLException {
        Map<String, String> p = RequestParser.parseBody(ex);
        if (p.get("periodId") == null) {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"periodId required\"}"); return;
        }
        TaxReturn tr = new TaxReturn();
        tr.setUserId(user.getId());
        tr.setPeriodId(Integer.parseInt(p.get("periodId")));
        tr.setTotalIncome(new BigDecimal(p.getOrDefault("totalIncome", "0")));
        tr.setTotalExpenses(new BigDecimal(p.getOrDefault("totalExpenses", "0")));
        BigDecimal taxable = tr.getTotalIncome().subtract(tr.getTotalExpenses());
        if (taxable.compareTo(BigDecimal.ZERO) < 0) taxable = BigDecimal.ZERO;
        tr.setTaxableIncome(taxable);
        // Flat 18% tax rate (configurable)
        BigDecimal liability = taxable.multiply(new BigDecimal("0.18")).setScale(2, java.math.RoundingMode.HALF_UP);
        tr.setTaxLiability(liability);
        tr.setTaxPaid(new BigDecimal(p.getOrDefault("taxPaid", "0")));
        tr.setTaxDue(liability.subtract(tr.getTaxPaid()));
        tr.setStatus("DRAFT");
        tr.setNotes(p.getOrDefault("notes", ""));
        int newId = taxReturnDAO.create(tr);
        auditDAO.log(user.getId(), "CREATE_TAX_RETURN", "tax_returns", String.valueOf(newId), null, null, clientIp(ex));
        ResponseUtil.sendJson(ex, 201, "{\"success\":true,\"id\":" + newId + ",\"returnNumber\":\"" + esc(tr.getReturnNumber()) + "\"}");
    }

    private void updateReturn(HttpExchange ex, User user, int id) throws IOException, SQLException {
        TaxReturn existing = taxReturnDAO.findById(id);
        if (existing == null || existing.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Tax return not found\"}"); return;
        }
        if (!"DRAFT".equals(existing.getStatus()) && !"AMENDED".equals(existing.getStatus())) {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"Cannot edit a submitted return\"}"); return;
        }
        Map<String, String> p = RequestParser.parseBody(ex);
        if (p.containsKey("totalIncome"))   existing.setTotalIncome(new BigDecimal(p.get("totalIncome")));
        if (p.containsKey("totalExpenses")) existing.setTotalExpenses(new BigDecimal(p.get("totalExpenses")));
        BigDecimal taxable = existing.getTotalIncome().subtract(existing.getTotalExpenses());
        if (taxable.compareTo(BigDecimal.ZERO) < 0) taxable = BigDecimal.ZERO;
        existing.setTaxableIncome(taxable);
        BigDecimal liability = taxable.multiply(new BigDecimal("0.18")).setScale(2, java.math.RoundingMode.HALF_UP);
        existing.setTaxLiability(liability);
        if (p.containsKey("taxPaid")) existing.setTaxPaid(new BigDecimal(p.get("taxPaid")));
        existing.setTaxDue(existing.getTaxLiability().subtract(existing.getTaxPaid()));
        if (p.containsKey("notes")) existing.setNotes(p.get("notes"));
        taxReturnDAO.update(existing);
        auditDAO.log(user.getId(), "UPDATE_TAX_RETURN", "tax_returns", String.valueOf(id), null, null, clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Tax return updated\"}");
    }

    private void submitReturn(HttpExchange ex, User user, int id) throws IOException, SQLException {
        String result = taxReturnDAO.submitReturn(id, user.getId());
        if ("SUCCESS".equals(result)) {
            auditDAO.log(user.getId(), "SUBMIT_TAX_RETURN", "tax_returns", String.valueOf(id), null, "status=SUBMITTED", clientIp(ex));
            ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Tax return submitted successfully\"}");
        } else {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"" + esc(result) + "\"}");
        }
    }

    private void listPeriods(HttpExchange ex) throws IOException, SQLException {
        String sql = "SELECT id, period_name, start_date, end_date, filing_deadline FROM tax_periods ORDER BY start_date DESC";
        List<Map<String, Object>> periods = new java.util.ArrayList<>();
        try (java.sql.Connection c = com.taxsystem.db.DBConnection.getInstance().getConnection();
             java.sql.PreparedStatement ps = c.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> m = new java.util.LinkedHashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("periodName", rs.getString("period_name"));
                m.put("startDate", rs.getString("start_date"));
                m.put("endDate", rs.getString("end_date"));
                m.put("filingDeadline", rs.getString("filing_deadline"));
                periods.add(m);
            }
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < periods.size(); i++) {
            if (i > 0) sb.append(",");
            Map<String, Object> m = periods.get(i);
            sb.append("{\"id\":").append(m.get("id"))
              .append(",\"periodName\":\"").append(esc(m.get("periodName").toString())).append("\"")
              .append(",\"startDate\":\"").append(m.get("startDate")).append("\"")
              .append(",\"endDate\":\"").append(m.get("endDate")).append("\"")
              .append(",\"filingDeadline\":\"").append(m.get("filingDeadline")).append("\"")
              .append("}");
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private String returnToJson(TaxReturn tr) {
        return "{" +
            "\"id\":"             + tr.getId() + "," +
            "\"returnNumber\":\"" + esc(tr.getReturnNumber()) + "\"," +
            "\"periodId\":"       + tr.getPeriodId() + "," +
            "\"periodName\":\""   + esc(safeStr(tr.getPeriodName())) + "\"," +
            "\"totalIncome\":"    + tr.getTotalIncome() + "," +
            "\"totalExpenses\":"  + tr.getTotalExpenses() + "," +
            "\"taxableIncome\":"  + tr.getTaxableIncome() + "," +
            "\"taxLiability\":"   + tr.getTaxLiability() + "," +
            "\"taxPaid\":"        + tr.getTaxPaid() + "," +
            "\"taxDue\":"         + tr.getTaxDue() + "," +
            "\"status\":\""       + esc(tr.getStatus()) + "\"," +
            "\"submissionDate\":" + (tr.getSubmissionDate() != null ? "\"" + tr.getSubmissionDate() + "\"" : "null") + "," +
            "\"notes\":\""        + esc(safeStr(tr.getNotes())) + "\"," +
            "\"createdAt\":\""    + tr.getCreatedAt() + "\"" +
            "}";
    }

    private String esc(String s)     { return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private String safeStr(String s) { return s == null ? "" : s; }
}
