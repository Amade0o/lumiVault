package view.desktop;

import controller.Controller;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.binding.ObjectBinding;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import model.Category;
import model.Product;
import model.SalePriceAdjustment;
import model.SalePriceAdjustment.Preview;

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
    private final ToggleGroup scopes = new ToggleGroup();
    private final ObjectBinding<Scope> scope = Bindings.createObjectBinding(() ->
        scopes.getSelectedToggle() == null ? null : (Scope) scopes.getSelectedToggle().getUserData(),
        scopes.selectedToggleProperty());
    private final ListView<Category> category = new ListView<>();
    private final TextField percent = new TextField();
    private final TextField amount = new TextField();
    private final ToggleButton fixedAmount = new ToggleButton("Monto fijo");
    private final BooleanBinding useFixedAmount = scope.isEqualTo(Scope.SELECTION)
        .and(fixedAmount.selectedProperty());
    private final Label feedback = errorLabel();
    private final BorderPane page = new BorderPane();
    private final BorderPane setup = new BorderPane();
    private final VBox adjustmentControls = new VBox(12);

    SalePriceAdjustmentView(Controller controller, List<Product> catalog, List<Category> categories,
                            Category initialCategory, Runnable cancel, IntConsumer saved) {
        this.controller = controller;
        this.catalog = catalog;
        this.cancel = cancel;
        this.saved = saved;
        setSpacing(12);

        FlowPane choices = new FlowPane(8, 8);
        choices.setId("batch-scope");
        for (Scope option : Scope.values()) {
            RadioButton choice = new RadioButton(option.title);
            choice.setToggleGroup(scopes);
            choice.setUserData(option);
            choice.getStyleClass().add("batch-choice");
            choices.getChildren().add(choice);
            if (initialCategory != null && option == Scope.CATEGORY) {
                choice.setSelected(true);
            }
        }
        category.setId("batch-category");
        category.setMaxWidth(Double.MAX_VALUE);
        category.setAccessibleText("Elegí una categoría");
        category.setPrefHeight(112);
        category.getItems().setAll(categories);
        VBox categoryField = new VBox(4, fieldLabel("Categoría", category), category);
        showForScope(categoryField, Scope.CATEGORY);
        VBox picker = productPicker();
        showForScope(picker, Scope.SELECTION);

        percent.setMaxWidth(200);
        amount.setMaxWidth(200);
        percent.setId("batch-percent");
        percent.setPromptText("Ej. 10 o -5");
        amount.setId("batch-amount");
        amount.setPromptText("Ej. 500 o -500");
        VBox adjustmentOptions = new VBox(adjustmentModeSelector());
        showForScope(adjustmentOptions, Scope.SELECTION);

        VBox percentageField = new VBox(4, fieldLabel("Variación (%)", percent), percent,
            label("Usá 10 para aumentar un 10 % o -5 para bajar un 5 %.", "products-detail"));
        percentageField.visibleProperty().bind(useFixedAmount.not());
        percentageField.managedProperty().bind(percentageField.visibleProperty());
        VBox amountField = new VBox(4, fieldLabel("Monto fijo por producto ($)", amount), amount,
            label("Usá 500 para sumar $500 o -500 para restar $500.", "products-detail"));
        amountField.visibleProperty().bind(useFixedAmount);
        amountField.managedProperty().bind(amountField.visibleProperty());

        Button review = button("Revisar cambios");
        review.setId("batch-review");
        review.disableProperty().bind(scope.isNull());
        review.setOnAction(event -> showPreview());
        scope.addListener(observable -> feedback.setText(""));
        category.getSelectionModel().selectedItemProperty().addListener(observable -> feedback.setText(""));
        percent.textProperty().addListener(observable -> feedback.setText(""));

        amount.textProperty().addListener(observable -> feedback.setText(""));
        useFixedAmount.addListener(observable -> feedback.setText(""));
        VBox products = new VBox(10, label("Productos a actualizar", "product-field-label"),
            choices, categoryField, picker);
        VBox adjustment = new VBox(8, adjustmentOptions, percentageField, amountField);
        adjustment.getStyleClass().add("batch-adjustment");
        adjustment.visibleProperty().bind(scope.isNotNull());
        adjustment.managedProperty().bind(adjustment.visibleProperty());
        adjustmentControls.getChildren().addAll(adjustment, feedback,
            new FlowPane(8, 8, review, secondary("Cancelar", cancel)));
        setup.setCenter(products);
        VBox.setVgrow(picker, Priority.ALWAYS);
        VBox.setVgrow(page, Priority.ALWAYS);
        widthProperty().addListener(observable -> placeAdjustmentControls());
        scope.addListener(observable -> placeAdjustmentControls());
        placeAdjustmentControls();
        getChildren().addAll(label("Actualizar precios de venta", "products-heading"), page);
        page.setCenter(setup);
        maxWidthProperty().bind(Bindings.when(scope.isEqualTo(Scope.SELECTION)
            .and(page.centerProperty().isEqualTo(setup))).then(1050.0).otherwise(560.0));
        if (initialCategory != null) {
            categories.stream().filter(item -> item.getId() == initialCategory.getId())
                .findFirst().ifPresent(category.getSelectionModel()::select);
        }
    }

    private void placeAdjustmentControls() {
        boolean sideBySide = scope.get() == Scope.SELECTION && getWidth() >= 840;
        if (sideBySide) {
            setup.setBottom(null);
            adjustmentControls.setPrefWidth(275);
            BorderPane.setMargin(adjustmentControls, new Insets(0, 0, 0, 18));
            setup.setRight(adjustmentControls);
        } else {
            setup.setRight(null);
            adjustmentControls.setPrefWidth(Region.USE_COMPUTED_SIZE);
            BorderPane.setMargin(adjustmentControls, new Insets(14, 0, 0, 0));
            setup.setBottom(adjustmentControls);
        }
    }

    private StackPane adjustmentModeSelector() {
        ToggleButton percentage = new ToggleButton("Porcentaje");
        percentage.setId("batch-percentage-mode");
        fixedAmount.setId("batch-fixed-amount");

        ToggleGroup modes = new ToggleGroup();
        for (ToggleButton button : List.of(percentage, fixedAmount)) {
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
        thumb.translateXProperty().bind(Bindings.when(fixedAmount.selectedProperty())
            .then(percentage.widthProperty()).otherwise(0.0));
        StackPane.setAlignment(thumb, Pos.CENTER_LEFT);

        StackPane selector = new StackPane(thumb, new HBox(percentage, fixedAmount));
        selector.getStyleClass().add("counter-mode-selector");
        selector.setMaxWidth(Region.USE_PREF_SIZE);
        return selector;
    }

    private void showForScope(VBox section, Scope target) {
        section.visibleProperty().bind(scope.isEqualTo(target));
        section.managedProperty().bind(section.visibleProperty());
    }

    void focusScope() {
        var selected = scopes.getSelectedToggle();
        var target = selected == null ? scopes.getToggles().getFirst() : selected;
        ((RadioButton) target).requestFocus();
    }

    private VBox productPicker() {
        TextField search = new TextField();
        search.setId("batch-search");
        search.setPromptText("Buscá por nombre o código");
        search.setAccessibleText("Buscar productos para actualizar");
        Label count = label("0 productos elegidos", "products-detail");
        ListView<Product> products = new ListView<>(FXCollections.observableArrayList(catalog));
        products.setId("batch-products");
        products.setPrefHeight(340);
        products.setMinHeight(305);
        VBox.setVgrow(products, Priority.ALWAYS);
        products.setPlaceholder(new Label("No se encontraron productos."));
        products.setCellFactory(list -> productChoice(count, list));
        search.textProperty().addListener((observable, previous, query) ->
            products.getItems().setAll(controller.searchProductsByNameOrCode(catalog, query)));
        count.setMinWidth(Region.USE_PREF_SIZE);
        search.setMinWidth(0);
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox filter = new HBox(10, search, count);
        filter.setAlignment(Pos.CENTER_LEFT);
        return new VBox(8, filter, products);
    }

    private ListCell<Product> productChoice(Label count, ListView<Product> list) {
        return new ListCell<>() {
            private final CheckBox check = new CheckBox();
            private final Label name = label("", "catalog-item-name");
            private final Label codeLabel = label("", "catalog-item-code");
            private final Label sale = label("", "catalog-item-price");

            {
                VBox identity = new VBox(2, name, codeLabel);
                identity.setMinWidth(0);
                HBox.setHgrow(identity, Priority.ALWAYS);
                sale.setMinWidth(Region.USE_PREF_SIZE);
                HBox row = new HBox(10, identity, sale);
                row.setAlignment(Pos.CENTER_LEFT);
                row.prefWidthProperty().bind(list.widthProperty().subtract(60));
                check.setGraphic(row);
                check.setOnAction(event -> {
                    String code = getItem().getId();
                    if (check.isSelected()) {
                        selectedCodes.add(code);
                    } else {
                        selectedCodes.remove(code);
                    }
                    count.setText(selectedCodes.size() == 1 ? "1 producto elegido" : selectedCodes.size() + " productos elegidos");
                    feedback.setText("");
                });
            }

            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                if (empty || product == null) {
                    setGraphic(null);
                } else {
                    name.setText(product.getName());
                    codeLabel.setText("Código " + product.getId());
                    sale.setText(product.getSalePrice() > 0 ? currency.format(product.getSalePrice()) : "Sin precio");
                    check.setAccessibleText(product.getName() + ", " + codeLabel.getText() + ", " + sale.getText());
                    check.setSelected(selectedCodes.contains(product.getId()));
                    setGraphic(check);
                }
            }
        };
    }

    private void showPreview() {
        Scope target = scope.get();
        if (!hasValidSelection(target)) {
            return;
        }

        List<Product> products = productsForScope(target);
        boolean fixed = useFixedAmount.get();
        Preview preview;
        String adjustment;
        try {
            if (fixed) {
                BigDecimal amountValue = SalePriceAdjustment.parseFixedAmount(amount.getText());
                preview = SalePriceAdjustment.previewFixed(products, amountValue);
                String sign = amountValue.signum() > 0 ? "+" : "-";
                adjustment = sign + currency.format(amountValue.abs()) + " por producto";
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
            label(summary, "batch-summary"), previewRows(preview), saveError,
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
