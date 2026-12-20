package view.desktop;

import controller.Controller;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import model.Category;
import model.Product;
import model.SalePriceAdjustment;
import model.SalePriceAdjustment.Preview;

import view.input.PriceInput;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntConsumer;

import static view.desktop.ProductsView.button;
import static view.desktop.ProductsView.label;
import static view.desktop.ProductsView.reportFailure;

final class SalePriceAdjustmentView extends VBox {
    private enum Scope {
        CATALOG("Todo el catálogo"), CATEGORY("Una categoría"), SELECTION("Productos elegidos");

        private final String title;

        Scope(String title) {
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    private final Controller controller;
    private final List<Product> catalog;
    private final Runnable cancel;
    private final IntConsumer saved;
    private final Set<String> selectedCodes = new HashSet<>();
    private final NumberFormat currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
    private final ListView<Scope> scope = new ListView<>(FXCollections.observableArrayList(Scope.values()));
    private final ListView<Category> category = new ListView<>();
    private final TextField percent = new TextField();
    private final TextField amount = new TextField();
    private final ToggleButton fixedIncrease = new ToggleButton("Monto fijo");
    private final BooleanBinding useFixedIncrease = scope.getSelectionModel().selectedItemProperty().isEqualTo(Scope.SELECTION)
        .and(fixedIncrease.selectedProperty());
    private final Label feedback = errorLabel();
    private final BorderPane page = new BorderPane();
    private final VBox setup = new VBox(10);

    SalePriceAdjustmentView(Controller controller, List<Product> catalog, List<Category> categories,
                            Category initialCategory, Runnable cancel, IntConsumer saved) {
        this.controller = controller;
        this.catalog = catalog;
        this.cancel = cancel;
        this.saved = saved;
        setSpacing(12);

        scope.setId("batch-scope");
        scope.setMaxWidth(Double.MAX_VALUE);
        scope.setAccessibleText("Elegí el alcance");
        scope.setPrefHeight(88);
        category.setId("batch-category");
        category.setMaxWidth(Double.MAX_VALUE);
        category.setAccessibleText("Elegí una categoría");
        category.setPrefHeight(112);
        category.getItems().setAll(categories);
        VBox categoryField = new VBox(4, fieldLabel("Categoría", category), category);
        showForScope(categoryField, Scope.CATEGORY);
        VBox picker = productPicker();
        showForScope(picker, Scope.SELECTION);

        percent.setId("batch-percent");
        percent.setPromptText("Ej. 10 o -5");
        amount.setId("batch-amount");
        amount.setPromptText("Ej. 500 o 125,50");
        VBox adjustmentOptions = new VBox(adjustmentModeSelector());
        showForScope(adjustmentOptions, Scope.SELECTION);

        VBox percentageField = new VBox(4, fieldLabel("Porcentaje", percent), percent,
            label("Usá 10 para aumentar un 10 % o -5 para bajar un 5 %.", "products-detail"));
        percentageField.visibleProperty().bind(useFixedIncrease.not());
        percentageField.managedProperty().bind(percentageField.visibleProperty());
        VBox amountField = new VBox(4, fieldLabel("Monto a sumar por producto", amount), amount);
        amountField.visibleProperty().bind(useFixedIncrease);
        amountField.managedProperty().bind(amountField.visibleProperty());

        Button review = button("Ver vista previa");
        review.setId("batch-review");
        review.disableProperty().bind(scope.getSelectionModel().selectedItemProperty().isNull());
        review.setOnAction(event -> showPreview());
        scope.getSelectionModel().selectedItemProperty().addListener(observable -> feedback.setText(""));
        category.getSelectionModel().selectedItemProperty().addListener(observable -> feedback.setText(""));
        percent.textProperty().addListener(observable -> feedback.setText(""));

        amount.textProperty().addListener(observable -> feedback.setText(""));
        useFixedIncrease.addListener(observable -> feedback.setText(""));
        setup.getChildren().addAll(fieldLabel("¿Qué productos querés actualizar?", scope), scope, categoryField, picker,
            adjustmentOptions, percentageField, amountField,
            feedback, new FlowPane(8, 8, review, secondary("Cancelar", cancel)));
        getChildren().addAll(label("Actualizar precios", "products-heading"),
            label("Se actualizan los precios de venta.", "products-detail"), page);
        page.setCenter(setup);
        if (initialCategory != null) {
            scope.getSelectionModel().select(Scope.CATEGORY);
            categories.stream().filter(item -> item.getId() == initialCategory.getId())
                .findFirst().ifPresent(category.getSelectionModel()::select);
        }
    }

    private StackPane adjustmentModeSelector() {
        ToggleButton percentage = new ToggleButton("Porcentaje");
        percentage.setId("batch-percentage-mode");
        fixedIncrease.setId("batch-fixed-increase");

        ToggleGroup modes = new ToggleGroup();
        for (ToggleButton button : List.of(percentage, fixedIncrease)) {
            button.setToggleGroup(modes);
            button.getStyleClass().add("counter-mode");
            button.setOnAction(event -> modes.selectToggle(button));
        }
        modes.selectToggle(percentage);

        Region thumb = new Region();
        thumb.getStyleClass().add("counter-mode-thumb");
        thumb.setMouseTransparent(true);
        thumb.setMaxWidth(Region.USE_PREF_SIZE);
        thumb.prefWidthProperty().bind(percentage.widthProperty());
        thumb.translateXProperty().bind(Bindings.when(fixedIncrease.selectedProperty())
            .then(percentage.widthProperty()).otherwise(0.0));
        StackPane.setAlignment(thumb, Pos.CENTER_LEFT);

        StackPane selector = new StackPane(thumb, new HBox(percentage, fixedIncrease));
        selector.getStyleClass().add("counter-mode-selector");
        selector.setMaxWidth(Region.USE_PREF_SIZE);
        return selector;
    }

    private void showForScope(VBox section, Scope target) {
        section.visibleProperty().bind(scope.getSelectionModel().selectedItemProperty().isEqualTo(target));
        section.managedProperty().bind(section.visibleProperty());
    }

    void focusScope() {
        scope.requestFocus();
    }

    private VBox productPicker() {
        TextField search = new TextField();
        search.setId("batch-search");
        search.setPromptText("Buscá por nombre o código");
        search.setAccessibleText("Buscar productos para actualizar");
        Label count = label("0 productos elegidos", "products-detail");
        ListView<Product> products = new ListView<>(FXCollections.observableArrayList(catalog));
        products.setId("batch-products");
        products.setPrefHeight(190);
        products.setPlaceholder(new Label("No se encontraron productos."));
        products.setCellFactory(list -> productChoice(count));
        search.textProperty().addListener((observable, previous, query) ->
            products.getItems().setAll(controller.searchProductsByNameOrCode(catalog, query)));
        return new VBox(5, search, count, products);
    }

    private ListCell<Product> productChoice(Label count) {
        return new ListCell<>() {
            private final CheckBox check = new CheckBox();

            {
                check.setWrapText(true);
                check.maxWidthProperty().bind(widthProperty().subtract(20));
                check.setOnAction(event -> {
                    String code = getItem().getId();
                    if (check.isSelected()) {
                        selectedCodes.add(code);
                    } else {
                        selectedCodes.remove(code);
                    }
                    count.setText(selectedCodes.size() + " productos elegidos");
                    feedback.setText("");
                });
            }

            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                if (empty || product == null) {
                    setGraphic(null);
                } else {
                    check.setText(product.getName() + " · " + product.getId());
                    check.setSelected(selectedCodes.contains(product.getId()));
                    setGraphic(check);
                }
            }
        };
    }

    private void showPreview() {
        Scope target = scope.getSelectionModel().getSelectedItem();
        if (!hasValidSelection(target)) {
            return;
        }

        List<Product> products = productsForScope(target);
        boolean fixed = useFixedIncrease.get();
        Preview preview;
        String adjustment;
        try {
            if (fixed) {
                double increase = PriceInput.parse(amount.getText());
                preview = SalePriceAdjustment.previewIncrease(products, BigDecimal.valueOf(increase));
                adjustment = "+" + currency.format(increase) + " por producto";
            } else {
                preview = SalePriceAdjustment.preview(products, percent.getText());
                adjustment = percent.getText().strip() + " %";
            }
        } catch (IllegalArgumentException failure) {
            feedback.setText(failure.getMessage());
            (fixed ? amount : percent).requestFocus();
            return;
        }
        String description = target == Scope.CATEGORY ? "Categoría " + category.getSelectionModel().getSelectedItem().getName() : target.toString();
        showReview(preview, description + " · " + adjustment);
    }

    private boolean hasValidSelection(Scope target) {
        if (target == Scope.CATEGORY && category.getSelectionModel().getSelectedItem() == null) {
            feedback.setText("Elegí una categoría.");
            category.requestFocus();
            return false;
        }
        if (target == Scope.SELECTION && selectedCodes.isEmpty()) {
            feedback.setText("Elegí al menos un producto de la lista.");
            return false;
        }
        return true;
    }

    private List<Product> productsForScope(Scope target) {
        return switch (target) {
            case CATALOG -> catalog;
            case CATEGORY -> catalog.stream()
                .filter(product -> product.getCategory() != null
                    && product.getCategory().getId() == category.getSelectionModel().getSelectedItem().getId())
                .toList();
            case SELECTION -> catalog.stream()
                .filter(product -> selectedCodes.contains(product.getId()))
                .toList();
        };
    }

    private void showReview(Preview preview, String scopeDescription) {
        int count = preview.changes().size();
        Label saveError = errorLabel();
        Button confirm = button("Confirmar actualización");
        confirm.setId("batch-confirm");
        confirm.setDisable(count == 0);
        confirm.setOnAction(event -> {
            confirm.setDisable(true);
            try {
                controller.updateSalePrices(preview);
            } catch (SQLException failure) {
                reportFailure(saveError, "No se aplicó el ajuste. Volvé a Productos y abrí el ajuste para revisar el catálogo.", failure);
                return;
            }
            saved.accept(count);
        });
        Button back = secondary("Volver al ajuste", () -> {
            page.setCenter(setup);
            focusScope();
        });
        back.setId("batch-back");
        String summary = count + " con cambio · " + preview.unpriced().size() + " sin precio · "
            + preview.unchanged() + " sin cambio";
        VBox review = new VBox(8, label("Vista previa", "products-selection-name"),
            label(scopeDescription, "products-detail"),
            label(summary, "product-field-label"), previewRows(preview), saveError,
            new FlowPane(8, 8, back, secondary("Cancelar", cancel), confirm));
        page.setCenter(review);
        back.requestFocus();
    }

    private ListView<String> previewRows(Preview preview) {
        ListView<String> rows = new ListView<>();
        rows.setId("batch-preview");
        rows.setAccessibleText("Precios anteriores y nuevos");
        rows.setPrefHeight(245);
        rows.setPlaceholder(new Label("No hay productos que mostrar."));
        rows.setCellFactory(list -> {
            ListCell<String> row = new ListCell<>();
            row.textProperty().bind(row.itemProperty());
            row.setWrapText(true);
            row.maxWidthProperty().bind(list.widthProperty().subtract(22));
            return row;
        });
        for (var change : preview.changes()) {
            rows.getItems().add(change.name() + " · " + change.code() + "\n"
                + currency.format(change.previousPrice()) + " → " + currency.format(change.newPrice()));
        }
        for (var product : preview.unpriced()) {
            rows.getItems().add(product.name() + " · " + product.code() + "\nSin precio de venta · Se omite");
        }
        return rows;
    }

    private static Button secondary(String text, Runnable action) {
        Button button = button(text);
        button.getStyleClass().add("products-secondary");
        button.setOnAction(event -> action.run());
        return button;
    }

    private static Label fieldLabel(String text, javafx.scene.Node field) {
        Label label = label(text, "product-field-label");
        label.setLabelFor(field);
        return label;
    }

    private static Label errorLabel() {
        Label error = label("", "products-error");
        error.visibleProperty().bind(error.textProperty().isNotEmpty());
        error.managedProperty().bind(error.visibleProperty());
        return error;
    }
}
