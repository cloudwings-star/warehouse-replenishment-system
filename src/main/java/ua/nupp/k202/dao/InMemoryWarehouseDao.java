package ua.nupp.k202.dao;

import ua.nupp.k202.model.OrderStatus;
import ua.nupp.k202.model.Product;
import ua.nupp.k202.model.ReplenishmentOrder;
import ua.nupp.k202.model.StockItem;
import ua.nupp.k202.model.Supplier;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryWarehouseDao implements WarehouseDao {

    private final Map<Long, Supplier> suppliers = new ConcurrentHashMap<>();
    private final Map<Long, Product> products = new ConcurrentHashMap<>();
    private final Map<Long, StockItem> stockItems = new ConcurrentHashMap<>();
    private final Map<Long, ReplenishmentOrder> orders = new ConcurrentHashMap<>();

    private final AtomicLong supplierSeq = new AtomicLong(0);
    private final AtomicLong productSeq = new AtomicLong(0);
    private final AtomicLong stockSeq = new AtomicLong(0);
    private final AtomicLong orderSeq = new AtomicLong(0);

    public InMemoryWarehouseDao() {
        seedDefaults();
    }

    private void seedDefaults() {
        Supplier s1 = saveSupplier(new Supplier(null, "ТОВ \"ПромПостач Центр\"", "orders@prompostach.ua", 2, 92.5));
        Supplier s2 = saveSupplier(new Supplier(null, "ПП \"ЕлектроСклад Захід\"", "supply@electrosklad.ua", 6, 78.0));
        Supplier s3 = saveSupplier(new Supplier(null, "АТ \"ЛогістикСервіс Схід\"", "b2b@logistic-east.ua", 10, 65.0));

        Product p1 = saveProduct(new Product(null, "SKU-1001", "Серверний SSD NVMe 1TB", "Комплектуючі", new BigDecimal("4200.00"), 18.0));
        Product p2 = saveProduct(new Product(null, "SKU-1002", "Комутатор керований 24-port GbE", "Мережеве обладнання", new BigDecimal("9850.00"), 6.5));
        Product p3 = saveProduct(new Product(null, "SKU-1003", "Блок безперебійного живлення 1500VA", "Енергоживлення", new BigDecimal("6400.00"), 11.0));

        StockItem st1 = saveStockItem(new StockItem(null, p1.getId(), s1.getId(), 12, 120, 50.0, 14, 53.39));
        StockItem st2 = saveStockItem(new StockItem(null, p2.getId(), s2.getId(), 4, 40, 20.0, 14, 58.13));
        StockItem st3 = saveStockItem(new StockItem(null, p3.getId(), s3.getId(), 5, 60, 30.0, 14, 67.35));

        saveOrder(new ReplenishmentOrder(null, st1.getId(), "ORD-2026-0001", 108, OrderStatus.СТВОРЕНО, LocalDateTime.now()));
        saveOrder(new ReplenishmentOrder(null, st2.getId(), "ORD-2026-0002", 36, OrderStatus.СХВАЛЕНО, LocalDateTime.now()));
        saveOrder(new ReplenishmentOrder(null, st3.getId(), "ORD-2026-0003", 55, OrderStatus.ЗАМОВЛЕНО, LocalDateTime.now()));
    }

    @Override
    public List<Supplier> findAllSuppliers() {
        return new ArrayList<>(suppliers.values());
    }

    @Override
    public Optional<Supplier> findSupplierById(Long id) {
        return Optional.ofNullable(suppliers.get(id));
    }

    @Override
    public Supplier saveSupplier(Supplier supplier) {
        long id = supplier.getId() != null ? supplier.getId() : supplierSeq.incrementAndGet();
        supplier.setId(id);
        suppliers.put(id, supplier);
        return supplier;
    }

    @Override
    public Supplier updateSupplier(Supplier supplier) {
        if (supplier.getId() == null || !suppliers.containsKey(supplier.getId())) {
            throw new IllegalArgumentException("Постачальника не знайдено: id=" + supplier.getId());
        }
        suppliers.put(supplier.getId(), supplier);
        return supplier;
    }

    @Override
    public boolean deleteSupplier(Long id) {
        return suppliers.remove(id) != null;
    }

    @Override
    public List<Product> findAllProducts() {
        return new ArrayList<>(products.values());
    }

    @Override
    public Optional<Product> findProductById(Long id) {
        return Optional.ofNullable(products.get(id));
    }

    @Override
    public Optional<Product> findProductBySku(String sku) {
        return products.values().stream()
                .filter(p -> p.getSku() != null && p.getSku().equalsIgnoreCase(sku))
                .findFirst();
    }

    @Override
    public Product saveProduct(Product product) {
        long id = product.getId() != null ? product.getId() : productSeq.incrementAndGet();
        product.setId(id);
        products.put(id, product);
        return product;
    }

    @Override
    public Product updateProduct(Product product) {
        if (product.getId() == null || !products.containsKey(product.getId())) {
            throw new IllegalArgumentException("Товар не знайдено: id=" + product.getId());
        }
        products.put(product.getId(), product);
        return product;
    }

    @Override
    public boolean deleteProduct(Long id) {
        return products.remove(id) != null;
    }

    @Override
    public List<StockItem> findAllStockItems() {
        return new ArrayList<>(stockItems.values());
    }

    @Override
    public Optional<StockItem> findStockItemById(Long id) {
        return Optional.ofNullable(stockItems.get(id));
    }

    @Override
    public StockItem saveStockItem(StockItem stockItem) {
        long id = stockItem.getId() != null ? stockItem.getId() : stockSeq.incrementAndGet();
        stockItem.setId(id);
        stockItems.put(id, stockItem);
        return stockItem;
    }

    @Override
    public StockItem updateStockItem(StockItem stockItem) {
        if (stockItem.getId() == null || !stockItems.containsKey(stockItem.getId())) {
            throw new IllegalArgumentException("Запас не знайдено: id=" + stockItem.getId());
        }
        stockItems.put(stockItem.getId(), stockItem);
        return stockItem;
    }

    @Override
    public boolean deleteStockItem(Long id) {
        return stockItems.remove(id) != null;
    }

    @Override
    public List<ReplenishmentOrder> findAllOrders() {
        return new ArrayList<>(orders.values());
    }

    @Override
    public Optional<ReplenishmentOrder> findOrderById(Long id) {
        return Optional.ofNullable(orders.get(id));
    }

    @Override
    public ReplenishmentOrder saveOrder(ReplenishmentOrder order) {
        long id = order.getId() != null ? order.getId() : orderSeq.incrementAndGet();
        order.setId(id);
        if (order.getCreatedAt() == null) {
            order.setCreatedAt(LocalDateTime.now());
        }
        orders.put(id, order);
        return order;
    }

    @Override
    public ReplenishmentOrder updateOrder(ReplenishmentOrder order) {
        if (order.getId() == null || !orders.containsKey(order.getId())) {
            throw new IllegalArgumentException("Замовлення не знайдено: id=" + order.getId());
        }
        orders.put(order.getId(), order);
        return order;
    }

    @Override
    public boolean deleteOrder(Long id) {
        return orders.remove(id) != null;
    }
}