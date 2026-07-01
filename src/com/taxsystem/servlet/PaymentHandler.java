package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.dao.PaymentDAO;
import com.taxsystem.model.Payment;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class PaymentHandler extends BaseHandler {

    private final PaymentDAO paymentDAO = new PaymentDAO();

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}"); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if ("/api/payments".equals(path)) {
            if ("GET".equalsIgnoreCase(method))  listPayments(ex, user);
            else if ("POST".equalsIgnoreCase(method)) createPayment(ex, user);
        } else if (path.matches("/api/payments/\\d+")) {
            int id = Integer.parseInt(path.replaceAll(".*/", ""));
            getPayment(ex, user, id);
        } else {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found\"}");
        }
    }

    private void listPayments(HttpExchange ex, User user) throws IOException, SQLException {
        List<Payment> payments = paymentDAO.findByUser(user.getId());
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < payments.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(paymentToJson(payments.get(i)));
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private void getPayment(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Payment p = paymentDAO.findById(id);
        if (p == null || p.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Payment not found\"}"); return;
        }
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + paymentToJson(p) + "}");
    }

    private void createPayment(HttpExchange ex, User user) throws IOException, SQLException {
        Map<String, String> params = RequestParser.parseBody(ex);
        String invoiceIdStr = params.get("invoiceId");
        String amountStr    = params.get("amount");
        String method       = params.get("paymentMethod");
        String reference    = params.getOrDefault("referenceNumber", "");
        String payDate      = params.get("paymentDate");

        if (amountStr == null || method == null) {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"amount and paymentMethod required\"}"); return;
        }

        BigDecimal amount = new BigDecimal(amountStr);

        if (invoiceIdStr != null && !invoiceIdStr.isBlank()) {
            // Use stored procedure for invoice payments (transactional)
            String[] result = paymentDAO.recordPayment(user.getId(), Integer.parseInt(invoiceIdStr), amount, method, reference);
            String payNum = result[0];
            String status = result[1];
            if ("SUCCESS".equals(status)) {
                auditDAO.log(user.getId(), "RECORD_PAYMENT", "payments", payNum, null,
                             "amount=" + amount + ",method=" + method, clientIp(ex));
                ResponseUtil.sendJson(ex, 201, "{\"success\":true,\"paymentNumber\":\"" + esc(payNum) + "\"}");
            } else {
                ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"" + esc(status) + "\"}");
            }
        } else {
            // Direct payment (e.g., tax payment)
            Payment p = new Payment();
            int seq;
            try (java.sql.Connection c = com.taxsystem.db.DBConnection.getInstance().getConnection();
                 java.sql.PreparedStatement ps = c.prepareStatement("SELECT COUNT(*)+1 AS s FROM payments WHERE user_id=?")) {
                ps.setInt(1, user.getId());
                try (java.sql.ResultSet rs = ps.executeQuery()) { rs.next(); seq = rs.getInt("s"); }
            }
            String payNum = "PAY-" + java.time.Year.now().getValue() + "-" + String.format("%06d", seq);
            p.setPaymentNumber(payNum);
            p.setUserId(user.getId());
            p.setAmount(amount);
            p.setPaymentDate(payDate != null ? Date.valueOf(payDate) : new Date(System.currentTimeMillis()));
            p.setPaymentMethod(method);
            p.setReferenceNumber(reference);
            p.setStatus("COMPLETED");
            p.setNotes(params.getOrDefault("notes", ""));
            String retIdStr = params.get("taxReturnId");
            if (retIdStr != null && !retIdStr.isBlank()) p.setTaxReturnId(Integer.parseInt(retIdStr));
            paymentDAO.create(p);
            auditDAO.log(user.getId(), "RECORD_PAYMENT", "payments", payNum, null,
                         "amount=" + amount + ",method=" + method, clientIp(ex));
            ResponseUtil.sendJson(ex, 201, "{\"success\":true,\"paymentNumber\":\"" + esc(payNum) + "\"}");
        }
    }

    private String paymentToJson(Payment p) {
        return "{" +
            "\"id\":"              + p.getId() + "," +
            "\"paymentNumber\":\"" + esc(p.getPaymentNumber()) + "\"," +
            "\"invoiceId\":"       + (p.getInvoiceId() != null ? p.getInvoiceId() : "null") + "," +
            "\"invoiceNumber\":\"" + esc(safeStr(p.getInvoiceNumber())) + "\"," +
            "\"amount\":"          + p.getAmount() + "," +
            "\"paymentDate\":\""   + p.getPaymentDate() + "\"," +
            "\"paymentMethod\":\"" + esc(p.getPaymentMethod()) + "\"," +
            "\"referenceNumber\":\"" + esc(safeStr(p.getReferenceNumber())) + "\"," +
            "\"status\":\""        + esc(p.getStatus()) + "\"" +
            "}";
    }

    private String esc(String s)     { return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private String safeStr(String s) { return s == null ? "" : s; }
}
