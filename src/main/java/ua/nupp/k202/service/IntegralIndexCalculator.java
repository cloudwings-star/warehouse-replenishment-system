package ua.nupp.k202.service;

/**
 * Розрахунок інтегрального показника пріоритетності поповнення запасів (Варіант №11):
 * I = 0.40 * F1 + 0.35 * F2 + 0.25 * F3
 * Усі фактори нормалізуються у діапазон [0..100].
 */
public final class IntegralIndexCalculator {

    private static final double WEIGHT_DEFICIT = 0.40;
    private static final double WEIGHT_CONSUMPTION = 0.35;
    private static final double WEIGHT_DELAY_RISK = 0.25;

    private IntegralIndexCalculator() {
    }

    public static double clampToHundred(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        if (value < 0.0) {
            return 0.0;
        }
        if (value > 100.0) {
            return 100.0;
        }
        return value;
    }

    /**
     * F1: Дефіцит запасу (0..100).
     * Якщо поточний залишок >= цільового, дефіцит = 0.
     * При поточному залишку 0 дефіцит = 100.
     */
    public static double normalizeDeficitFactor(int currentQuantity, int targetQuantity) {
        if (targetQuantity <= 0) {
            throw new ValidationException("Цільовий запас має бути більшим за 0");
        }
        if (currentQuantity < 0) {
            throw new ValidationException("Поточний залишок не може бути від'ємним");
        }
        if (currentQuantity >= targetQuantity) {
            return 0.0;
        }
        double deficitRatio = (double) (targetQuantity - currentQuantity) / (double) targetQuantity;
        return clampToHundred(deficitRatio * 100.0);
    }

    /**
     * F2: Інтенсивність споживання (0..100).
     */
    public static double normalizeConsumptionFactor(double dailyConsumption, double maxDailyConsumption) {
        if (dailyConsumption < 0) {
            throw new ValidationException("Інтенсивність споживання не може бути від'ємною");
        }
        if (maxDailyConsumption <= 0) {
            throw new ValidationException("Максимальна інтенсивність споживання має бути більшою за 0");
        }
        double ratio = (dailyConsumption / maxDailyConsumption) * 100.0;
        return clampToHundred(ratio);
    }

    /**
     * F3: Ризик затримки постачання (0..100).
     */
    public static double normalizeDelayRiskFactor(int deliveryDelayDays, int maxDelayDays) {
        if (deliveryDelayDays < 0) {
            throw new ValidationException("Затримка постачання не може бути від'ємною");
        }
        if (maxDelayDays <= 0) {
            throw new ValidationException("Максимальна затримка має бути більшою за 0");
        }
        double ratio = ((double) deliveryDelayDays / (double) maxDelayDays) * 100.0;
        return clampToHundred(ratio);
    }

    public static double calculateIntegralIndex(double f1Deficit, double f2Consumption, double f3DelayRisk) {
        double nF1 = clampToHundred(f1Deficit);
        double nF2 = clampToHundred(f2Consumption);
        double nF3 = clampToHundred(f3DelayRisk);
        double raw = WEIGHT_DEFICIT * nF1 + WEIGHT_CONSUMPTION * nF2 + WEIGHT_DELAY_RISK * nF3;
        return Math.round(clampToHundred(raw) * 100.0) / 100.0;
    }

    public static double calculateForStock(int currentQuantity,
                                           int targetQuantity,
                                           double dailyConsumption,
                                           double maxDailyConsumption,
                                           int deliveryDelayDays,
                                           int maxDelayDays) {
        double f1 = normalizeDeficitFactor(currentQuantity, targetQuantity);
        double f2 = normalizeConsumptionFactor(dailyConsumption, maxDailyConsumption);
        double f3 = normalizeDelayRiskFactor(deliveryDelayDays, maxDelayDays);
        return calculateIntegralIndex(f1, f2, f3);
    }
}
