package view.desktop;

import controller.CommandType;
import controller.Controller;
import javafx.application.Platform;
import javafx.animation.FadeTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.InvalidationListener;
import javafx.util.Duration;
import javafx.css.PseudoClass;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.geometry.VPos;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ListView;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import model.Category;
import model.Product;
import view.input.PriceInput;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.List;
import java.util.function.Consumer;

final class AddProductView extends BorderPane {
    private final Controller controller;
    private final Consumer<Product> onSaved;
    private final TextField code = field("add-product-code", "Escaneá o escribí el código");
    private final TextField name = field("add-product-name", "Nombre del producto");
    private final ListView<Category> category = new ListView<>();
    private final TextField sale = field("add-product-sale", "Ej. 1250,50");
    private final CheckBox includeCost = new CheckBox("Cargar precio de compra");
    private final TextField cost = field("add-product-cost", "Ej. 850,00");
    private final Label feedback = label("");

    AddProductView(Controller controller, Runnable cancel, Consumer<Product> onSaved) {
        this.controller = controller;
        this.onSaved = onSaved;

        category.setId("add-product-category");
        category.setAccessibleText("Seleccioná una categoría");
        category.setPrefHeight(112);
        category.setMaxWidth(Double.MAX_VALUE);
        code.setOnAction(event -> name.requestFocus());
        includeCost.setId("add-product-include-cost");

        Label heading = label("Agregar producto");
        heading.getStyleClass().add("products-heading");
        Label hint = label("Podés dejar el precio de venta vacío y asignarlo más adelante.");
        hint.getStyleClass().add("products-detail");
        VBox costField = titled("Importe de compra", cost);
        costField.visibleProperty().bind(includeCost.selectedProperty());
        costField.managedProperty().bind(includeCost.selectedProperty());
        Label saleError = priceHint(sale);
        Label costError = priceHint(cost);
        costField.getChildren().add(costError);
        Label purchaseHint = ProductsView.label("Es opcional y queda en la ficha de Administración.", "products-detail");
        VBox purchase = new VBox(8, includeCost, purchaseHint, costField);
        purchase.getStyleClass().add("purchase-section");
        Label basics = section("1. Identificación");
        var identified = Bindings.createBooleanBinding(
            () -> !code.getText().isBlank() && !name.getText().isBlank() && category.getSelectionModel().getSelectedItem() != null,
            code.textProperty(), name.textProperty(), category.getSelectionModel().selectedItemProperty());
        basics.textProperty().bind(Bindings.when(identified)
            .then("1. Identificación completa").otherwise("1. Identificación"));
        Label prices = section("2. Precios");
        VBox form = new VBox(8, heading, basics, titled("Código de barras", code), titled("Nombre", name),
            titled("Categoría", category), prices, titled("Precio de venta", sale), saleError, hint, purchase);
        form.getStyleClass().add("products-editor");
        form.setMinWidth(0);
        VBox preview = preview();
        GridPane columns = new GridPane();
        columns.setHgap(14);
        columns.setVgap(12);
        columns.setMaxWidth(860);
        columns.add(form, 0, 0);
        columns.add(preview, 0, 1);
        GridPane.setHgrow(form, Priority.ALWAYS);
        GridPane.setValignment(preview, VPos.TOP);
        GridPane.setFillHeight(preview, false);
        columns.widthProperty().addListener((observable, previous, width) -> {
            boolean sideBySide = width.doubleValue() >= 660;
            GridPane.setColumnIndex(preview, sideBySide ? 1 : 0);
            GridPane.setRowIndex(preview, sideBySide ? 0 : 1);
        });
        StackPane content = new StackPane(columns);
        content.setAlignment(Pos.TOP_CENTER);
        content.getStyleClass().add("products-editor-body");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        setCenter(scroll);
        for (var control : List.of(code, name, category, sale, includeCost, cost)) {
            control.focusedProperty().addListener((observable, previous, focused) -> {
                if (focused) {
                    Platform.runLater(() -> {
                        if (control.isFocused() && control.getScene() != null) {
                            keepFieldVisible(scroll, content, control);
                        }
                    });
                }
            });
        }

        Button save = button("Guardar producto");
        save.setId("add-product-save");
        save.setOnAction(event -> save());
        save.disableProperty().bind(identified.not());
        Button cancelButton = button("Cancelar");
        cancelButton.setId("add-product-cancel");
        cancelButton.getStyleClass().add("products-secondary");
        cancelButton.setOnAction(event -> cancel.run());
        feedback.setId("add-product-feedback");
        feedback.getStyleClass().add("products-error");
        feedback.visibleProperty().bind(feedback.textProperty().isNotEmpty());
        feedback.managedProperty().bind(feedback.visibleProperty());
        for (TextField field : List.of(code, name, sale, cost)) {
            field.textProperty().addListener((observable, previous, current) -> feedback.setText(""));
        }
        category.getSelectionModel().selectedItemProperty().addListener((observable, previous, current) -> feedback.setText(""));
        VBox footer = new VBox(6, feedback, new FlowPane(8, 8, save, cancelButton));
        footer.setMaxWidth(860);
        StackPane actionBar = new StackPane(footer);
        actionBar.getStyleClass().add("products-editor-footer");
        setBottom(actionBar);
        FadeTransition reveal = new FadeTransition(Duration.millis(140), preview);
        reveal.setFromValue(0.75);
        reveal.setToValue(1);
        reveal.play();

        try {
            category.getItems().setAll(controller.getAllCategories());
            if (category.getItems().isEmpty()) {
                feedback.setText("Creá una categoría desde Administración antes de agregar el producto.");
            }
        } catch (SQLException failure) {
            feedback.setText("No se pudieron cargar las categorías. Volvé a abrir el alta.");
            System.err.println(failure.getMessage());
        }
    }

    private VBox preview() {
        Label title = label("Vista previa del mostrador");
        title.getStyleClass().add("products-detail");
        Label productName = label("");
        productName.getStyleClass().add("products-selection-name");
        Label price = label("");
        price.getStyleClass().add("preview-price");
        Label barcode = label("");
        barcode.getStyleClass().add("catalog-item-code");
        NumberFormat pesos = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
        Runnable refresh = () -> {
            productName.setText(name.getText().isBlank() ? "Nombre del producto" : name.getText().strip());
            barcode.setText(code.getText().isBlank() ? "" : "Código " + code.getText().strip());
            try {
                double value = readPrice(sale);
                price.setText(value == 0 ? "Precio sin asignar" : pesos.format(value));
            } catch (NumberFormatException invalid) {
                price.setText("Revisá el importe");
            }
        };
        for (TextField input : List.of(code, name, sale)) {
            input.textProperty().addListener(observable -> refresh.run());
        }
        refresh.run();
        VBox preview = new VBox(8, title, productName, price, barcode);
        preview.getStyleClass().add("products-selection");
        preview.setPrefWidth(270);
        preview.setMinWidth(0);
        return preview;
    }

    private static Label section(String text) {
        Label heading = label(text);
        heading.getStyleClass().add("add-section");
        return heading;
    }

    private static Label priceHint(TextField field) {
        Label error = label("");
        error.getStyleClass().add("products-error");
        error.visibleProperty().bind(error.textProperty().isNotEmpty());
        error.managedProperty().bind(error.visibleProperty());
        InvalidationListener validate = observable -> {
            try {
                readPrice(field);
                error.setText("");
            } catch (NumberFormatException invalid) {
                // Una coma o un punto final puede ser un decimal que todavía está escribiendo.
                boolean typingDecimals = field.isFocused() && field.getText().matches("[0-9]+[.,]");
                error.setText(typingDecimals ? "" : PriceInput.HINT);
            }
            field.pseudoClassStateChanged(PseudoClass.getPseudoClass("invalid"), !error.getText().isEmpty());
        };
        field.textProperty().addListener(validate);
        field.focusedProperty().addListener(validate);
        return error;
    }

    void focusCode() {
        code.requestFocus();
    }

    private void save() {
        String barcode = code.getText().strip();
        String productName = name.getText().strip();
        if (barcode.isEmpty() || productName.isEmpty()) {
            feedback.setText("Completá el código y el nombre del producto.");
            (barcode.isEmpty() ? code : name).requestFocus();
            return;
        }
        double salePrice;
        double costPrice;
        try {
            salePrice = readPrice(sale);
        } catch (NumberFormatException failure) {
            feedback.setText("Precio de venta. " + PriceInput.HINT);
            sale.requestFocus();
            return;
        }
        try {
            costPrice = includeCost.isSelected() ? readPrice(cost) : 0;
        } catch (NumberFormatException failure) {
            feedback.setText("Precio de compra. " + PriceInput.HINT);
            cost.requestFocus();
            return;
        }
        Product product = new Product(barcode, productName, costPrice, salePrice, 0, category.getSelectionModel().getSelectedItem());
        try {
            controller.executeCommand(CommandType.ADD_PRODUCT, product);
        } catch (SQLException failure) {
            String detail = String.valueOf(failure.getMessage());
            if (detail.startsWith("Product ID") && detail.endsWith("already exists")) {
                feedback.setText("Ya existe un producto con ese código de barras.");
                code.requestFocus();
            } else if (detail.startsWith("Product name") && detail.endsWith("already exists")) {
                feedback.setText("Ya existe un producto con ese nombre.");
                name.requestFocus();
            } else {
                feedback.setText("No se pudo guardar el producto. El alta no se aplicó.");
                System.err.println(detail);
            }
            return;
        }
        onSaved.accept(product);
    }

    private static double readPrice(TextField field) {
        return field.getText().isBlank() ? 0 : PriceInput.parse(field.getText());
    }

    private static void keepFieldVisible(ScrollPane scroll, StackPane content, javafx.scene.Node field) {
        double viewport = scroll.getViewportBounds().getHeight();
        double travel = content.getHeight() - viewport;
        if (travel <= 0) {
            return;
        }
        var bounds = content.sceneToLocal(field.localToScene(field.getBoundsInLocal()));
        double offset = scroll.getVvalue() * travel;
        double target = Math.max(bounds.getMaxY() + 8 - viewport, Math.min(offset, bounds.getMinY() - 8));
        scroll.setVvalue(Math.clamp(target / travel, 0.0, 1.0));
    }

    private static VBox titled(String title, javafx.scene.control.Control control) {
        Label label = label(title);
        label.setLabelFor(control);
        label.getStyleClass().add("product-field-label");
        return new VBox(4, label, control);
    }

    private static Label label(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        return label;
    }

    private static TextField field(String id, String prompt) {
        TextField field = new TextField();
        field.setId(id);
        field.setPromptText(prompt);
        return field;
    }

    private static Button button(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("products-action");
        return button;
    }
}
