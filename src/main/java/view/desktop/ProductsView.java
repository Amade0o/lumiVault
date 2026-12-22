package view.desktop;

import controller.Controller;
import controller.CommandType;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import model.Category;
import model.Product;
import view.input.PriceInput;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

final class ProductsView extends BorderPane {
    private static final PseudoClass COMPACT = PseudoClass.getPseudoClass("compact");
    private final Controller controller;
    private final Consumer<String> activity;
    private final Button backButton = button("Volver a Administración");
    private final NumberFormat currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private final TextField search = new TextField();
    private final Label message = new Label();
    private final ObservableList<Product> visibleProducts = FXCollections.observableArrayList();
    private final TableView<Product> table = new TableView<>();
    private final Button edit = button("Editar por monto");
    private final BorderPane workspace = new BorderPane();
    private final ScrollPane listPage = new ScrollPane(workspace);
    private final VBox selection = new VBox(8);
    private final Button removeButton = button("Eliminar producto");
    private final Label selectedName = label("Ningún producto seleccionado", "products-selection-name");
    private final Label selectedDetails = label("Elegí un producto de la lista para ver su precio y las acciones disponibles.", "products-detail");
    private final Label selectedPrice = label("", "products-selection-price");
    private static final DateTimeFormatter SALE_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final Label selectedCost = label("", "products-detail");
    private final Label count = label("", "products-detail");
    private final Label title = label("Gestión de productos", "products-heading");
    private final Button addButton = button("+ Agregar producto");
    private List<Product> catalog = List.of();
    private Category categoryScope;

    ProductsView(Controller controller, Runnable back, Consumer<String> activity) {
        this.controller = controller;
        this.activity = activity;
        getStyleClass().add("products-view");

        backButton.getStyleClass().add("products-back");
        backButton.setGraphic(new Label("‹"));
        backButton.setWrapText(true);
        backButton.setMinWidth(0);
        backButton.setOnAction(event -> {
            if (getCenter() == listPage) {
                back.run();
            } else {
                showList(table.getSelectionModel().getSelectedItem());
            }
        });
        addButton.setId("products-add");
        addButton.setAccessibleText("Agregar producto");
        addButton.getStyleClass().add("products-add");
        addButton.setOnAction(event -> showAddForm());

        title.setId("products-title");
        title.setMinWidth(0);
        Button adjust = button("Actualizar precios");
        adjust.setId("products-batch-prices");
        adjust.getStyleClass().add("products-secondary");
        adjust.setOnAction(event -> openPercentageAdjustment());
        FlowPane titleBar = new FlowPane(12, 8, title, addButton, adjust);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.visibleProperty().bind(centerProperty().isEqualTo(listPage));
        titleBar.managedProperty().bind(titleBar.visibleProperty());
        VBox header = new VBox(8, backButton, titleBar);
        header.getStyleClass().add("products-header");
        setTop(header);
        addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (!event.isConsumed() && event.getCode() == KeyCode.ESCAPE && getCenter() != listPage) {
                showList(table.getSelectionModel().getSelectedItem());
                event.consume();
            }
        });

        search.setId("products-search");
        search.setAccessibleText("Buscar en el catálogo");
        search.setPromptText("Buscá por nombre o código");
        search.textProperty().addListener((observable, previous, current) -> {
            message.setText("");
            filter();
        });
        search.setOnAction(event -> {
            if (table.getItems().size() == 1) {
                table.getSelectionModel().selectFirst();
                edit.requestFocus();
            } else if (!table.getItems().isEmpty()) {
                table.requestFocus();
            }
        });

        configureTable();
        edit.setId("products-edit");
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        edit.setOnAction(event -> showEditor(table.getSelectionModel().getSelectedItem()));
        removeButton.setId("products-remove");
        removeButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        removeButton.setOnAction(event -> showRemoval(table.getSelectionModel().getSelectedItem()));

        Button changeCategory = button("Cambiar categoría");
        changeCategory.setId("product-change-category");
        changeCategory.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        changeCategory.setOnAction(event -> showCategoryEditor(table.getSelectionModel().getSelectedItem()));

        FlowPane actions = new FlowPane(8, 8, edit, changeCategory, removeButton);
        actions.getStyleClass().add("selection-actions");
        for (Button action : List.of(edit, changeCategory, removeButton)) {
            action.getStyleClass().add("products-secondary");
        }
        selectedName.setId("products-selection");
        selectedPrice.setId("products-selected-price");
        selectedCost.setId("products-selected-cost");
        selection.getStyleClass().add("products-selection");
        selectedPrice.setMaxWidth(Double.MAX_VALUE);
        selectedCost.setMaxWidth(Double.MAX_VALUE);
        selectedCost.setAlignment(Pos.CENTER_RIGHT);
        BorderPane.setAlignment(selection, Pos.TOP_RIGHT);
        selection.getChildren().addAll(selectedName, selectedDetails, selectedPrice, selectedCost, actions);
        table.getSelectionModel().selectedItemProperty().addListener((observable, previous, product) ->
            showSelection(product));
        showSelection(null);

        message.setId("products-message");
        message.setWrapText(true);
        message.visibleProperty().bind(message.textProperty().isNotEmpty());
        message.managedProperty().bind(message.visibleProperty());
        VBox listing = new VBox(8, search, count, table, message);
        listing.getStyleClass().add("products-list");
        VBox.setVgrow(table, Priority.ALWAYS);
        workspace.getStyleClass().add("products-workspace");
        workspace.setCenter(listing);
        listPage.setFitToWidth(true);
        listPage.setFitToHeight(true);
        widthProperty().addListener((observable, previous, current) -> placeSelection(current.doubleValue()));
        placeSelection(getWidth());
    }

    private void showSelection(Product product) {
        boolean selected = product != null;
        selectedName.setText(selected ? product.getName() : "Ningún producto seleccionado");
        selectedDetails.setText(selected ? "Código " + product.getId() + " · " + categoryName(product)
            : "Elegí una fila del listado.");
        selectedPrice.setText(selected ? "Precio de venta  " + formatPrice(product.getSalePrice()) : "");
        selectedPrice.setVisible(selected);
        selectedPrice.setManaged(selected);
        boolean hasCost = selected && product.getCostPrice() > 0;
        selectedCost.setText(hasCost ? "Precio de compra  " + formatPrice(product.getCostPrice()) : "");
        selectedCost.setVisible(hasCost);
        selectedCost.setManaged(hasCost);
        placeSelection(getWidth());
    }

    private void placeSelection(double width) {
        pseudoClassStateChanged(COMPACT, width < 640);
        if (categoryScope == null) {
            title.setText(width < 640 ? "Productos" : "Gestión de productos");
        }
        boolean wide = width >= 850;
        if (wide && workspace.getRight() != selection) {
            workspace.setTop(null);
            selection.setPrefWidth(262);
            BorderPane.setMargin(selection, new Insets(0, 0, 0, 14));
            workspace.setRight(selection);
        } else if (!wide && workspace.getTop() != selection) {
            workspace.setRight(null);
            selection.setPrefWidth(Region.USE_COMPUTED_SIZE);
            BorderPane.setMargin(selection, new Insets(0, 0, 10, 0));
            workspace.setTop(selection);
        }
    }

    void limitToCategory(Category category) {
        categoryScope = category;
        title.setText("Categoría de " + category.getName());
        search.setAccessibleText("Buscar productos en esta categoría");
        search.setPromptText("Buscá dentro de esta categoría");
    }

    void open() {
        showList(null);
        try {
            catalog = controller.getAllProducts();
            if (categoryScope != null) {
                catalog = catalog.stream().filter(product -> product.getCategory() != null
                    && product.getCategory().getId() == categoryScope.getId()).toList();
            }
            filter();
            message.setText("");
        } catch (SQLException failure) {
            catalog = List.of();
            filter();
            reportFailure(message, "No se pudo cargar el listado.", failure);
        }
    }

    private void configureTable() {
        table.setId("products-table");
        table.setPrefHeight(340);
        table.setMinHeight(90);
        table.setFixedCellSize(54);
        SortedList<Product> sorted = new SortedList<>(visibleProducts);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getStyleClass().add("catalog-table");
        TableColumn<Product, Product> name = column("Producto", Function.identity(), 140, 370);
        name.setComparator(Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER));
        name.setCellFactory(ignored -> new TableCell<>() {
            private final Label nameLabel = new Label();
            private final Label codeLabel = new Label();
            private final VBox detail = new VBox(2, nameLabel, codeLabel);

            {
                nameLabel.getStyleClass().add("catalog-item-name");
                codeLabel.getStyleClass().add("catalog-item-code");
            }

            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                if (empty || product == null) {
                    setGraphic(null);
                    setAccessibleText(null);
                    return;
                }
                nameLabel.setText(product.getName());
                codeLabel.setText(product.getId());
                setGraphic(detail);
                setAccessibleText(product.getName() + "\nCódigo " + product.getId());
            }
        });
        TableColumn<Product, String> category = column("Categoría", ProductsView::categoryName, 103, 160);
        TableColumn<Product, Product> price = column("Venta", Function.identity(), 114, 146);
        price.setComparator(Comparator.comparingDouble(Product::getSalePrice));
        price.getStyleClass().add("products-price-column");
        price.setCellFactory(ignored -> salePriceCell());
        TableColumn<Product, Double> cost = column("Compra", Product::getCostPrice, 92, 146);
        cost.getStyleClass().add("products-cost-column");
        cost.setCellFactory(ignored -> priceCell("-"));
        table.getColumns().setAll(List.of(name, category, price, cost));
        widthProperty().addListener((observable, previous, current) -> {
            boolean compact = current.doubleValue() < 640;
            category.setVisible(!compact);
            name.setMinWidth(compact ? 108 : 140);
        });
        table.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && table.getSelectionModel().getSelectedItem() != null) {
                edit.fire();
                event.consume();
            }
        });
    }

    private void filter() {
        String query = search.getText().strip();
        visibleProducts.setAll(controller.searchProductsByNameOrCode(catalog, query));
        table.getSelectionModel().clearSelection();
        int shown = visibleProducts.size();
        count.setText(query.isEmpty()
            ? (shown == 1 ? "1 producto" : shown + " productos")
            : shown + " de " + catalog.size() + " productos");
        String emptyMessage = catalog.isEmpty() ? "No hay productos para mostrar." : "No se encontraron productos.";
        if (categoryScope != null) {
            emptyMessage = catalog.isEmpty() ? "Esta categoría no tiene productos."
                : "No se encontraron productos en esta categoría.";
        }
        table.setPlaceholder(new Label(emptyMessage));
    }

    private void openPercentageAdjustment() {
        Product selected = table.getSelectionModel().getSelectedItem();
        try {
            List<Product> products = controller.getAllProducts();
            List<Category> categories = controller.getAllCategories();
            SalePriceAdjustmentView form = new SalePriceAdjustmentView(controller, products, categories, categoryScope,
                () -> showList(selected), count -> {
                    open();
                    if (message.getText().isEmpty()) {
                        message.setText(count == 1 ? "Se actualizó 1 precio de venta."
                            : "Se actualizaron " + count + " precios de venta.");
                    }
                    activity.accept("Ajuste de precios: " + count + " precios de venta.");
                });
            ScrollPane scroll = taskScroll(form);
            scroll.setFitToHeight(true);
            showTask(scroll, null);
            form.focusScope();
        } catch (SQLException failure) {
            reportFailure(message, "No se pudo abrir el ajuste de precios.", failure);
        }
    }

    private void showAddForm() {
        Product selected = table.getSelectionModel().getSelectedItem();
        AddProductView form = new AddProductView(controller, () -> showList(selected), product -> {
            activity.accept("Producto creado: " + product.getName());
            search.setText(product.getId());
            open();
            table.getSelectionModel().selectFirst();
            message.setText("Producto agregado. " + product.getName());
        });
        showTask(form, null);
        form.focusCode();
    }

    private void showRemoval(Product product) {
        Label title = label("Eliminar producto", "products-heading");
        Label identity = label(product.getName(), "products-selection-name");
        Label description = label("Código " + product.getId() + ". Esta acción no se puede deshacer.", "products-detail");
        Label feedback = label("", "products-error");
        Button confirm = button("Eliminar producto");
        confirm.setId("product-delete-confirm");
        confirm.getStyleClass().add("products-danger-confirm");
        confirm.setOnAction(event -> {
            try {
                controller.executeCommand(CommandType.REMOVE_PRODUCT, product.getId());
            } catch (SQLException failure) {
                reportFailure(feedback, "No se pudo eliminar el producto.", failure);
                return;
            }
            activity.accept("Producto eliminado: " + product.getName());
            open();
            message.setText("Producto eliminado. " + product.getName());
        });
        Button cancel = button("Cancelar");
        cancel.setId("product-delete-cancel");
        cancel.getStyleClass().add("products-secondary");
        cancel.setOnAction(event -> {
            showList(product);
            removeButton.requestFocus();
        });
        feedback.visibleProperty().bind(feedback.textProperty().isNotEmpty());
        feedback.managedProperty().bind(feedback.visibleProperty());
        FlowPane actions = new FlowPane(8, 8, cancel, confirm);
        VBox card = new VBox(12, title, identity, description, feedback, actions);
        showTask(taskScroll(card), null);
        cancel.requestFocus();
    }

    private void showEditor(Product product) {
        String sale = priceText(product.getSalePrice());
        String cost = product.getCostPrice() == 0 ? "" : priceText(product.getCostPrice());
        showPriceEditor(product, false, sale, cost);
    }

    private void showPriceEditor(Product product, boolean editingCost, String draft, String otherDraft) {
        String priceType = editingCost ? "precio de compra" : "precio de venta";
        double currentPrice = editingCost ? product.getCostPrice() : product.getSalePrice();
        Label heading = label("Editar " + priceType, "products-heading");
        Label name = label(product.getName(), "products-selection-name");
        VBox identity = new VBox(4, name, label("Código " + product.getId(), "products-detail"));
        identity.setMinWidth(0);
        VBox current = new VBox(3, label("Precio actual", "products-detail"),
            label(formatPrice(currentPrice), "products-selection-price"));
        current.getStyleClass().add("price-editor-current");
        BorderPane summary = new BorderPane(identity);
        summary.setRight(current);
        identity.setAlignment(Pos.CENTER_LEFT);
        BorderPane.setMargin(current, new Insets(0, 0, 0, 10));
        Label fieldLabel = label("Monto final en pesos", "product-field-label");
        TextField price = new TextField(draft);
        price.setId(editingCost ? "product-cost-price" : "product-sale-price");
        price.setMaxWidth(240);
        fieldLabel.setLabelFor(price);

        Label feedback = new Label();
        feedback.setId("product-sale-feedback");
        feedback.setWrapText(true);
        feedback.getStyleClass().add("products-error");
        feedback.visibleProperty().bind(feedback.textProperty().isNotEmpty());
        feedback.managedProperty().bind(feedback.visibleProperty());
        price.textProperty().addListener(observable -> feedback.setText(""));
        Button save = button("Guardar precio");
        save.setId("product-price-save");
        if (!editingCost) {
            save.disableProperty().bind(price.textProperty().isEmpty());
        }
        save.setOnAction(event -> savePrice(product, price, editingCost, feedback));
        Button cancel = button("Cancelar");
        cancel.setId("product-price-cancel");
        cancel.getStyleClass().add("products-secondary");
        cancel.setOnAction(event -> showList(product));

        FlowPane actions = new FlowPane(8, 8, save, cancel);
        Button switchPrice = button(editingCost ? "Editar precio de venta" : "Editar precio de compra");
        switchPrice.setId(editingCost ? "product-edit-sale" : "product-edit-cost");
        switchPrice.getStyleClass().add("products-secondary");
        switchPrice.setOnAction(event -> showPriceEditor(product, !editingCost, otherDraft, price.getText()));

        VBox field = new VBox(6, fieldLabel, price, feedback, label(PriceInput.HINT, "products-detail"));
        if (editingCost) {
            field.getChildren().add(label("Dejalo vacío para quitar el precio de compra.", "products-detail"));
        }
        VBox editor = new VBox(14, heading, summary, field, actions, switchPrice);
        showTask(taskScroll(editor), null);
        price.requestFocus();
        price.selectAll();
    }

    private void showCategoryEditor(Product product) {
        ListView<Category> destination = new ListView<>();
        destination.setId("product-category-destination");
        destination.setMaxWidth(Double.MAX_VALUE);
        destination.setAccessibleText("Seleccioná una categoría");
        destination.setPrefHeight(112);
        try {
            destination.getItems().setAll(controller.getAllCategories());
        } catch (SQLException failure) {
            reportFailure(message, "No se pudieron cargar las categorías.", failure);
            return;
        }
        if (destination.getItems().isEmpty()) {
            message.setText("Creá una categoría desde Administración para asignarla a este producto.");
            return;
        }

        Category current = product.getCategory();
        if (current != null) {
            destination.getItems().stream().filter(category -> category.getId() == current.getId())
                .findFirst().ifPresent(destination.getSelectionModel()::select);
        }
        Label fieldLabel = label("Nueva categoría", "product-field-label");
        fieldLabel.setLabelFor(destination);
        Label feedback = label("", "products-error");
        feedback.visibleProperty().bind(feedback.textProperty().isNotEmpty());
        feedback.managedProperty().bind(feedback.visibleProperty());
        Button save = button("Guardar categoría");
        save.setId("product-category-save");
        save.setDisable(true);
        destination.getSelectionModel().selectedItemProperty().addListener((observable, previous, next) -> {
            save.setDisable(next == null || (current != null && next.getId() == current.getId()));
            feedback.setText("");
        });
        save.setOnAction(event -> {
            Category target = destination.getSelectionModel().getSelectedItem();
            try {
                controller.changeProductCategory(product.getId(), target.getId());
            } catch (SQLException failure) {
                reportFailure(feedback, "No se pudo cambiar la categoría del producto.", failure);
                return;
            }
            product.setCategory(target);
            if (categoryScope != null) {
                catalog = catalog.stream().filter(item -> !item.getId().equals(product.getId())).toList();
            }
            filter();
            showList(categoryScope == null ? product : null);
            String result = "«" + product.getName() + "» ahora está en «" + target.getName() + "».";
            message.setText(result);
            activity.accept(result);
        });
        Button cancel = button("Cancelar");
        cancel.getStyleClass().add("products-secondary");
        cancel.setId("product-category-cancel");
        cancel.setOnAction(event -> showList(product));
        VBox card = new VBox(10, label("Cambiar categoría", "products-heading"),
            label(product.getName(), "products-selection-name"),
            label("Código " + product.getId() + " · Categoría actual: " + categoryName(product), "products-detail"),
            fieldLabel, destination, feedback, new FlowPane(8, 8, save, cancel));
        showTask(taskScroll(card), null);
        destination.requestFocus();
    }

    static ScrollPane taskScroll(VBox card) {
        card.getStyleClass().add("products-editor");
        if (!card.maxWidthProperty().isBound()) {
            card.setMaxWidth(560);
        }
        StackPane content = new StackPane(card);
        content.setAlignment(Pos.TOP_CENTER);
        content.getStyleClass().add("products-editor-body");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private void showTask(javafx.scene.Node page, javafx.scene.Node footer) {
        addButton.setVisible(false);
        addButton.setManaged(false);
        String destination = categoryScope == null ? "Productos" : categoryScope.getName();
        backButton.setText("Volver a " + destination);
        setCenter(page);
        setBottom(footer);
        page.applyCss();
    }

    private void savePrice(Product product, TextField price, boolean editingCost, Label feedback) {
        double amount;
        try {
            amount = editingCost && price.getText().isBlank() ? 0 : PriceInput.parse(price.getText());
        } catch (NumberFormatException failure) {
            feedback.setText(failure.getMessage());
            price.requestFocus();
            return;
        }

        if (editingCost && product.getSalePrice() > 0 && amount > product.getSalePrice()) {
            feedback.setText("El precio de compra no puede ser mayor que el de venta.");
            return;
        }

        try {
            if (editingCost) {
                controller.updateCostPrice(product, amount);
            } else {
                controller.updateSalePrice(product, amount);
            }
        } catch (SQLException failure) {
            reportFailure(feedback, "No se pudo guardar el precio. El cambio no se aplicó.", failure);
            return;
        }
        activity.accept("Precio guardado: " + product.getName());
        open();
        if (message.getText().isEmpty()) {
            visibleProducts.stream().filter(item -> item.getId().equals(product.getId()))
                .findFirst().ifPresent(this::showList);
            message.setText("Precio guardado para «" + product.getName() + "».");
        }
    }

    private static String priceText(double price) {
        return BigDecimal.valueOf(price).stripTrailingZeros().toPlainString();
    }

    private void showList(Product selected) {
        backButton.setText(categoryScope == null ? "Volver a Administración" : "Volver a Categorías");
        setBottom(null);
        addButton.setVisible(categoryScope == null);
        addButton.setManaged(categoryScope == null);
        setCenter(listPage);
        if (selected != null) {
            table.getSelectionModel().select(selected);
            table.scrollTo(selected);
        }
        search.requestFocus();
    }

    private TableCell<Product, Product> salePriceCell() {
        return new TableCell<>() {
            private final Label amount = label("", "catalog-item-price");
            private final Label date = label("", "catalog-sale-date");
            private final VBox detail = new VBox(1, amount, date);

            {
                detail.setAlignment(Pos.CENTER_RIGHT);
                date.managedProperty().bind(date.visibleProperty());
            }

            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                if (empty || product == null) {
                    setGraphic(null);
                    setAccessibleText(null);
                    return;
                }
                amount.setText(formatPrice(product.getSalePrice()));
                boolean dated = product.getSalePriceChangedOn() != null;
                date.setText(dated ? SALE_DATE_FORMAT.format(product.getSalePriceChangedOn()) : "");
                date.setVisible(dated);
                String description = dated ? "Último cambio de venta: " + date.getText() : "";
                setAccessibleText(dated ? amount.getText() + ". " + description : amount.getText());
                setGraphic(detail);
            }
        };
    }

    private TableCell<Product, Double> priceCell(String unassigned) {
        return new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                } else {
                    setText(value == 0 ? unassigned : currency.format(value));
                }
            }
        };
    }

    private String formatPrice(double price) {
        return price == 0 ? "Sin asignar" : currency.format(price);
    }

    private static <T> TableColumn<Product, T> column(String title, Function<Product, T> value,
                                                       double minWidth, double prefWidth) {
        TableColumn<Product, T> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setMinWidth(minWidth);
        column.setPrefWidth(prefWidth);
        return column;
    }

    static Button button(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("products-action");
        return button;
    }

    private static String categoryName(Product product) {
        return product.getCategory() == null ? "Sin categoría" : product.getCategory().getName();
    }

    static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
    }

    static void reportFailure(Label label, String message, SQLException failure) {
        label.setText(message);
        System.err.println(message + " " + failure.getMessage());
    }
}
