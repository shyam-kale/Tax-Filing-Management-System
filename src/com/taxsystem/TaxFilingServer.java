package com.taxsystem;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import com.taxsystem.servlet.*;
import com.taxsystem.util.ResponseUtil;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.Executors;

/**
 * Main entry point — starts embedded HTTP server on port 5000.
 * No external web container (Tomcat/Jetty) required.
 */
public class TaxFilingServer {

    private static final int PORT = 5000;
    // Resolve web directory relative to the JAR/class location
    private static final Path WEB_ROOT = Paths.get("web").toAbsolutePath();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // ── API Routes ─────────────────────────────────────────────────────
        AuthHandler        authHandler    = new AuthHandler();
        InvoiceHandler     invoiceHandler = new InvoiceHandler();
        ClientHandler      clientHandler  = new ClientHandler();
        TaxReturnHandler   taxRetHandler  = new TaxReturnHandler();
        PaymentHandler     payHandler     = new PaymentHandler();
        ExpenseHandler     expHandler     = new ExpenseHandler();
        ReportHandler      reportHandler  = new ReportHandler();
        UserHandler        userHandler    = new UserHandler();
        TaxCategoryHandler taxCatHandler  = new TaxCategoryHandler();

        server.createContext("/api/auth",            authHandler);
        server.createContext("/api/invoices",        invoiceHandler);
        server.createContext("/api/clients",         clientHandler);
        server.createContext("/api/tax-returns",     taxRetHandler);
        server.createContext("/api/tax-periods",     taxRetHandler);
        server.createContext("/api/payments",        payHandler);
        server.createContext("/api/expenses",        expHandler);
        server.createContext("/api/expense-categories", expHandler);
        server.createContext("/api/reports",         reportHandler);
        server.createContext("/api/users",           userHandler);
        server.createContext("/api/roles",           userHandler);
        server.createContext("/api/tax-categories",  taxCatHandler);

        // ── Static file server (serves web/ directory) ─────────────────────
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(Executors.newFixedThreadPool(20));
        server.start();

        System.out.println("====================================================");
        System.out.println("  Tax Filing Management System -- Server Started  ");
        System.out.println("  URL : http://localhost:" + PORT);
        System.out.println("  Web : " + WEB_ROOT);
        System.out.println("====================================================");
        System.out.println("  Credentials:");
        System.out.println("    Admin       : admin / Admin@123");
        System.out.println("    Accountant  : accountant1 / Acc@1234");
        System.out.println("    Manager     : manager1 / Mgr@1234");
    }

    /** Serves static files from the web/ directory. */
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            String uriPath = ex.getRequestURI().getPath();
            if ("/".equals(uriPath) || uriPath.isBlank()) uriPath = "/login.html";

            // Security: prevent path traversal
            Path file = WEB_ROOT.resolve(uriPath.substring(1)).normalize();
            if (!file.startsWith(WEB_ROOT)) {
                ResponseUtil.sendJson(ex, 403, "{\"error\":\"Forbidden\"}");
                return;
            }
            if (!file.toFile().exists()) {
                // SPA fallback → index
                file = WEB_ROOT.resolve("login.html");
            }
            ResponseUtil.sendFile(ex, file);
        }
    }
}
