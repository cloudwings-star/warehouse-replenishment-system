package ua.nupp.k202.model;

import java.util.Objects;

public class Supplier {
    private Long id;
    private String name;
    private String contactEmail;
    private int deliveryDelayDays;
    private double reliabilityScore;

    public Supplier() {
    }

    public Supplier(Long id, String name, String contactEmail, int deliveryDelayDays, double reliabilityScore) {
        this.id = id;
        this.name = name;
        this.contactEmail = contactEmail;
        this.deliveryDelayDays = deliveryDelayDays;
        this.reliabilityScore = reliabilityScore;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public int getDeliveryDelayDays() {
        return deliveryDelayDays;
    }

    public void setDeliveryDelayDays(int deliveryDelayDays) {
        this.deliveryDelayDays = deliveryDelayDays;
    }

    public double getReliabilityScore() {
        return reliabilityScore;
    }

    public void setReliabilityScore(double reliabilityScore) {
        this.reliabilityScore = reliabilityScore;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Supplier supplier)) return false;
        return Objects.equals(id, supplier.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
