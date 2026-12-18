package view.desktop;

import controller.CommandType;
import controller.Controller;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import model.Movement;
import model.Product;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;

import static view.desktop.ProductsView.button;
import static view.desktop.ProductsView.label;
import static view.desktop.ProductsView.reportFailure;

final class StockView extends BorderPane {
    private final Controller controller;
    private final Consumer<String> activity;
    private final TextField search = new TextField();
    private final ListView<Product> matches = new ListView<>();
    private final TextField quantity = new TextField();
    private final Label available = label("", "products-selection-name");
    private final Label feedback = label("", "products-detail");
    private List<Product> catalog = List.of();
    private Product selected;

    StockView(Controller controller, Runnable back, Consumer<String> activity) {
        this.controller = controller;
        this.activity = activity;
        getStyleClass().add("products-view");

        Button backButton = button("Volver a Administración");
        backButton.getStyleClass().add("products-back");
        backButton.setGraphic(new Label("‹"));
        backButton.setOnAction(event -> back.run());
        VBox header = new VBox(backButton);
        header.getStyleClass().add("products-header");
        setTop(header);

        search.setId("stock-search");
        Label searchLabel = label("Producto", "product-field-label");
        searchLabel.setLabelFor(search);
        Label searchHint = label("Escaneá el código de barras o escribí el nombre o código.", "products-detail");
        searchHint.setId("stock-search-hint");
        matches.setId("stock-matches");
        matches.getStyleClass().add("stock-matches");
        matches.setAccessibleText("Productos encontrados");
        matches.setPlaceholder(new Label("No se encontraron productos."));
        matches.setCellFactory(list -> new ListCell<>() {
            private final Label name = label("", "catalog-item-name");
            private final Text prefix = new Text();
            private final Text rest = new Text();
            private final Text caption = new Text("Código de barras: ");
            private final TextFlow code = new TextFlow();
            private final VBox identity = new VBox(2, name, code);

            {
                code.getStyleClass().add("stock-barcode");
                prefix.getStyleClass().add("stock-barcode-match");
                identity.maxWidthProperty().bind(widthProperty().subtract(24));
            }

            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                if (empty || product == null) {
                    setGraphic(null);
                    setTooltip(null);
                    setAccessibleText(null);
                    return;
                }
                String barcode = product.getId();
                String query = search.getText().strip();
                name.setText(product.getName());
                if (!query.isEmpty() && barcode.startsWith(query)) {
                    prefix.setText(query);
                    rest.setText(barcode.substring(query.length()));
                    code.getChildren().setAll(caption, prefix, rest);
                } else {
                    rest.setText(caption.getText() + barcode);
                    code.getChildren().setAll(rest);
                }
                setGraphic(identity);
                String description = product.getName() + "\n" + caption.getText() + barcode;
                setAccessibleText(description);
                setTooltip(new Tooltip(description));
            }
        });
        matches.getSelectionModel().selectedItemProperty()
            .addListener((property, previous, product) -> select(product));
        search.textProperty().addListener((property, previous, text) -> filter());
        search.setOnAction(event -> {
            if (matches.getItems().size() == 1) {
                matches.getSelectionModel().selectFirst();
                quantity.requestFocus();
            } else {
                matches.requestFocus();
            }
        });

        available.setId("stock-available");
        quantity.setId("stock-quantity");
        quantity.setPromptText("Ej. 5");
        Label quantityLabel = label("Cantidad de unidades", "product-field-label");
        quantityLabel.setLabelFor(quantity);
        Button entry = button("Registrar entrada");
        entry.setId("stock-entry");
        entry.setOnAction(event -> record(true));
        Button exit = button("Registrar salida");
        exit.setId("stock-exit");
        exit.getStyleClass().add("products-secondary");
        exit.setOnAction(event -> record(false));
        VBox controls = new VBox(6, quantityLabel, quantity, new FlowPane(8, 8, entry, exit));
        controls.disableProperty().bind(matches.getSelectionModel().selectedItemProperty().isNull());
        entry.disableProperty().bind(quantity.textProperty().isEmpty());
        exit.disableProperty().bind(quantity.textProperty().isEmpty());

        feedback.setId("stock-feedback");
        feedback.visibleProperty().bind(feedback.textProperty().isNotEmpty());
        feedback.managedProperty().bind(feedback.visibleProperty());
        VBox form = new VBox(10, label("Movimientos de stock", "products-heading"), searchLabel, searchHint, search, matches,
            available, controls, feedback);
        setCenter(ProductsView.taskScroll(form));
    }

    void open() {
        try {
            catalog = controller.getAllProducts();
            filter();
        } catch (SQLException failure) {
            reportFailure(feedback, "No se pudieron cargar los productos.", failure);
        }
        applyCss();
        search.requestFocus();
    }

    private void filter() {
        matches.getSelectionModel().clearSelection();
        List<Product> results = controller.searchProductsByNameOrCode(catalog, search.getText());
        matches.getItems().setAll(results);
        matches.setPrefHeight(results.size() <= 1 ? 68 : 154);
        select(null);
    }

    private void select(Product product) {
        selected = product;
        quantity.clear();
        feedback.setText("");
        showAvailable();
    }

    private void showAvailable() {
        available.setText(selected == null ? "Elegí un producto para ver su stock."
            : selected.getName() + "\nCódigo " + selected.getId() + " · Stock actual: " + selected.getStockQuantity());
    }

    private void record(boolean entry) {
        int units;
        try {
            units = Integer.parseInt(quantity.getText().strip());
        } catch (NumberFormatException failure) {
            units = 0;
        }
        if (units <= 0) {
            feedback.setText("Ingresá un número entero de unidades mayor que cero.");
            return;
        }

        Movement movement = new Movement();
        movement.setProduct(selected);
        movement.setQuantity(units);
        movement.setType(entry ? Movement.MovementType.STOCK_ENTRY : Movement.MovementType.STOCK_EXIT);
        String action = entry ? "Entrada de stock" : "Salida de stock";
        movement.setDescription(action + " desde interfaz");
        try {
            controller.executeCommand(entry ? CommandType.ADD_STOCK : CommandType.REMOVE_STOCK, movement);
        } catch (SQLException failure) {
            if (String.valueOf(failure.getMessage()).startsWith("Insufficient stock")) {
                feedback.setText("La salida supera el stock disponible.");
            } else {
                reportFailure(feedback, "No se pudo guardar el movimiento.", failure);
            }
            return;
        }

        String result = action + " guardada para «" + selected.getName() + "».";
        quantity.clear();
        activity.accept(result);
        try {
            Product updated = controller.findProductById(selected.getId()).orElseThrow(
                () -> new SQLException("El producto ya no está en el catálogo."));
            selected.setStockQuantity(updated.getStockQuantity());
            showAvailable();
            feedback.setText(result);
        } catch (SQLException failure) {
            available.setText("No se pudo consultar el stock actualizado.");
            reportFailure(feedback, result + " Volvé a abrir Movimientos de stock para actualizar la cantidad.", failure);
        }
    }
}
