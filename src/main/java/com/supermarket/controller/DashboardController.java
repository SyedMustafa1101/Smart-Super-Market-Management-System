package com.supermarket.controller;

import com.supermarket.dao.ProductDAO;
import com.supermarket.dao.SaleDAO;
import com.supermarket.dao.EmployeeDAO;
import com.supermarket.model.CartItem;
import com.supermarket.model.Product;
import com.supermarket.model.Employee;
import com.supermarket.model.Attendance;
import com.supermarket.model.EmployeePerformance;
import com.supermarket.util.DBConnection;
import com.supermarket.util.AppSession;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class DashboardController implements Initializable {
    @FXML private BorderPane rootPane;
    @FXML private ScrollPane dashboardView;
    @FXML private Label totalProductsLabel;
    @FXML private Label dailyRevenueLabel;
    @FXML private Label lowStockLabel;
    @FXML private Label expiryAlertLabel;
    @FXML private Label dbStatusLabel;
    @FXML private VBox alertContainer;
    @FXML private HBox statsContainer;
    @FXML private BarChart<String, Number> revenueChart;
    @FXML private TableView<Product> expiringTable;
    @FXML private TableColumn<Product, String> nameCol;
    @FXML private TableColumn<Product, String> categoryCol;
    @FXML private TableColumn<Product, Integer> quantityCol;
    @FXML private TableColumn<Product, String> expiryCol;
    @FXML private TableColumn<Product, Long> daysCol;
    @FXML private TextField searchField;
    @FXML private Button navDashboard;
    @FXML private Button navProducts;
    @FXML private Button navPOS;
    @FXML private Button navExpiry;
    @FXML private Button navReports;
    @FXML private Button navEmployees;
    @FXML private Button navSuppliers;
    @FXML private Label currentUserLabel;

    private final ProductDAO productDAO = new ProductDAO();
    private final SaleDAO saleDAO = new SaleDAO();
    private final EmployeeDAO employeeDAO = new EmployeeDAO();
    private final ObservableList<CartItem> cartItems = FXCollections.observableArrayList();
    private String lastInvoiceText = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTable();
        if (currentUserLabel != null) currentUserLabel.setText("👤 " + AppSession.getCurrentUserName() + "  •  " + AppSession.getCurrentRole());
        setActiveNav(navDashboard);
        checkDatabase();
        refreshDashboard();
        loadChart();
        playEntranceAnimation();
    }

    private void checkDatabase() {
        boolean ok = DBConnection.testConnection();
        dbStatusLabel.setText(ok ? "● Database Connected" : "● Database Offline");
        dbStatusLabel.getStyleClass().removeAll("db-online", "db-offline");
        dbStatusLabel.getStyleClass().add(ok ? "db-online" : "db-offline");
    }

    private void setupTable() {
        if (expiringTable == null) return;
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        categoryCol.setCellValueFactory(new PropertyValueFactory<>("category"));
        quantityCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        expiryCol.setCellValueFactory(new PropertyValueFactory<>("expiryDate"));
        daysCol.setCellValueFactory(new PropertyValueFactory<>("daysRemaining"));
        applyExpiryRowStyle(expiringTable);
    }

    @FXML
    private void refreshDashboard() {
        productDAO.updateExpiryStatuses();
        totalProductsLabel.setText(String.valueOf(productDAO.countProducts()));
        lowStockLabel.setText(String.valueOf(productDAO.countLowStock()));
        expiryAlertLabel.setText(String.valueOf(productDAO.countExpiringSoon()));
        dailyRevenueLabel.setText("Rs. " + productDAO.todayRevenue());
        if (expiringTable != null) {
            expiringTable.setItems(FXCollections.observableArrayList(productDAO.findExpiringSoon(7)));
        }
        showLiveExpiryNotifications();
    }

    private void loadChart() {
        revenueChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Revenue");
        series.getData().add(new XYChart.Data<>("Mon", 18500));
        series.getData().add(new XYChart.Data<>("Tue", 24100));
        series.getData().add(new XYChart.Data<>("Wed", 19800));
        series.getData().add(new XYChart.Data<>("Thu", 30500));
        series.getData().add(new XYChart.Data<>("Fri", 27200));
        series.getData().add(new XYChart.Data<>("Sat", 42100));
        revenueChart.getData().add(series);
    }

    private void showLiveExpiryNotifications() {
        alertContainer.getChildren().clear();
        List<Product> expiring = productDAO.findExpiringSoon(7);
        if (expiring.isEmpty()) {
            alertContainer.getChildren().add(makeAlert("✅ No products are expiring within the next 7 days.", false));
            return;
        }
        for (Product p : expiring) {
            alertContainer.getChildren().add(makeAlert("⚠ " + p.getName() + " will expire in " + p.getDaysRemaining() + " day(s)", true));
        }
    }

    private Label makeAlert(String text, boolean warning) {
        Label label = new Label(text);
        label.getStyleClass().add(warning ? "alert-warning" : "alert-safe");
        return label;
    }

    private void playEntranceAnimation() {
        FadeTransition fade = new FadeTransition(Duration.millis(650), statsContainer);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
        TranslateTransition slide = new TranslateTransition(Duration.millis(650), statsContainer);
        slide.setFromY(-20);
        slide.setToY(0);
        slide.play();
    }

    @FXML
    private void searchProducts() {
        showProductsPage(text(searchField));
    }

    @FXML
    private void showDashboard() {
        setActiveNav(navDashboard);
        rootPane.setCenter(dashboardView);
        refreshDashboard();
    }

    @FXML
    private void showProductsPage() {
        showProductsPage("");
    }

    private void showProductsPage(String initialKeyword) {
        setActiveNav(navProducts);
        VBox page = makePage("Product Management", "Add, edit, delete and monitor products. New expiry dates instantly update the database and live expiry alerts.");

        GridPane form = new GridPane();
        form.getStyleClass().add("glass-panel");
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(18));

        TextField barcode = input("Barcode e.g. MILK-002");
        TextField name = input("Product name");
        TextField category = input("Category e.g. Dairy");
        TextField supplier = input("Supplier name");
        TextField qty = input("Quantity");
        TextField low = input("Low stock limit");
        TextField purchase = input("Purchase price");
        TextField sale = input("Sale price");
        DatePicker mfg = new DatePicker(LocalDate.now());
        DatePicker exp = new DatePicker(LocalDate.now().plusDays(30));
        mfg.getStyleClass().add("date-field");
        exp.getStyleClass().add("date-field");

        addFormRow(form, 0, "Barcode", barcode, "Name", name);
        addFormRow(form, 1, "Category", category, "Supplier", supplier);
        addFormRow(form, 2, "Quantity", qty, "Low Stock", low);
        addFormRow(form, 3, "Purchase Price", purchase, "Sale Price", sale);
        addFormRow(form, 4, "Manufacturing Date", mfg, "Expiry Date", exp);

        Button addBtn = new Button("+ Add Product to Database");
        addBtn.getStyleClass().add("primary-button");
        Button editBtn = new Button("✎ Edit Selected Product");
        editBtn.getStyleClass().add("secondary-button");
        Button clearBtn = new Button("Clear Form");
        clearBtn.getStyleClass().add("secondary-button");
        Button deleteBtn = new Button("Delete Selected Product(s)");
        deleteBtn.getStyleClass().add("danger-button");
        Button reloadBtn = new Button("Reload");
        reloadBtn.getStyleClass().add("secondary-button");
        HBox actions = new HBox(12, addBtn, editBtn, clearBtn, deleteBtn, reloadBtn);
        actions.setAlignment(Pos.CENTER_LEFT);
        form.add(actions, 0, 5, 4, 1);

        TextField search = input("Search products by name, barcode, category, supplier or status...");
        Button searchBtn = new Button("Search");
        searchBtn.getStyleClass().add("secondary-button");
        HBox toolbar = new HBox(12, search, searchBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        TableView<Product> table = createProductTable();
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.setItems(FXCollections.observableArrayList(productDAO.findAll()));

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldProduct, selectedProduct) -> {
            if (selectedProduct != null) {
                fillProductForm(selectedProduct, barcode, name, category, supplier, qty, low, purchase, sale, mfg, exp);
            }
        });

        Runnable reload = () -> {
            table.setItems(FXCollections.observableArrayList(productDAO.findAll()));
            refreshDashboard();
        };

        addBtn.setOnAction(e -> {
            try {
                Product p = new Product(0, text(barcode), text(name), text(category), text(supplier),
                        parseInt(text(qty), "Quantity"), parseInt(text(low), "Low stock limit"),
                        parseMoney(text(purchase), "Purchase price"), parseMoney(text(sale), "Sale price"),
                        mfg.getValue(), exp.getValue(), null, "ACTIVE");
                productDAO.addProduct(p);
                reload.run();
                clearProductForm(barcode, name, category, supplier, qty, low, purchase, sale, mfg, exp);
                showInfo("Product Added", "Product saved successfully. Expiry alerts and dashboard cards were updated.");
            } catch (Exception ex) {
                showError("Could not add product", userMessage(ex));
            }
        });

        editBtn.setOnAction(e -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { showError("No product selected", "Select a product, edit the form values, then press Edit Selected Product."); return; }
            try {
                Product updated = new Product(selected.getId(), text(barcode), text(name), text(category), text(supplier),
                        parseInt(text(qty), "Quantity"), parseInt(text(low), "Low stock limit"),
                        parseMoney(text(purchase), "Purchase price"), parseMoney(text(sale), "Sale price"),
                        mfg.getValue(), exp.getValue(), selected.getImagePath(), selected.getStatus());
                productDAO.updateProduct(updated);
                reload.run();
                clearProductForm(barcode, name, category, supplier, qty, low, purchase, sale, mfg, exp);
                showInfo("Product Updated", "Product edited successfully. Database, dashboard and expiry alerts were updated.");
            } catch (Exception ex) {
                showError("Could not edit product", userMessage(ex));
            }
        });

        deleteBtn.setOnAction(e -> {
            List<Product> selected = List.copyOf(table.getSelectionModel().getSelectedItems());
            if (selected.isEmpty()) { showError("No product selected", "Please select one or more products from the table first."); return; }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + selected.size() + " selected product(s) from inventory?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText("Confirm Delete");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    selected.forEach(p -> productDAO.deleteProduct(p.getId()));
                    reload.run();
                    showInfo("Deleted", selected.size() + " product(s) removed from active inventory.");
                }
            });
        });

        clearBtn.setOnAction(e -> {
            table.getSelectionModel().clearSelection();
            clearProductForm(barcode, name, category, supplier, qty, low, purchase, sale, mfg, exp);
        });
        reloadBtn.setOnAction(e -> reload.run());
        searchBtn.setOnAction(e -> filterProductTable(table, search.getText()));
        search.setOnKeyReleased(e -> filterProductTable(table, search.getText()));
        if (initialKeyword != null && !initialKeyword.isBlank()) {
            search.setText(initialKeyword);
            filterProductTable(table, initialKeyword);
        }

        page.getChildren().addAll(form, toolbar, table);
        setCenter(page);
    }

    @FXML
    private void showPOSPage() {
        setActiveNav(navPOS);
        VBox page = makePage("Billing / POS", "Add products to cart, remove items, generate bill and automatically reduce inventory stock.");

        HBox layout = new HBox(18);
        layout.setAlignment(Pos.TOP_LEFT);

        VBox productPanel = new VBox(14);
        productPanel.getStyleClass().add("glass-panel");
        productPanel.setPrefWidth(710);
        TextField search = input("Search / scan barcode...");
        Button searchBtn = new Button("Search");
        searchBtn.getStyleClass().add("secondary-button");
        Button addToCart = new Button("Add Selected to Cart");
        addToCart.getStyleClass().add("primary-button");
        Spinner<Integer> addQty = new Spinner<>(1, 999, 1);
        addQty.setEditable(true);
        HBox posToolbar = new HBox(12, search, searchBtn, new Label("Qty:"), addQty, addToCart);
        posToolbar.setAlignment(Pos.CENTER_LEFT);
        TableView<Product> productTable = createProductTable();
        productTable.setPrefHeight(430);
        productTable.setItems(FXCollections.observableArrayList(productDAO.findAll()));
        productPanel.getChildren().addAll(posToolbar, productTable);

        VBox cartPanel = new VBox(14);
        cartPanel.getStyleClass().add("glass-panel-alert");
        cartPanel.setPrefWidth(475);
        Label cartTitle = new Label("Current Cart");
        cartTitle.getStyleClass().add("section-title");
        TableView<CartItem> cartTable = createCartTable();
        cartTable.setItems(cartItems);

        TextField discount = input("Discount amount e.g. 100");
        discount.setText("0");
        TextField tax = input("Tax amount e.g. 50");
        tax.setText("0");
        TextField paid = input("Paid amount");
        Label grossLabel = totalLabel("Gross: Rs. 0");
        Label netLabel = totalLabel("Net Total: Rs. 0");
        TextArea invoiceArea = new TextArea();
        invoiceArea.setPromptText("Generated invoice will appear here...");
        invoiceArea.setPrefRowCount(8);
        invoiceArea.getStyleClass().add("invoice-area");

        Button remove = new Button("Remove Selected");
        remove.getStyleClass().add("danger-button");
        Button clearCart = new Button("Clear Cart");
        clearCart.getStyleClass().add("secondary-button");
        Button generate = new Button("Generate Invoice & Update Stock");
        generate.getStyleClass().add("primary-button");
        Button print = new Button("Print Invoice");
        print.getStyleClass().add("secondary-button");

        Runnable updateTotals = () -> {
            BigDecimal gross = cartItems.stream().map(CartItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal net = gross.subtract(parseMoneySafe(discount.getText())).add(parseMoneySafe(tax.getText()));
            grossLabel.setText("Gross: Rs. " + gross);
            netLabel.setText("Net Total: Rs. " + net);
        };

        addToCart.setOnAction(e -> {
            Product selected = productTable.getSelectionModel().getSelectedItem();
            if (selected == null) { showError("No product selected", "Select a product before adding to cart."); return; }
            int quantity = addQty.getValue();
            if (selected.isExpired()) { showError("Expired product", selected.getName() + " is expired and cannot be sold."); return; }
            if (quantity <= 0 || quantity > selected.getQuantity()) { showError("Invalid quantity", "Available stock is " + selected.getQuantity()); return; }
            addOrUpdateCart(selected, quantity);
            cartTable.refresh();
            updateTotals.run();
        });

        remove.setOnAction(e -> {
            CartItem selected = cartTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                cartItems.remove(selected);
                updateTotals.run();
            }
        });
        clearCart.setOnAction(e -> { cartItems.clear(); invoiceArea.clear(); updateTotals.run(); });
        discount.setOnKeyReleased(e -> updateTotals.run());
        tax.setOnKeyReleased(e -> updateTotals.run());
        search.setOnKeyReleased(e -> filterProductTable(productTable, search.getText()));
        searchBtn.setOnAction(e -> filterProductTable(productTable, search.getText()));

        generate.setOnAction(e -> {
            try {
                BigDecimal discountAmount = parseMoneySafe(discount.getText());
                BigDecimal taxAmount = parseMoneySafe(tax.getText());
                BigDecimal paidAmount = parseMoney(text(paid), "Paid amount");
                String invoiceNo = saleDAO.completeSale(List.copyOf(cartItems), discountAmount, taxAmount, paidAmount);
                BigDecimal gross = cartItems.stream().map(CartItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal net = gross.subtract(discountAmount).add(taxAmount);
                BigDecimal change = paidAmount.subtract(net);
                lastInvoiceText = buildInvoiceText(invoiceNo, discountAmount, taxAmount, paidAmount, change);
                invoiceArea.setText(lastInvoiceText);
                cartItems.clear();
                productTable.setItems(FXCollections.observableArrayList(productDAO.findAll()));
                refreshDashboard();
                updateTotals.run();
                showInfo("Invoice Generated", "Sale saved successfully and inventory stock was updated.");
            } catch (Exception ex) {
                showError("Sale failed", userMessage(ex));
            }
        });

        print.setOnAction(e -> printInvoice(invoiceArea));

        HBox totalRow = new HBox(12, grossLabel, netLabel);
        HBox cartActions = new HBox(10, remove, clearCart);
        VBox paymentBox = new VBox(10, new Label("Discount"), discount, new Label("Tax"), tax, new Label("Paid Amount"), paid, totalRow, generate, cartActions, print, invoiceArea);
        paymentBox.setAlignment(Pos.CENTER_LEFT);
        cartPanel.getChildren().addAll(cartTitle, cartTable, paymentBox);

        layout.getChildren().addAll(productPanel, cartPanel);
        page.getChildren().add(layout);
        setCenter(page);
    }

    @FXML
    private void showExpiryPage() {
        setActiveNav(navExpiry);
        VBox page = makePage("Expiry Monitoring", "Live expiry page. Products expiring within 7 days and expired products update from the database.");
        Button refresh = new Button("Refresh Expiry Alerts");
        refresh.getStyleClass().add("primary-button");
        Label soonTitle = new Label("Expiring Within 7 Days");
        soonTitle.getStyleClass().add("section-title");
        TableView<Product> soonTable = createProductTable();
        Label expiredTitle = new Label("Expired Products");
        expiredTitle.getStyleClass().add("section-title");
        TableView<Product> expiredTable = createProductTable();
        Runnable load = () -> {
            soonTable.setItems(FXCollections.observableArrayList(productDAO.findExpiringSoon(7)));
            expiredTable.setItems(FXCollections.observableArrayList(productDAO.findExpired()));
            refreshDashboard();
        };
        refresh.setOnAction(e -> load.run());
        load.run();
        page.getChildren().addAll(refresh, soonTitle, soonTable, expiredTitle, expiredTable);
        setCenter(page);
    }

    @FXML
    private void showReportsPage() {
        setActiveNav(navReports);
        VBox page = makePage("Reports & Analytics", "Executive-level reports with live technical charts from products, sales, expiry and inventory data.");

        HBox cards = new HBox(18);
        cards.getChildren().addAll(
                makeReportCard("Sales Report", "Today revenue: Rs. " + productDAO.todayRevenue() + "\nInvoices today: " + saleDAO.countInvoicesToday()),
                makeReportCard("Inventory Report", "Total products: " + productDAO.countProducts() + "\nLow stock products: " + productDAO.countLowStock()),
                makeReportCard("Expiry Report", "Expiring within 7 days: " + productDAO.countExpiringSoon() + "\nExpired items: " + productDAO.findExpired().size()),
                makeReportCard("Profit & Revenue", "Monthly revenue: Rs. " + saleDAO.monthlyRevenue() + "\nMonthly profit: Rs. " + saleDAO.monthlyProfit())
        );

        GridPane chartGrid = new GridPane();
        chartGrid.setHgap(18);
        chartGrid.setVgap(18);
        chartGrid.getStyleClass().add("chart-grid");

        Node salesBar = chartCard("Daily Sales Comparison", createDailySalesBarChart());
        Node stockPie = chartCard("Category-wise Stock Distribution", createCategoryStockPieChart());
        Node expiryBar = chartCard("Expiry Monitoring Buckets", createExpiryBucketBarChart());
        Node revenueLine = chartCard("Monthly Revenue Growth", createMonthlyRevenueLineChart());
        Node bestSellers = chartCard("Best-Selling Products", createBestSellingProductsChart());
        Node lowStock = chartCard("Low Stock Report", createLowStockChart());
        Node invoices = chartCard("Customer Purchase / Invoice Count", createInvoiceCountChart());
        Node categorySales = chartCard("Category-Wise Sales Share", createCategorySalesPieChart());

        chartGrid.add(salesBar, 0, 0);
        chartGrid.add(stockPie, 1, 0);
        chartGrid.add(expiryBar, 0, 1);
        chartGrid.add(revenueLine, 1, 1);
        chartGrid.add(bestSellers, 0, 2);
        chartGrid.add(lowStock, 1, 2);
        chartGrid.add(invoices, 0, 3);
        chartGrid.add(categorySales, 1, 3);

        Label inventoryTitle = new Label("Inventory Report Table");
        inventoryTitle.getStyleClass().add("section-title");
        TableView<Product> inventoryTable = createProductTable();
        inventoryTable.setPrefHeight(260);
        inventoryTable.setItems(FXCollections.observableArrayList(productDAO.findAll()));

        Button refresh = new Button("Refresh Reports");
        refresh.getStyleClass().add("primary-button");
        refresh.setOnAction(e -> showReportsPage());

        page.getChildren().addAll(cards, refresh, chartGrid, inventoryTitle, inventoryTable);
        setCenter(page);
    }


    private VBox chartCard(String title, Node chart) {
        VBox card = new VBox(10);
        card.getStyleClass().add("chart-card");
        card.setPrefWidth(560);
        card.setMinHeight(360);
        Label heading = new Label(title);
        heading.getStyleClass().add("section-title");
        card.getChildren().addAll(heading, chart);
        return card;
    }

    private BarChart<String, Number> createDailySalesBarChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        x.setLabel("Day");
        y.setLabel("Sales / Revenue");
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setAnimated(true);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, BigDecimal> entry : saleDAO.salesByDayLast7().entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        chart.getData().add(series);
        return chart;
    }

    private PieChart createCategoryStockPieChart() {
        PieChart chart = new PieChart();
        chart.setLegendVisible(true);
        chart.setLabelsVisible(true);
        chart.setPrefHeight(300);
        for (Map.Entry<String, Integer> entry : productDAO.stockByCategory().entrySet()) {
            chart.getData().add(new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue()));
        }
        return chart;
    }

    private BarChart<String, Number> createExpiryBucketBarChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        x.setLabel("Expiry Window");
        y.setLabel("Products");
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : productDAO.expiryBuckets().entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        chart.getData().add(series);
        return chart;
    }

    private LineChart<String, Number> createMonthlyRevenueLineChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        x.setLabel("Month");
        y.setLabel("Revenue");
        LineChart<String, Number> chart = new LineChart<>(x, y);
        chart.setCreateSymbols(true);
        chart.setLegendVisible(false);
        chart.setAnimated(true);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, BigDecimal> entry : saleDAO.monthlyRevenueTrend().entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        chart.getData().add(series);
        return chart;
    }

    private BarChart<String, Number> createBestSellingProductsChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        x.setLabel("Product");
        y.setLabel("Units Sold");
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : saleDAO.bestSellingProducts(8).entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        chart.getData().add(series);
        return chart;
    }

    private BarChart<String, Number> createLowStockChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        x.setLabel("Product");
        y.setLabel("Stock Left");
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Product p : productDAO.lowStockProducts(8)) {
            series.getData().add(new XYChart.Data<>(p.getName(), p.getQuantity()));
        }
        chart.getData().add(series);
        return chart;
    }

    private BarChart<String, Number> createInvoiceCountChart() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        x.setLabel("Day");
        y.setLabel("Invoices");
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setLegendVisible(false);
        chart.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : saleDAO.invoiceCountByDayLast7().entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        chart.getData().add(series);
        return chart;
    }

    private PieChart createCategorySalesPieChart() {
        PieChart chart = new PieChart();
        chart.setLegendVisible(true);
        chart.setLabelsVisible(true);
        chart.setPrefHeight(300);
        for (Map.Entry<String, BigDecimal> entry : saleDAO.salesByCategory().entrySet()) {
            chart.getData().add(new PieChart.Data(entry.getKey(), entry.getValue().doubleValue()));
        }
        return chart;
    }


    @FXML
    private void showEmployeesPage() {
        setActiveNav(navEmployees);
        VBox page = makePage("Employee Management", "Add employees, create login accounts, mark attendance and view cashier / inventory performance reports.");

        TabPane tabs = new TabPane();
        tabs.getStyleClass().add("auth-tabs");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab addTab = new Tab("Add Employee");
        addTab.setContent(employeeAddPane());
        Tab attendanceTab = new Tab("Attendance");
        attendanceTab.setContent(attendancePane());
        Tab performanceTab = new Tab("Performance Report");
        performanceTab.setContent(performancePane());

        tabs.getTabs().addAll(addTab, attendanceTab, performanceTab);
        page.getChildren().add(tabs);
        setCenter(page);
    }

    private Node employeeAddPane() {
        VBox wrapper = new VBox(16);
        wrapper.getStyleClass().add("glass-panel");
        TextField employeeId = input("Employee ID e.g. EMP-004");
        TextField fullName = input("Full Name");
        TextField cnic = input("CNIC");
        TextField phone = input("Phone Number");
        TextField email = input("Email");
        TextField address = input("Address");
        ComboBox<String> gender = new ComboBox<>(FXCollections.observableArrayList("Male", "Female", "Other"));
        gender.getStyleClass().add("search-field"); gender.setValue("Male");
        DatePicker dob = new DatePicker(); dob.getStyleClass().add("date-field");
        DatePicker joining = new DatePicker(LocalDate.now()); joining.getStyleClass().add("date-field");
        ComboBox<String> role = new ComboBox<>(FXCollections.observableArrayList("CASHIER", "INVENTORY_STAFF", "ADMIN"));
        role.getStyleClass().add("search-field"); role.setValue("CASHIER");
        ComboBox<String> shift = new ComboBox<>(FXCollections.observableArrayList("Morning 08:00 - 16:00", "Evening 16:00 - 00:00", "Night 00:00 - 08:00"));
        shift.getStyleClass().add("search-field"); shift.setValue("Morning 08:00 - 16:00");
        TextField username = input("Username");
        PasswordField password = new PasswordField(); password.setPromptText("Password minimum 6 characters"); password.getStyleClass().add("search-field");

        GridPane form = new GridPane();
        form.setHgap(12); form.setVgap(12); form.setPadding(new Insets(12));
        addFormRow(form, 0, "Employee ID", employeeId, "Full Name", fullName);
        addFormRow(form, 1, "CNIC", cnic, "Phone", phone);
        addFormRow(form, 2, "Email", email, "Address", address);
        addFormRow(form, 3, "Gender", gender, "Date of Birth", dob);
        addFormRow(form, 4, "Joining Date", joining, "Job Role", role);
        addFormRow(form, 5, "Shift Timing", shift, "Username", username);
        addFormRow(form, 6, "Password", password, "", new Label(""));

        Button add = new Button("+ Add Employee & Create Login");
        add.getStyleClass().add("primary-button");
        TableView<Employee> employeeTable = createEmployeeTable();
        Runnable reload = () -> employeeTable.setItems(FXCollections.observableArrayList(employeeDAO.findAllEmployees()));
        add.setOnAction(e -> {
            try {
                employeeDAO.addEmployee(text(employeeId), text(fullName), text(cnic), text(phone), text(email), text(address), gender.getValue(), dob.getValue(), joining.getValue(), role.getValue(), shift.getValue(), text(username), password.getText());
                showInfo("Employee Added", "Employee profile and login account created successfully.");
                employeeId.clear(); fullName.clear(); cnic.clear(); phone.clear(); email.clear(); address.clear(); username.clear(); password.clear();
                reload.run();
            } catch (Exception ex) {
                showError("Could not add employee", userMessage(ex));
            }
        });
        reload.run();
        wrapper.getChildren().addAll(new Label("Employee Registration Form"), form, add, new Label("Employees"), employeeTable);
        return wrapper;
    }

    private Node attendancePane() {
        VBox wrapper = new VBox(16);
        wrapper.getStyleClass().add("glass-panel");
        TableView<Employee> employeeTable = createEmployeeTable();
        TableView<Attendance> attendanceTable = createAttendanceTable();
        employeeTable.setPrefHeight(250);
        attendanceTable.setPrefHeight(300);
        DatePicker date = new DatePicker(LocalDate.now()); date.getStyleClass().add("date-field");
        TextField checkIn = input("Check-in e.g. 09:00");
        TextField checkOut = input("Check-out e.g. 17:00");
        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("PRESENT", "ABSENT", "LEAVE", "LATE"));
        status.getStyleClass().add("search-field"); status.setValue("PRESENT");
        Button mark = new Button("Mark Attendance"); mark.getStyleClass().add("primary-button");
        Button refresh = new Button("View Attendance Report"); refresh.getStyleClass().add("secondary-button");
        HBox controls = new HBox(12, new Label("Date:"), date, checkIn, checkOut, status, mark, refresh);
        controls.setAlignment(Pos.CENTER_LEFT);
        Runnable reload = () -> {
            employeeTable.setItems(FXCollections.observableArrayList(employeeDAO.findAllEmployees()));
            attendanceTable.setItems(FXCollections.observableArrayList(employeeDAO.attendanceReport()));
        };
        mark.setOnAction(e -> {
            try {
                Employee selected = employeeTable.getSelectionModel().getSelectedItem();
                if (selected == null) { showError("No employee selected", "Select an employee from the table first."); return; }
                employeeDAO.markAttendance(selected.getId(), date.getValue(), parseTimeOrNull(checkIn.getText()), parseTimeOrNull(checkOut.getText()), status.getValue());
                showInfo("Attendance Saved", "Attendance updated for " + selected.getFullName());
                reload.run();
            } catch (Exception ex) { showError("Attendance failed", userMessage(ex)); }
        });
        refresh.setOnAction(e -> reload.run());
        reload.run();
        wrapper.getChildren().addAll(new Label("Select Employee"), employeeTable, controls, new Label("Attendance Report"), attendanceTable);
        return wrapper;
    }

    private Node performancePane() {
        VBox wrapper = new VBox(16);
        wrapper.getStyleClass().add("glass-panel");
        HBox cards = new HBox(18,
                makeReportCard("Cashier Performance", "Total bills created\nTotal sales handled\nAttendance percentage"),
                makeReportCard("Inventory Staff Performance", "Products added\nProducts updated\nLow-stock actions"),
                makeReportCard("Attendance KPIs", "Present / Absent / Leave / Late records")
        );
        TableView<EmployeePerformance> table = createPerformanceTable();
        table.setItems(FXCollections.observableArrayList(employeeDAO.performanceReport()));
        Button refresh = new Button("Refresh Performance Report"); refresh.getStyleClass().add("primary-button");
        refresh.setOnAction(e -> table.setItems(FXCollections.observableArrayList(employeeDAO.performanceReport())));
        wrapper.getChildren().addAll(cards, refresh, table);
        return wrapper;
    }

    private TableView<Employee> createEmployeeTable() {
        TableView<Employee> table = new TableView<>();
        table.getStyleClass().add("modern-table"); table.setPrefHeight(380);
        TableColumn<Employee, String> code = new TableColumn<>("Employee ID"); code.setCellValueFactory(new PropertyValueFactory<>("employeeCode")); code.setPrefWidth(110);
        TableColumn<Employee, String> name = new TableColumn<>("Full Name"); name.setCellValueFactory(new PropertyValueFactory<>("fullName")); name.setPrefWidth(170);
        TableColumn<Employee, String> cnic = new TableColumn<>("CNIC"); cnic.setCellValueFactory(new PropertyValueFactory<>("cnic")); cnic.setPrefWidth(135);
        TableColumn<Employee, String> phone = new TableColumn<>("Phone"); phone.setCellValueFactory(new PropertyValueFactory<>("phone")); phone.setPrefWidth(120);
        TableColumn<Employee, String> email = new TableColumn<>("Email"); email.setCellValueFactory(new PropertyValueFactory<>("email")); email.setPrefWidth(170);
        TableColumn<Employee, String> role = new TableColumn<>("Job Role"); role.setCellValueFactory(new PropertyValueFactory<>("jobRole")); role.setPrefWidth(130);
        TableColumn<Employee, String> shift = new TableColumn<>("Shift"); shift.setCellValueFactory(new PropertyValueFactory<>("shiftTiming")); shift.setPrefWidth(170);
        TableColumn<Employee, String> username = new TableColumn<>("Username"); username.setCellValueFactory(new PropertyValueFactory<>("username")); username.setPrefWidth(120);
        table.getColumns().addAll(code, name, cnic, phone, email, role, shift, username);
        return table;
    }

    private TableView<Attendance> createAttendanceTable() {
        TableView<Attendance> table = new TableView<>();
        table.getStyleClass().add("modern-table");
        TableColumn<Attendance, String> code = new TableColumn<>("Employee ID"); code.setCellValueFactory(new PropertyValueFactory<>("employeeCode")); code.setPrefWidth(110);
        TableColumn<Attendance, String> name = new TableColumn<>("Employee"); name.setCellValueFactory(new PropertyValueFactory<>("employeeName")); name.setPrefWidth(170);
        TableColumn<Attendance, LocalDate> date = new TableColumn<>("Date"); date.setCellValueFactory(new PropertyValueFactory<>("date")); date.setPrefWidth(110);
        TableColumn<Attendance, LocalTime> in = new TableColumn<>("Check-in"); in.setCellValueFactory(new PropertyValueFactory<>("checkInTime")); in.setPrefWidth(100);
        TableColumn<Attendance, LocalTime> out = new TableColumn<>("Check-out"); out.setCellValueFactory(new PropertyValueFactory<>("checkOutTime")); out.setPrefWidth(100);
        TableColumn<Attendance, String> status = new TableColumn<>("Status"); status.setCellValueFactory(new PropertyValueFactory<>("status")); status.setPrefWidth(120);
        table.getColumns().addAll(code, name, date, in, out, status);
        return table;
    }

    private TableView<EmployeePerformance> createPerformanceTable() {
        TableView<EmployeePerformance> table = new TableView<>();
        table.getStyleClass().add("modern-table"); table.setPrefHeight(420);
        TableColumn<EmployeePerformance, String> code = new TableColumn<>("Employee ID"); code.setCellValueFactory(new PropertyValueFactory<>("employeeCode")); code.setPrefWidth(110);
        TableColumn<EmployeePerformance, String> name = new TableColumn<>("Employee"); name.setCellValueFactory(new PropertyValueFactory<>("employeeName")); name.setPrefWidth(170);
        TableColumn<EmployeePerformance, String> role = new TableColumn<>("Role"); role.setCellValueFactory(new PropertyValueFactory<>("jobRole")); role.setPrefWidth(130);
        TableColumn<EmployeePerformance, Integer> bills = new TableColumn<>("Bills Created"); bills.setCellValueFactory(new PropertyValueFactory<>("totalBillsCreated")); bills.setPrefWidth(110);
        TableColumn<EmployeePerformance, BigDecimal> sales = new TableColumn<>("Sales Handled"); sales.setCellValueFactory(new PropertyValueFactory<>("totalSalesHandled")); sales.setPrefWidth(130);
        TableColumn<EmployeePerformance, String> attendance = new TableColumn<>("Attendance %"); attendance.setCellValueFactory(new PropertyValueFactory<>("attendanceText")); attendance.setPrefWidth(120);
        TableColumn<EmployeePerformance, Integer> added = new TableColumn<>("Products Added"); added.setCellValueFactory(new PropertyValueFactory<>("productsAdded")); added.setPrefWidth(120);
        TableColumn<EmployeePerformance, Integer> updated = new TableColumn<>("Products Updated"); updated.setCellValueFactory(new PropertyValueFactory<>("productsUpdated")); updated.setPrefWidth(130);
        TableColumn<EmployeePerformance, Integer> actions = new TableColumn<>("Low-stock Actions"); actions.setCellValueFactory(new PropertyValueFactory<>("lowStockActions")); actions.setPrefWidth(140);
        table.getColumns().addAll(code, name, role, bills, sales, attendance, added, updated, actions);
        return table;
    }

    private LocalTime parseTimeOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try { return LocalTime.parse(value.trim()); }
        catch (Exception e) { throw new IllegalArgumentException("Time must be in HH:mm format, for example 09:00"); }
    }

    @FXML
    private void logout() {
        try {
            AppSession.logout();
            Parent root = FXMLLoader.load(getClass().getResource("/com/supermarket/view/Login.fxml"));
            Scene scene = new Scene(root, 1180, 740);
            scene.getStylesheets().add(getClass().getResource("/com/supermarket/css/modern-theme.css").toExternalForm());
            Stage stage = (Stage) rootPane.getScene().getWindow();
            stage.setTitle("Smart Supermarket Management System - Login");
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception ex) {
            showError("Logout failed", userMessage(ex));
        }
    }

    @FXML
    private void showSuppliersPage() {
        setActiveNav(navSuppliers);
        VBox page = makePage("Suppliers", "Supplier names are automatically created when you add products.");
        page.getChildren().add(makeReportCard("Supplier Tip", "Open Products page, enter supplier name, and it will be saved automatically if it does not already exist."));
        setCenter(page);
    }

    private VBox makePage(String title, String subtitle) {
        VBox page = new VBox(20);
        page.getStyleClass().add("content-area");
        page.setPadding(new Insets(28));
        VBox top = new VBox(4);
        top.getStyleClass().add("topbar");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("page-title");
        Label subLabel = new Label(subtitle);
        subLabel.getStyleClass().add("page-subtitle");
        top.getChildren().addAll(titleLabel, subLabel);
        page.getChildren().add(top);
        return page;
    }

    private VBox makeReportCard(String title, String value) {
        VBox card = new VBox(10);
        card.getStyleClass().add("stat-card");
        card.setPrefWidth(250);
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("stat-title");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-caption");
        valueLabel.setWrapText(true);
        card.getChildren().addAll(titleLabel, valueLabel);
        return card;
    }

    private TableView<Product> createProductTable() {
        TableView<Product> table = new TableView<>();
        table.getStyleClass().add("modern-table");
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.setPrefHeight(430);

        TableColumn<Product, String> barcode = new TableColumn<>("Barcode");
        barcode.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        barcode.setPrefWidth(120);
        TableColumn<Product, String> name = new TableColumn<>("Product");
        name.setCellValueFactory(new PropertyValueFactory<>("name"));
        name.setPrefWidth(175);
        TableColumn<Product, String> category = new TableColumn<>("Category");
        category.setCellValueFactory(new PropertyValueFactory<>("category"));
        category.setPrefWidth(120);
        TableColumn<Product, String> supplier = new TableColumn<>("Supplier");
        supplier.setCellValueFactory(new PropertyValueFactory<>("supplierName"));
        supplier.setPrefWidth(140);
        TableColumn<Product, Integer> qty = new TableColumn<>("Stock");
        qty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        qty.setPrefWidth(70);
        TableColumn<Product, BigDecimal> price = new TableColumn<>("Sale Price");
        price.setCellValueFactory(new PropertyValueFactory<>("salePrice"));
        price.setPrefWidth(95);
        TableColumn<Product, String> expiry = new TableColumn<>("Expiry Date");
        expiry.setCellValueFactory(new PropertyValueFactory<>("expiryDate"));
        expiry.setPrefWidth(115);
        TableColumn<Product, Long> days = new TableColumn<>("Days Left");
        days.setCellValueFactory(new PropertyValueFactory<>("daysRemaining"));
        days.setPrefWidth(85);
        table.getColumns().addAll(barcode, name, category, supplier, qty, price, expiry, days);
        applyExpiryRowStyle(table);
        return table;
    }

    private TableView<CartItem> createCartTable() {
        TableView<CartItem> table = new TableView<>();
        table.getStyleClass().add("modern-table");
        table.setPrefHeight(220);
        TableColumn<CartItem, String> product = new TableColumn<>("Product");
        product.setCellValueFactory(new PropertyValueFactory<>("productName"));
        product.setPrefWidth(165);
        TableColumn<CartItem, Integer> qty = new TableColumn<>("Qty");
        qty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        qty.setPrefWidth(60);
        TableColumn<CartItem, BigDecimal> price = new TableColumn<>("Price");
        price.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        price.setPrefWidth(85);
        TableColumn<CartItem, BigDecimal> total = new TableColumn<>("Total");
        total.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getLineTotal()));
        total.setPrefWidth(95);
        table.getColumns().addAll(product, qty, price, total);
        return table;
    }

    private void applyExpiryRowStyle(TableView<Product> table) {
        table.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                getStyleClass().removeAll("expired-row", "warning-row");
                if (!empty && product != null) {
                    if (product.isExpired()) getStyleClass().add("expired-row");
                    else if (product.isExpiringSoon()) getStyleClass().add("warning-row");
                }
            }
        });
    }

    private void setCenter(Node node) {
        ScrollPane scrollPane = new ScrollPane(node);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("content-scroll");
        rootPane.setCenter(scrollPane);
    }

    private void addFormRow(GridPane form, int row, String label1, Node field1, String label2, Node field2) {
        Label l1 = new Label(label1); l1.getStyleClass().add("form-label");
        Label l2 = new Label(label2); l2.getStyleClass().add("form-label");
        form.add(l1, 0, row); form.add(field1, 1, row); form.add(l2, 2, row); form.add(field2, 3, row);
    }

    private TextField input(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.getStyleClass().add("search-field");
        return field;
    }

    private Label totalLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    private void filterProductTable(TableView<Product> table, String value) {
        table.setItems(FXCollections.observableArrayList(productDAO.searchProducts(value)));
        if (!table.getItems().isEmpty()) {
            table.getSelectionModel().selectFirst();
            table.scrollTo(0);
        }
    }

    private void fillProductForm(Product p, TextField barcode, TextField name, TextField category, TextField supplier,
                                 TextField qty, TextField low, TextField purchase, TextField sale, DatePicker mfg, DatePicker exp) {
        barcode.setText(nullToEmpty(p.getBarcode()));
        name.setText(nullToEmpty(p.getName()));
        category.setText(nullToEmpty(p.getCategory()));
        supplier.setText(nullToEmpty(p.getSupplierName()));
        qty.setText(String.valueOf(p.getQuantity()));
        low.setText(String.valueOf(p.getLowStockLimit()));
        purchase.setText(String.valueOf(p.getPurchasePrice()));
        sale.setText(String.valueOf(p.getSalePrice()));
        mfg.setValue(p.getManufacturingDate());
        exp.setValue(p.getExpiryDate());
    }

    private String nullToEmpty(String value) { return value == null ? "" : value; }

    private void setActiveNav(Button activeButton) {
        Button[] buttons = {navDashboard, navProducts, navPOS, navExpiry, navReports, navEmployees};
        for (Button button : buttons) {
            if (button == null) continue;
            button.getStyleClass().remove("nav-button-active");
            if (!button.getStyleClass().contains("nav-button")) button.getStyleClass().add("nav-button");
        }
        if (activeButton != null) {
            activeButton.getStyleClass().remove("nav-button");
            if (!activeButton.getStyleClass().contains("nav-button-active")) activeButton.getStyleClass().add("nav-button-active");
        }
    }

    private void addOrUpdateCart(Product product, int quantity) {
        for (CartItem item : cartItems) {
            if (item.getProductId() == product.getId()) {
                int newQty = item.getQuantity() + quantity;
                if (newQty > product.getQuantity()) throw new IllegalArgumentException("Quantity exceeds available stock");
                item.setQuantity(newQty);
                return;
            }
        }
        cartItems.add(new CartItem(product, quantity));
    }

    private String buildInvoiceText(String invoiceNo, BigDecimal discount, BigDecimal tax, BigDecimal paid, BigDecimal change) {
        StringBuilder sb = new StringBuilder();
        sb.append("SMART MARKET\n");
        sb.append("Enterprise POS Invoice\n");
        sb.append("--------------------------------\n");
        sb.append("Invoice: ").append(invoiceNo).append("\n");
        sb.append("--------------------------------\n");
        BigDecimal gross = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            sb.append(item.getProductName()).append(" x ").append(item.getQuantity()).append(" = Rs. ").append(item.getLineTotal()).append("\n");
            gross = gross.add(item.getLineTotal());
        }
        BigDecimal net = gross.subtract(discount).add(tax);
        sb.append("--------------------------------\n");
        sb.append("Gross: Rs. ").append(gross).append("\n");
        sb.append("Discount: Rs. ").append(discount).append("\n");
        sb.append("Tax: Rs. ").append(tax).append("\n");
        sb.append("Net Total: Rs. ").append(net).append("\n");
        sb.append("Paid: Rs. ").append(paid).append("\n");
        sb.append("Change: Rs. ").append(change).append("\n");
        sb.append("--------------------------------\n");
        sb.append("Thank you for shopping!\n");
        return sb.toString();
    }

    private void printInvoice(TextArea invoiceArea) {
        if (invoiceArea.getText() == null || invoiceArea.getText().isBlank()) {
            showError("No invoice", "Generate an invoice first.");
            return;
        }
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(rootPane.getScene().getWindow())) {
            boolean success = job.printPage(invoiceArea);
            if (success) job.endJob();
        }
    }

    private void clearProductForm(TextField barcode, TextField name, TextField category, TextField supplier,
                                  TextField qty, TextField low, TextField purchase, TextField sale,
                                  DatePicker mfg, DatePicker exp) {
        barcode.clear(); name.clear(); category.clear(); supplier.clear(); qty.clear(); low.clear(); purchase.clear(); sale.clear();
        mfg.setValue(LocalDate.now()); exp.setValue(LocalDate.now().plusDays(30));
    }

    private String text(TextInputControl field) { return field.getText() == null ? "" : field.getText().trim(); }
    private boolean contains(String value, String keyword) { return value != null && value.toLowerCase().contains(keyword); }

    private int parseInt(String value, String field) {
        try { return Integer.parseInt(value.trim()); }
        catch (Exception e) { throw new IllegalArgumentException(field + " must be a valid number"); }
    }

    private BigDecimal parseMoney(String value, String field) {
        try { return new BigDecimal(value.trim()); }
        catch (Exception e) { throw new IllegalArgumentException(field + " must be a valid amount"); }
    }

    private BigDecimal parseMoneySafe(String value) {
        try { return new BigDecimal(value == null || value.isBlank() ? "0" : value.trim()); }
        catch (Exception e) { return BigDecimal.ZERO; }
    }

    private String userMessage(Exception ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? ex.toString() : cause.getMessage();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.showAndWait();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.showAndWait();
    }
}
