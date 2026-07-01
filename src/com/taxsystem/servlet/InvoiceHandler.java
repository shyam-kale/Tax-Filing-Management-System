package com.taxsystem.servlet;

import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.dao.ClientDAO;
import com.taxsystem.dao.InvoiceDAO;
import com.taxsystem.model.Invoice;
import com.taxsystem.model.InvoiceItem;
import com.taxsystem.model.User;
import com.taxsystem.util.RequestParser;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.util.*;

public class InvoiceHandler extends BaseHandler {

    private final InvoiceDAO invoiceDAO = new InvoiceDAO();
    private final ClientDAO  clientDAO  = new ClientDAO();

    @Override
    protected void process(HttpExchange ex) throws IOException, SQLException {
        User user = getAuthenticatedUser(ex);
        if (user == null) { ResponseUtil.sendJson(ex, 401, "{\"success\":false,\"message\":\"Unauthorized\"}"); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        String query  = ex.getRequestURI().getRawQuery();

        if ("/api/invoices".equals(path)) {
            if ("GET".equalsIgnoreCase(method))  listInvoices(ex, user);
            else if ("POST".equalsIgnoreCase(method)) createInvoice(ex, user);
        } else if (path.matches("/api/invoices/\\d+")) {
            int id = Integer.parseInt(path.replaceAll(".*/", ""));
            if ("GET".equalsIgnoreCase(method))  getInvoice(ex, user, id);
            else if ("PUT".equalsIgnoreCase(method)) updateStatus(ex, user, id);
        } else {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found\"}");
        }
    }

    private void listInvoices(HttpExchange ex, User user) throws IOException, SQLException {
        invoiceDAO.markOverdue();
        List<Invoice> invoices = invoiceDAO.findByUser(user.getId());
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < invoices.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(invoiceToJson(invoices.get(i)));
        }
        sb.append("]");
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + sb + "}");
    }

    private void getInvoice(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Invoice inv = invoiceDAO.findById(id);
        if (inv == null || inv.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Invoice not found\"}");
            return;
        }
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"data\":" + invoiceDetailToJson(inv) + "}");
    }

    private void createInvoice(HttpExchange ex, User user) throws IOException, SQLException {
        Map<String, String> p = RequestParser.parseBody(ex);
        String clientIdStr = p.get("clientId");
        String invDate     = p.get("invoiceDate");
        String dueDate     = p.get("dueDate");

        if (clientIdStr == null || invDate == null || dueDate == null) {
            ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"clientId, invoiceDate, dueDate required\"}");
            return;
        }

        Invoice inv = new Invoice();
        inv.setUserId(user.getId());
        inv.setClientId(Integer.parseInt(clientIdStr));
        inv.setInvoiceDate(Date.valueOf(invDate));
        inv.setDueDate(Date.valueOf(dueDate));
        inv.setDiscountAmount(new BigDecimal(p.getOrDefault("discount", "0")));
        inv.setStatus("DRAFT");
        inv.setNotes(p.getOrDefault("notes", ""));

        // Generate invoice number
        String invNum = "INV-" + java.time.Year.now().getValue() + "-" + String.format("%06d", (int)(Math.random()*999999+1));
        inv.setInvoiceNumber(invNum);

        // Parse items from "item_desc_0", "item_qty_0", "item_price_0", "item_tax_0", "item_taxcat_0"
        List<InvoiceItem> items = new ArrayList<>();
        int idx = 0;
        while (p.containsKey("item_desc_" + idx)) {
            InvoiceItem item = new InvoiceItem();
            item.setDescription(p.get("item_desc_" + idx));
            item.setQuantity(new BigDecimal(p.getOrDefault("item_qty_" + idx, "1")));
            item.setUnitPrice(new BigDecimal(p.getOrDefault("item_price_" + idx, "0")));
            item.setTaxRate(new BigDecimal(p.getOrDefault("item_tax_" + idx, "0")));
            String taxCatStr = p.get("item_taxcat_" + idx);
            if (taxCatStr != null && !taxCatStr.isBlank()) item.setTaxCategoryId(Integer.parseInt(taxCatStr));
            item.calculate();
            items.add(item);
            idx++;
        }
        inv.setItems(items);

        int newId = invoiceDAO.create(inv);
        auditDAO.log(user.getId(), "CREATE_INVOICE", "invoices", String.valueOf(newId), null, "invoice=" + invNum, clientIp(ex));
        ResponseUtil.sendJson(ex, 201, "{\"success\":true,\"id\":" + newId + ",\"invoiceNumber\":\"" + invNum + "\"}");
    }

    private void updateStatus(HttpExchange ex, User user, int id) throws IOException, SQLException {
        Map<String, String> p = RequestParser.parseBody(ex);
        String status = p.get("status");
        if (status == null) { ResponseUtil.sendJson(ex, 400, "{\"success\":false,\"message\":\"status required\"}"); return; }
        Invoice existing = invoiceDAO.findById(id);
        if (existing == null || existing.getUserId() != user.getId()) {
            ResponseUtil.sendJson(ex, 404, "{\"success\":false,\"message\":\"Invoice not found\"}"); return;
        }
        invoiceDAO.updateStatus(id, status);
        auditDAO.log(user.getId(), "UPDATE_INVOICE_STATUS", "invoices", String.valueOf(id),
                     "status=" + existing.getStatus(), "status=" + status, clientIp(ex));
        ResponseUtil.sendJson(ex, 200, "{\"success\":true,\"message\":\"Status updated\"}");
    }

    // ── JSON serializers ──────────────────────────────────────────────────────

    private String invoiceToJson(Invoice i) {
        return "{" +
            "\"id\":"             + i.getId() + "," +
            "\"invoiceNumber\":\"" + esc(i.getInvoiceNumber()) + "\"," +
            "\"clientName\":\""   + esc(i.getClientName()) + "\"," +
            "\"invoiceDate\":\""  + i.getInvoiceDate() + "\"," +
            "\"dueDate\":\""      + i.getDueDate() + "\"," +
            "\"subtotal\":"       + i.getSubtotal() + "," +
            "\"taxAmount\":"      + i.getTaxAmount() + "," +
            "\"totalAmount\":"    + i.getTotalAmount() + "," +
            "\"status\":\""       + esc(i.getStatus()) + "\"" +
            "}";
    }

    private String invoiceDetailToJson(Invoice i) {
        StringBuilder items = new StringBuilder("[");
        for (int idx = 0; idx < i.getItems().size(); idx++) {
            if (idx > 0) items.append(",");
            InvoiceItem it = i.getItems().get(idx);
            items.append("{" +
                "\"id\":"          + it.getId() + "," +
                "\"description\":\"" + esc(it.getDescription()) + "\"," +
                "\"quantity\":"    + it.getQuantity() + "," +
                "\"unitPrice\":"   + it.getUnitPrice() + "," +
                "\"taxRate\":"     + it.getTaxRate() + "," +
                "\"taxAmount\":"   + it.getTaxAmount() + "," +
                "\"lineTotal\":"   + it.getLineTotal() +
                "}");
        }
        items.append("]");
        return "{" +
            "\"id\":"              + i.getId() + "," +
            "\"invoiceNumber\":\"" + esc(i.getInvoiceNumber()) + "\"," +
            "\"clientId\":"        + i.getClientId() + "," +
            "\"clientName\":\""    + esc(i.getClientName()) + "\"," +
            "\"invoiceDate\":\""   + i.getInvoiceDate() + "\"," +
            "\"dueDate\":\""       + i.getDueDate() + "\"," +
            "\"subtotal\":"        + i.getSubtotal() + "," +
            "\"taxAmount\":"       + i.getTaxAmount() + "," +
            "\"discountAmount\":"  + i.getDiscountAmount() + "," +
            "\"totalAmount\":"     + i.getTotalAmount() + "," +
            "\"status\":\""        + esc(i.getStatus()) + "\"," +
            "\"notes\":\""         + esc(safeStr(i.getNotes())) + "\"," +
            "\"items\":"           + items +
            "}";
    }

    private String esc(String s)     { return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private String safeStr(String s) { return s == null ? "" : s; }
}
