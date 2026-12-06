package ua.nupp.k202.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.nupp.k202.dao.WarehouseDao;
import ua.nupp.k202.model.OrderStatus;
import ua.nupp.k202.model.Product;
import ua.nupp.k202.model.ReplenishmentOrder;
import ua.nupp.k202.model.StockItem;
import ua.nupp.k202.model.StockImportRow;
import ua.nupp.k202.model.Supplier;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

public class WarehouseService {

    private static final Logger log = LoggerFactory.getLogger(WarehouseService.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final WarehouseDao dao;

    public WarehouseService(WarehouseDao dao) {
        this.dao = dao;
    }

    // --- Suppliers ---
    public List<Supplier> getAllSuppliers() {
        return dao.findAllSuppliers();
    }

    public Supplier createSupplier(Supplier supplier) {
        validateSupplier(supplier);
        Supplier saved = dao.saveSupplier(supplier);
        log.info("Створено постачальника id={}, name={}", saved.getId(), saved.getName());
        return saved;
    }

    public Supplier updateSupplier(Long id, Supplier supplier) {
        if (id == null) {
            throw new ValidationException("ID постачальника не задано");
        }
        dao.findSupplierById(id).orElseThrow(() -> new ValidationException("Постачальника не знайдено: " + id));
        supplier.setId(id);
        validateSupplier(supplier);
        Supplier updated = dao.updateSupplier(supplier);
        recalculateAllStockIndices();
        log.info("Оновлено постачальника id={}", updated.getId());
        return updated;
    }

    public boolean deleteSupplier(Long id) {
        boolean deleted = dao.deleteSupplier(id);
        log.info("Видалення постачальника id={}, успіх={}", id, deleted);
        return deleted;
    }

    // --- Products ---
    public List<Product> getAllProducts() {
        return dao.findAllProducts();
    }

    public Product createProduct(Product product) {
        validateProduct(product);
        Product saved = dao.saveProduct(product);
        log.info("Створено товар id={}, sku={}", saved.getId(), saved.getSku());
        return saved;
    }

    public Product updateProduct(Long id, Product product) {
        if (id == null) {
            throw new ValidationException("ID товару не задано");
        }
        dao.findProductById(id).orElseThrow(() -> new ValidationException("Товар не знайдено: " + id));
        product.setId(id);
        validateProduct(product);
        Product updated = dao.updateProduct(product);
        recalculateAllStockIndices();
        log.info("Оновлено товар id={}, sku={}", updated.getId(), updated.getSku());
        return updated;
    }

    public boolean deleteProduct(Long id) {
        boolean deleted = dao.deleteProduct(id);
        log.info("Видалення товару id={}, успіх={}", id, deleted);
        return deleted;
    }

    // --- Stock Items ---
    public List<StockItem> getAllStockItems() {
        return dao.findAllStockItems();
    }

    public StockItem createStockItem(StockItem item) {
        validateStockItem(item);
        double index = computeIndexForStock(item);
        item.setIntegralIndex(index);
        StockItem saved = dao.saveStockItem(item);
        log.info("Створено запис запасу id={}, integralIndex={}", saved.getId(), saved.getIntegralIndex());
        return saved;
    }

    public StockItem updateStockItem(Long id, StockItem item) {
        if (id == null) {
            throw new ValidationException("ID запасу не задано");
        }
        dao.findStockItemById(id).orElseThrow(() -> new ValidationException("Запас не знайдено: " + id));
        item.setId(id);
        validateStockItem(item);
        item.setIntegralIndex(computeIndexForStock(item));
        StockItem updated = dao.updateStockItem(item);
        log.info("Оновлено запас id={}, integralIndex={}", updated.getId(), updated.getIntegralIndex());
        return updated;
    }

    public boolean deleteStockItem(Long id) {
        boolean deleted = dao.deleteStockItem(id);
        log.info("Видалення запасу id={}, успіх={}", id, deleted);
        return deleted;
    }

    public StockItem applyCsvImportRow(StockImportRow row) {
        if (row == null || row.getSku() == null || row.getSku().isBlank()) {
            throw new ValidationException("SKU у рядку CSV не може бути порожнім");
        }
        Product product = dao.findProductBySku(row.getSku().trim())
                .orElseThrow(() -> new ValidationException("Товар з SKU '" + row.getSku() + "' не знайдено"));
        Supplier supplier = dao.findSupplierById(row.getSupplierId())
                .orElseThrow(() -> new ValidationException("Постачальника з ID '" + row.getSupplierId() + "' не знайдено"));

        StockItem targetItem = dao.findAllStockItems().stream()
                .filter(s -> s.getProductId().equals(product.getId()) && s.getSupplierId().equals(supplier.getId()))
                .findFirst()
                .orElseGet(() -> {
                    StockItem created = new StockItem();
                    created.setProductId(product.getId());
                    created.setSupplierId(supplier.getId());
                    return created;
                });

        targetItem.setCurrentQuantity(row.getCurrentQuantity());
        targetItem.setTargetQuantity(row.getTargetQuantity());
        targetItem.setMaxDailyConsumption(row.getMaxDailyConsumption() > 0 ? row.getMaxDailyConsumption() : 50.0);
        targetItem.setMaxDelayDays(row.getMaxDelayDays() > 0 ? row.getMaxDelayDays() : 14);
        validateStockItem(targetItem);
        targetItem.setIntegralIndex(computeIndexForStock(targetItem));

        if (targetItem.getId() == null) {
            return dao.saveStockItem(targetItem);
        }
        return dao.updateStockItem(targetItem);
    }

    // --- Replenishment Orders & 4-state lifecycle ---
    public List<ReplenishmentOrder> getAllOrders() {
        return dao.findAllOrders();
    }

    public ReplenishmentOrder createOrder(ReplenishmentOrder order) {
        if (order == null) {
            throw new ValidationException("Дані замовлення не передано");
        }
        if (order.getStockItemId() == null) {
            throw new ValidationException("Не вказано ID позиції запасу");
        }
        dao.findStockItemById(order.getStockItemId())
                .orElseThrow(() -> new ValidationException("Позицію запасу не знайдено: " + order.getStockItemId()));
        if (order.getOrderNumber() == null || order.getOrderNumber().isBlank()) {
            throw new ValidationException("Номер замовлення є обов'язковим");
        }
        if (order.getQuantity() <= 0) {
            throw new ValidationException("Кількість для поповнення має бути більшою за 0");
        }
        order.setStatus(OrderStatus.СТВОРЕНО);
        if (order.getCreatedAt() == null) {
            order.setCreatedAt(LocalDateTime.now());
        }
        ReplenishmentOrder saved = dao.saveOrder(order);
        log.info("Створено замовлення поповнення id={}, номер={}, статус={}",
                saved.getId(), saved.getOrderNumber(), saved.getStatus());
        return saved;
    }

    public ReplenishmentOrder transitionOrderStatus(Long orderId, OrderStatus targetStatus) {
        if (orderId == null || targetStatus == null) {
            throw new ValidationException("ID замовлення та цільовий статус є обов'язковими");
        }
        ReplenishmentOrder order = dao.findOrderById(orderId)
                .orElseThrow(() -> new ValidationException("Замовлення не знайдено: " + orderId));
        OrderStatus current = order.getStatus();
        if (!current.canTransitionTo(targetStatus)) {
            throw new ValidationException("Неприпустимий перехід стану замовлення: " + current + " -> " + targetStatus);
        }
        order.setStatus(targetStatus);
        ReplenishmentOrder updated = dao.updateOrder(order);

        if (targetStatus == OrderStatus.ОТРИМАНО) {
            dao.findStockItemById(updated.getStockItemId()).ifPresent(stock -> {
                stock.setCurrentQuantity(stock.getCurrentQuantity() + updated.getQuantity());
                stock.setIntegralIndex(computeIndexForStock(stock));
                dao.updateStockItem(stock);
            });
        }
        log.info("Змінено стан замовлення id={}: {} -> {}", orderId, current, targetStatus);
        return updated;
    }

    public boolean deleteOrder(Long id) {
        boolean deleted = dao.deleteOrder(id);
        log.info("Видалення замовлення id={}, успіх={}", id, deleted);
        return deleted;
    }

    public void recalculateAllStockIndices() {
        for (StockItem item : dao.findAllStockItems()) {
            item.setIntegralIndex(computeIndexForStock(item));
            dao.updateStockItem(item);
        }
    }

    public double computeIndexForStock(StockItem item) {
        Product product = dao.findProductById(item.getProductId())
                .orElseThrow(() -> new ValidationException("Товар не знайдено: id=" + item.getProductId()));
        Supplier supplier = dao.findSupplierById(item.getSupplierId())
                .orElseThrow(() -> new ValidationException("Постачальник не знайдено: id=" + item.getSupplierId()));

        double maxConsumption = item.getMaxDailyConsumption() > 0 ? item.getMaxDailyConsumption() : 50.0;
        int maxDelay = item.getMaxDelayDays() > 0 ? item.getMaxDelayDays() : 14;

        return IntegralIndexCalculator.calculateForStock(
                item.getCurrentQuantity(),
                item.getTargetQuantity(),
                product.getDailyConsumption(),
                maxConsumption,
                supplier.getDeliveryDelayDays(),
                maxDelay
        );
    }

    private void validateSupplier(Supplier supplier) {
        if (supplier == null) {
            throw new ValidationException("Постачальник не може бути порожнім");
        }
        if (supplier.getName() == null || supplier.getName().isBlank()) {
            throw new ValidationException("Назва постачальника є обов'язковою");
        }
        if (supplier.getContactEmail() == null || !EMAIL_PATTERN.matcher(supplier.getContactEmail().trim()).matches()) {
            throw new ValidationException("Некоректний email постачальника");
        }
        if (supplier.getDeliveryDelayDays() < 0) {
            throw new ValidationException("Затримка постачання не може бути від'ємною");
        }
        if (supplier.getReliabilityScore() < 0 || supplier.getReliabilityScore() > 100) {
            throw new ValidationException("Надійність постачальника має бути в межах 0..100");
        }
    }

    private void validateProduct(Product product) {
        if (product == null) {
            throw new ValidationException("Товар не може бути порожнім");
        }
        if (product.getSku() == null || product.getSku().isBlank()) {
            throw new ValidationException("Артикул (SKU) товару є обов'язковим");
        }
        if (product.getName() == null || product.getName().isBlank()) {
            throw new ValidationException("Назва товару є обов'язковою");
        }
        if (product.getCategory() == null || product.getCategory().isBlank()) {
            throw new ValidationException("Категорія товару є обов'язковою");
        }
        if (product.getUnitPrice() == null || product.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Ціна одиниці товару не може бути від'ємною");
        }
        if (product.getDailyConsumption() < 0) {
            throw new ValidationException("Добове споживання не може бути від'ємним");
        }
    }

    private void validateStockItem(StockItem item) {
        if (item == null) {
            throw new ValidationException("Запис запасу не може бути порожнім");
        }
        if (item.getProductId() == null) {
            throw new ValidationException("Не вказано товар для запасу");
        }
        if (item.getSupplierId() == null) {
            throw new ValidationException("Не вказано постачальника для запасу");
        }
        if (item.getCurrentQuantity() < 0) {
            throw new ValidationException("Поточний залишок не може бути від'ємним");
        }
        if (item.getTargetQuantity() <= 0) {
            throw new ValidationException("Цільовий запас має бути більшим за 0");
        }
    }
}