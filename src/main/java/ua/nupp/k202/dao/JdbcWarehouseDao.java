package ua.nupp.k202.dao;

import ua.nupp.k202.model.OrderStatus;
import ua.nupp.k202.model.Product;
import ua.nupp.k202.model.ReplenishmentOrder;
import ua.nupp.k202.model.StockItem;
import ua.nupp.k202.model.Supplier;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcWarehouseDao implements WarehouseDao {

    private final String jdbcUrl;
    private final String username;
    private final String password;

    public JdbcWarehouseDao(String jdbcUrl, String username, String password) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    @Override
    public List<Supplier> findAllSuppliers() {
        List<Supplier> list = new ArrayList<>();
        String sql = "SELECT id, name, contact_email, delivery_delay_days, reliability_score FROM suppliers ORDER BY id";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapSupplier(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка читання постачальників з MySQL", e);
        }
        return list;
    }

    @Override
    public Optional<Supplier> findSupplierById(Long id) {
        String sql = "SELECT id, name, contact_email, delivery_delay_days, reliability_score FROM suppliers WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapSupplier(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка пошуку постачальника за ID", e);
        }
        return Optional.empty();
    }

    @Override
    public Supplier saveSupplier(Supplier supplier) {
        String sql = "INSERT INTO suppliers (name, contact_email, delivery_delay_days, reliability_score) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, supplier.getName());
            ps.setString(2, supplier.getContactEmail());
            ps.setInt(3, supplier.getDeliveryDelayDays());
            ps.setDouble(4, supplier.getReliabilityScore());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    supplier.setId(keys.getLong(1));
                }
            }
            return supplier;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка збереження постачальника в MySQL", e);
        }
    }

    @Override
    public Supplier updateSupplier(Supplier supplier) {
        String sql = "UPDATE suppliers SET name = ?, contact_email = ?, delivery_delay_days = ?, reliability_score = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, supplier.getName());
            ps.setString(2, supplier.getContactEmail());
            ps.setInt(3, supplier.getDeliveryDelayDays());
            ps.setDouble(4, supplier.getReliabilityScore());
            ps.setLong(5, supplier.getId());
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("Постачальника не знайдено: id=" + supplier.getId());
            }
            return supplier;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка оновлення постачальника в MySQL", e);
        }
    }

    @Override
    public boolean deleteSupplier(Long id) {
        String sql = "DELETE FROM suppliers WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка видалення постачальника з MySQL", e);
        }
    }

    @Override
    public List<Product> findAllProducts() {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT id, sku, name, category, unit_price, daily_consumption FROM products ORDER BY id";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapProduct(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка читання товарів з MySQL", e);
        }
        return list;
    }

    @Override
    public Optional<Product> findProductById(Long id) {
        String sql = "SELECT id, sku, name, category, unit_price, daily_consumption FROM products WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapProduct(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка пошуку товару за ID", e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Product> findProductBySku(String sku) {
        String sql = "SELECT id, sku, name, category, unit_price, daily_consumption FROM products WHERE sku = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sku);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapProduct(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка пошуку товару за SKU", e);
        }
        return Optional.empty();
    }

    @Override
    public Product saveProduct(Product product) {
        String sql = "INSERT INTO products (sku, name, category, unit_price, daily_consumption) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, product.getSku());
            ps.setString(2, product.getName());
            ps.setString(3, product.getCategory());
            ps.setBigDecimal(4, product.getUnitPrice());
            ps.setDouble(5, product.getDailyConsumption());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    product.setId(keys.getLong(1));
                }
            }
            return product;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка збереження товару в MySQL", e);
        }
    }

    @Override
    public Product updateProduct(Product product) {
        String sql = "UPDATE products SET sku = ?, name = ?, category = ?, unit_price = ?, daily_consumption = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, product.getSku());
            ps.setString(2, product.getName());
            ps.setString(3, product.getCategory());
            ps.setBigDecimal(4, product.getUnitPrice());
            ps.setDouble(5, product.getDailyConsumption());
            ps.setLong(6, product.getId());
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("Товар не знайдено: id=" + product.getId());
            }
            return product;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка оновлення товару в MySQL", e);
        }
    }

    @Override
    public boolean deleteProduct(Long id) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка видалення товару з MySQL", e);
        }
    }

    @Override
    public List<StockItem> findAllStockItems() {
        List<StockItem> list = new ArrayList<>();
        String sql = "SELECT id, product_id, supplier_id, current_quantity, target_quantity, max_daily_consumption, max_delay_days, integral_index FROM stock_items ORDER BY id";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapStockItem(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка читання запасів з MySQL", e);
        }
        return list;
    }

    @Override
    public Optional<StockItem> findStockItemById(Long id) {
        String sql = "SELECT id, product_id, supplier_id, current_quantity, target_quantity, max_daily_consumption, max_delay_days, integral_index FROM stock_items WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapStockItem(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка пошуку запасу за ID", e);
        }
        return Optional.empty();
    }

    @Override
    public StockItem saveStockItem(StockItem stockItem) {
        String sql = "INSERT INTO stock_items (product_id, supplier_id, current_quantity, target_quantity, max_daily_consumption, max_delay_days, integral_index) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, stockItem.getProductId());
            ps.setLong(2, stockItem.getSupplierId());
            ps.setInt(3, stockItem.getCurrentQuantity());
            ps.setInt(4, stockItem.getTargetQuantity());
            ps.setDouble(5, stockItem.getMaxDailyConsumption());
            ps.setInt(6, stockItem.getMaxDelayDays());
            ps.setDouble(7, stockItem.getIntegralIndex());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    stockItem.setId(keys.getLong(1));
                }
            }
            return stockItem;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка збереження запасу в MySQL", e);
        }
    }

    @Override
    public StockItem updateStockItem(StockItem stockItem) {
        String sql = "UPDATE stock_items SET product_id = ?, supplier_id = ?, current_quantity = ?, target_quantity = ?, max_daily_consumption = ?, max_delay_days = ?, integral_index = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, stockItem.getProductId());
            ps.setLong(2, stockItem.getSupplierId());
            ps.setInt(3, stockItem.getCurrentQuantity());
            ps.setInt(4, stockItem.getTargetQuantity());
            ps.setDouble(5, stockItem.getMaxDailyConsumption());
            ps.setInt(6, stockItem.getMaxDelayDays());
            ps.setDouble(7, stockItem.getIntegralIndex());
            ps.setLong(8, stockItem.getId());
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("Запас не знайдено: id=" + stockItem.getId());
            }
            return stockItem;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка оновлення запасу в MySQL", e);
        }
    }

    @Override
    public boolean deleteStockItem(Long id) {
        String sql = "DELETE FROM stock_items WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка видалення запасу з MySQL", e);
        }
    }

    @Override
    public List<ReplenishmentOrder> findAllOrders() {
        List<ReplenishmentOrder> list = new ArrayList<>();
        String sql = "SELECT id, stock_item_id, order_number, quantity, status, created_at FROM replenishment_orders ORDER BY id";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapOrder(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка читання замовлень з MySQL", e);
        }
        return list;
    }

    @Override
    public Optional<ReplenishmentOrder> findOrderById(Long id) {
        String sql = "SELECT id, stock_item_id, order_number, quantity, status, created_at FROM replenishment_orders WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapOrder(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка пошуку замовлення за ID", e);
        }
        return Optional.empty();
    }

    @Override
    public ReplenishmentOrder saveOrder(ReplenishmentOrder order) {
        String sql = "INSERT INTO replenishment_orders (stock_item_id, order_number, quantity, status, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, order.getStockItemId());
            ps.setString(2, order.getOrderNumber());
            ps.setInt(3, order.getQuantity());
            ps.setString(4, order.getStatus().name());
            ps.setTimestamp(5, Timestamp.valueOf(order.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    order.setId(keys.getLong(1));
                }
            }
            return order;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка збереження замовлення в MySQL", e);
        }
    }

    @Override
    public ReplenishmentOrder updateOrder(ReplenishmentOrder order) {
        String sql = "UPDATE replenishment_orders SET stock_item_id = ?, order_number = ?, quantity = ?, status = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, order.getStockItemId());
            ps.setString(2, order.getOrderNumber());
            ps.setInt(3, order.getQuantity());
            ps.setString(4, order.getStatus().name());
            ps.setLong(5, order.getId());
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("Замовлення не знайдено: id=" + order.getId());
            }
            return order;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка оновлення замовлення в MySQL", e);
        }
    }

    @Override
    public boolean deleteOrder(Long id) {
        String sql = "DELETE FROM replenishment_orders WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Помилка видалення замовлення з MySQL", e);
        }
    }

    private Supplier mapSupplier(ResultSet rs) throws SQLException {
        return new Supplier(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("contact_email"),
                rs.getInt("delivery_delay_days"),
                rs.getDouble("reliability_score")
        );
    }

    private Product mapProduct(ResultSet rs) throws SQLException {
        return new Product(
                rs.getLong("id"),
                rs.getString("sku"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getBigDecimal("unit_price"),
                rs.getDouble("daily_consumption")
        );
    }

    private StockItem mapStockItem(ResultSet rs) throws SQLException {
        return new StockItem(
                rs.getLong("id"),
                rs.getLong("product_id"),
                rs.getLong("supplier_id"),
                rs.getInt("current_quantity"),
                rs.getInt("target_quantity"),
                rs.getDouble("max_daily_consumption"),
                rs.getInt("max_delay_days"),
                rs.getDouble("integral_index")
        );
    }

    private ReplenishmentOrder mapOrder(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new ReplenishmentOrder(
                rs.getLong("id"),
                rs.getLong("stock_item_id"),
                rs.getString("order_number"),
                rs.getInt("quantity"),
                OrderStatus.valueOf(rs.getString("status")),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}
