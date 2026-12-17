package view.desktop;

import controller.Controller;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import model.Product;
import view.input.PriceInput;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

final class ProductsView extends BorderPane {
    private final Controller controller;
    private final Consumer<Product> onPriceSaved;
    private final NumberFormat currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private final TextField search = new TextField();
    private final Label message = new Label();
    private final ObservableList<Product> visibleProducts = FXCollections.observableArrayList();
    private final TableView<Product> table = new TableView<>();
    private final Button edit = button("Editar precio");
    private final VBox listing;
    private List<Product> catalog = List.of();

    ProductsView(Controller controller, Runnable back, Runnable add, Runnable remove,
                 Consumer<Product> onPriceSaved) {
        this.controller = controller;
        this.onPriceSaved = onPriceSaved;
        getStyleClass().add("products-view");
        Label heading = label("Productos", "products-heading");
        Button backButton = button("Volver a Administración");
        backButton.getStyleClass().add("products-secondary");
        backButton.setOnAction(event -> back.run());
        FlowPane header = new FlowPane(14, 8, heading, backButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("products-header");
        setTop(header);

        search.setId("products-search");
        search.setPromptText("Buscá por nombre o escaneá un código");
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
        Button addButton = button("Agregar producto");
        addButton.getStyleClass().add("products-secondary");
        addButton.setOnAction(event -> {
            add.run();
            open();
        });
        Button removeButton = button("Eliminar producto");
        removeButton.getStyleClass().add("products-secondary");
        removeButton.setOnAction(event -> {
            remove.run();
            open();
        });
        FlowPane actions = new FlowPane(8, 8, edit, addButton, removeButton);
        message.setId("products-message");
        message.setWrapText(true);
        listing = new VBox(10, search, table, actions, message);
        listing.getStyleClass().add("products-list");
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    void open() {
        showList(null);
        try {
            catalog = controller.getAllProducts();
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
        table.setMinHeight(80);
        SortedList<Product> sorted = new SortedList<>(visibleProducts);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        TableColumn<Product, String> name = column("Producto", Product::getName, 110, 340);
        TableColumn<Product, String> code = column("Código", Product::getId, 85, 180);
        name.setCellFactory(ignored -> detailCell());
        code.setCellFactory(ignored -> detailCell());
        TableColumn<Product, Double> price = column("Venta", Product::getSalePrice, 102, 135);
        price.setCellFactory(ignored -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : formatPrice(value));
            }
        });
        TableColumn<Product, String> category = column("Categoría", product -> product.getCategory() == null
            ? "Sin categoría" : product.getCategory().getName(), 105, 170);
        table.getColumns().setAll(List.of(name, code, price, category));
        widthProperty().addListener((observable, previous, current) -> category.setVisible(current.doubleValue() >= 610));
        table.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && table.getSelectionModel().getSelectedItem() != null) {
                edit.fire();
                event.consume();
            }
        });
    }

    private void filter() {
        String query = search.getText().strip();
        Product exact = catalog.stream().filter(product -> product.getId().equals(query)).findFirst().orElse(null);
        if (exact != null) {
            visibleProducts.setAll(exact);
        } else {
            visibleProducts.setAll(controller.searchProducts(catalog, query));
        }
        table.getSelectionModel().clearSelection();
        table.setPlaceholder(new Label(catalog.isEmpty() ? "No hay productos para mostrar." : "No se encontraron productos."));
    }

    private void showEditor(Product product) {
        Label name = label(product.getName(), "products-heading");
        Label current = new Label("Precio actual  " + formatPrice(product.getSalePrice()));
        Label fieldLabel = new Label("Nuevo precio de venta");
        TextField price = new TextField(BigDecimal.valueOf(product.getSalePrice()).stripTrailingZeros().toPlainString());
        price.setId("product-sale-price");
        fieldLabel.setLabelFor(price);
        Label feedback = new Label();
        feedback.setId("product-sale-feedback");
        feedback.setWrapText(true);
        feedback.getStyleClass().add("products-error");
        feedback.visibleProperty().bind(feedback.textProperty().isNotEmpty());
        feedback.managedProperty().bind(feedback.visibleProperty());
        Button save = button("Guardar precio");
        save.setId("product-price-save");
        save.disableProperty().bind(price.textProperty().isEmpty());
        save.setOnAction(event -> savePrice(product, price, feedback));
        Button cancel = button("Cancelar");
        cancel.setId("product-price-cancel");
        cancel.getStyleClass().add("products-secondary");
        cancel.setOnAction(event -> showList(product));

        FlowPane actions = new FlowPane(8, 8, save, cancel);
        VBox footer = new VBox(6, feedback, actions);
        footer.getStyleClass().add("products-editor-footer");
        VBox editor = new VBox(8, name, label("Código " + product.getId(), "products-detail"),
            current, fieldLabel, price, label(PriceInput.HINT, "products-detail"));
        editor.getStyleClass().add("products-editor");
        editor.setMaxWidth(560);
        editor.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                showList(product);
                event.consume();
            }
        });
        StackPane content = new StackPane(editor);
        content.setAlignment(Pos.TOP_CENTER);
        content.getStyleClass().add("products-editor-body");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        setCenter(scroll);
        setBottom(footer);
        price.requestFocus();
        price.selectAll();
    }

    private void savePrice(Product product, TextField price, Label feedback) {
        try {
            double amount = PriceInput.parse(price.getText());
            controller.updateSalePrice(product, amount);
            product.setSalePrice(amount);
        } catch (NumberFormatException failure) {
            feedback.setText(failure.getMessage());
            price.requestFocus();
            return;
        } catch (SQLException failure) {
            reportFailure(feedback, "No se pudo guardar el precio. El cambio no se aplicó.", failure);
            price.requestFocus();
            return;
        }
        filter();
        onPriceSaved.accept(product);
        showList(product);
        message.setText("Precio guardado para «" + product.getName() + "».");
    }

    private void showList(Product selected) {
        setBottom(null);
        setCenter(listing);
        if (selected != null) {
            table.getSelectionModel().select(selected);
            table.scrollTo(selected);
        }
        search.requestFocus();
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

    private static Button button(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("products-action");
        return button;
    }

    private static TableCell<Product, String> detailCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty ? null : value);
                setTooltip(empty || value == null ? null : new Tooltip(value));
            }
        };
    }

    private static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
    }

    private static void reportFailure(Label label, String message, SQLException failure) {
        label.setText(message);
        System.err.println(message + " " + failure.getMessage());
    }
}
