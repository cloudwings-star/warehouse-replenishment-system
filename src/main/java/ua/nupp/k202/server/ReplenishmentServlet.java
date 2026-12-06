package ua.nupp.k202.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.nupp.k202.model.OrderStatus;
import ua.nupp.k202.model.Product;
import ua.nupp.k202.model.ReplenishmentOrder;
import ua.nupp.k202.model.StockItem;
import ua.nupp.k202.model.StockImportRow;
import ua.nupp.k202.model.Supplier;
import ua.nupp.k202.service.ValidationException;
import ua.nupp.k202.service.WarehouseService;

import java.io.IOException;
import java.util.Map;

/**
 * Servlet API шар обробки HTTP/JSON запитів для сутностей:
 * /api/suppliers, /api/products, /api/stocks, /api/orders, /api/stocks/import-row
 */
public class ReplenishmentServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(ReplenishmentServlet.class);

    private final WarehouseService service;
    private final ObjectMapper objectMapper;

    public ReplenishmentServlet(WarehouseService service) {
        this.service = service;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = normalizePath(req.getPathInfo());
        try {
            Object result = switch (path) {
                case "/suppliers" -> service.getAllSuppliers();
                case "/products" -> service.getAllProducts();
                case "/stocks" -> service.getAllStockItems();
                case "/orders" -> service.getAllOrders();
                default -> {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    yield Map.of("error", "Невідомий шлях API: " + path);
                }
            };
            objectMapper.writeValue(resp.getOutputStream(), result);
        } catch (Exception e) {
            handleError(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = normalizePath(req.getPathInfo());
        try {
            Object created;
            if ("/suppliers".equals(path)) {
                Supplier s = objectMapper.readValue(req.getInputStream(), Supplier.class);
                created = service.createSupplier(s);
            } else if ("/products".equals(path)) {
                Product p = objectMapper.readValue(req.getInputStream(), Product.class);
                created = service.createProduct(p);
            } else if ("/stocks".equals(path)) {
                StockItem item = objectMapper.readValue(req.getInputStream(), StockItem.class);
                created = service.createStockItem(item);
            } else if ("/stocks/import-row".equals(path)) {
                StockImportRow row = objectMapper.readValue(req.getInputStream(), StockImportRow.class);
                created = service.applyCsvImportRow(row);
            } else if ("/orders".equals(path)) {
                ReplenishmentOrder order = objectMapper.readValue(req.getInputStream(), ReplenishmentOrder.class);
                created = service.createOrder(order);
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                objectMapper.writeValue(resp.getOutputStream(), Map.of("error", "Невідомий шлях POST: " + path));
                return;
            }
            resp.setStatus(HttpServletResponse.SC_CREATED);
            objectMapper.writeValue(resp.getOutputStream(), created);
        } catch (Exception e) {
            handleError(resp, e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = normalizePath(req.getPathInfo());
        try {
            if (path.startsWith("/suppliers/")) {
                Long id = Long.parseLong(path.substring("/suppliers/".length()));
                Supplier s = objectMapper.readValue(req.getInputStream(), Supplier.class);
                objectMapper.writeValue(resp.getOutputStream(), service.updateSupplier(id, s));
            } else if (path.startsWith("/products/")) {
                Long id = Long.parseLong(path.substring("/products/".length()));
                Product p = objectMapper.readValue(req.getInputStream(), Product.class);
                objectMapper.writeValue(resp.getOutputStream(), service.updateProduct(id, p));
            } else if (path.startsWith("/stocks/")) {
                Long id = Long.parseLong(path.substring("/stocks/".length()));
                StockItem item = objectMapper.readValue(req.getInputStream(), StockItem.class);
                objectMapper.writeValue(resp.getOutputStream(), service.updateStockItem(id, item));
            } else if (path.startsWith("/orders/") && path.endsWith("/status")) {
                String middle = path.substring("/orders/".length(), path.length() - "/status".length());
                Long id = Long.parseLong(middle);
                @SuppressWarnings("unchecked")
                Map<String, String> body = objectMapper.readValue(req.getInputStream(), Map.class);
                OrderStatus target = OrderStatus.valueOf(body.get("status"));
                objectMapper.writeValue(resp.getOutputStream(), service.transitionOrderStatus(id, target));
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                objectMapper.writeValue(resp.getOutputStream(), Map.of("error", "Невідомий шлях PUT: " + path));
            }
        } catch (Exception e) {
            handleError(resp, e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String path = normalizePath(req.getPathInfo());
        try {
            boolean deleted;
            if (path.startsWith("/suppliers/")) {
                Long id = Long.parseLong(path.substring("/suppliers/".length()));
                deleted = service.deleteSupplier(id);
            } else if (path.startsWith("/products/")) {
                Long id = Long.parseLong(path.substring("/products/".length()));
                deleted = service.deleteProduct(id);
            } else if (path.startsWith("/stocks/")) {
                Long id = Long.parseLong(path.substring("/stocks/".length()));
                deleted = service.deleteStockItem(id);
            } else if (path.startsWith("/orders/")) {
                Long id = Long.parseLong(path.substring("/orders/".length()));
                deleted = service.deleteOrder(id);
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                objectMapper.writeValue(resp.getOutputStream(), Map.of("error", "Невідомий шлях DELETE: " + path));
                return;
            }
            objectMapper.writeValue(resp.getOutputStream(), Map.of("deleted", deleted));
        } catch (Exception e) {
            handleError(resp, e);
        }
    }

    private void handleError(HttpServletResponse resp, Exception e) throws IOException {
        if (e instanceof ValidationException || e instanceof IllegalArgumentException) {
            log.warn("Помилка валідації запиту: {}", e.getMessage());
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        } else {
            log.error("Внутрішня помилка сервера", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
        objectMapper.writeValue(resp.getOutputStream(), Map.of("error", e.getMessage()));
    }

    private String normalizePath(String pathInfo) {
        if (pathInfo == null || pathInfo.isBlank()) {
            return "/";
        }
        return pathInfo.startsWith("/") ? pathInfo : "/" + pathInfo;
    }
}
