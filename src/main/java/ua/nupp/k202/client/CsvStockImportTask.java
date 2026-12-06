package ua.nupp.k202.client;

import javafx.concurrent.Task;
import ua.nupp.k202.model.StockImportRow;
import ua.nupp.k202.model.StockItem;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Фоновий CSV-імпорт залишків товарів через JavaFX Task без блокування UI.
 * Очікуваний формат CSV:
 * sku,supplier_id,current_quantity,target_quantity,max_daily_consumption,max_delay_days
 */
public class CsvStockImportTask extends Task<Integer> {

    private final Path csvPath;
    private final ApiClient apiClient;

    public CsvStockImportTask(Path csvPath, ApiClient apiClient) {
        this.csvPath = csvPath;
        this.apiClient = apiClient;
    }

    @Override
    protected Integer call() throws Exception {
        updateMessage("Читання CSV-файлу: " + csvPath.getFileName());
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (first && trimmed.toLowerCase().startsWith("sku,")) {
                    first = false;
                    continue;
                }
                first = false;
                lines.add(trimmed);
            }
        }

        int total = lines.size();
        if (total == 0) {
            updateProgress(1, 1);
            updateMessage("Файл не містить рядків даних");
            return 0;
        }

        int imported = 0;
        for (int i = 0; i < total; i++) {
            if (isCancelled()) {
                updateMessage("Імпорт скасовано користувачем");
                break;
            }
            String line = lines.get(i);
            StockImportRow row = parseRow(line, i + 1);
            StockItem updated = apiClient.importStockRow(row);
            imported++;
            updateProgress(i + 1L, total);
            updateMessage(String.format("Оброблено %d/%d: SKU %s (індекс %.2f)",
                    i + 1, total, row.getSku(), updated.getIntegralIndex()));
        }
        return imported;
    }

    public static StockImportRow parseRow(String csvLine, int lineNumber) {
        String[] parts = csvLine.split(",");
        if (parts.length < 4) {
            throw new IllegalArgumentException("Некоректний формат рядка CSV #" + lineNumber + ": " + csvLine);
        }
        try {
            String sku = parts[0].trim();
            Long supplierId = Long.parseLong(parts[1].trim());
            int currentQty = Integer.parseInt(parts[2].trim());
            int targetQty = Integer.parseInt(parts[3].trim());
            double maxCons = parts.length > 4 && !parts[4].trim().isEmpty()
                    ? Double.parseDouble(parts[4].trim()) : 50.0;
            int maxDelay = parts.length > 5 && !parts[5].trim().isEmpty()
                    ? Integer.parseInt(parts[5].trim()) : 14;
            return new StockImportRow(sku, supplierId, currentQty, targetQty, maxCons, maxDelay);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Помилка парсингу чисел у рядку CSV #" + lineNumber, e);
        }
    }
}
