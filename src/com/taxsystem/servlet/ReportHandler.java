package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.db.DBConnection;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.sql.*;
import java.util.Map;

public class ReportHandler extends BaseHandler {

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}"); return; }

        String path  = ex.getRequestURI().getPath();
        String query = ex.getRequestURI().getRawQuery();
        Map<String, String> params = RequestParser.parseQuery(query);

        switch (path) {
            case "/api/reports/dashboard":   dashboard(ex, user); break;
            case "/api/reports/financial":   financialSummary(ex, user, params); break;
            case "/api/reports/tax":         taxReport(ex, user, params); break;
            case "/api/reports/invoices":    invoiceReport(ex, user, params); break;
            case "/api/reports/audit":       auditReport(ex, user); break;
            default: ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Report not found\"}");
        }
    }

    // ── Dashboard KPIs ────────────────────────────────────────────────────────
    private void dashboard(HttpExchange ex, User user) throws IOException, SQLException {
        try (Connection c = DBConnection.getInstance().getConnection()) {

            // Total invoices & revenue
            long totalInvoices = 0; double totalRevenue = 0; double pendingRevenue = 0;
            String sql1 = "SELECT COUNT(*) as cnt, IFNULL(SUM(total_amount),0) as rev, " +
                          "IFNULL(SUM(CASE WHEN status IN ('SENT','OVERDUE') THEN total_amount ELSE 0 END),0) as pending " +
                          "FROM invoices WHERE user_id=?";
            try (PreparedStatement ps = c.prepareStatement(sql1)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) { totalInvoices = rs.getLong("cnt"); totalRevenue = rs.getDouble("rev"); pendingRevenue = rs.getDouble("pending"); }
                }
            }

            // Total expenses
            double totalExpenses = 0;
            String sql2 = "SELECT IFNULL(SUM(amount),0) FROM expenses WHERE user_id=?";
            try (PreparedStatement ps = c.prepareStatement(sql2)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) totalExpenses = rs.getDouble(1); }
            }

            // Pending tax returns
            long pendingReturns = 0;
            String sql3 = "SELECT COUNT(*) FROM tax_returns WHERE user_id=? AND status='DRAFT'";
            try (PreparedStatement ps = c.prepareStatement(sql3)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) pendingReturns = rs.getLong(1); }
            }

            // Total payments this month
            double monthPayments = 0;
            String sql4 = "SELECT IFNULL(SUM(amount),0) FROM payments WHERE user_id=? AND status='COMPLETED' AND MONTH(payment_date)=MONTH(NOW()) AND YEAR(payment_date)=YEAR(NOW())";
            try (PreparedStatement ps = c.prepareStatement(sql4)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) monthPayments = rs.getDouble(1); }
            }

            // Overdue invoices count
            long overdueCount = 0;
            String sql5 = "SELECT COUNT(*) FROM invoices WHERE user_id=? AND status='OVERDUE'";
            try (PreparedStatement ps = c.prepareStatement(sql5)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) overdueCount = rs.getLong(1); }
            }

            // Monthly revenue (last 6 months)
            StringBuilder monthlyData = new StringBuilder("[");
            String sql6 = "SELECT DATE_FORMAT(invoice_date,'%Y-%m') as mon, IFNULL(SUM(total_amount),0) as rev " +
                          "FROM invoices WHERE user_id=? AND status='PAID' AND invoice_date >= DATE_SUB(NOW(), INTERVAL 6 MONTH) " +
                          "GROUP BY mon ORDER BY mon";
            try (PreparedStatement ps = c.prepareStatement(sql6)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) monthlyData.append(",");
                        monthlyData.append("{\"month\":\"").append(rs.getString("mon"))
                                   .append("\",\"revenue\":").append(rs.getDouble("rev")).append("}");
                        first = false;
                    }
                }
            }
            monthlyData.append("]");

            // Invoice status breakdown
            StringBuilder statusData = new StringBuilder("[");
            String sql7 = "SELECT status, COUNT(*) as cnt FROM invoices WHERE user_id=? GROUP BY status";
            try (PreparedStatement ps = c.prepareStatement(sql7)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) statusData.append(",");
                        statusData.append("{\"status\":\"").append(rs.getString("status"))
                                  .append("\",\"count\":").append(rs.getInt("cnt")).append("}");
                        first = false;
                    }
                }
            }
            statusData.append("]");

            // Recent invoices
            StringBuilder recentInv = new StringBuilder("[");
            String sql8 = "SELECT i.invoice_number, c.company_name, i.total_amount, i.status, i.invoice_date " +
                          "FROM invoices i JOIN clients c ON i.client_id=c.id WHERE i.user_id=? ORDER BY i.created_at DESC LIMIT 5";
            try (PreparedStatement ps = c.prepareStatement(sql8)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) recentInv.append(",");
                        recentInv.append("{\"invoiceNumber\":\"").append(esc(rs.getString("invoice_number")))
                                 .append("\",\"clientName\":\"").append(esc(rs.getString("company_name")))
                                 .append("\",\"amount\":").append(rs.getDouble("total_amount"))
                                 .append(",\"status\":\"").append(rs.getString("status"))
                                 .append("\",\"date\":\"").append(rs.getString("invoice_date")).append("\"}");
                        first = false;
                    }
                }
            }
            recentInv.append("]");

            String json = "{\"success\":true,\"data\":{" +
                "\"totalInvoices\":"  + totalInvoices  + "," +
                "\"totalRevenue\":"   + totalRevenue   + "," +
                "\"pendingRevenue\":" + pendingRevenue + "," +
                "\"totalExpenses\":"  + totalExpenses  + "," +
                "\"pendingReturns\":" + pendingReturns + "," +
                "\"monthPayments\":"  + monthPayments  + "," +
                "\"overdueCount\":"   + overdueCount   + "," +
                "\"monthlyRevenue\":" + monthlyData    + "," +
                "\"statusBreakdown\":" + statusData    + "," +
                "\"recentInvoices\":" + recentInv      +
                "}}";
            ResponseUtil.sendJson(ex, 200, json);
        }
    }

    // ── Financial Summary (calls stored procedure) ────────────────────────────
    private void financialSummary(HttpExchange ex, User user, Map<String,String> params) throws IOException, SQLException {
        String startDate = params.getOrDefault("startDate", java.time.LocalDate.now().withDayOfYear(1).toString());
        String endDate   = params.getOrDefault("endDate",   java.time.LocalDate.now().toString());

        StringBuilder sb = new StringBuilder("[");
        String sql = "{CALL sp_financial_summary(?,?,?)}";
        try (Connection c = DBConnection.getInstance().getConnection();
             CallableStatement cs = c.prepareCall(sql)) {
            cs.setInt(1, user.getId());
            cs.setDate(2, java.sql.Date.valueOf(startDate));
            cs.setDate(3, java.sql.Date.valueOf(endDate));
            try (ResultSet rs = cs.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) sb.append(",");
                    sb.append("{\"category\":\"").append(rs.getString("category"))
                      .append("\",\"amount\":").append(rs.getDouble("amount")).append("}");
                    first = false;
                }
            }
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"startDate\":\"" + startDate + "\",\"endDate\":\"" + endDate + "\",\"data\":" + sb + "}");
    }

    // ── Tax Report ────────────────────────────────────────────────────────────
    private void taxReport(HttpExchange ex, User user, Map<String,String> params) throws IOException, SQLException {
        String year = params.getOrDefault("year", String.valueOf(java.time.Year.now().getValue()));
        try (Connection c = DBConnection.getInstance().getConnection()) {
            // Tax collected by category
            StringBuilder taxCats = new StringBuilder("[");
            String sql1 = "SELECT tc.name, tc.rate, IFNULL(SUM(ii.tax_amount),0) as collected " +
                          "FROM invoice_items ii JOIN tax_categories tc ON ii.tax_category_id=tc.id " +
                          "JOIN invoices i ON ii.invoice_id=i.id " +
                          "WHERE i.user_id=? AND YEAR(i.invoice_date)=? AND i.status='PAID' " +
                          "GROUP BY tc.id ORDER BY tc.rate";
            try (PreparedStatement ps = c.prepareStatement(sql1)) {
                ps.setInt(1, user.getId()); ps.setString(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) taxCats.append(",");
                        taxCats.append("{\"category\":\"").append(esc(rs.getString("name")))
                               .append("\",\"rate\":").append(rs.getDouble("rate"))
                               .append(",\"collected\":").append(rs.getDouble("collected")).append("}");
                        first = false;
                    }
                }
            }
            taxCats.append("]");

            // Tax returns summary
            StringBuilder returns = new StringBuilder("[");
            String sql2 = "SELECT tr.return_number, tp.period_name, tr.tax_liability, tr.tax_paid, tr.tax_due, tr.status " +
                          "FROM tax_returns tr JOIN tax_periods tp ON tr.period_id=tp.id " +
                          "WHERE tr.user_id=? AND tp.tax_year=? ORDER BY tp.start_date";
            try (PreparedStatement ps = c.prepareStatement(sql2)) {
                ps.setInt(1, user.getId()); ps.setString(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) returns.append(",");
                        returns.append("{\"returnNumber\":\"").append(esc(rs.getString("return_number")))
                               .append("\",\"periodName\":\"").append(esc(rs.getString("period_name")))
                               .append("\",\"taxLiability\":").append(rs.getDouble("tax_liability"))
                               .append(",\"taxPaid\":").append(rs.getDouble("tax_paid"))
                               .append(",\"taxDue\":").append(rs.getDouble("tax_due"))
                               .append(",\"status\":\"").append(rs.getString("status")).append("\"}");
                        first = false;
                    }
                }
            }
            returns.append("]");

            ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"year\":\"" + year + "\",\"taxByCategory\":" + taxCats + ",\"taxReturns\":" + returns + "}");
        }
    }

    // ── Invoice Aging Report ──────────────────────────────────────────────────
    private void invoiceReport(HttpExchange ex, User user, Map<String,String> params) throws IOException, SQLException {
        try (Connection c = DBConnection.getInstance().getConnection()) {
            StringBuilder aging = new StringBuilder("[");
            String sql = "SELECT c.company_name, i.invoice_number, i.total_amount, i.due_date, i.status, " +
                         "DATEDIFF(CURDATE(), i.due_date) as days_overdue " +
                         "FROM invoices i JOIN clients c ON i.client_id=c.id " +
                         "WHERE i.user_id=? AND i.status IN ('SENT','OVERDUE') ORDER BY days_overdue DESC";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, user.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) aging.append(",");
                        aging.append("{\"clientName\":\"").append(esc(rs.getString("company_name")))
                             .append("\",\"invoiceNumber\":\"").append(esc(rs.getString("invoice_number")))
                             .append("\",\"amount\":").append(rs.getDouble("total_amount"))
                             .append(",\"dueDate\":\"").append(rs.getString("due_date"))
                             .append("\",\"status\":\"").append(rs.getString("status"))
                             .append("\",\"daysOverdue\":").append(rs.getInt("days_overdue")).append("}");
                        first = false;
                    }
                }
            }
            aging.append("]");
            ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + aging + "}");
        }
    }

    // ── Audit Report (admin only) ─────────────────────────────────────────────
    private void auditReport(HttpExchange ex, User user) throws IOException, SQLException {
        if (!user.isAdmin()) {
            ResponseUtil.sendJson(ex, 403, "{\"success\":false,\"message\":\"Admin access required\"}"); return;
        }
        StringBuilder sb = new StringBuilder("[");
        try (Connection c = DBConnection.getInstance().getConnection()) {
            String sql = "SELECT al.*, u.username FROM audit_logs al LEFT JOIN users u ON al.user_id=u.id ORDER BY al.timestamp DESC LIMIT 100";
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) sb.append(",");
                    sb.append("{\"id\":").append(rs.getLong("id"))
                      .append(",\"username\":\"").append(esc(rs.getString("username")))
                      .append("\",\"action\":\"").append(esc(rs.getString("action")))
                      .append("\",\"tableName\":\"").append(esc(safeStr(rs.getString("table_name"))))
                      .append("\",\"recordId\":\"").append(esc(safeStr(rs.getString("record_id"))))
                      .append("\",\"oldValues\":\"").append(esc(safeStr(rs.getString("old_values"))))
                      .append("\",\"newValues\":\"").append(esc(safeStr(rs.getString("new_values"))))
                      .append("\",\"ipAddress\":\"").append(esc(safeStr(rs.getString("ip_address"))))
                      .append("\",\"timestamp\":\"").append(rs.getTimestamp("timestamp")).append("\"}");
                    first = false;
                }
            }
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private String esc(String s)     { return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n"," "); }
    private String safeStr(String s) { return s == null ? "" : s; }
}
