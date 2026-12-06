package ua.nupp.k202.model;

import java.util.Objects;

public class StockItem {
    private Long id;
    private Long productId;
    private Long supplierId;
    private int currentQuantity;
    private int targetQuantity;
    private double maxDailyConsumption;
    private int maxDelayDays;
    private double integralIndex;

    public StockItem() {
    }

    public StockItem(Long id,
                     Long productId,
                     Long supplierId,
                     int currentQuantity,
                     int targetQuantity,
                     double maxDailyConsumption,
                     int maxDelayDays,
                     double integralIndex) {
        this.id = id;
        this.productId = productId;
        this.supplierId = supplierId;
        this.currentQuantity = currentQuantity;
        this.targetQuantity = targetQuantity;
        this.maxDailyConsumption = maxDailyConsumption;
        this.maxDelayDays = maxDelayDays;
        this.integralIndex = integralIndex;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    public int getCurrentQuantity() {
        return currentQuantity;
    }

    public void setCurrentQuantity(int currentQuantity) {
        this.currentQuantity = currentQuantity;
    }

    public int getTargetQuantity() {
        return targetQuantity;
    }

    public void setTargetQuantity(int targetQuantity) {
        this.targetQuantity = targetQuantity;
    }

    public double getMaxDailyConsumption() {
        return maxDailyConsumption;
    }

    public void setMaxDailyConsumption(double maxDailyConsumption) {
        this.maxDailyConsumption = maxDailyConsumption;
    }

    public int getMaxDelayDays() {
        return maxDelayDays;
    }

    public void setMaxDelayDays(int maxDelayDays) {
        this.maxDelayDays = maxDelayDays;
    }

    public double getIntegralIndex() {
        return integralIndex;
    }

    public void setIntegralIndex(double integralIndex) {
        this.integralIndex = integralIndex;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockItem stockItem)) return false;
        return Objects.equals(id, stockItem.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
