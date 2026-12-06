package ua.nupp.k202.model;

public enum OrderStatus {
    СТВОРЕНО("Створено"),
    СХВАЛЕНО("Схвалено"),
    ЗАМОВЛЕНО("Замовлено"),
    ОТРИМАНО("Отримано");

    private final String title;

    OrderStatus(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public boolean canTransitionTo(OrderStatus next) {
        if (next == null) {
            return false;
        }
        return switch (this) {
            case СТВОРЕНО -> next == СХВАЛЕНО;
            case СХВАЛЕНО -> next == ЗАМОВЛЕНО;
            case ЗАМОВЛЕНО -> next == ОТРИМАНО;
            case ОТРИМАНО -> false;
        };
    }

    public OrderStatus nextStatus() {
        return switch (this) {
            case СТВОРЕНО -> СХВАЛЕНО;
            case СХВАЛЕНО -> ЗАМОВЛЕНО;
            case ЗАМОВЛЕНО -> ОТРИМАНО;
            case ОТРИМАНО -> throw new IllegalStateException("Замовлення вже перебуває у фінальному стані ОТРИМАНО");
        };
    }
}
