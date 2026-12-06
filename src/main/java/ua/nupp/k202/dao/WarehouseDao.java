package ua.nupp.k202.dao;

import ua.nupp.k202.model.Product;
import ua.nupp.k202.model.ReplenishmentOrder;
import ua.nupp.k202.model.StockItem;
import ua.nupp.k202.model.Supplier;

import java.util.List;
import java.util.Optional;

public interface WarehouseDao {
    List<Supplier> findAllSuppliers();
    Optional<Supplier> findSupplierById(Long id);
    Supplier saveSupplier(Supplier supplier);
    Supplier updateSupplier(Supplier supplier);
    boolean deleteSupplier(Long id);

    List<Product> findAllProducts();
    Optional<Product> findProductById(Long id);
    Optional<Product> findProductBySku(String sku);
    Product saveProduct(Product product);
    Product updateProduct(Product product);
    boolean deleteProduct(Long id);

    List<StockItem> findAllStockItems();
    Optional<StockItem> findStockItemById(Long id);
    StockItem saveStockItem(StockItem stockItem);
    StockItem updateStockItem(StockItem stockItem);
    boolean deleteStockItem(Long id);

    List<ReplenishmentOrder> findAllOrders();
    Optional<ReplenishmentOrder> findOrderById(Long id);
    ReplenishmentOrder saveOrder(ReplenishmentOrder order);
    ReplenishmentOrder updateOrder(ReplenishmentOrder order);
    boolean deleteOrder(Long id);
}
