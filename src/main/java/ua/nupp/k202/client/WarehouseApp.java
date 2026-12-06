package ua.nupp.k202.client;

import javafx.application.Application;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import ua.nupp.k202.model.OrderStatus;
import ua.nupp.k202.model.Product;
import ua.nupp.k202.model.ReplenishmentOrder;
import ua.nupp.k202.model.StockItem;
import ua.nupp.k202.model.Supplier;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;

public class WarehouseApp extends Application {

    private ApiClient apiClient;

    private final ObservableList<StockItem> stockData = FXCollections.observableArrayList();
    private final ObservableList<Product> productData = FXCollections.observableArrayList();
    private final ObservableList<Supplier> supplierData = FXCollections.observableArrayList();
    private final ObservableList<ReplenishmentOrder> orderData = FXCollections.observableArrayList();

    private final TextArea logArea = new TextArea();
    private final ProgressBar importProgress = new ProgressBar(0);
    private final Label importStatusLabel = new Label("Очікування CSV-імпорту");

    @Override
    public void start(Stage primaryStage) {
        String apiUrl = System.getenv().getOrDefault("API_BASE_URL", "http://localhost:8080/api");
        this.apiClient = new ApiClient(apiUrl);

        logArea.setEditable(false);
        logArea.setPrefHeight(130);

        TabPane tabPane = new TabPane();
        tabPane.getTabs().addAll(
                buildStocksTab(primaryStage),
                buildOrdersTab(),
                buildProductsTab(),
                buildSuppliersTab()
        );

        Button refreshAllBtn = new Button("Оновити всі дані");
        refreshAllBtn.setOnAction(e -> refreshAll());

        VBox bottomBox = new VBox(6,
                new HBox(10, refreshAllBtn, new Label("Сервер: " + apiUrl)),
                new Label("Журнал подій та помилок:"),
                logArea
        );
        bottomBox.setPadding(new Insets(8));

        BorderPane root = new BorderPane();
        root.setCenter(tabPane);
        root.setBottom(bottomBox);

        Scene scene = new Scene(root, 1080, 720);
        primaryStage.setTitle("ІС поповнення складських запасів (Варіант №11) — 202-ТН");
        primaryStage.setScene(scene);
        primaryStage.show();

        refreshAll();
    }

    private Tab buildStocksTab(Stage stage) {
        TableView<StockItem> table = new TableView<>(stockData);

        TableColumn<StockItem, Number> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getId()));

        TableColumn<StockItem, Number> prodCol = new TableColumn<>("Товар ID");
        prodCol.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getProductId()));

        TableColumn<StockItem, Number> suppCol = new TableColumn<>("Постачальник ID");
        suppCol.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getSupplierId()));

        TableColumn<StockItem, Number> curCol = new TableColumn<>("Залишок");
        curCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getCurrentQuantity()));

        TableColumn<StockItem, Number> tgtCol = new TableColumn<>("Ціль");
        tgtCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getTargetQuantity()));

        TableColumn<StockItem, Number> idxCol = new TableColumn<>("Інтегральний показник");
        idxCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getIntegralIndex()));

        table.getColumns().addAll(idCol, prodCol, suppCol, curCol, tgtCol, idxCol);

        TextField prodIdField = new TextField();
        prodIdField.setPromptText("ID товару");
        TextField suppIdField = new TextField();
        suppIdField.setPromptText("ID постачальника");
        TextField curQtyField = new TextField();
        curQtyField.setPromptText("Поточний залишок");
        TextField tgtQtyField = new TextField();
        tgtQtyField.setPromptText("Цільовий запас");

        Button addBtn = new Button("Додати запас");
        addBtn.setOnAction(e -> {
            try {
                StockItem item = new StockItem(
                        null,
                        Long.parseLong(prodIdField.getText().trim()),
                        Long.parseLong(suppIdField.getText().trim()),
                        Integer.parseInt(curQtyField.getText().trim()),
                        Integer.parseInt(tgtQtyField.getText().trim()),
                        50.0,
                        14,
                        0.0
                );
                apiClient.createStock(item);
                appendLog("Додано запис запасу для товару ID=" + item.getProductId());
                refreshStocks();
            } catch (Exception ex) {
                showError("Помилка додавання запасу", ex.getMessage());
            }
        });

        Button delBtn = new Button("Видалити обраний");
        delBtn.setOnAction(e -> {
            StockItem selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            try {
                apiClient.deleteStock(selected.getId());
                appendLog("Видалено запас ID=" + selected.getId());
                refreshStocks();
            } catch (Exception ex) {
                showError("Помилка видалення запасу", ex.getMessage());
            }
        });

        Button importCsvBtn = new Button("Імпортувати CSV (фоново)");
        importProgress.setPrefWidth(260);
        importCsvBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Оберіть CSV-файл залишків");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            Path defaultSample = Path.of("data/sample_stock_import.csv");
            if (defaultSample.toFile().exists()) {
                chooser.setInitialDirectory(defaultSample.toFile().getParentFile());
            }
            File chosen = chooser.showOpenDialog(stage);
            Path targetPath = chosen != null ? chosen.toPath() : defaultSample;
            runBackgroundCsvImport(targetPath, importCsvBtn);
        });

        HBox formRow = new HBox(8, prodIdField, suppIdField, curQtyField, tgtQtyField, addBtn, delBtn);
        HBox importRow = new HBox(10, importCsvBtn, importProgress, importStatusLabel);

        VBox box = new VBox(10, table, formRow, importRow);
        box.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Запаси та CSV-імпорт", box);
    }

    private void runBackgroundCsvImport(Path csvPath, Button triggerBtn) {
        CsvStockImportTask task = new CsvStockImportTask(csvPath, apiClient);
        importProgress.progressProperty().bind(task.progressProperty());
        importStatusLabel.textProperty().bind(task.messageProperty());
        triggerBtn.setDisable(true);

        task.setOnSucceeded(ev -> {
            importProgress.progressProperty().unbind();
            importStatusLabel.textProperty().unbind();
            triggerBtn.setDisable(false);
            int count = task.getValue();
            importStatusLabel.setText("Імпорт завершено. Рядків оброблено: " + count);
            appendLog("Фоновий CSV-імпорт завершено (" + csvPath.getFileName() + "), рядків: " + count);
            refreshStocks();
        });

        task.setOnFailed(ev -> {
            importProgress.progressProperty().unbind();
            importStatusLabel.textProperty().unbind();
            triggerBtn.setDisable(false);
            Throwable ex = task.getException();
            String msg = ex != null ? ex.getMessage() : "Невідома помилка імпорту";
            importStatusLabel.setText("Помилка імпорту");
            showError("Помилка фонового CSV-імпорту", msg);
        });

        Thread worker = new Thread(task);
        worker.setDaemon(true);
        worker.start();
    }

    private Tab buildOrdersTab() {
        TableView<ReplenishmentOrder> table = new TableView<>(orderData);

        TableColumn<ReplenishmentOrder, Number> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getId()));

        TableColumn<ReplenishmentOrder, String> numCol = new TableColumn<>("Номер");
        numCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOrderNumber()));

        TableColumn<ReplenishmentOrder, Number> stockCol = new TableColumn<>("Запас ID");
        stockCol.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getStockItemId()));

        TableColumn<ReplenishmentOrder, Number> qtyCol = new TableColumn<>("Кількість");
        qtyCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getQuantity()));

        TableColumn<ReplenishmentOrder, String> statusCol = new TableColumn<>("Стан");
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().name()));

        table.getColumns().addAll(idCol, numCol, stockCol, qtyCol, statusCol);

        TextField stockIdField = new TextField();
        stockIdField.setPromptText("ID запасу");
        TextField numField = new TextField();
        numField.setPromptText("Номер замовлення (ORD-...)");
        TextField qtyField = new TextField();
        qtyField.setPromptText("Кількість");

        Button createBtn = new Button("Створити замовлення");
        createBtn.setOnAction(e -> {
            try {
                ReplenishmentOrder order = new ReplenishmentOrder(
                        null,
                        Long.parseLong(stockIdField.getText().trim()),
                        numField.getText().trim(),
                        Integer.parseInt(qtyField.getText().trim()),
                        OrderStatus.СТВОРЕНО,
                        null
                );
                apiClient.createOrder(order);
                appendLog("Створено замовлення " + order.getOrderNumber());
                refreshOrders();
            } catch (Exception ex) {
                showError("Помилка створення замовлення", ex.getMessage());
            }
        });

        ComboBox<OrderStatus> nextStatusBox = new ComboBox<>(FXCollections.observableArrayList(OrderStatus.values()));
        nextStatusBox.getSelectionModel().select(OrderStatus.СХВАЛЕНО);

        Button transitionBtn = new Button("Змінити стан");
        transitionBtn.setOnAction(e -> {
            ReplenishmentOrder selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            try {
                apiClient.updateOrderStatus(selected.getId(), nextStatusBox.getValue());
                appendLog("Замовлення #" + selected.getId() + " переведено у стан " + nextStatusBox.getValue());
                refreshOrders();
                refreshStocks();
            } catch (Exception ex) {
                showError("Помилка переходу стану замовлення", ex.getMessage());
            }
        });

        Button delOrderBtn = new Button("Видалити");
        delOrderBtn.setOnAction(e -> {
            ReplenishmentOrder selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            try {
                apiClient.deleteOrder(selected.getId());
                appendLog("Видалено замовлення #" + selected.getId());
                refreshOrders();
            } catch (Exception ex) {
                showError("Помилка видалення замовлення", ex.getMessage());
            }
        });

        HBox createRow = new HBox(8, stockIdField, numField, qtyField, createBtn);
        HBox statusRow = new HBox(8, new Label("Новий стан:"), nextStatusBox, transitionBtn, delOrderBtn);
        VBox box = new VBox(10, table, createRow, statusRow);
        box.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Замовлення поповнення", box);
    }

    private Tab buildProductsTab() {
        TableView<Product> table = new TableView<>(productData);

        TableColumn<Product, Number> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getId()));
        TableColumn<Product, String> skuCol = new TableColumn<>("SKU");
        skuCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSku()));
        TableColumn<Product, String> nameCol = new TableColumn<>("Назва");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        TableColumn<Product, String> catCol = new TableColumn<>("Категорія");
        catCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));
        TableColumn<Product, String> priceCol = new TableColumn<>("Ціна");
        priceCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUnitPrice().toPlainString()));
        TableColumn<Product, Number> consCol = new TableColumn<>("Споживання/день");
        consCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getDailyConsumption()));

        table.getColumns().addAll(idCol, skuCol, nameCol, catCol, priceCol, consCol);

        TextField skuField = new TextField();
        skuField.setPromptText("SKU");
        TextField nameField = new TextField();
        nameField.setPromptText("Назва товару");
        TextField catField = new TextField();
        catField.setPromptText("Категорія");
        TextField priceField = new TextField();
        priceField.setPromptText("Ціна");
        TextField consField = new TextField();
        consField.setPromptText("Споживання/день");

        Button addBtn = new Button("Додати товар");
        addBtn.setOnAction(e -> {
            try {
                Product p = new Product(
                        null,
                        skuField.getText().trim(),
                        nameField.getText().trim(),
                        catField.getText().trim(),
                        new BigDecimal(priceField.getText().trim()),
                        Double.parseDouble(consField.getText().trim())
                );
                apiClient.createProduct(p);
                appendLog("Додано товар SKU=" + p.getSku());
                refreshProducts();
            } catch (Exception ex) {
                showError("Помилка додавання товару", ex.getMessage());
            }
        });

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(6);
        form.addRow(0, skuField, nameField, catField, priceField, consField, addBtn);

        VBox box = new VBox(10, table, form);
        box.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Товари", box);
    }

    private Tab buildSuppliersTab() {
        TableView<Supplier> table = new TableView<>(supplierData);

        TableColumn<Supplier, Number> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().getId()));
        TableColumn<Supplier, String> nameCol = new TableColumn<>("Назва");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        TableColumn<Supplier, String> emailCol = new TableColumn<>("Email");
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getContactEmail()));
        TableColumn<Supplier, Number> delayCol = new TableColumn<>("Затримка (днів)");
        delayCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getDeliveryDelayDays()));
        TableColumn<Supplier, Number> relCol = new TableColumn<>("Надійність");
        relCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getReliabilityScore()));

        table.getColumns().addAll(idCol, nameCol, emailCol, delayCol, relCol);

        TextField nameField = new TextField();
        nameField.setPromptText("Назва постачальника");
        TextField emailField = new TextField();
        emailField.setPromptText("Email");
        TextField delayField = new TextField();
        delayField.setPromptText("Затримка (днів)");
        TextField relField = new TextField();
        relField.setPromptText("Надійність (0..100)");

        Button addBtn = new Button("Додати постачальника");
        addBtn.setOnAction(e -> {
            try {
                Supplier s = new Supplier(
                        null,
                        nameField.getText().trim(),
                        emailField.getText().trim(),
                        Integer.parseInt(delayField.getText().trim()),
                        Double.parseDouble(relField.getText().trim())
                );
                apiClient.createSupplier(s);
                appendLog("Додано постачальника " + s.getName());
                refreshSuppliers();
            } catch (Exception ex) {
                showError("Помилка додавання постачальника", ex.getMessage());
            }
        });

        HBox row = new HBox(8, nameField, emailField, delayField, relField, addBtn);
        VBox box = new VBox(10, table, row);
        box.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);
        return new Tab("Постачальники", box);
    }

    private void refreshAll() {
        refreshSuppliers();
        refreshProducts();
        refreshStocks();
        refreshOrders();
    }

    private void refreshSuppliers() {
        try {
            supplierData.setAll(apiClient.getSuppliers());
        } catch (Exception ex) {
            appendLog("Помилка завантаження постачальників: " + ex.getMessage());
        }
    }

    private void refreshProducts() {
        try {
            productData.setAll(apiClient.getProducts());
        } catch (Exception ex) {
            appendLog("Помилка завантаження товарів: " + ex.getMessage());
        }
    }

    private void refreshStocks() {
        try {
            stockData.setAll(apiClient.getStocks());
        } catch (Exception ex) {
            appendLog("Помилка завантаження запасів: " + ex.getMessage());
        }
    }

    private void refreshOrders() {
        try {
            orderData.setAll(apiClient.getOrders());
        } catch (Exception ex) {
            appendLog("Помилка завантаження замовлень: " + ex.getMessage());
        }
    }

    private void appendLog(String message) {
        logArea.appendText(message + System.lineSeparator());
    }

    private void showError(String header, String message) {
        appendLog("ПОМИЛКА [" + header + "]: " + message);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Помилка");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
