package ua.nupp.k202.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class ReplenishmentOrder {
    private Long id;
    private Long stockItemId;
    private String orderNumber;
    private int quantity;
    private OrderStatus status;
    private LocalDateTime createdAt;

    public ReplenishmentOrder() {
        this.status = OrderStatus.СТВОРЕНО;
        this.createdAt = LocalDateTime.now();
    }

    public ReplenishmentOrder(Long id,
                              Long stockItemId,
                              String orderNumber,
                              int quantity,
                              OrderStatus status,
                              LocalDateTime createdAt) {
        this.id = id;
        this.stockItemId = stockItemId;
        this.orderNumber = orderNumber;
        this.quantity = quantity;
        this.status = status != null ? status : OrderStatus.СТВОРЕНО;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStockItemId() {
        return stockItemId;
    }

    public void setStockItemId(Long stockItemId) {
        this.stockItemId = stockItemId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReplenishmentOrder that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
