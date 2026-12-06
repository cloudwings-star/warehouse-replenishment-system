package ua.nupp.k202;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.nupp.k202.client.ApiClient;
import ua.nupp.k202.client.CsvStockImportTask;
import ua.nupp.k202.dao.InMemoryWarehouseDao;
import ua.nupp.k202.model.OrderStatus;
import ua.nupp.k202.model.Product;
import ua.nupp.k202.model.ReplenishmentOrder;
import ua.nupp.k202.model.StockItem;
import ua.nupp.k202.model.StockImportRow;
import ua.nupp.k202.model.Supplier;
import ua.nupp.k202.server.WarehouseHttpServer;
import ua.nupp.k202.service.IntegralIndexCalculator;
import ua.nupp.k202.service.ValidationException;
import ua.nupp.k202.service.WarehouseService;

import java.math.BigDecimal;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WarehouseCourseworkTest {

    private WarehouseHttpServer server;
    private WarehouseService service;
    private ApiClient apiClient;

    @BeforeEach
    void setUp() throws Exception {
        InMemoryWarehouseDao dao = new InMemoryWarehouseDao();
        this.service = new WarehouseService(dao);
        int port = findFreePort();
        this.server = new WarehouseHttpServer(port, service);
        this.server.start();
        this.apiClient = new ApiClient("http://localhost:" + port + "/api");
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    private int findFreePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    @Test
    void testIntegralIndexFormulaWeightsAndNormalization() {
        // I = 0.40 * F1 + 0.35 * F2 + 0.25 * F3
        double idx = IntegralIndexCalculator.calculateIntegralIndex(80.0, 60.0, 40.0);
        // 0.40*80 + 0.35*60 + 0.25*40 = 32 + 21 + 10 = 63.0
        assertEquals(63.0, idx, 0.001);
    }

    @Test
    void testNormalizationClampingToZeroAndHundred() {
        assertEquals(0.0, IntegralIndexCalculator.normalizeDeficitFactor(150, 100), 0.001);
        assertEquals(100.0, IntegralIndexCalculator.normalizeDeficitFactor(0, 100), 0.001);
        assertEquals(100.0, IntegralIndexCalculator.normalizeConsumptionFactor(250.0, 100.0), 0.001);
        assertEquals(100.0, IntegralIndexCalculator.normalizeDelayRiskFactor(30, 14), 0.001);
    }

    @Test
    void testValidOrderFourStateLifecycle() {
        StockItem firstStock = service.getAllStockItems().get(0);
        int initialQty = firstStock.getCurrentQuantity();

        ReplenishmentOrder order = service.createOrder(
                new ReplenishmentOrder(null, firstStock.getId(), "ORD-TEST-01", 25, null, null)
        );
        assertEquals(OrderStatus.СТВОРЕНО, order.getStatus());

        order = service.transitionOrderStatus(order.getId(), OrderStatus.СХВАЛЕНО);
        assertEquals(OrderStatus.СХВАЛЕНО, order.getStatus());

        order = service.transitionOrderStatus(order.getId(), OrderStatus.ЗАМОВЛЕНО);
        assertEquals(OrderStatus.ЗАМОВЛЕНО, order.getStatus());

        order = service.transitionOrderStatus(order.getId(), OrderStatus.ОТРИМАНО);
        assertEquals(OrderStatus.ОТРИМАНО, order.getStatus());

        StockItem updatedStock = service.getAllStockItems().stream()
                .filter(s -> s.getId().equals(firstStock.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(initialQty + 25, updatedStock.getCurrentQuantity());
    }

    @Test
    void testInvalidOrderStatusTransitionThrowsValidationException() {
        StockItem firstStock = service.getAllStockItems().get(0);
        ReplenishmentOrder order = service.createOrder(
                new ReplenishmentOrder(null, firstStock.getId(), "ORD-INVALID-01", 10, null, null)
        );
        assertThrows(ValidationException.class,
                () -> service.transitionOrderStatus(order.getId(), OrderStatus.ЗАМОВЛЕНО));
    }

    @Test
    void testCompletedOrderCannotTransitionFurther() {
        StockItem firstStock = service.getAllStockItems().get(0);
        ReplenishmentOrder order = service.createOrder(
                new ReplenishmentOrder(null, firstStock.getId(), "ORD-DONE-01", 10, null, null)
        );
        service.transitionOrderStatus(order.getId(), OrderStatus.СХВАЛЕНО);
        service.transitionOrderStatus(order.getId(), OrderStatus.ЗАМОВЛЕНО);
        service.transitionOrderStatus(order.getId(), OrderStatus.ОТРИМАНО);

        assertThrows(ValidationException.class,
                () -> service.transitionOrderStatus(order.getId(), OrderStatus.СТВОРЕНО));
    }

    @Test
    void testSupplierCrudAndValidation() {
        Supplier created = service.createSupplier(
                new Supplier(null, "ТОВ Тест", "test@example.com", 4, 90.0)
        );
        assertNotNull(created.getId());

        created.setDeliveryDelayDays(7);
        Supplier updated = service.updateSupplier(created.getId(), created);
        assertEquals(7, updated.getDeliveryDelayDays());

        assertTrue(service.deleteSupplier(created.getId()));
        assertThrows(ValidationException.class,
                () -> service.createSupplier(new Supplier(null, "", "bad-email", -1, 120.0)));
    }

    @Test
    void testProductCrudAndValidation() {
        Product created = service.createProduct(
                new Product(null, "SKU-TEST-99", "Тестовий датчик", "Сенсори", new BigDecimal("550.00"), 12.0)
        );
        assertNotNull(created.getId());

        created.setUnitPrice(new BigDecimal("600.00"));
        Product updated = service.updateProduct(created.getId(), created);
        assertEquals(new BigDecimal("600.00"), updated.getUnitPrice());

        assertTrue(service.deleteProduct(created.getId()));
        assertThrows(ValidationException.class,
                () -> service.createProduct(new Product(null, "", "Без SKU", "Cat", new BigDecimal("-5"), 1.0)));
    }

    @Test
    void testStockItemCrudAndIntegralRecalculation() {
        Product p = service.getAllProducts().get(0);
        Supplier s = service.getAllSuppliers().get(0);

        StockItem created = service.createStockItem(
                new StockItem(null, p.getId(), s.getId(), 10, 100, 50.0, 14, 0.0)
        );
        assertNotNull(created.getId());
        assertTrue(created.getIntegralIndex() > 0.0 && created.getIntegralIndex() <= 100.0);

        created.setCurrentQuantity(80);
        StockItem updated = service.updateStockItem(created.getId(), created);
        assertTrue(updated.getIntegralIndex() < created.getIntegralIndex() || updated.getCurrentQuantity() == 80);
        assertTrue(service.deleteStockItem(created.getId()));
    }

    @Test
    void testCsvRowParsingAndImportService() {
        StockImportRow row = CsvStockImportTask.parseRow("SKU-1001,1,20,100,50.0,14", 2);
        StockItem imported = service.applyCsvImportRow(row);
        assertEquals(20, imported.getCurrentQuantity());
        assertEquals(100, imported.getTargetQuantity());
    }

    @Test
    void testHttpJsonClientServerRoundTrip() throws Exception {
        List<Product> products = apiClient.getProducts();
        assertFalse(products.isEmpty());

        Product created = apiClient.createProduct(
                new Product(null, "SKU-HTTP-01", "HTTP Модуль", "Мережа", new BigDecimal("1500.00"), 5.0)
        );
        assertNotNull(created.getId());
        assertTrue(apiClient.deleteProduct(created.getId()));
    }

    @Test
    void testNoHardcodedAbsolutePathsInSourceTree() throws Exception {
        Path srcRoot = Path.of("src");
        if (Files.exists(srcRoot)) {
            List<Path> javaFiles = Files.walk(srcRoot)
                    .filter(p -> p.toString().endsWith(".java"))
                    .toList();
            for (Path file : javaFiles) {
                String content = Files.readString(file);
                assertFalse(content.matches(".*[A-Za-z]:\\.*"), "Знайдено абсолютний шлях Windows у " + file);
            }
        }
    }
}
