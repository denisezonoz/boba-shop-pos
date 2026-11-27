import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.paint.Color;
import javafx.geometry.Side;
import javafx.util.StringConverter;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;

/**
 * Controls the cashier, manager, customization, order, and reporting views.
 *
 * @author Elisa Bibb
 * @author Will Wittman
 * @author Andy Chen
 * @author Alan Conde
 * @author Denise Zonoz
 */
public class database_controller {
    /**
     * Application window.
     */
    private Stage stage;
    /**
     * Launcher scene.
     */
    private Scene launcherScene;
    /**
     * Database connection credentials.
     */
    private db_setup credentials;

    /**
     * Menu items.
     */
    private final List<menu_items> menuItems = new ArrayList<>();
    /**
     * Sweetness options.
     */
    private final List<database.SweetnessOption> sweetnessOptions = new ArrayList<>();
    /**
     * Ice levels.
     */
    private final List<database.IceLevelOption> iceLevels = new ArrayList<>();
    /**
     * Toppings.
     */
    private final List<database.ToppingOption> toppings = new ArrayList<>();
    /**
     * Employees.
     */
    private final List<database.EmployeeOption> employees = new ArrayList<>();
    /**
     * Order items.
     */
    private final List<OrderItem> orderItems = new ArrayList<>();

    /**
     * Active category.
     */
    private String activeCategory = "All drinks";
    /**
     * Selected drink.
     */
    private menu_items selectedDrink;
    /**
     * Selected sweetness.
     */
    private database.SweetnessOption selectedSweetness;
    /**
     * Selected ice.
     */
    private database.IceLevelOption selectedIce;
    /**
     * Selected toppings.
     */
    private final List<database.ToppingOption> selectedToppings = new ArrayList<>();

    /**
     * Product grid.
     */
    private GridPane productGrid;
    /**
     * Order list.
     */
    private VBox orderList;
    /**
     * Order subtotal.
     */
    private Label orderSubtotal;
    /**
     * Order count.
     */
    private Label orderCount;
    /**
     * Checkout button.
     */
    private Button checkoutButton;
    /**
     * Employee picker.
     */
    private ComboBox<database.EmployeeOption> employeePicker;
    /**
     * Selected employee.
     */
    private database.EmployeeOption selectedEmployee;
    /**
     * Search field.
     */
    private TextField searchField;
    /**
     * Customization sweetness.
     */
    private Label customizationSweetness;
    /**
     * Customization ice.
     */
    private Label customizationIce;
    /**
     * Customization toppings.
     */
    private Label customizationToppings;
    /**
     * Customization total.
     */
    private Label customizationTotal;
    /**
     * Add to order button.
     */
    private Button addToOrderButton;

    /**
     * Configures the application window, database credentials, and launcher scene.
     *
     * @param stage application window
     * @param credentials database connection credentials
     * @param launcherScene role selection scene
     */
    public void configure(Stage stage, db_setup credentials, Scene launcherScene) {
        this.stage = stage;
        this.credentials = credentials;
        this.launcherScene = launcherScene;
    }

    /**
     * Loads menu data and opens the cashier view when loading succeeds.
     */
    @FXML
    private void openCashier() {
        if (loadMenuData()) {
            showCashierView();
        }
    }

    /**
     * Loads menu data and opens the manager home when loading succeeds.
     */
    @FXML
    private void openManager() {
        if (loadMenuData()) {
            showManagerHome();
        }
    }

    /**
     * Loads drinks, customization options, and employees from the database.
     *
     * @return true if loading succeeds; false if an error was displayed
     */
    private boolean loadMenuData() {
        try (database database = new database(credentials)) {
            menuItems.clear();
            menuItems.addAll(database.getMenuItems());
            sweetnessOptions.clear();
            sweetnessOptions.addAll(database.getSweetnessOptions());
            iceLevels.clear();
            iceLevels.addAll(database.getIceLevels());
            toppings.clear();
            toppings.addAll(database.getToppings());
            employees.clear();
            employees.addAll(database.getEmployeeOptions());
            return true;
        } catch (SQLException | IllegalArgumentException e) {
            showError("Could not load data from the database.", e);
            return false;
        }
    }

    /**
     * Displays the manager home.
     */
    private void showManagerHome() {
        BorderPane root = createPage();
        root.setTop(createHeader("Manager", backToViewsButton()));

        Label heading = new Label("Choose a section");
        heading.getStyleClass().add("launcher-title");

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(18);
        grid.setAlignment(Pos.CENTER);
        grid.add(createManagerCard("01 / STOCK", "Inventory", "View and update inventory items.",
                this::showInventoryView), 0, 0);
        grid.add(createManagerCard("02 / MENU", "Menu", "View the current drink menu.",
                this::showManagerView), 1, 0);
        grid.add(createManagerCard("03 / REPORTS", "Reports", "View day-to-day reports.",
                this::showReportsView), 0, 1);
        grid.add(createManagerCard("04 / STAFF", "Employees", "View, add, update, and remove employees.",
                this::showEmployeesView), 1, 1);

        VBox content = new VBox(28, heading, grid);
        content.setAlignment(Pos.CENTER);
        content.getStyleClass().add("launcher-content");
        root.setCenter(content);
        setPage(root);
    }

    /**
     * Creates the manager card.
     *
     * @param number section number label
     * @param title title
     * @param description description
     * @param open action that opens the section
     * @return manager card
     */
    private Button createManagerCard(String number, String title, String description, Runnable open) {
        Label numberLabel = new Label(number);
        numberLabel.getStyleClass().add("role-number");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("role-title");
        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("role-description");
        descriptionLabel.setWrapText(true);
        Label arrow = new Label("Open " + title.toLowerCase(Locale.ROOT) + "  >");
        arrow.getStyleClass().add("role-arrow");
        VBox graphic = new VBox(12, numberLabel, titleLabel, descriptionLabel, arrow);
        graphic.setAlignment(Pos.CENTER_LEFT);
        graphic.setPrefWidth(270);

        Button card = new Button();
        card.setGraphic(graphic);
        card.setMinSize(320, 200);
        card.setPrefSize(320, 200);
        card.setMaxSize(320, 200);
        card.getStyleClass().add("role-card");
        graphic.setMouseTransparent(true);
        card.setPickOnBounds(true);
        card.setOnAction(event -> {
            try {
                open.run();
            } catch (RuntimeException exception) {
                showError("Could not open the " + title + " section.", exception);
            }
        });
        return card;
    }

    /**
     * Displays the coming soon.
     *
     * @param section section
     */
    private void showComingSoon(String section) {
        BorderPane root = createPage();
        root.setTop(createManagerSectionHeader("Manager / " + section));
        Label message = new Label(section + " is not built yet.");
        message.getStyleClass().add("page-title");
        root.setCenter(message);
        setPage(root);
    }

    /**
     * Creates a button that returns to the manager home.
     *
     * @return manager home button
     */
    private Button managerHomeButton() {
        Button button = new Button("Manager home");
        button.getStyleClass().add("secondary-button");
        button.setOnAction(event -> showManagerHome());
        return button;
    }




    
    /**
     * Displays the manager view.
     */
    private void showManagerView() {
        BorderPane root = createPage();
        root.setTop(createManagerSectionHeader("Manager / Menu"));

        VBox content = new VBox(16);
        content.setPadding(new Insets(26, 30, 30, 30));

        Label heading = new Label("Current menu");
        heading.getStyleClass().add("page-title");

        Label description = new Label("Fill in the fields to add a drink, or select a row to update it.");
        description.getStyleClass().add("muted-copy");

        // Create menu table
        TableView<menu_items> table = new TableView<>();
        table.getStyleClass().add("menu-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<menu_items, Integer> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        idColumn.setMaxWidth(90);

        TableColumn<menu_items, String> nameColumn = new TableColumn<>("Drink");
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<menu_items, String> categoryColumn = new TableColumn<>("Category");
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));

        TableColumn<menu_items, BigDecimal> priceColumn = new TableColumn<>("Price");
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));

        table.getColumns().add(idColumn);
        table.getColumns().add(nameColumn);
        table.getColumns().add(categoryColumn);
        table.getColumns().add(priceColumn);
        VBox.setVgrow(table, Priority.ALWAYS);

        // Create input fields
        TextField nameField = new TextField();
        nameField.setPromptText("Drink name");

        // makes the cateogry input field not a text box but a drop down select list of pre-existing categories
        ComboBox<String> categoryField = new ComboBox<>();
        categoryField.setPromptText("Select category");

        categoryField.getItems().add("Seasonal");

        for (menu_items drink : menuItems) {
            if (!categoryField.getItems().contains(drink.getCategory())) {
                categoryField.getItems().add(drink.getCategory());
            }
        }

        TextField priceField = new TextField();
        priceField.setPromptText("Price");


        // Ingredient selection for new drinks
        ListView<inventory_item> ingredientPicker = new ListView<>();
        ingredientPicker.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        ingredientPicker.setPrefHeight(140);

        // Display ingredient names instead of object references
        ingredientPicker.setCellFactory(list -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(inventory_item item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });

        // Fields for creating a new inventory ingredient
        TextField newIngredientName = new TextField();
        newIngredientName.setPromptText("New ingredient name");

        TextField newIngredientStock = new TextField();
        newIngredientStock.setPromptText("Initial stock");

        Button addIngredientButton = new Button("Add ingredient");
        addIngredientButton.getStyleClass().add("secondary-button");

        
        // Handles adding a new ingredient to inventory, validates user input,
        // saves it to the database, and refreshes the ingredient picker
        // so the new ingredient can be selected immediately.
        addIngredientButton.setOnAction(event -> {
            String name = newIngredientName.getText().trim();
            Integer stock = parseStock(newIngredientStock.getText());

            if (name.isEmpty() || stock == null) {
                showError("Enter an ingredient name and a valid non-negative stock.", null);
                return;
            }

            try (database db = new database(credentials)) {

                // Insert new ingredient into inventory
                db.insertInventoryItem(name, stock);

                // Reload ingredient picker
                ingredientPicker.setItems(
                    FXCollections.observableArrayList(db.getInventory())
                );

                newIngredientName.clear();
                newIngredientStock.clear();

            } catch (SQLException e) {
                showError("Could not add ingredient.", e);
            }
        });

        // Load available inventory items
        try (database db = new database(credentials)) {
            ingredientPicker.setItems(
                FXCollections.observableArrayList(db.getInventory())
            );
        } catch (SQLException e) {
            showError("Could not load ingredients.", e);
        }



        // Create buttons
        Button addButton = new Button("Add item");
        addButton.getStyleClass().add("secondary-button");

        Button updateButton = new Button("Update selected");
        updateButton.getStyleClass().add("secondary-button");

        // Populate input fields when a row is selected
        table.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) -> {
            if (selected != null) {
                nameField.setText(selected.getName());
                categoryField.setValue(selected.getCategory());
                priceField.setText(selected.getPrice().toPlainString());
            }
        });

        // Add new drink
        addButton.setOnAction(event -> {
            String name = nameField.getText().trim();
            String category = categoryField.getValue();
            BigDecimal price = validateDrinkInput(name, category, priceField.getText());

            if (price == null) {
                return;
            }

            List<inventory_item> selectedIngredients = new ArrayList<>(
                ingredientPicker.getSelectionModel().getSelectedItems()
            );

            if (selectedIngredients.isEmpty()) {
                showError("Select at least one ingredient.", null);
                return;
            }


            // Collects the selected ingredient IDs and passes them to the database to create the drink and its ingredients in a single transaction,
            // ensuring all changes are saved together or rolled back if any insertion fails.
            List<Integer> ingredientIds = new ArrayList<>();

            for (inventory_item ingredient : selectedIngredients) {
                ingredientIds.add(ingredient.getId());
            }

            if (changeMenuItems(table, db -> db.insertDrinkWithIngredients(name, category, price, ingredientIds))) {
                table.getSelectionModel().clearSelection();
                ingredientPicker.getSelectionModel().clearSelection();
                nameField.clear();
                categoryField.setValue(null);
                priceField.clear();
            }
        });

        // Update existing drink
        updateButton.setOnAction(event -> {
            menu_items selected = table.getSelectionModel().getSelectedItem();

            if (selected == null) {
                showError("Select a drink to update.", null);
                return;
            }

            String name = nameField.getText().trim();
            String category = categoryField.getValue();
            BigDecimal price = validateDrinkInput(name, category, priceField.getText());

            if (price == null) {
                return;
            }

            if (changeMenuItems(table, db -> db.updateDrink(selected.getId(), name, category, price))) {
                table.getSelectionModel().clearSelection();
                nameField.clear();
                categoryField.setValue(null);
                priceField.clear();
            }
        });

        // Organize form
        HBox form = new HBox(10, nameField, categoryField, priceField, addButton, updateButton);
        form.setAlignment(Pos.CENTER_LEFT);

        Label ingredientLabel = new Label("Select ingredients (Ctrl + Click for multiple):");

        HBox addIngredientForm = new HBox(
            10,
            newIngredientName,
            newIngredientStock,
            addIngredientButton
        );
        addIngredientForm.setAlignment(Pos.CENTER_LEFT);

        content.getChildren().addAll(
            heading,
            description,
            form,
            ingredientLabel,
            ingredientPicker,
            addIngredientForm,
            table
        );
        
        root.setCenter(content);
        setPage(root);

        // Load current menu data
        changeMenuItems(table, db -> { });


    }
    /**
     * Validates drink details and displays an error for invalid input.
     *
     * @param name name
     * @param category category
     * @param priceText price entered by the user
     * @return positive price at most 999.99 with up to two decimal places, or null if invalid
     */
    private BigDecimal validateDrinkInput(String name, String category, String priceText) {
        if (name.isEmpty()) {
            showError("Enter a drink name.", null);
            return null;
        }

        if (category == null || category.isEmpty()) {
            showError("Enter a drink category.", null);
            return null;
        }

        try {
            BigDecimal price = new BigDecimal(priceText.trim());

            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                showError("Price must be greater than zero.", null);
                return null;
            }

            if (price.compareTo(new BigDecimal("999.99")) > 0) {
                showError("Price cannot exceed $999.99.", null);
                return null;
            }

            if (price.stripTrailingZeros().scale() > 2) {
                showError("Price cannot have more than two decimal places.", null);
                return null;
            }

            return price;

        } catch (NumberFormatException e) {
            showError("Enter a valid numeric price.", null);
            return null;
        }
    }

    /**
     * Database operation that changes menu records.
     */
    private interface MenuChange {
        /**
         * Applies a change using an open database connection.
         *
         * @param db open database connection
         * @throws SQLException if the database operation fails
         */
        void apply(database db) throws SQLException;
    }


    /**
     * Applies a menu change and refreshes cached and displayed drinks.
     *
     * @param table table to refresh
     * @param change database operation to apply
     * @return true if the change and refresh succeed; false if an error was displayed
     */
    private boolean changeMenuItems(TableView<menu_items> table, MenuChange change) {
        try (database db = new database(credentials)) {
            change.apply(db);

            menuItems.clear();
            menuItems.addAll(db.getMenuItems());

            table.setItems(FXCollections.observableArrayList(menuItems));
            return true;

        } catch (SQLException | IllegalArgumentException e) {
            showError("Could not update the drink menu.", e);
            return false;
        }
    }





    /**
     * Displays the reports view.
     */
    private void showReportsView() {
        BorderPane root = createPage();
        root.getStyleClass().add("reports-page");
        root.setTop(createManagerSectionHeader("Manager / Reports"));

        VBox content = new VBox(16);
        content.setPadding(new Insets(24, 30, 28, 30));
        Label heading = new Label("Sales reports");
        heading.getStyleClass().addAll("page-title", "report-page-title");
        Label description = new Label(
                "Reports are queried from the database when this page opens or you refresh.");
        description.getStyleClass().addAll("muted-copy", "report-description");

        TextField weekField = new TextField();
        weekField.setPromptText("Latest week");
        weekField.setPrefWidth(95);
        weekField.getStyleClass().add("week-selector");
        Button refreshButton = new Button("Refresh reports");
        refreshButton.getStyleClass().add("secondary-button");
        Label refreshedAt = new Label("Not refreshed yet");
        refreshedAt.getStyleClass().add("muted-copy");
        HBox refreshControls = new HBox(10,
                new Label("Chart starting week (1-52):"), weekField, refreshButton, refreshedAt);
        refreshControls.setAlignment(Pos.CENTER_LEFT);
        refreshControls.getStyleClass().add("report-controls");

        Label totalSales = new Label("$0.00");
        Label totalOrders = new Label("0");
        Label averageOrder = new Label("$0.00");
        Label hourlySales = new Label("$0.00");
        Label hourlyOrders = new Label("0 orders");
        Label hourlyHeading = new Label("Sales in past hour");
        hourlyHeading.getStyleClass().add("muted-copy");
        hourlySales.getStyleClass().add("report-value");
        hourlyOrders.getStyleClass().add("muted-copy");
        GridPane kpiGrid = new GridPane();
        kpiGrid.setHgap(14);
        for (int column = 0; column < 4; column++) {
            ColumnConstraints constraints = new ColumnConstraints();
            constraints.setPercentWidth(25);
            constraints.setHgrow(Priority.ALWAYS);
            kpiGrid.getColumnConstraints().add(constraints);
        }
        kpiGrid.add(createReportMetric("Total sales", totalSales), 0, 0);
        kpiGrid.add(createReportMetric("Total orders", totalOrders), 1, 0);
        kpiGrid.add(createReportMetric("Average order", averageOrder), 2, 0);
        VBox hourlyKpi = new VBox(5, hourlyHeading, hourlySales, hourlyOrders);
        hourlyKpi.getStyleClass().add("report-metric-card");
        kpiGrid.add(hourlyKpi, 3, 0);

        Label weeklyRange = new Label();
        weeklyRange.getStyleClass().add("report-detail");
        Label weeklyOrders = new Label();
        weeklyOrders.getStyleClass().add("report-value");
        Label weeklySales = new Label();
        weeklySales.getStyleClass().add("report-detail");

        CategoryAxis weekAxis = new CategoryAxis();
        weekAxis.setCategories(FXCollections.observableArrayList());
        weekAxis.setLabel("Dataset week / start date");
        weekAxis.setSide(Side.BOTTOM);
        weekAxis.setTickLabelFill(Color.BLACK);
        weekAxis.setTickLabelGap(8);
        weekAxis.setTickLabelsVisible(true);
        NumberAxis salesAxis = new NumberAxis();
        salesAxis.setLabel("Sales total ($)");
        salesAxis.setSide(Side.LEFT);
        salesAxis.setForceZeroInRange(true);
        salesAxis.setTickLabelFill(Color.BLACK);
        salesAxis.setTickLabelFormatter(salesAxisFormatter());
        BarChart<String, Number> weeklyChart = new BarChart<>(weekAxis, salesAxis);
        weeklyChart.setTitle("Sales by week");
        weeklyChart.setLegendVisible(false);
        weeklyChart.setAnimated(false);
        weeklyChart.setCategoryGap(16);
        weeklyChart.setPrefHeight(330);
        weeklyChart.setMinHeight(260);
        weeklyChart.getStyleClass().add("sales-chart");

        TableView<database.TopSellingDrink> topDrinksTable = new TableView<>();
        topDrinksTable.getStyleClass().add("menu-table");
        topDrinksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        topDrinksTable.setPlaceholder(new Label("No sales history available."));
        TableColumn<database.TopSellingDrink, String> drinkNameColumn = new TableColumn<>("Drink");
        drinkNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<database.TopSellingDrink, Integer> drinkOrdersColumn = new TableColumn<>("Orders");
        drinkOrdersColumn.setCellValueFactory(new PropertyValueFactory<>("orderCount"));
        TableColumn<database.TopSellingDrink, BigDecimal> drinkSalesColumn = new TableColumn<>("Sales");
        drinkSalesColumn.setCellValueFactory(new PropertyValueFactory<>("salesTotal"));
        drinkSalesColumn.setCellFactory(column -> new javafx.scene.control.TableCell<database.TopSellingDrink, BigDecimal>() {
            /**
             * Updates the table cell with a formatted price or clears an empty cell.
             *
             * @param price price
             * @param empty whether the cell is empty
             */
            @Override
            protected void updateItem(BigDecimal price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : formatPrice(price));
            }
        });
        topDrinksTable.getColumns().addAll(drinkNameColumn, drinkOrdersColumn, drinkSalesColumn);
        topDrinksTable.setPrefHeight(330);
        topDrinksTable.setMinHeight(260);

        DatePicker salesByItemStartDate = new DatePicker(java.time.LocalDate.now().minusDays(6));
        DatePicker salesByItemEndDate = new DatePicker(java.time.LocalDate.now());
        Button salesByItemButton = new Button("View sales");
        salesByItemButton.getStyleClass().add("secondary-button");
        Label salesByItemStatus = new Label("Choose a date range to see sales by drink.");
        salesByItemStatus.getStyleClass().add("muted-copy");
        HBox salesByItemControls = new HBox(
                10,
                new Label("From"),
                salesByItemStartDate,
                new Label("Through"),
                salesByItemEndDate,
                salesByItemButton);
        salesByItemControls.setAlignment(Pos.CENTER_LEFT);
        TableView<database.TopSellingDrink> salesByItemTable = new TableView<>();
        salesByItemTable.getStyleClass().add("menu-table");
        salesByItemTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        salesByItemTable.setPlaceholder(new Label("No sales found in the selected date range."));
        TableColumn<database.TopSellingDrink, String> windowDrinkNameColumn =
                new TableColumn<>("Drink");
        windowDrinkNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<database.TopSellingDrink, Integer> windowDrinkOrdersColumn =
                new TableColumn<>("Orders");
        windowDrinkOrdersColumn.setCellValueFactory(new PropertyValueFactory<>("orderCount"));
        TableColumn<database.TopSellingDrink, BigDecimal> windowDrinkSalesColumn =
                new TableColumn<>("Sales");
        windowDrinkSalesColumn.setCellValueFactory(new PropertyValueFactory<>("salesTotal"));
        windowDrinkSalesColumn.setCellFactory(column ->
                new javafx.scene.control.TableCell<database.TopSellingDrink, BigDecimal>() {
                    /**
                     * Updates the table cell with a formatted price or clears an empty cell.
                     *
                     * @param price price
                     * @param empty whether the cell is empty
                     */
                    @Override
                    protected void updateItem(BigDecimal price, boolean empty) {
                        super.updateItem(price, empty);
                        setText(empty || price == null ? null : formatPrice(price));
                    }
                });
        salesByItemTable.getColumns().addAll(
                windowDrinkNameColumn, windowDrinkOrdersColumn, windowDrinkSalesColumn);
        salesByItemTable.setPrefHeight(270);
        salesByItemTable.setMinHeight(180);
        VBox salesByItemCard = createReportCard(
                "Sales by item in selected date range", salesByItemControls, salesByItemStatus,
                salesByItemTable);

        Label weeklyChartHeading = new Label();
        weeklyChartHeading.getStyleClass().add("panel-title");
        VBox chartCard = new VBox(10, weeklyChartHeading, weeklyChart);
        chartCard.getStyleClass().add("report-card");
        VBox topDrinksCard = createReportCard("Top-selling drinks (all time)", topDrinksTable);
        HBox chartsRow = new HBox(14, chartCard, topDrinksCard);
        HBox.setHgrow(chartCard, Priority.ALWAYS);
        HBox.setHgrow(topDrinksCard, Priority.ALWAYS);
        chartCard.setMaxWidth(Double.MAX_VALUE);
        topDrinksCard.setMaxWidth(Double.MAX_VALUE);
        chartCard.prefWidthProperty().bind(chartsRow.widthProperty().multiply(0.63));
        topDrinksCard.prefWidthProperty().bind(chartsRow.widthProperty().multiply(0.35));

        TableView<database.PeakSalesDay> peakTable = new TableView<>();
        peakTable.getStyleClass().add("menu-table");
        peakTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        peakTable.setPrefHeight(135);
        peakTable.setPlaceholder(new Label("No sales history available."));
        TableColumn<database.PeakSalesDay, java.time.LocalDate> peakDateColumn = new TableColumn<>("Peak date");
        peakDateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        TableColumn<database.PeakSalesDay, BigDecimal> peakSalesColumn = new TableColumn<>("Sales");
        peakSalesColumn.setCellValueFactory(new PropertyValueFactory<>("salesTotal"));
        peakSalesColumn.setCellFactory(column -> new javafx.scene.control.TableCell<database.PeakSalesDay, BigDecimal>() {
            /**
             * Updates the table cell with a formatted price or clears an empty cell.
             *
             * @param price price
             * @param empty whether the cell is empty
             */
            @Override
            protected void updateItem(BigDecimal price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : formatPrice(price));
            }
        });
        peakTable.getColumns().addAll(peakDateColumn, peakSalesColumn);

        VBox selectedWeekCard = createReportCard(
                "Selected dataset week", weeklyRange, weeklyOrders, weeklySales);
        VBox peakCard = createReportCard("Peak sales day(s)", peakTable);
        HBox detailRow = new HBox(14, selectedWeekCard, peakCard);
        HBox.setHgrow(selectedWeekCard, Priority.ALWAYS);
        HBox.setHgrow(peakCard, Priority.ALWAYS);

        // Restock report: items whose current stock is below their minimum (inventory.min_stock)
        TableView<database.RestockItem> restockTable = new TableView<>();
        restockTable.getStyleClass().add("menu-table");
        restockTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        restockTable.setPrefHeight(200);
        restockTable.setPlaceholder(new Label("All inventory items are at or above their minimum."));
        TableColumn<database.RestockItem, String> restockNameColumn = new TableColumn<>("Item");
        restockNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<database.RestockItem, Integer> restockStockColumn = new TableColumn<>("In stock");
        restockStockColumn.setCellValueFactory(new PropertyValueFactory<>("stock"));
        TableColumn<database.RestockItem, Integer> restockMinColumn = new TableColumn<>("Minimum");
        restockMinColumn.setCellValueFactory(new PropertyValueFactory<>("minStock"));
        TableColumn<database.RestockItem, Integer> restockNeededColumn = new TableColumn<>("Needed to reach minimum");
        restockNeededColumn.setCellValueFactory(new PropertyValueFactory<>("amountNeeded"));
        restockTable.getColumns().addAll(restockNameColumn, restockStockColumn, restockMinColumn, restockNeededColumn);
        Label restockCount = new Label();
        restockCount.getStyleClass().add("muted-copy");
        VBox restockCard = createReportCard("Restock report", restockCount, restockTable);
        
        Label historyDetail = new Label();
        historyDetail.getStyleClass().add("muted-copy");
        VBox historyCard = createReportCard("Data coverage", historyDetail);

        CategoryAxis trendDateAxis = new CategoryAxis();
        trendDateAxis.setLabel("Sale date");
        trendDateAxis.setSide(Side.BOTTOM);
        trendDateAxis.setTickLabelFill(Color.BLACK);
        NumberAxis trendSalesAxis = new NumberAxis();
        trendSalesAxis.setLabel("Sales total ($)");
        trendSalesAxis.setSide(Side.LEFT);
        trendSalesAxis.setForceZeroInRange(true);
        trendSalesAxis.setTickLabelFill(Color.BLACK);
        trendSalesAxis.setTickLabelFormatter(salesAxisFormatter());
        LineChart<String, Number> dailyTrendChart = new LineChart<>(trendDateAxis, trendSalesAxis);
        dailyTrendChart.setTitle("Daily sales trend | latest 14 sale days");
        dailyTrendChart.setLegendVisible(false);
        dailyTrendChart.setAnimated(false);
        dailyTrendChart.setCreateSymbols(true);
        dailyTrendChart.setPrefHeight(330);
        dailyTrendChart.setMinHeight(260);
        dailyTrendChart.getStyleClass().add("sales-chart");
        VBox trendCard = createReportCard("Daily sales trend", dailyTrendChart);

        salesByItemButton.setOnAction(event -> {
            java.time.LocalDate startDate = salesByItemStartDate.getValue();
            java.time.LocalDate endDate = salesByItemEndDate.getValue();
            if (startDate == null || endDate == null) {
                showError("Choose both a start date and an end date.", null);
                return;
            }
            if (endDate.isBefore(startDate)) {
                showError("The end date cannot be before the start date.", null);
                return;
            }

            salesByItemButton.setDisable(true);
            salesByItemStartDate.setDisable(true);
            salesByItemEndDate.setDisable(true);
            salesByItemStatus.setText("Loading sales from " + startDate + " through " + endDate + "...");
            Task<List<database.TopSellingDrink>> loadSalesByItem = new Task<>() {
                /**
                 * Loads report data on a background thread.
                 *
                 * @return report data retrieved from the database
                 * @throws Exception if report data cannot be loaded
                 */
                @Override
                protected List<database.TopSellingDrink> call() throws Exception {
                    try (database db = new database(credentials)) {
                        return db.getSalesByItem(startDate, endDate);
                    }
                }
            };
            loadSalesByItem.setOnSucceeded(done -> {
                List<database.TopSellingDrink> sales = loadSalesByItem.getValue();
                salesByItemTable.setItems(FXCollections.observableArrayList(sales));
                salesByItemStatus.setText(
                        "Sales by drink from " + startDate + " through " + endDate
                                + " | " + sales.size() + " drinks with sales");
                salesByItemButton.setDisable(false);
                salesByItemStartDate.setDisable(false);
                salesByItemEndDate.setDisable(false);
            });
            loadSalesByItem.setOnFailed(failed -> {
                salesByItemButton.setDisable(false);
                salesByItemStartDate.setDisable(false);
                salesByItemEndDate.setDisable(false);
                salesByItemStatus.setText("Sales-by-item report failed.");
                showError(
                        "Could not load sales by item for the selected dates.",
                        loadSalesByItem.getException());
            });
            Thread salesByItemThread = new Thread(loadSalesByItem, "sales-by-item-loader");
            salesByItemThread.setDaemon(true);
            salesByItemThread.start();
        });

        refreshButton.setOnAction(event -> {
            String requestedWeek = weekField.getText().trim();
            Integer selectedWeek = null;
            if (!requestedWeek.isEmpty()) {
                try {
                    selectedWeek = Integer.valueOf(requestedWeek);
                } catch (NumberFormatException exception) {
                    showError("Enter a whole-number dataset week from 1 to 52.", null);
                    return;
                }
                if (selectedWeek < 1 || selectedWeek > 52) {
                    showError("Dataset week must be between 1 and 52.", null);
                    return;
                }
            }

            final Integer requestedWeekNumber = selectedWeek;
            refreshButton.setDisable(true);
            weekField.setDisable(true);
            refreshedAt.setText("Loading reports...");
            Task<ReportsData> loadReports = new Task<>() {
                /**
                 * Loads report data on a background thread.
                 *
                 * @return report data retrieved from the database
                 * @throws Exception if report data cannot be loaded
                 */
                @Override
                protected ReportsData call() throws Exception {
                    try (database db = new database(credentials)) {
                        database.SalesHistorySummary summary = db.getSalesHistorySummary();
                        database.SalesSummary recent = db.getSalesWithinPastHour();
                        int latestWeek = Math.min(summary.getWeeksOfHistory(), 52);
                        int chartStartWeek = requestedWeekNumber == null
                                ? Math.max(1, latestWeek - 7)
                                : requestedWeekNumber;
                        return new ReportsData(
                                summary,
                                recent,
                                db.getPeakSalesDays(),
                                db.getWeeklySalesFrom(chartStartWeek, 8),
                                db.getWeeklySales(chartStartWeek),
                                db.getRecentDailySales(14),
                                db.getTopSellingDrinks(10),
                                db.getRestockReport(),
                                chartStartWeek);
                    }
                }
            };
            loadReports.setOnSucceeded(done -> {
                ReportsData data = loadReports.getValue();
                database.SalesHistorySummary summary = data.summary;
                totalSales.setText(formatPrice(summary.getTotalSales()));
                totalOrders.setText(String.format(Locale.ROOT, "%,d", summary.getTotalOrders()));
                BigDecimal average = summary.getTotalOrders() == 0
                        ? BigDecimal.ZERO
                        : summary.getTotalSales().divide(
                                BigDecimal.valueOf(summary.getTotalOrders()), 2, RoundingMode.HALF_UP);
                averageOrder.setText(formatPrice(average));
                hourlySales.setText(formatPrice(data.recent.getSalesTotal()));
                hourlyOrders.setText(String.format(
                        Locale.ROOT, "%,d orders", data.recent.getOrderCount()));
                historyDetail.setText(summary.getFirstDate() == null
                        ? "No sales history. Menu items: " + summary.getTotalMenuItems()
                        : summary.getFirstDate() + " to " + summary.getLastDate()
                                + " | " + summary.getWeeksOfHistory() + " weeks | "
                                + summary.getTotalMenuItems() + " menu items");
                weekField.setText(Integer.toString(data.chartStartWeek));
                peakTable.setItems(FXCollections.observableArrayList(data.peakDays));
                topDrinksTable.setItems(FXCollections.observableArrayList(data.topDrinks));                
                XYChart.Series<String, Number> weeklySeries = new XYChart.Series<>();
                restockTable.setItems(FXCollections.observableArrayList(data.restockItems));
                restockCount.setText(data.restockItems.size()
                        + (data.restockItems.size() == 1 ? " item needs" : " items need") + " restocking");
                List<String> weeklyCategories = new ArrayList<>();
                for (database.WeeklySales sales : data.weeklySales) {
                    String category = formatWeeklyChartLabel(sales);
                    weeklyCategories.add(category);
                    XYChart.Data<String, Number> point = new XYChart.Data<>(
                            category, sales.getSalesTotal());
                    weeklySeries.getData().add(point);
                }
                weeklyChart.getData().clear();
                weekAxis.getCategories().clear();
                weekAxis.getCategories().addAll(weeklyCategories);
                weeklyChart.getData().add(weeklySeries);
                weeklyChart.layout();
                weeklyChartHeading.setText("Weekly trend | Weeks " + data.chartStartWeek
                        + "-" + Math.min(data.chartStartWeek + 7, 52));

                XYChart.Series<String, Number> dailySeries = new XYChart.Series<>();
                for (database.DailySales day : data.dailySales) {
                    dailySeries.getData().add(new XYChart.Data<>(
                            day.getDate().format(
                                    java.time.format.DateTimeFormatter.ofPattern("MM-dd")),
                            day.getSalesTotal()));
                }
                dailyTrendChart.getData().setAll(dailySeries);

                if (summary.getWeeksOfHistory() == 0) {
                    weeklyRange.setText("No sales history available.");
                    weeklyOrders.setText("0 orders");
                    weeklySales.setText("Sales: $0.00");
                } else if (data.selectedWeek.getWeekStart() == null
                        || data.selectedWeek.getWeekEnd() == null
                        || data.selectedWeek.getWeekStart().isAfter(data.selectedWeek.getWeekEnd())) {
                    weeklyRange.setText(
                            "Week " + data.chartStartWeek + " is outside the sales date range.");
                    weeklyOrders.setText("0 orders");
                    weeklySales.setText("Sales: $0.00");
                } else {
                    weeklyRange.setText("Week " + data.chartStartWeek + ": "
                            + data.selectedWeek.getWeekStart() + " to "
                            + data.selectedWeek.getWeekEnd());
                    weeklyOrders.setText(data.selectedWeek.getOrderCount() + " orders");
                    weeklySales.setText("Sales: " + formatPrice(data.selectedWeek.getSalesTotal()));
                }
                refreshedAt.setText("Refreshed " + java.time.LocalDateTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                refreshButton.setDisable(false);
                weekField.setDisable(false);
            });
            loadReports.setOnFailed(failed -> {
                refreshButton.setDisable(false);
                weekField.setDisable(false);
                refreshedAt.setText("Report loading failed");
                showError("Could not load sales reports from the database.", loadReports.getException());
            });
            Thread reportThread = new Thread(loadReports, "sales-report-loader");
            reportThread.setDaemon(true);
            reportThread.start();
        });

        content.getChildren().addAll(
                heading, description, refreshControls, kpiGrid, chartsRow, salesByItemCard, detailRow,
                restockCard, historyCard, trendCard);

        TabPane tabs = new TabPane(
                createManagerTab("Sales reports", content),
                createManagerTab("X-report", buildXReportTab()),
                createManagerTab("Product usage", buildProductUsageTab()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        root.setCenter(tabs);
        setPage(root);
        refreshButton.fire();
    }

    /**
     * Creates the manager tab.
     *
     * @param title title
     * @param content content
     * @return manager tab
     */
    private Tab createManagerTab(String title, javafx.scene.Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("products-scroll");
        return new Tab(title, scroll);
    }

    /**
     * Creates the manager page.
     *
     * @param title title
     * @param description description
     * @return manager page
     */
    private VBox createManagerPage(String title, String description) {
        Label heading = new Label(title);
        heading.getStyleClass().add("page-title");
        Label detail = new Label(description);
        detail.getStyleClass().add("muted-copy");
        detail.setWrapText(true);
        VBox page = new VBox(16, heading, detail);
        page.setPadding(new Insets(26, 30, 30, 30));
        return page;
    }

    /**
     * Creates the xreport tab.
     *
     * @return xreport tab
     */
    private VBox buildXReportTab() {
        VBox page = createManagerPage("X-report",
                "Read-only sales and tips by hour for the selected day. Store hours are 11:00-23:00 "
                        + "every day; generate the report as often as needed.");

        DatePicker reportDate = new DatePicker(java.time.LocalDate.now());
        Button generateButton = new Button("Generate");
        generateButton.getStyleClass().add("primary-button");
        HBox controls = new HBox(10, reportDate, generateButton);
        controls.setAlignment(Pos.CENTER_LEFT);

        Label status = new Label("Select a date and generate the report.");
        status.getStyleClass().add("muted-copy");

        TableView<database.HourlySales> table = new TableView<>();
        table.getStyleClass().add("menu-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<database.HourlySales, String> hourColumn = new TableColumn<>("Hour");
        hourColumn.setCellValueFactory(new PropertyValueFactory<>("hourLabel"));
        TableColumn<database.HourlySales, Integer> ordersColumn = new TableColumn<>("Orders");
        ordersColumn.setCellValueFactory(new PropertyValueFactory<>("orderCount"));
        TableColumn<database.HourlySales, BigDecimal> salesColumn = new TableColumn<>("Sales");
        salesColumn.setCellValueFactory(new PropertyValueFactory<>("salesTotal"));
        TableColumn<database.HourlySales, BigDecimal> tipsColumn = new TableColumn<>("Tips");
        tipsColumn.setCellValueFactory(new PropertyValueFactory<>("tipsTotal"));
        table.getColumns().add(hourColumn);
        table.getColumns().add(ordersColumn);
        table.getColumns().add(salesColumn);
        table.getColumns().add(tipsColumn);
        table.setPlaceholder(new Label("Generate a report to see hourly sales."));
        table.setPrefHeight(520);
        table.setMinHeight(320);

        Label totalOrders = new Label("Orders: 0");
        Label totalSales = new Label("Sales: " + formatPrice(BigDecimal.ZERO));
        Label totalTips = new Label("Tips: " + formatPrice(BigDecimal.ZERO));
        totalOrders.getStyleClass().add("report-value");
        totalSales.getStyleClass().add("report-value");
        totalTips.getStyleClass().add("report-value");
        HBox totals = new HBox(28, totalOrders, totalSales, totalTips);
        totals.setAlignment(Pos.CENTER_LEFT);

        generateButton.setOnAction(event -> {
            java.time.LocalDate selectedDate = reportDate.getValue();
            if (selectedDate == null) {
                showError("Choose a date for the X-report.", null);
                return;
            }

            generateButton.setDisable(true);
            reportDate.setDisable(true);
            status.setText("Generating X-report for " + selectedDate + "...");
            Task<List<database.HourlySales>> loadXReport = new Task<>() {
                /**
                 * Loads report data on a background thread.
                 *
                 * @return report data retrieved from the database
                 * @throws Exception if report data cannot be loaded
                 */
                @Override
                protected List<database.HourlySales> call() throws Exception {
                    try (database db = new database(credentials)) {
                        return db.getHourlySales(selectedDate);
                    }
                }
            };
            loadXReport.setOnSucceeded(done -> {
                List<database.HourlySales> hourlySales = loadXReport.getValue();
                int orderCount = 0;
                BigDecimal salesAmount = BigDecimal.ZERO;
                BigDecimal tipsAmount = BigDecimal.ZERO;
                for (database.HourlySales hour : hourlySales) {
                    orderCount += hour.getOrderCount();
                    salesAmount = salesAmount.add(hour.getSalesTotal());
                    tipsAmount = tipsAmount.add(hour.getTipsTotal());
                }

                table.setItems(FXCollections.observableArrayList(hourlySales));
                totalOrders.setText(String.format(Locale.ROOT, "Orders: %,d", orderCount));
                totalSales.setText("Sales: " + formatPrice(salesAmount));
                totalTips.setText("Tips: " + formatPrice(tipsAmount));
                status.setText("X-report for " + selectedDate + " | "
                        + (orderCount == 0 ? "No sales recorded." : "Read-only report; no sales were changed."));
                generateButton.setDisable(false);
                reportDate.setDisable(false);
            });
            loadXReport.setOnFailed(failed -> {
                generateButton.setDisable(false);
                reportDate.setDisable(false);
                status.setText("X-report generation failed.");
                showError("Could not generate the X-report from the database.", loadXReport.getException());
            });
            Thread reportThread = new Thread(loadXReport, "x-report-loader");
            reportThread.setDaemon(true);
            reportThread.start();
        });

        VBox reportCard = createReportCard("Sales by hour", controls, status, table, totals);
        page.getChildren().add(reportCard);
        return page;
    }

    /**
     * Creates the product usage tab.
     *
     * @return product usage tab
     */
    private VBox buildProductUsageTab() {
        VBox page = createManagerPage("Product usage",
                "Read-only inventory usage for the selected date window. Each sale is assumed to "
                        + "consume 1 unit of every inventory item linked to its drink; generate the "
                        + "report as often as needed.");

        // Seed data runs through 2026-09-30 with heavy daily volume; LocalDate.now() would
        // often land past that range and open to an empty window.
        java.time.LocalDate defaultEnd = java.time.LocalDate.of(2026, 9, 30);
        java.time.LocalDate defaultStart = defaultEnd.minusDays(6);

        DatePicker startDate = new DatePicker(defaultStart);
        DatePicker endDate = new DatePicker(defaultEnd);
        Button generateButton = new Button("Generate");
        generateButton.getStyleClass().add("primary-button");
        HBox controls = new HBox(10,
                new Label("From:"), startDate, new Label("To:"), endDate, generateButton);
        controls.setAlignment(Pos.CENTER_LEFT);

        Label status = new Label("Select a date range and generate the report.");
        status.getStyleClass().add("muted-copy");

        CategoryAxis itemAxis = new CategoryAxis();
        itemAxis.setCategories(FXCollections.observableArrayList());
        itemAxis.setLabel("Inventory item");
        itemAxis.setSide(Side.BOTTOM);
        itemAxis.setTickLabelFill(Color.BLACK);
        itemAxis.setTickLabelsVisible(true);
        itemAxis.setTickLabelGap(8);
        itemAxis.setTickLabelRotation(-40);
        NumberAxis usageAxis = new NumberAxis();
        usageAxis.setLabel("Units used");
        usageAxis.setSide(Side.LEFT);
        usageAxis.setForceZeroInRange(true);
        usageAxis.setTickLabelFill(Color.BLACK);
        BarChart<String, Number> usageChart = new BarChart<>(itemAxis, usageAxis);
        usageChart.setLegendVisible(false);
        usageChart.setAnimated(false);
        usageChart.setCategoryGap(16);
        usageChart.setPrefHeight(330);
        usageChart.setMinHeight(260);
        usageChart.getStyleClass().add("sales-chart");

        ScrollPane usageChartScroll = new ScrollPane(usageChart);
        usageChartScroll.setFitToHeight(true);
        usageChartScroll.setFitToWidth(false);
        usageChartScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        usageChartScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        usageChartScroll.setPrefHeight(360);

        TableView<database.ProductUsage> table = new TableView<>();
        table.getStyleClass().add("menu-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<database.ProductUsage, String> nameColumn = new TableColumn<>("Item");
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<database.ProductUsage, Integer> unitsColumn = new TableColumn<>("Units used");
        unitsColumn.setCellValueFactory(new PropertyValueFactory<>("unitsUsed"));
        table.getColumns().add(nameColumn);
        table.getColumns().add(unitsColumn);
        table.setPlaceholder(new Label("Generate a report to see inventory usage."));
        table.setPrefHeight(320);
        table.setMinHeight(200);

        generateButton.setOnAction(event -> {
            java.time.LocalDate selectedStart = startDate.getValue();
            java.time.LocalDate selectedEnd = endDate.getValue();
            if (selectedStart == null || selectedEnd == null) {
                showError("Choose a start and end date for the product usage report.", null);
                return;
            }
            if (selectedStart.isAfter(selectedEnd)) {
                showError("The start date must not be after the end date.", null);
                return;
            }

            generateButton.setDisable(true);
            startDate.setDisable(true);
            endDate.setDisable(true);
            status.setText("Generating product usage report for " + selectedStart + " to " + selectedEnd + "...");
            Task<List<database.ProductUsage>> loadUsage = new Task<>() {
                /**
                 * Loads report data on a background thread.
                 *
                 * @return report data retrieved from the database
                 * @throws Exception if report data cannot be loaded
                 */
                @Override
                protected List<database.ProductUsage> call() throws Exception {
                    try (database db = new database(credentials)) {
                        return db.getInventoryUsage(selectedStart, selectedEnd);
                    }
                }
            };
            loadUsage.setOnSucceeded(done -> {
                List<database.ProductUsage> usage = loadUsage.getValue();
                table.setItems(FXCollections.observableArrayList(usage));

                usageChart.getData().clear();
                itemAxis.getCategories().clear();

                if (usage.isEmpty()) {
                    table.setPlaceholder(new Label("No inventory usage in this window."));
                    status.setText("No inventory usage in this window.");
                } else {
                    List<String> categories = new ArrayList<>();
                    XYChart.Series<String, Number> series = new XYChart.Series<>();
                    for (database.ProductUsage item : usage) {
                        categories.add(item.getName());
                        series.getData().add(new XYChart.Data<>(item.getName(), item.getUnitsUsed()));
                    }
                    itemAxis.getCategories().addAll(categories);
                    usageChart.getData().add(series);
                    usageChart.setPrefWidth(Math.max(600, categories.size() * 90));
                    status.setText("Product usage for " + selectedStart + " to " + selectedEnd
                            + " | Read-only report; no inventory was changed.");
                }
                usageChart.layout();

                generateButton.setDisable(false);
                startDate.setDisable(false);
                endDate.setDisable(false);
            });
            loadUsage.setOnFailed(failed -> {
                generateButton.setDisable(false);
                startDate.setDisable(false);
                endDate.setDisable(false);
                status.setText("Product usage report generation failed.");
                showError("Could not generate the product usage report from the database.",
                        loadUsage.getException());
            });
            Thread reportThread = new Thread(loadUsage, "product-usage-loader");
            reportThread.setDaemon(true);
            reportThread.start();
        });

        VBox reportCard = createReportCard("Units used per item", controls, status, usageChartScroll, table);
        page.getChildren().add(reportCard);
        return page;
    }
    // Reports page tabs end

    /**
     * Creates the report card.
     *
     * @param title title
     * @param content content
     * @return report card
     */
    private VBox createReportCard(String title, javafx.scene.Node... content) {
        VBox card = new VBox(10);
        card.getStyleClass().add("report-card");
        Label heading = new Label(title);
        heading.getStyleClass().add("panel-title");
        card.getChildren().add(heading);
        card.getChildren().addAll(content);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    /**
     * Creates the report metric.
     *
     * @param title title
     * @param value value
     * @return report metric
     */
    private VBox createReportMetric(String title, Label value) {
        VBox metric = new VBox(5);
        metric.getStyleClass().add("report-metric-card");
        Label heading = new Label(title);
        heading.getStyleClass().add("muted-copy");
        value.getStyleClass().add("report-value");
        metric.getChildren().addAll(heading, value);
        return metric;
    }

    /**
     * Displays the employees view.
     */
    private void showEmployeesView() {
        BorderPane root = createPage();
        root.setTop(createManagerSectionHeader("Manager / Employees"));

        VBox content = new VBox(16);
        content.setPadding(new Insets(26, 30, 30, 30));
        Label heading = new Label("Employees");
        heading.getStyleClass().add("page-title");
        Label description = new Label("Fill in the fields to add an employee, or select a row to update or remove it.");
        description.getStyleClass().add("muted-copy");

        TableView<employee> table = new TableView<>();
        table.getStyleClass().add("menu-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<employee, Integer> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        idColumn.setMaxWidth(90);
        TableColumn<employee, String> nameColumn = new TableColumn<>("Name");
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<employee, String> positionColumn = new TableColumn<>("Position");
        positionColumn.setCellValueFactory(new PropertyValueFactory<>("position"));
        table.getColumns().add(idColumn);
        table.getColumns().add(nameColumn);
        table.getColumns().add(positionColumn);
        VBox.setVgrow(table, Priority.ALWAYS);

        TextField nameField = new TextField();
        nameField.setPromptText("Name");
        ComboBox<String> positionBox = new ComboBox<>(
                FXCollections.observableArrayList("Cashier", "Manager", "Owner"));
        positionBox.setPromptText("Position");
        Button addButton = new Button("Add");
        addButton.getStyleClass().add("secondary-button");
        Button updateButton = new Button("Update selected");
        updateButton.getStyleClass().add("secondary-button");
        Button removeButton = new Button("Remove selected");
        removeButton.getStyleClass().add("secondary-button");

        table.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) -> {
            if (selected != null) {
                nameField.setText(selected.getName());
                positionBox.setValue(selected.getPosition());
            }
        });

        addButton.setOnAction(event -> {
            String name = nameField.getText().trim();
            String position = positionBox.getValue();
            if (name.isEmpty() || position == null) {
                showError("Enter a name and choose a position.", null);
                return;
            }
            changeEmployees(table, db -> db.addEmployee(name, position));
        });
        updateButton.setOnAction(event -> {
            employee selected = table.getSelectionModel().getSelectedItem();
            String name = nameField.getText().trim();
            String position = positionBox.getValue();
            if (selected == null || name.isEmpty() || position == null) {
                showError("Select an employee, then enter a name and choose a position.", null);
                return;
            }
            changeEmployees(table, db -> db.updateEmployee(selected.getId(), name, position));
        });
        removeButton.setOnAction(event -> {
            employee selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("Select an employee to remove.", null);
                return;
            }
            changeEmployees(table, db -> db.deleteEmployee(selected.getId()));
        });

        HBox form = new HBox(10, nameField, positionBox, addButton, updateButton, removeButton);
        form.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().addAll(heading, description, form, table);
        root.setCenter(content);
        setPage(root);
        changeEmployees(table, db -> { });
    }

    /**
     * Database operation that changes employee records.
     */
    private interface EmployeeChange {
        /**
         * Applies a change using an open database connection.
         *
         * @param db open database connection
         * @throws SQLException if the database operation fails
         */
        void apply(database db) throws SQLException;
    }

    /**
     * Applies an employee change and refreshes the employee table.
     *
     * @param table table to refresh
     * @param change database operation to apply
     */
    private void changeEmployees(TableView<employee> table, EmployeeChange change) {
        try (database db = new database(credentials)) {
            change.apply(db);
            table.setItems(FXCollections.observableArrayList(db.getEmployees()));
        } catch (SQLException e) {
            showError("Could not save the change to the employees table.", e);
        }
    }

    /**
     * Displays the inventory view.
     */
    private void showInventoryView() {
        BorderPane root = createPage();
        root.setTop(createManagerSectionHeader("Manager / Inventory"));

        VBox content = new VBox(16);
        content.setPadding(new Insets(26, 30, 30, 30));
        Label heading = new Label("Inventory");
        heading.getStyleClass().add("page-title");
        Label description = new Label("Inventory items loaded from the inventory table.");
        description.getStyleClass().add("muted-copy");

        TableView<inventory_item> table = new TableView<>();
        table.getStyleClass().add("menu-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<inventory_item, Integer> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        idColumn.setMaxWidth(90);
        TableColumn<inventory_item, String> nameColumn = new TableColumn<>("Name");
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<inventory_item, Integer> stockColumn = new TableColumn<>("Stock");
        stockColumn.setCellValueFactory(new PropertyValueFactory<>("stock"));
        table.getColumns().add(idColumn);
        table.getColumns().add(nameColumn);
        table.getColumns().add(stockColumn);
        VBox.setVgrow(table, Priority.ALWAYS);

        TextField nameField = new TextField();
        nameField.setPromptText("Name");
        TextField stockField = new TextField();
        stockField.setPromptText("Stock");
        Button addButton = new Button("Add");
        addButton.getStyleClass().add("secondary-button");
        Button updateButton = new Button("Update stock");
        updateButton.getStyleClass().add("secondary-button");
        Button removeButton = new Button("Remove selected");
        removeButton.getStyleClass().add("secondary-button");

        table.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) -> {
            if (selected != null) {
                stockField.setText(String.valueOf(selected.getStock()));
            }
        });

        addButton.setOnAction(event -> {
            String name = nameField.getText().trim();
            Integer stock = parseStock(stockField.getText());
            if (name.isEmpty() || stock == null) {
                showError("Enter a name and a non-negative whole-number stock.", null);
                return;
            }
            changeInventory(table, db -> db.insertInventoryItem(name, stock));
        });
        updateButton.setOnAction(event -> {
            inventory_item selected = table.getSelectionModel().getSelectedItem();
            Integer stock = parseStock(stockField.getText());
            if (selected == null || stock == null) {
                showError("Select an item, then enter a non-negative whole-number stock.", null);
                return;
            }
            changeInventory(table, db -> db.updateInventoryStock(selected.getId(), stock));
        });
        removeButton.setOnAction(event -> {
            inventory_item selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("Select an item to remove.", null);
                return;
            }
            changeInventory(table, db -> db.deleteInventoryItem(selected.getId()));
        });

        HBox form = new HBox(10, nameField, stockField, addButton, updateButton, removeButton);
        form.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().addAll(heading, description, form, table);
        root.setCenter(content);
        setPage(root);
        changeInventory(table, db -> { });
    }

    /**
     * Parses a non-negative whole-number stock quantity.
     *
     * @param text stock quantity entered by the user
     * @return stock quantity, or null if invalid
     */
    private Integer parseStock(String text) {
        try {
            int value = Integer.parseInt(text.trim());
            return value >= 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Database operation that changes inventory records.
     */
    private interface InventoryChange {
        /**
         * Applies a change using an open database connection.
         *
         * @param db open database connection
         * @throws SQLException if the database operation fails
         */
        void apply(database db) throws SQLException;
    }

    /**
     * Applies an inventory change and refreshes the inventory table.
     *
     * @param table table to refresh
     * @param change database operation to apply
     */
    private void changeInventory(TableView<inventory_item> table, InventoryChange change) {
        try (database db = new database(credentials)) {
            change.apply(db);
            table.setItems(FXCollections.observableArrayList(db.getInventory()));
        } catch (SQLException e) {
            showError("Could not save the change to the inventory table.", e);
        }
    }

    /**
     * Displays the cashier view.
     */
    private void showCashierView() {
        BorderPane root = createPage();
        searchField = new TextField();
        searchField.setPromptText("Search drinks");
        searchField.getStyleClass().add("search-field");
        searchField.setPrefWidth(220);

        Button changeView = new Button("Change view");
        changeView.getStyleClass().add("secondary-button");
        changeView.setOnAction(event -> showRoleSelection());

        HBox headerActions = new HBox(10, searchField, changeView);
        headerActions.setAlignment(Pos.CENTER_RIGHT);
        root.setTop(createHeader("Cashier / Build order", headerActions));

        productGrid = new GridPane();
        productGrid.setHgap(12);
        productGrid.setVgap(12);
        for (int index = 0; index < 3; index++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 3.0);
            column.setHgrow(Priority.ALWAYS);
            productGrid.getColumnConstraints().add(column);
        }

        ScrollPane productsScroll = new ScrollPane(productGrid);
        productsScroll.setFitToWidth(true);
        productsScroll.setFitToHeight(false);
        productsScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        productsScroll.getStyleClass().add("products-scroll");
        HBox.setHgrow(productsScroll, Priority.ALWAYS);

        VBox categorySidebar = buildCategorySidebar();
        VBox orderPanel = buildOrderPanel();
        HBox workArea = new HBox(14, categorySidebar, productsScroll, orderPanel);
        workArea.setPadding(new Insets(18, 20, 20, 20));
        root.setCenter(workArea);

        searchField.textProperty().addListener((observable, oldValue, newValue) -> renderProductGrid(newValue));
        renderProductGrid("");
        refreshOrderPanel();
        setPage(root);
    }

    /**
     * Creates the category sidebar.
     *
     * @return category sidebar
     */
    private VBox buildCategorySidebar() {
        VBox sidebar = new VBox(8);
        sidebar.setPrefWidth(154);
        sidebar.setMinWidth(138);
        sidebar.getStyleClass().add("category-sidebar");
        Label label = new Label("CATEGORIES");
        label.getStyleClass().add("eyebrow");
        sidebar.getChildren().add(label);

        Set<String> categories = new LinkedHashSet<>();
        categories.add("All drinks");
        for (menu_items menuItem : menuItems) {
            categories.add(menuItem.getCategory());
        }

        for (String category : categories) {
            Button button = new Button(category);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setAlignment(Pos.CENTER_LEFT);
            button.getStyleClass().add("category-button");
            if (category.equals(activeCategory)) {
                button.getStyleClass().add("selected-category");
            }
            button.setOnAction(event -> {
                activeCategory = category;
                showCashierView();
            });
            sidebar.getChildren().add(button);
        }
        return sidebar;
    }

    /**
     * Creates the order panel.
     *
     * @return order panel
     */
    private VBox buildOrderPanel() {
        VBox panel = new VBox(14);
        panel.setPrefWidth(340);
        panel.setMinWidth(300);
        panel.getStyleClass().add("order-panel");

        HBox heading = new HBox();
        heading.setAlignment(Pos.CENTER_LEFT);
        VBox title = new VBox(3);
        Label titleLabel = new Label("Current order");
        titleLabel.getStyleClass().add("panel-title");
        orderCount = new Label();
        orderCount.getStyleClass().add("eyebrow");
        title.getChildren().addAll(titleLabel, orderCount);

        employeePicker = new ComboBox<>();
        employeePicker.getItems().setAll(employees);
        employeePicker.setPromptText("Select cashier");
        employeePicker.setMaxWidth(Double.MAX_VALUE);
        employeePicker.getStyleClass().add("search-field");
        if (selectedEmployee != null) {
            for (database.EmployeeOption employee : employees) {
                if (employee.getId() == selectedEmployee.getId()) {
                    employeePicker.setValue(employee);
                    break;
                }
            }
        }
        selectedEmployee = employeePicker.getValue();
        employeePicker.setOnAction(event -> {
            selectedEmployee = employeePicker.getValue();
            refreshOrderPanel();
        });

        Button clearButton = new Button("Clear");
        clearButton.getStyleClass().add("tool-button");
        clearButton.setOnAction(event -> {
            orderItems.clear();
            refreshOrderPanel();
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        heading.getChildren().addAll(title, spacer, clearButton);

        orderList = new VBox(12);
        ScrollPane orderScroll = new ScrollPane(orderList);
        orderScroll.setFitToWidth(true);
        orderScroll.setFitToHeight(false);
        orderScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        orderScroll.getStyleClass().add("order-scroll");
        VBox.setVgrow(orderScroll, Priority.ALWAYS);

        VBox totals = new VBox(10);
        totals.getStyleClass().add("order-totals");
        HBox totalRow = new HBox();
        totalRow.setAlignment(Pos.CENTER_LEFT);
        Label totalLabel = new Label("Subtotal");
        totalLabel.getStyleClass().add("muted-copy");
        orderSubtotal = new Label("$0.00");
        orderSubtotal.getStyleClass().add("total-value");
        Region totalSpacer = new Region();
        HBox.setHgrow(totalSpacer, Priority.ALWAYS);
        totalRow.getChildren().addAll(totalLabel, totalSpacer, orderSubtotal);
        Label note = new Label("Customize a drink to add it to this order.");
        note.getStyleClass().add("muted-copy");
        note.setWrapText(true);
        checkoutButton = new Button("Checkout  ·  $0.00");
        checkoutButton.getStyleClass().add("primary-button");
        checkoutButton.setMaxWidth(Double.MAX_VALUE);
        checkoutButton.setDisable(true);
        checkoutButton.setOnAction(event -> checkoutOrder());
        totals.getChildren().addAll(new Separator(), totalRow, note, checkoutButton);
        panel.getChildren().addAll(heading, employeePicker, new Separator(), orderScroll, totals);
        VBox.setVgrow(orderScroll, Priority.ALWAYS);
        return panel;
    }

    /**
     * Refreshes drink cards using the active category and search text.
     *
     * @param searchText text used to filter drink names
     */
    private void renderProductGrid(String searchText) {
        productGrid.getChildren().clear();
        String normalizedSearch = searchText.trim().toLowerCase(Locale.ROOT);
        int column = 0;
        int row = 0;

        for (menu_items menuItem : menuItems) {
            boolean matchesCategory = activeCategory.equals("All drinks")
                    || activeCategory.equals(menuItem.getCategory());
            boolean matchesSearch = normalizedSearch.isEmpty()
                    || menuItem.getName().toLowerCase(Locale.ROOT).contains(normalizedSearch)
                    || menuItem.getCategory().toLowerCase(Locale.ROOT).contains(normalizedSearch);
            if (!matchesCategory || !matchesSearch) {
                continue;
            }

            productGrid.add(createProductCard(menuItem), column, row);
            column++;
            if (column == 3) {
                column = 0;
                row++;
            }
        }

        if (productGrid.getChildren().isEmpty()) {
            Label empty = new Label("No drinks match this search.");
            empty.getStyleClass().add("muted-copy");
            productGrid.add(empty, 0, 0);
        }
    }

    /**
     * Creates the product card.
     *
     * @param menuItem menu item
     * @return product card
     */
    private Button createProductCard(menu_items menuItem) {
        Label category = new Label(menuItem.getCategory().toUpperCase(Locale.ROOT));
        category.getStyleClass().add("product-category");
        Label productMark = new Label(String.format(Locale.ROOT, "%02d", menuItem.getId()));
        productMark.getStyleClass().add("product-mark");
        Label name = new Label(menuItem.getName());
        name.getStyleClass().add("product-name");
        name.setWrapText(true);
        name.setMaxWidth(Double.MAX_VALUE);
        HBox productIdentity = new HBox(12, productMark, name);
        productIdentity.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(name, Priority.ALWAYS);

        StackPane art = new StackPane(productIdentity);
        art.setAlignment(Pos.CENTER_LEFT);
        art.setPadding(new Insets(10));
        art.getStyleClass().add("product-art");
        art.setMinHeight(116);
        art.setPrefHeight(116);
        art.setMaxHeight(116);
        art.setMaxWidth(Double.MAX_VALUE);

        Label price = new Label(formatPrice(menuItem.getPrice()));
        price.getStyleClass().add("product-price");
        price.setAlignment(Pos.BOTTOM_RIGHT);
        Region productSpacer = new Region();
        HBox.setHgrow(productSpacer, Priority.ALWAYS);
        HBox details = new HBox(category, productSpacer, price);
        details.setAlignment(Pos.CENTER_LEFT);

        VBox graphic = new VBox(8, art, details);
        graphic.setAlignment(Pos.CENTER_LEFT);
        graphic.setFillWidth(true);
        graphic.setMinHeight(168);
        graphic.setPrefHeight(168);
        graphic.setMaxHeight(168);

        Button card = new Button();
        card.setGraphic(graphic);
        card.setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
        card.setAlignment(Pos.TOP_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(204);
        card.setPrefHeight(204);
        card.setMaxHeight(204);
        card.getStyleClass().add("product-card");
        card.setOnAction(event -> showCustomization(menuItem));
        return card;
    }

    /**
     * Refreshes the order panel.
     */
    private void refreshOrderPanel() {
        if (orderList == null) {
            return;
        }
        orderList.getChildren().clear();
        orderCount.setText(orderItems.size() + (orderItems.size() == 1 ? " ITEM" : " ITEMS"));

        if (orderItems.isEmpty()) {
            Label empty = new Label("Your order is empty.");
            empty.getStyleClass().add("empty-order");
            orderList.getChildren().add(empty);
        } else {
            for (int index = 0; index < orderItems.size(); index++) {
                final int orderIndex = index;
                OrderItem item = orderItems.get(index);
                VBox row = new VBox(6);
                row.getStyleClass().add("order-item");
                HBox itemHeader = new HBox(8);
                itemHeader.setAlignment(Pos.CENTER_LEFT);
                Label name = new Label("#" + item.drink.getId() + "  " + item.drink.getName());
                name.getStyleClass().add("order-item-name");
                name.setWrapText(true);
                HBox.setHgrow(name, Priority.ALWAYS);
                Label price = new Label(formatPrice(item.total));
                price.getStyleClass().add("order-item-price");
                Button remove = new Button("Remove");
                remove.getStyleClass().add("remove-button");
                remove.setOnAction(event -> {
                    orderItems.remove(orderIndex);
                    refreshOrderPanel();
                });
                itemHeader.getChildren().addAll(name, price, remove);

                Label options = new Label(item.describeOptions());
                options.getStyleClass().add("order-item-options");
                options.setWrapText(true);
                row.getChildren().addAll(itemHeader, options);
                orderList.getChildren().add(row);
            }
        }

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : orderItems) {
            total = total.add(item.total);
        }
        orderSubtotal.setText(formatPrice(total));
        checkoutButton.setText("Checkout  ·  " + formatPrice(total));
        checkoutButton.setDisable(orderItems.isEmpty());
    }

    /**
     * Saves all drinks in the current order under one order id, then clears the order after successful checkout.
     */
    private void checkoutOrder() {
        if (orderItems.isEmpty()) {
            return;
        }
        if (selectedEmployee == null) {
            showError("Select a cashier before checking out.", null);
            return;
        }
        // Turn each drink in the cart into a SaleItem; they all get saved under one order_id.
        BigDecimal completedTotal = BigDecimal.ZERO;
        List<database.SaleItem> sales = new ArrayList<>();
        for (OrderItem item : orderItems) {
            completedTotal = completedTotal.add(item.total);
            List<Integer> toppingIds = new ArrayList<>();
            List<BigDecimal> toppingPrices = new ArrayList<>();
            for (database.ToppingOption topping : item.toppings) {
                toppingIds.add(topping.getId());
                toppingPrices.add(topping.getPrice());
            }
            sales.add(new database.SaleItem(
                    item.drink.getId(),
                    item.ice.getId(),
                    item.sweetness.getId(),
                    toppingIds,
                    item.drink.getPrice(),
                    toppingPrices));
        }
        int drinkCount = sales.size();

        try (database database = new database(credentials)) {
            database.insertOrder(selectedEmployee.getId(), sales);
        } catch (SQLException | IllegalArgumentException exception) {
            showError("Could not save this order. The order remains in the current checkout.", exception);
            return;
        }

        orderItems.clear();
        refreshOrderPanel();

        Alert confirmation = new Alert(Alert.AlertType.INFORMATION);
        confirmation.setTitle("Checkout complete");
        confirmation.setHeaderText("Order saved");
        confirmation.setContentText("Order total: " + formatPrice(completedTotal)
                + "\n" + drinkCount + (drinkCount == 1 ? " drink was" : " drinks were")
                + " added to sales history.");
        confirmation.showAndWait();
    }

    /**
     * Displays the customization.
     *
     * @param drink drink
     */
    private void showCustomization(menu_items drink) {
        selectedDrink = drink;
        selectedSweetness = findDefaultSweetness();
        selectedIce = findDefaultIce();
        selectedToppings.clear();

        BorderPane root = createPage();
        Button cancel = new Button("Back to menu");
        cancel.getStyleClass().add("secondary-button");
        cancel.setOnAction(event -> showCashierView());
        root.setTop(createHeader("Customize drink", cancel));

        HBox content = new HBox(16);
        content.setPadding(new Insets(18, 20, 20, 20));
        VBox optionsColumn = new VBox(14);
        optionsColumn.getStyleClass().add("customization-column");
        HBox.setHgrow(optionsColumn, Priority.ALWAYS);

        HBox selectedDrinkCard = new HBox(14);
        selectedDrinkCard.setAlignment(Pos.CENTER_LEFT);
        selectedDrinkCard.getStyleClass().add("selected-drink-card");
        Label number = new Label(String.format(Locale.ROOT, "%02d", drink.getId()));
        number.getStyleClass().add("selected-drink-number");
        VBox selectedText = new VBox(4);
        Label selectedEyebrow = new Label("SELECTED DRINK");
        selectedEyebrow.getStyleClass().add("eyebrow");
        Label selectedName = new Label(drink.getName());
        selectedName.getStyleClass().add("panel-title");
        Label selectedCategory = new Label(drink.getCategory());
        selectedCategory.getStyleClass().add("muted-copy");
        selectedText.getChildren().addAll(selectedEyebrow, selectedName, selectedCategory);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label basePrice = new Label(formatPrice(drink.getPrice()));
        basePrice.getStyleClass().add("product-price");
        selectedDrinkCard.getChildren().addAll(number, selectedText, spacer, basePrice);

        VBox sweetnessPanel = createOptionPanel("Sweetness", "Choose one level");
        HBox sweetnessChoices = new HBox(8);
        sweetnessChoices.setAlignment(Pos.CENTER_LEFT);
        ToggleGroup sweetnessGroup = new ToggleGroup();
        for (database.SweetnessOption option : sweetnessOptions) {
            RadioButton choice = new RadioButton(option.getPercent() + "%");
            choice.setToggleGroup(sweetnessGroup);
            choice.getStyleClass().add("option-radio");
            if (selectedSweetness != null && option.getId() == selectedSweetness.getId()) {
                choice.setSelected(true);
            }
            choice.setOnAction(event -> {
                selectedSweetness = option;
                refreshCustomizationSummary();
            });
            sweetnessChoices.getChildren().add(choice);
        }
        sweetnessPanel.getChildren().add(sweetnessChoices);

        VBox icePanel = createOptionPanel("Ice level", "Choose one level");
        HBox iceChoices = new HBox(8);
        iceChoices.setAlignment(Pos.CENTER_LEFT);
        ToggleGroup iceGroup = new ToggleGroup();
        for (database.IceLevelOption option : iceLevels) {
            RadioButton choice = new RadioButton(option.getName());
            choice.setToggleGroup(iceGroup);
            choice.getStyleClass().add("option-radio");
            if (selectedIce != null && option.getId() == selectedIce.getId()) {
                choice.setSelected(true);
            }
            choice.setOnAction(event -> {
                selectedIce = option;
                refreshCustomizationSummary();
            });
            iceChoices.getChildren().add(choice);
        }
        icePanel.getChildren().add(iceChoices);

        VBox toppingsPanel = createOptionPanel("Toppings", "Choose any toppings");
        VBox toppingChoices = new VBox(8);
        for (database.ToppingOption option : toppings) {
            CheckBox choice = new CheckBox(option.getName());
            choice.setMaxWidth(Double.MAX_VALUE);
            choice.getStyleClass().add("option-radio");
            choice.setSelected(selectedToppings.stream().anyMatch(selected -> selected.getId() == option.getId()));
            Label price = new Label("+" + formatPrice(option.getPrice()));
            price.getStyleClass().add("muted-copy");
            HBox row = new HBox(8, choice, new Region(), price);
            row.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
            row.getStyleClass().add("topping-row");
            choice.setOnAction(event -> {
                if (choice.isSelected()) {
                    selectedToppings.add(option);
                } else {
                    selectedToppings.removeIf(selected -> selected.getId() == option.getId());
                }
                refreshCustomizationSummary();
            });
            toppingChoices.getChildren().add(row);
        }
        toppingsPanel.getChildren().add(toppingChoices);
        optionsColumn.getChildren().addAll(selectedDrinkCard, sweetnessPanel, icePanel, toppingsPanel);

        VBox summary = buildCustomizationSummary();
        summary.setPrefWidth(330);
        summary.setMinWidth(290);
        content.getChildren().addAll(optionsColumn, summary);
        ScrollPane customizationScroll = new ScrollPane(content);
        customizationScroll.setFitToWidth(true);
        customizationScroll.setFitToHeight(false);
        customizationScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        customizationScroll.getStyleClass().add("products-scroll");
        root.setCenter(customizationScroll);
        refreshCustomizationSummary();
        setPage(root);
    }

    /**
     * Creates the option panel.
     *
     * @param title title
     * @param subtitle subtitle
     * @return option panel
     */
    private VBox createOptionPanel(String title, String subtitle) {
        VBox panel = new VBox(10);
        panel.getStyleClass().add("option-panel");
        Label heading = new Label(title);
        heading.getStyleClass().add("panel-title");
        Label detail = new Label(subtitle);
        detail.getStyleClass().add("muted-copy");
        panel.getChildren().addAll(heading, detail);
        return panel;
    }

    /**
     * Creates the customization summary.
     *
     * @return customization summary
     */
    private VBox buildCustomizationSummary() {
        VBox summary = new VBox(14);
        summary.getStyleClass().add("summary-panel");
        Label title = new Label("Drink summary");
        title.getStyleClass().add("panel-title");
        Label name = new Label(selectedDrink.getName());
        name.getStyleClass().add("summary-drink-name");
        Label basePrice = new Label("Drink  " + formatPrice(selectedDrink.getPrice()));
        customizationSweetness = new Label();
        customizationIce = new Label();
        customizationToppings = new Label();
        for (Label label : List.of(basePrice, customizationSweetness, customizationIce, customizationToppings)) {
            label.getStyleClass().add("summary-line");
        }

        VBox details = new VBox(11, basePrice, customizationSweetness, customizationIce, customizationToppings);
        VBox.setVgrow(details, Priority.ALWAYS);
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Separator separator = new Separator();
        HBox totalRow = new HBox();
        totalRow.setAlignment(Pos.CENTER_LEFT);
        Label totalText = new Label("Total");
        totalText.getStyleClass().add("total-title");
        customizationTotal = new Label();
        customizationTotal.getStyleClass().add("total-value-large");
        Region totalSpacer = new Region();
        HBox.setHgrow(totalSpacer, Priority.ALWAYS);
        totalRow.getChildren().addAll(totalText, totalSpacer, customizationTotal);

        addToOrderButton = new Button();
        addToOrderButton.getStyleClass().add("primary-button");
        addToOrderButton.setMaxWidth(Double.MAX_VALUE);
        addToOrderButton.setOnAction(event -> addCustomizedDrink());
        summary.getChildren().addAll(title, new Separator(), name, details, spacer, separator, totalRow, addToOrderButton);
        VBox.setVgrow(details, Priority.ALWAYS);
        return summary;
    }

    /**
     * Refreshes the customization summary.
     */
    private void refreshCustomizationSummary() {
        if (customizationSweetness == null || selectedDrink == null) {
            return;
        }
        customizationSweetness.setText("Sweetness     "
                + (selectedSweetness == null ? "Not selected" : selectedSweetness.getPercent() + "%"));
        customizationIce.setText("Ice level       "
                + (selectedIce == null ? "Not selected" : selectedIce.getName()));
        String toppingNames = selectedToppings.isEmpty()
                ? "None"
                : String.join(", ", selectedToppings.stream().map(database.ToppingOption::getName).toList());
        customizationToppings.setText("Toppings      " + toppingNames);
        BigDecimal total = calculateCustomizedPrice();
        customizationTotal.setText(formatPrice(total));
        addToOrderButton.setText("Add to order  >  " + formatPrice(total));
    }

    /**
     * Adds the customized drink to the order when sweetness and ice are selected.
     */
    private void addCustomizedDrink() {
        if (selectedSweetness == null || selectedIce == null) {
            showError("Choose a sweetness and ice level before adding this drink.", null);
            return;
        }
        orderItems.add(new OrderItem(
                selectedDrink,
                selectedSweetness,
                selectedIce,
                selectedToppings,
                calculateCustomizedPrice()));
        showCashierView();
    }

    /**
     * Calculates the selected drink price including toppings.
     *
     * @return customized drink price
     */
    private BigDecimal calculateCustomizedPrice() {
        BigDecimal total = selectedDrink.getPrice();
        for (database.ToppingOption topping : selectedToppings) {
            total = total.add(topping.getPrice());
        }
        return total;
    }

    /**
     * Finds full sweetness, falling back to the first available option.
     *
     * @return default sweetness option, or null if none are available
     */
    private database.SweetnessOption findDefaultSweetness() {
        for (database.SweetnessOption option : sweetnessOptions) {
            if (option.getPercent() == 100) {
                return option;
            }
        }
        return sweetnessOptions.isEmpty() ? null : sweetnessOptions.get(0);
    }

    /**
     * Finds regular ice, falling back to the first available option.
     *
     * @return default ice option, or null if none are available
     */
    private database.IceLevelOption findDefaultIce() {
        for (database.IceLevelOption option : iceLevels) {
            if (option.getName().equalsIgnoreCase("Regular")) {
                return option;
            }
        }
        return iceLevels.isEmpty() ? null : iceLevels.get(0);
    }

    /**
     * Creates a button that returns to role selection.
     *
     * @return role selection button
     */
    private Button backToViewsButton() {
        Button button = new Button("Change views");
        button.getStyleClass().add("secondary-button");
        button.setOnAction(event -> showRoleSelection());
        return button;
    }

    /**
     * Creates the manager section header.
     *
     * @param title title
     * @return manager section header
     */
    private HBox createManagerSectionHeader(String title) {
        HBox header = createHeader(title, new HBox());
        header.getChildren().remove(header.getChildren().size() - 1);
        Button changeViews = backToViewsButton();
        Button managerHome = managerHomeButton();
        header.getChildren().add(2, managerHome);
        header.getChildren().add(changeViews);
        return header;
    }

    /**
     * Restores the launcher scene for selecting a role.
     */
    private void showRoleSelection() {
        stage.setScene(launcherScene);
    }

    /**
     * Creates the page.
     *
     * @return page
     */
    private BorderPane createPage() {
        BorderPane page = new BorderPane();
        page.getStyleClass().add("app-root");
        return page;
    }

    /**
     * Creates the header.
     *
     * @param title title
     * @param actions actions
     * @return header
     */
    private HBox createHeader(String title, javafx.scene.Node actions) {
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("topbar");
        Label mark = new Label("B");
        mark.getStyleClass().add("brand-mark");
        VBox titleBlock = new VBox(3);
        Label brand = new Label("Boba Wizards Tea House");
        brand.getStyleClass().add("brand-title");
        Label view = new Label(title.toUpperCase(Locale.ROOT));
        view.getStyleClass().add("eyebrow");
        titleBlock.getChildren().addAll(brand, view);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(mark, titleBlock, spacer, actions);
        return header;
    }

    /**
     * Displays a page with the cashier stylesheet when available.
     *
     * @param root page root node
     */
    private void setPage(Parent root) {
        Scene scene = new Scene(root, 1280, 820);
        java.net.URL stylesheet = getClass().getResource("cashier_style.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }
        stage.setScene(scene);
    }

    /**
     * Displays an error dialog with optional exception details.
     *
     * @param message message
     * @param exception exception to describe, or null if there are no details
     */
    private void showError(String message, Throwable exception) {
        String details = exception == null ? "" : "\n\n" + exception.getMessage();
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Boba Wizards Tea House POS");
        alert.setHeaderText("Unable to continue");
        alert.setContentText(message + details);
        alert.showAndWait();
    }

    /**
     * Formats a price as US currency rounded to two decimal places.
     *
     * @param price price
     * @return formatted price
     */
    private String formatPrice(BigDecimal price) {
        DecimalFormat formatter = new DecimalFormat(
                "$#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        formatter.setRoundingMode(RoundingMode.HALF_UP);
        return formatter.format(price);
    }

    /**
     * Formats a dataset week label with its start date when available.
     *
     * @param sales sales
     * @return weekly chart label
     */
    private String formatWeeklyChartLabel(database.WeeklySales sales) {
        String label = "Week " + sales.getWeekNumber();
        if (sales.getWeekStart() != null) {
            label += "\n" + sales.getWeekStart().format(
                    java.time.format.DateTimeFormatter.ofPattern("MM/dd"));
        }
        return label;
    }

    /**
     * Creates a converter between sales axis numbers and currency labels.
     *
     * @return sales axis label converter
     */
    private StringConverter<Number> salesAxisFormatter() {
        return new StringConverter<>() {
            /**
             * Formats a sales axis value as a currency label.
             *
             * @param value value
             * @return currency label, or an empty string if the value is null
             */
            @Override
            public String toString(Number value) {
                if (value == null) {
                    return "";
                }
                DecimalFormat formatter = new DecimalFormat(
                        "$#,##0.####", DecimalFormatSymbols.getInstance(Locale.US));
                return formatter.format(value);
            }

            /**
             * Parses a sales axis label after removing currency symbols and grouping separators.
             *
             * @param value value
             * @return numeric sales value
             */
            @Override
            public Number fromString(String value) {
                String normalized = value.replace("$", "").replace(",", "").trim();
                return new BigDecimal(normalized);
            }
        };
    }

        /**
         * Snapshot of sales and restock data loaded for the reports view.
         */
        private static final class ReportsData {
        /**
         * Summary.
         */
        private final database.SalesHistorySummary summary;
        /**
         * Recent.
         */
        private final database.SalesSummary recent;
        /**
         * Peak days.
         */
        private final List<database.PeakSalesDay> peakDays;
        /**
         * Weekly sales.
         */
        private final List<database.WeeklySales> weeklySales;
        /**
         * Selected week.
         */
        private final database.WeeklySales selectedWeek;
        /**
         * Daily sales.
         */
        private final List<database.DailySales> dailySales;
        /**
         * Top drinks.
         */
        private final List<database.TopSellingDrink> topDrinks;
        /**
         * Restock items.
         */
        private final List<database.RestockItem> restockItems;
        /**
         * Chart start week.
         */
        private final int chartStartWeek;

        /**
         * Creates a snapshot of sales and restock report data.
         *
         * @param summary sales history summary
         * @param recent sales within the past hour
         * @param peakDays days with peak sales
         * @param weeklySales weekly chart records
         * @param selectedWeek selected dataset week summary
         * @param dailySales recent daily sales records
         * @param topDrinks top-selling drink records
         * @param restockItems inventory items below minimum stock
         * @param chartStartWeek first dataset week shown in the chart
         */
        private ReportsData(
                database.SalesHistorySummary summary,
                database.SalesSummary recent,
                List<database.PeakSalesDay> peakDays,
                List<database.WeeklySales> weeklySales,
                database.WeeklySales selectedWeek,
                List<database.DailySales> dailySales,
                List<database.TopSellingDrink> topDrinks,
                List<database.RestockItem> restockItems,
                int chartStartWeek) {
            this.summary = summary;
            this.recent = recent;
            this.peakDays = peakDays;
            this.weeklySales = weeklySales;
            this.selectedWeek = selectedWeek;
            this.dailySales = dailySales;
            this.topDrinks = topDrinks;
            this.restockItems = restockItems;
            this.chartStartWeek = chartStartWeek;
        }
    }

    /**
     * Customized drink and total price stored in the current order.
     */
    private final class OrderItem {
        /**
         * Drink.
         */
        private final menu_items drink;
        /**
         * Sweetness.
         */
        private final database.SweetnessOption sweetness;
        /**
         * Ice.
         */
        private final database.IceLevelOption ice;
        /**
         * Toppings.
         */
        private final List<database.ToppingOption> toppings;
        /**
         * Total.
         */
        private final BigDecimal total;

        /**
         * Creates an order item with a copy of its selected toppings.
         *
         * @param drink selected drink
         * @param sweetness selected sweetness option
         * @param ice selected ice option
         * @param toppings selected topping options
         * @param total customized drink price
         */
        private OrderItem(
                menu_items drink,
                database.SweetnessOption sweetness,
                database.IceLevelOption ice,
                List<database.ToppingOption> toppings,
                BigDecimal total) {
            this.drink = drink;
            this.sweetness = sweetness;
            this.ice = ice;
            this.toppings = new ArrayList<>(toppings);
            this.total = total;
        }

        /**
         * Describes the order item ice, sweetness, and toppings.
         *
         * @return customization description
         */
        private String describeOptions() {
            String toppingText = toppings.isEmpty()
                    ? "No toppings"
                    : String.join(", ", toppings.stream().map(database.ToppingOption::getName).toList());
            return ice.getName() + " ice / " + sweetness.getPercent() + "% sweet / " + toppingText;
        }
    }
}
