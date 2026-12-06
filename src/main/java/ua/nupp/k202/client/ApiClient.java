package ua.nupp.k202.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ua.nupp.k202.model.OrderStatus;
import ua.nupp.k202.model.Product;
import ua.nupp.k202.model.ReplenishmentOrder;
import ua.nupp.k202.model.StockItem;
import ua.nupp.k202.model.StockImportRow;
import ua.nupp.k202.model.Supplier;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class ApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public List<Supplier> getSuppliers() throws IOException, InterruptedException {
        return getList("/suppliers", new TypeReference<>() {});
    }

    public Supplier createSupplier(Supplier s) throws IOException, InterruptedException {
        return post("/suppliers", s, Supplier.class);
    }

    public boolean deleteSupplier(Long id) throws IOException, InterruptedException {
        return delete("/suppliers/" + id);
    }

    public List<Product> getProducts() throws IOException, InterruptedException {
        return getList("/products", new TypeReference<>() {});
    }

    public Product createProduct(Product p) throws IOException, InterruptedException {
        return post("/products", p, Product.class);
    }

    public boolean deleteProduct(Long id) throws IOException, InterruptedException {
        return delete("/products/" + id);
    }

    public List<StockItem> getStocks() throws IOException, InterruptedException {
        return getList("/stocks", new TypeReference<>() {});
    }

    public StockItem createStock(StockItem item) throws IOException, InterruptedException {
        return post("/stocks", item, StockItem.class);
    }

    public StockItem importStockRow(StockImportRow row) throws IOException, InterruptedException {
        return post("/stocks/import-row", row, StockItem.class);
    }

    public boolean deleteStock(Long id) throws IOException, InterruptedException {
        return delete("/stocks/" + id);
    }

    public List<ReplenishmentOrder> getOrders() throws IOException, InterruptedException {
        return getList("/orders", new TypeReference<>() {});
    }

    public ReplenishmentOrder createOrder(ReplenishmentOrder order) throws IOException, InterruptedException {
        return post("/orders", order, ReplenishmentOrder.class);
    }

    public ReplenishmentOrder updateOrderStatus(Long orderId, OrderStatus status) throws IOException, InterruptedException {
        String json = mapper.writeValueAsString(Map.of("status", status.name()));
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/orders/" + orderId + "/status"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        ensureSuccess(resp);
        return mapper.readValue(resp.body(), ReplenishmentOrder.class);
    }

    public boolean deleteOrder(Long id) throws IOException, InterruptedException {
        return delete("/orders/" + id);
    }

    private <T> List<T> getList(String path, TypeReference<List<T>> typeRef) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .GET()
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        ensureSuccess(resp);
        return mapper.readValue(resp.body(), typeRef);
    }

    private <T> T post(String path, Object payload, Class<T> clazz) throws IOException, InterruptedException {
        String json = mapper.writeValueAsString(payload);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        ensureSuccess(resp);
        return mapper.readValue(resp.body(), clazz);
    }

    private boolean delete(String path) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .DELETE()
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        ensureSuccess(resp);
        return true;
    }

    private void ensureSuccess(HttpResponse<String> resp) {
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new IllegalStateException("HTTP " + resp.statusCode() + ": " + resp.body());
        }
    }
}
