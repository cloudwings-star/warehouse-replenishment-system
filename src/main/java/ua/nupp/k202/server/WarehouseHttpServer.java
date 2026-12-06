package ua.nupp.k202.server;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import jakarta.servlet.AsyncContext;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.ReadListener;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConnection;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpUpgradeHandler;
import jakarta.servlet.http.Part;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.nupp.k202.service.WarehouseService;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

public class WarehouseHttpServer {

    private static final Logger log = LoggerFactory.getLogger(WarehouseHttpServer.class);

    private final HttpServer server;

    public WarehouseHttpServer(int port, WarehouseService service) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        ReplenishmentServlet servlet = new ReplenishmentServlet(service);

        this.server.createContext("/api", exchange -> {
            try {
                handleExchange(exchange, servlet);
            } catch (Exception ex) {
                log.error("Помилка обробки HTTP-запиту", ex);
                byte[] err = ("{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}").getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(500, err.length);
                exchange.getResponseBody().write(err);
                exchange.close();
            }
        });
        this.server.setExecutor(Executors.newCachedThreadPool());
    }

    public void start() {
        server.start();
        log.info("HTTP-сервер запущено на порту {}", server.getAddress().getPort());
    }

    public void stop() {
        server.stop(0);
        log.info("HTTP-сервер зупинено");
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    private void handleExchange(HttpExchange exchange, ReplenishmentServlet servlet) throws Exception {
        String fullPath = exchange.getRequestURI().getPath();
        String pathInfo = fullPath.startsWith("/api") ? fullPath.substring("/api".length()) : fullPath;

        byte[] requestBody = exchange.getRequestBody().readAllBytes();
        ByteArrayOutputStream responseBody = new ByteArrayOutputStream();
        Map<String, String> responseHeaders = new HashMap<>();
        int[] statusCode = new int[]{200};

        HttpServletRequest request = new SimpleHttpServletRequest(exchange, pathInfo, requestBody);
        HttpServletResponse response = new SimpleHttpServletResponse(statusCode, responseHeaders, responseBody);

        servlet.service(request, response);

        Headers outHeaders = exchange.getResponseHeaders();
        responseHeaders.forEach(outHeaders::set);
        byte[] bytes = responseBody.toByteArray();
        exchange.sendResponseHeaders(statusCode[0], bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            exchange.getResponseBody().write(bytes);
        }
        exchange.close();
    }

    private static String escapeJson(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private record SimpleHttpServletRequest(HttpExchange exchange, String pathInfo, byte[] body)
            implements HttpServletRequest {

        @Override
        public String getMethod() {
            return exchange.getRequestMethod();
        }

        @Override
        public String getPathInfo() {
            return pathInfo;
        }

        @Override
        public String getPathTranslated() {
            return null;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return in.read();
                }

                @Override
                public boolean isFinished() {
                    return in.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                }
            };
        }

        @Override
        public String getHeader(String name) {
            return exchange.getRequestHeaders().getFirst(name);
        }

        @Override
        public String getCharacterEncoding() {
            return StandardCharsets.UTF_8.name();
        }

        @Override
        public void setCharacterEncoding(String env) {
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }

        @Override
        public String getContentType() {
            return getHeader("Content-Type");
        }

        @Override
        public String getAuthType() {
            return null;
        }

        @Override
        public Cookie[] getCookies() {
            return new Cookie[0];
        }

        @Override
        public long getDateHeader(String name) {
            return -1;
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            List<String> values = exchange.getRequestHeaders().get(name);
            return Collections.enumeration(values != null ? values : List.of());
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            return Collections.enumeration(exchange.getRequestHeaders().keySet());
        }

        @Override
        public int getIntHeader(String name) {
            String val = getHeader(name);
            return val != null ? Integer.parseInt(val) : -1;
        }

        @Override
        public String getContextPath() {
            return "/api";
        }

        @Override
        public String getQueryString() {
            return exchange.getRequestURI().getRawQuery();
        }

        @Override
        public String getRemoteUser() {
            return null;
        }

        @Override
        public boolean isUserInRole(String role) {
            return false;
        }

        @Override
        public Principal getUserPrincipal() {
            return null;
        }

        @Override
        public String getRequestedSessionId() {
            return null;
        }

        @Override
        public String getRequestURI() {
            return exchange.getRequestURI().getRawPath();
        }

        @Override
        public StringBuffer getRequestURL() {
            return new StringBuffer("http://localhost" + getRequestURI());
        }

        @Override
        public String getServletPath() {
            return "";
        }

        @Override
        public HttpSession getSession(boolean create) {
            return null;
        }

        @Override
        public HttpSession getSession() {
            return null;
        }

        @Override
        public String changeSessionId() {
            return null;
        }

        @Override
        public boolean isRequestedSessionIdValid() {
            return false;
        }

        @Override
        public boolean isRequestedSessionIdFromCookie() {
            return false;
        }

        @Override
        public boolean isRequestedSessionIdFromURL() {
            return false;
        }

        @Override
        public boolean authenticate(HttpServletResponse response) {
            return false;
        }

        @Override
        public void login(String username, String password) {
        }

        @Override
        public void logout() {
        }

        @Override
        public AsyncContext startAsync() {
            return null;
        }

        @Override
        public AsyncContext startAsync(ServletRequest servletRequest, ServletResponse servletResponse) {
            return null;
        }

        @Override
        public boolean isAsyncStarted() {
            return false;
        }

        @Override
        public boolean isAsyncSupported() {
            return false;
        }

        @Override
        public AsyncContext getAsyncContext() {
            return null;
        }

        @Override
        public DispatcherType getDispatcherType() {
            return DispatcherType.REQUEST;
        }

        @Override
        public String getRequestId() {
            return "";
        }

        @Override
        public String getProtocolRequestId() {
            return "";
        }

        @Override
        public ServletConnection getServletConnection() {
            return null;
        }

        @Override
        public Object getAttribute(String name) {
            return null;
        }

        @Override
        public Enumeration<String> getAttributeNames() {
            return Collections.emptyEnumeration();
        }

        @Override
        public String getParameter(String name) {
            return null;
        }

        @Override
        public Enumeration<String> getParameterNames() {
            return Collections.emptyEnumeration();
        }

        @Override
        public String[] getParameterValues(String name) {
            return new String[0];
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            return Collections.emptyMap();
        }

        @Override
        public String getProtocol() {
            return "HTTP/1.1";
        }

        @Override
        public String getScheme() {
            return "http";
        }

        @Override
        public String getServerName() {
            return "localhost";
        }

        @Override
        public int getServerPort() {
            return exchange.getLocalAddress().getPort();
        }

        @Override
        public BufferedReader getReader() {
            return null;
        }

        @Override
        public String getRemoteAddr() {
            return exchange.getRemoteAddress().getAddress().getHostAddress();
        }

        @Override
        public String getRemoteHost() {
            return exchange.getRemoteAddress().getHostName();
        }

        @Override
        public void setAttribute(String name, Object o) {
        }

        @Override
        public void removeAttribute(String name) {
        }

        @Override
        public Locale getLocale() {
            return Locale.getDefault();
        }

        @Override
        public Enumeration<Locale> getLocales() {
            return Collections.enumeration(List.of(Locale.getDefault()));
        }

        @Override
        public boolean isSecure() {
            return false;
        }

        @Override
        public RequestDispatcher getRequestDispatcher(String path) {
            return null;
        }

        @Override
        public int getRemotePort() {
            return exchange.getRemoteAddress().getPort();
        }

        @Override
        public String getLocalName() {
            return "localhost";
        }

        @Override
        public String getLocalAddr() {
            return exchange.getLocalAddress().getAddress().getHostAddress();
        }

        @Override
        public int getLocalPort() {
            return exchange.getLocalAddress().getPort();
        }

        @Override
        public ServletContext getServletContext() {
            return null;
        }

        @Override
        public <T extends HttpUpgradeHandler> T upgrade(Class<T> httpUpgradeHandlerClass) {
            return null;
        }

        @Override
        public Collection<Part> getParts() {
            return List.of();
        }

        @Override
        public Part getPart(String name) {
            return null;
        }
    }

    private record SimpleHttpServletResponse(int[] statusCode, Map<String, String> headers, ByteArrayOutputStream out)
            implements HttpServletResponse {

        @Override
        public void setStatus(int sc) {
            statusCode[0] = sc;
        }

        @Override
        public int getStatus() {
            return statusCode[0];
        }

        @Override
        public void setContentType(String type) {
            headers.put("Content-Type", type);
        }

        @Override
        public ServletOutputStream getOutputStream() {
            return new ServletOutputStream() {
                @Override
                public void write(int b) {
                    out.write(b);
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setWriteListener(WriteListener writeListener) {
                }
            };
        }

        @Override
        public PrintWriter getWriter() {
            return new PrintWriter(out, true, StandardCharsets.UTF_8);
        }

        @Override
        public void sendError(int sc, String msg) throws IOException {
            setStatus(sc);
            getWriter().write("{\"error\":\"" + escapeJson(msg) + "\"}");
        }

        @Override
        public void sendError(int sc) throws IOException {
            sendError(sc, "Error " + sc);
        }

        @Override
        public void sendRedirect(String location) {
            setStatus(302);
            headers.put("Location", location);
        }

        @Override
        public void addCookie(Cookie cookie) {
        }

        @Override
        public boolean containsHeader(String name) {
            return headers.containsKey(name);
        }

        @Override
        public String encodeURL(String url) {
            return url;
        }

        @Override
        public String encodeRedirectURL(String url) {
            return url;
        }

        @Override
        public void setDateHeader(String name, long date) {
        }

        @Override
        public void addDateHeader(String name, long date) {
        }

        @Override
        public void setHeader(String name, String value) {
            headers.put(name, value);
        }

        @Override
        public void addHeader(String name, String value) {
            headers.put(name, value);
        }

        @Override
        public void setIntHeader(String name, int value) {
            headers.put(name, String.valueOf(value));
        }

        @Override
        public void addIntHeader(String name, int value) {
            headers.put(name, String.valueOf(value));
        }

        @Override
        public String getHeader(String name) {
            return headers.get(name);
        }

        @Override
        public Collection<String> getHeaders(String name) {
            String v = headers.get(name);
            return v != null ? List.of(v) : List.of();
        }

        @Override
        public Collection<String> getHeaderNames() {
            return headers.keySet();
        }

        @Override
        public String getCharacterEncoding() {
            return StandardCharsets.UTF_8.name();
        }

        @Override
        public String getContentType() {
            return headers.get("Content-Type");
        }

        @Override
        public void setCharacterEncoding(String charset) {
        }

        @Override
        public void setContentLength(int len) {
        }

        @Override
        public void setContentLengthLong(long len) {
        }

        @Override
        public void setBufferSize(int size) {
        }

        @Override
        public int getBufferSize() {
            return out.size();
        }

        @Override
        public void flushBuffer() {
        }

        @Override
        public void resetBuffer() {
            out.reset();
        }

        @Override
        public boolean isCommitted() {
            return false;
        }

        @Override
        public void reset() {
            out.reset();
            headers.clear();
        }

        @Override
        public void setLocale(Locale loc) {
        }

        @Override
        public Locale getLocale() {
            return Locale.getDefault();
        }
    }
}