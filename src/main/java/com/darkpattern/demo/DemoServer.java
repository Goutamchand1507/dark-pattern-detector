package com.darkpattern.demo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * A tiny built-in web server that hosts two demo shops:
 *   /dark/...  a shop FULL of dark patterns (so you can see the tool detect them)
 *   /clean/... an honest shop (to prove the tool does not raise false alarms)
 * It only listens on your own computer (localhost), nothing goes on the internet.
 */
public final class DemoServer {

    private final HttpServer server;
    private final String baseUrl;

    private DemoServer(HttpServer server, String baseUrl) {
        this.server = server;
        this.baseUrl = baseUrl;
    }

    public static DemoServer start() throws IOException {
        HttpServer s = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        final long deadline = System.currentTimeMillis() + 2L * 60 * 60 * 1000; // honest sale: ends in 2 hours
        s.createContext("/", ex -> handle(ex, deadline));
        s.start();
        return new DemoServer(s, "http://localhost:" + s.getAddress().getPort());
    }

    public String baseUrl() { return baseUrl; }

    public void stop() { server.stop(0); }

    private static void handle(HttpExchange ex, long deadline) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.equals("/")) {
                String page = "<html><body style='font-family:Arial'><h2>Dark Pattern Detector demo shops</h2>"
                        + "<p><a href='/dark/index.html'>Manipulative shop</a></p>"
                        + "<p><a href='/clean/index.html'>Honest shop</a></p></body></html>";
                send(ex, 200, page);
                return;
            }
            if (path.endsWith("/")) path = path + "index.html";
            if (path.contains("..") || !path.endsWith(".html")) {
                send(ex, 404, "Not found");
                return;
            }
            try (InputStream in = DemoServer.class.getResourceAsStream("/demo" + path)) {
                if (in == null) {
                    send(ex, 404, "Not found");
                    return;
                }
                String html = new String(in.readAllBytes(), StandardCharsets.UTF_8)
                        .replace("{{DEADLINE}}", String.valueOf(deadline));
                send(ex, 200, html);
            }
        } finally {
            ex.close();
        }
    }

    private static void send(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
