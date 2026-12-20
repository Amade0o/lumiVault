package view.desktop;

import controller.Controller;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import model.Product;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

final class CounterView extends VBox {
    private final Controller controller;
    private final NumberFormat currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private final TextField input = new TextField();
    private final Label inputLabel = label("Código de barras", "counter-field-label");
    private final ToggleButton codeMode = new ToggleButton("Por código");
    private final ToggleButton nameMode = new ToggleButton("Por nombre");
    private final ToggleGroup modes = new ToggleGroup();
    private final Label productName = label("", "counter-product");
    private final Label price = label("", "counter-price");
    private final Label status = label("", "counter-status");
    private final Button viewPrice = new Button("Ver precio");
    private final Label matchCount = label("", "catalog-item-code");
    private final ListView<Product> matches = new ListView<>();
    private final Label productCode = label("", "counter-status");
    private final BorderPane productCard = new BorderPane();
    private final VBox result = new VBox(productCard, status);
    private List<Product> catalog = List.of();
    private boolean byName;

    CounterView(Controller controller) {
        this.controller = controller;
        getStyleClass().add("counter");
        setMinWidth(0);
        setMaxWidth(700);

        input.setId("counter-input");
        input.setMinWidth(0);
        inputLabel.setLabelFor(input);
        Button search = new Button("Buscar");
        search.setId("counter-submit");
        search.getStyleClass().add("counter-action");
        search.setMinWidth(Region.USE_PREF_SIZE);
        search.setOnAction(event -> submit());
        input.setOnAction(event -> submit());

        HBox controls = new HBox(10, input, search);
        controls.setMaxWidth(Region.USE_PREF_SIZE);
        input.setPrefColumnCount(22);
        HBox.setHgrow(input, Priority.ALWAYS);
        codeMode.setId("counter-mode-code");
        nameMode.setId("counter-mode-name");
        for (ToggleButton button : List.of(codeMode, nameMode)) {
            button.setToggleGroup(modes);
            button.getStyleClass().add("counter-mode");
        }
        codeMode.setOnAction(event -> {
            if (byName) {
                activate();
            } else {
                modes.selectToggle(codeMode);
                input.requestFocus();
            }
        });
        nameMode.setOnAction(event -> {
            if (byName) {
                modes.selectToggle(nameMode);
                input.requestFocus();
            } else {
                startNameSearch();
            }
        });
        Region thumb = new Region();
        thumb.setId("counter-mode-thumb");
        thumb.getStyleClass().add("counter-mode-thumb");
        thumb.setMouseTransparent(true);
        thumb.setMaxWidth(Region.USE_PREF_SIZE);
        thumb.prefWidthProperty().bind(codeMode.widthProperty());
        thumb.translateXProperty().bind(Bindings.when(nameMode.selectedProperty())
            .then(codeMode.widthProperty()).otherwise(0.0));
        StackPane.setAlignment(thumb, Pos.CENTER_LEFT);
        StackPane modeSelector = new StackPane(thumb, new HBox(codeMode, nameMode));
        modeSelector.getStyleClass().add("counter-mode-selector");
        modeSelector.setMaxWidth(Region.USE_PREF_SIZE);

        result.getStyleClass().add("counter-result");
        productName.setId("counter-product");
        price.setId("counter-price");
        status.setId("counter-status");
        configureMatches();
        VBox identity = new VBox(6, productName, productCode);
        identity.setMinWidth(0);
        identity.setAlignment(Pos.CENTER_LEFT);
        productCard.setCenter(identity);
        price.setMaxWidth(300);
        BorderPane.setAlignment(price, Pos.CENTER_LEFT);
        productCard.widthProperty().addListener((observable, previous, width) ->
            placePrice(width.doubleValue()));
        placePrice(0);

        VBox field = new VBox(8, inputLabel, controls);
        VBox form = new VBox(22, modeSelector, field);
        form.getStyleClass().add("counter-form");
        getChildren().addAll(label("Consultar precio", "counter-heading"), form, matchCount, matches, viewPrice, result);
        input.textProperty().addListener((observable, previous, current) -> {
            if (byName) {
                filterNames();
            }
        });
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (byName && event.getCode() == KeyCode.ESCAPE) {
                activate();
                event.consume();
            }
        });
        setByName(false);
        showMessage("Listo para escanear. Si escribís el código, presioná Enter.");
    }

    private void placePrice(double width) {
        if (width < 520) {
            productCard.setRight(null);
            productCard.setBottom(price);
            BorderPane.setMargin(price, new Insets(12, 0, 0, 0));
        } else {
            productCard.setBottom(null);
            productCard.setRight(price);
            BorderPane.setMargin(price, new Insets(0, 0, 0, 18));
        }
    }

    void activate() {
        setByName(false);
        showMessage("Listo para escanear. Si escribís el código, presioná Enter.");
        input.requestFocus();
    }

    private void setByName(boolean searchByName) {
        byName = searchByName;
        input.clear();
        inputLabel.setText(byName ? "Nombre del producto" : "Código de barras");
        input.setPromptText(byName ? "Escribí parte del nombre" : "Escaneá o escribí");
        modes.selectToggle(byName ? nameMode : codeMode);
        matches.getItems().clear();
        showMatches(false);
    }

    private void startNameSearch() {
        try {
            catalog = controller.getAllProducts();
            setByName(true);
            filterNames();
        } catch (SQLException failure) {
            modes.selectToggle(codeMode);
            showError(failure);
        }
        input.requestFocus();
    }

    private void filterNames() {
        String query = input.getText().strip();
        matches.getItems().setAll(query.isEmpty() ? List.of() : controller.searchProducts(catalog, query));
        matches.getSelectionModel().clearSelection();
        int count = matches.getItems().size();
        matchCount.setText(count == 1 ? "1 producto encontrado" : count + " productos encontrados");
        showMatches(count > 0);
        showMessage(query.isEmpty() ? "Escribí parte del nombre del producto." : "No se encontraron productos con ese nombre.");
    }

    private void submit() {
        if (byName) {
            if (matches.getItems().size() == 1) {
                lookUp(matches.getItems().getFirst().getId());
            } else if (!matches.getItems().isEmpty()) {
                matches.getSelectionModel().selectFirst();
                matches.requestFocus();
            } else {
                input.requestFocus();
            }
            return;
        }
        String code = input.getText().strip();
        if (!code.isEmpty()) {
            lookUp(code);
        }
        input.requestFocus();
    }

    private void lookUp(String code) {
        setByName(false);
        try {
            Product product = controller.findProductById(code).orElse(null);
            if (product == null) {
                showMessage("No se encontró un producto con el código " + code + ".");
            } else {
                productName.setText(product.getName());
                price.setText(formatPrice(product));
                price.setAccessibleText(product.getSalePrice() > 0 ? "Precio de venta " + price.getText() : price.getText());
                productCode.setText("Código " + product.getId());
                setVisible(status, false);
                setVisible(productCard, true);
            }
        } catch (SQLException failure) {
            showError(failure);
        }
        input.requestFocus();
    }

    private void showError(SQLException failure) {
        System.err.println("Error al consultar el catálogo: " + failure.getMessage());
        showMessage("No se pudo consultar el catálogo. Volvé a intentar.");
    }

    private void configureMatches() {
        matches.setId("counter-matches");
        matches.setAccessibleText("Productos encontrados");
        matches.setPrefHeight(220);
        matches.setCellFactory(view -> new ListCell<>() {
            private final Label name = label("", "catalog-item-name");
            private final Label code = label("", "catalog-item-code");
            private final Label sale = label("", "catalog-item-price");
            private final VBox identity = new VBox(2, name, code);
            private final HBox row = new HBox(12, identity, sale);

            {
                identity.setMinWidth(0);
                HBox.setHgrow(identity, Priority.ALWAYS);
                sale.setMinWidth(Region.USE_PREF_SIZE);
                sale.setMaxWidth(120);
                row.setAlignment(Pos.CENTER_LEFT);
                row.maxWidthProperty().bind(widthProperty().subtract(26));
                setOnMouseClicked(event -> {
                    if (event.getButton() == javafx.scene.input.MouseButton.PRIMARY
                            && event.getClickCount() == 2 && !isEmpty()) {
                        lookUp(getItem().getId());
                    }
                });
            }

            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : row);
                if (!empty) {
                    name.setText(item.getName());
                    code.setText(item.getId());
                    sale.setText(formatPrice(item));
                }
            }
        });
        matches.setOnKeyPressed(event -> {
            Product product = matches.getSelectionModel().getSelectedItem();
            if (event.getCode() == KeyCode.ENTER && product != null) {
                lookUp(product.getId());
                event.consume();
            }
        });
        viewPrice.getStyleClass().add("counter-action");
        viewPrice.disableProperty().bind(matches.getSelectionModel().selectedItemProperty().isNull());
        viewPrice.setOnAction(event -> lookUp(matches.getSelectionModel().getSelectedItem().getId()));
    }

    private void showMatches(boolean visible) {
        setVisible(matchCount, visible);
        setVisible(matches, visible);
        setVisible(viewPrice, visible);
        setVisible(result, !visible);
    }

    private void showMessage(String message) {
        productName.setText("");
        price.setText("");
        setVisible(productCard, false);
        setVisible(status, true);
        status.setText(message);
    }

    private String formatPrice(Product product) {
        return product.getSalePrice() > 0 ? currency.format(product.getSalePrice()) : "Precio sin asignar";
    }

    private static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    private static void setVisible(Region region, boolean visible) {
        region.setVisible(visible);
        region.setManaged(visible);
    }
}
