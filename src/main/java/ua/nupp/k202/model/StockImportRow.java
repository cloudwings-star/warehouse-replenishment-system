package ua.nupp.k202.model;

public class StockImportRow {
    private String sku;
    private Long supplierId;
    private int currentQuantity;
    private int targetQuantity;
    private double maxDailyConsumption;
    private int maxDelayDays;

    public StockImportRow() {
    }

    public StockImportRow(String sku,
                          Long supplierId,
                          int currentQuantity,
                          int targetQuantity,
                          double maxDailyConsumption,
                          int maxDelayDays) {
        this.sku = sku;
        this.supplierId = supplierId;
        this.currentQuantity = currentQuantity;
        this.targetQuantity = targetQuantity;
        this.maxDailyConsumption = maxDailyConsumption;
        this.maxDelayDays = maxDelayDays;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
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
}
