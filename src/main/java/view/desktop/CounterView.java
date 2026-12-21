package view.desktop;

import controller.Controller;
import javafx.scene.shape.SVGPath;
import javafx.scene.layout.FlowPane;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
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
    private enum Mode { SCAN, CODE, NAME }

    private Mode mode = Mode.SCAN;
    private final HBox reader = new HBox(18);
    private final StringBuilder scanBuffer = new StringBuilder();
    private final VBox field = new VBox(10);
    private final FlowPane alternatives = new FlowPane(10, 8);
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
    private final VBox pricePanel = new VBox(3, label("Precio de venta", "counter-field-label"), price);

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
        SVGPath barcode = new SVGPath();
        barcode.setContent("M1 1h3v30H1z M7 1h2v30H7z M12 1h5v30h-5z M20 1h2v30h-2z "
            + "M25 1h3v30h-3z M31 1h2v30h-2z M36 1h4v30h-4z");
        barcode.getStyleClass().add("counter-barcode");
        reader.getChildren().addAll(barcode, label("Escaneá el producto", "counter-reader-title"));
        reader.setId("counter-reader");
        reader.getStyleClass().add("counter-reader");
        reader.setAlignment(Pos.CENTER_LEFT);
        reader.setFocusTraversable(true);
        reader.setAccessibleText("Escaneá el producto con el lector de código de barras");
        reader.setOnMousePressed(event -> reader.requestFocus());
        reader.focusedProperty().addListener((obs, previous, focused) -> scanBuffer.setLength(0));
        reader.setOnKeyTyped(event -> {
            if (!event.isShortcutDown() && !event.isAltDown()) {
                event.getCharacter().codePoints().filter(c -> !Character.isISOControl(c))
                    .forEach(scanBuffer::appendCodePoint);
                event.consume();
            }
        });
        reader.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                String code = scanBuffer.toString().strip();
                scanBuffer.setLength(0);
                if (!code.isEmpty()) {
                    lookUp(code);
                }
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                scanBuffer.setLength(0);
            }
        });

        Button manual = secondaryButton("Escribir código", "counter-mode-code");
        manual.setGraphic(actionIcon("M2 4h16v12H2z M5 8h1 M9 8h1 M13 8h1 M6 12h8"));
        manual.setOnAction(event -> openMode(Mode.CODE));
        Button name = secondaryButton("Buscar por nombre", "counter-mode-name");
        name.setGraphic(actionIcon("M14 8a6 6 0 1 1 -12 0a6 6 0 1 1 12 0 M12.5 12.5l5 5"));
        name.setOnAction(event -> startNameSearch());
        alternatives.setAlignment(Pos.CENTER);
        alternatives.getChildren().addAll(manual, name);
        alternatives.getStyleClass().add("counter-alternatives");
        Button back = secondaryButton("Volver al lector", "counter-back");
        back.setOnAction(event -> activate());
        field.getChildren().addAll(inputLabel, controls, back);
        field.getStyleClass().add("counter-entry");

        result.getStyleClass().add("counter-result");
        productName.setId("counter-product");
        price.setId("counter-price");
        status.setId("counter-status");
        configureMatches();
        VBox identity = new VBox(6, productName, productCode);
        identity.setMinWidth(0);
        identity.setAlignment(Pos.CENTER_LEFT);
        identity.getStyleClass().add("counter-identity");
        productCard.getStyleClass().add("counter-ticket");
        pricePanel.getStyleClass().add("counter-price-panel");
        pricePanel.setAlignment(Pos.CENTER_LEFT);
        pricePanel.setPrefWidth(275);
        productCard.setCenter(identity);
        price.setMaxWidth(300);
        productCard.widthProperty().addListener((observable, previous, width) ->
            placePrice(width.doubleValue()));
        placePrice(0);

        VBox form = new VBox(reader, field);
        form.getStyleClass().add("counter-form");
        getChildren().addAll(label("Consultar precio", "counter-heading"), form, matchCount, matches, viewPrice, result, alternatives);
        input.textProperty().addListener((observable, previous, current) -> {
            if (mode == Mode.NAME) {
                filterNames();
            }
        });
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (mode != Mode.SCAN && event.getCode() == KeyCode.ESCAPE) {
                activate();
                event.consume();
            }
        });
        activate();
    }

    private static SVGPath actionIcon(String path) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add("counter-action-icon");
        return icon;
    }

    private static Button secondaryButton(String text, String id) {
        Button button = new Button(text);
        button.getStyleClass().add("counter-secondary");
        button.setId(id);
        return button;
    }

    private void placePrice(double width) {
        pricePanel.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("stacked"), width < 520);
        if (width < 520) {
            productCard.setRight(null);
            productCard.setBottom(pricePanel);
        } else {
            productCard.setBottom(null);
            productCard.setRight(pricePanel);
        }
    }

    void activate() {
        openMode(Mode.SCAN);
    }

    private void openMode(Mode next) {
        mode = next;
        scanBuffer.setLength(0);
        input.clear();
        boolean scanning = mode == Mode.SCAN;
        setVisible(reader, scanning);
        setVisible(alternatives, scanning);
        setVisible(field, !scanning);
        matches.getItems().clear();
        showMatches(false);
        setVisible(result, false);
        if (scanning) {
            reader.requestFocus();
        } else {
            inputLabel.setText(mode == Mode.NAME ? "Nombre del producto" : "Código de barras");
            input.setPromptText(mode == Mode.NAME ? "Escribí parte del nombre" : "Escribí el código completo");
            input.requestFocus();
        }
    }

    private void startNameSearch() {
        try {
            catalog = controller.getAllProducts();
            openMode(Mode.NAME);
        } catch (SQLException failure) {
            showError(failure);
        }
    }

    private void filterNames() {
        String query = input.getText().strip();
        matches.getItems().setAll(query.isEmpty() ? List.of() : controller.searchProducts(catalog, query));
        matches.getSelectionModel().clearSelection();
        int count = matches.getItems().size();
        matchCount.setText(count == 1 ? "1 producto encontrado" : count + " productos encontrados");
        showMatches(count > 0);
        if (count == 0 && !query.isEmpty()) {
            showMessage("No se encontraron productos con ese nombre.");
        } else {
            setVisible(result, false);
        }
    }

    private void submit() {
        if (mode == Mode.NAME) {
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
    }

    private void lookUp(String code) {
        if (mode != Mode.SCAN) {
            activate();
        }
        setVisible(result, true);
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
        setVisible(result, true);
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
