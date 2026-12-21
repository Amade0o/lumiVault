package view.desktop;

import controller.CommandType;
import controller.Controller;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import model.Category;
import model.Product;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static view.desktop.ProductsView.button;
import static view.desktop.ProductsView.label;
import static view.desktop.ProductsView.reportFailure;

final class CategoriesView extends BorderPane {
    private final Controller controller;
    private final Consumer<String> activity;
    private final TableView<Category> table = new TableView<>();
    private final Button back = button("Volver a Administración");
    private final Label status = label("", "products-detail");
    private final Label error = errorLabel();
    private final ScrollPane listPage;
    private final TableColumn<Category, Long> total = new TableColumn<>("Productos");

    CategoriesView(Controller controller, Runnable administration,
                   Consumer<Category> showProducts, Consumer<String> activity) {
        this.controller = controller;
        this.activity = activity;
        getStyleClass().add("products-view");
        back.getStyleClass().add("products-back");
        back.setGraphic(new Label("‹"));
        VBox header = new VBox(back);
        header.getStyleClass().add("products-header");
        setTop(header);

        table.setId("categories-table");
        table.getStyleClass().add("catalog-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay categorías para mostrar."));
        table.setMinHeight(85);
        TableColumn<Category, String> name = new TableColumn<>("Nombre");
        name.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(row.getValue().getName()));
        name.setPrefWidth(180);
        total.setMinWidth(103);
        total.setMaxWidth(120);
        table.getColumns().setAll(List.of(name, total));
        VBox.setVgrow(table, Priority.ALWAYS);

        Button add = action("categories-add", "+ Agregar categoría", "products-add");
        add.setOnAction(event -> showNameForm(null));
        Button products = selectedAction("categories-products", "Ver productos", "products-secondary");
        products.setOnAction(event -> showProducts.accept(selected()));
        Button rename = selectedAction("categories-rename", "Renombrar", "products-secondary");
        rename.setOnAction(event -> showNameForm(selected()));
        Button remove = selectedAction("categories-remove", "Eliminar categoría", "products-secondary");
        remove.setOnAction(event -> showRemoval(selected()));

        FlowPane heading = new FlowPane(12, 8, label("Categorías", "products-heading"), add);
        FlowPane actions = new FlowPane(8, 6, products, rename, remove);
        status.visibleProperty().bind(status.textProperty().isNotEmpty());
        status.managedProperty().bind(status.visibleProperty());
        VBox listing = new VBox(8, heading, actions, error, status, table);
        listing.getStyleClass().addAll("products-list", "categories-list");
        listPage = new ScrollPane(listing);
        listPage.setFitToWidth(true);
        listPage.setFitToHeight(true);
        back.setOnAction(event -> {
            if (getCenter() == listPage) {
                administration.run();
            } else {
                showList();
            }
        });
        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE && getCenter() != listPage) {
                showList();
                event.consume();
            }
        });
    }

    void open(Integer selectedId) {
        status.setText("");
        error.setText("");
        try {
            List<Category> categories = controller.getAllCategories();
            categories.sort(Comparator.comparing(Category::getName, String.CASE_INSENSITIVE_ORDER));
            var counts = controller.getAllProducts().stream()
                .map(Product::getCategory)
                .filter(category -> category != null)
                .collect(Collectors.groupingBy(Category::getId, Collectors.counting()));
            total.setCellValueFactory(row -> new ReadOnlyObjectWrapper<>(counts.getOrDefault(row.getValue().getId(), 0L)));
            table.getItems().setAll(categories);
            table.getSelectionModel().clearSelection();
            if (selectedId != null) {
                categories.stream().filter(category -> category.getId() == selectedId).findFirst()
                    .ifPresent(category -> table.getSelectionModel().select(category));
            }
        } catch (SQLException failure) {
            table.getItems().clear();
            reportFailure(error, "No se pudieron cargar las categorías.", failure);
        }
        showList();
    }

    private Category selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void showList() {
        back.setText("Volver a Administración");
        setCenter(listPage);
        table.requestFocus();
    }

    private void showNameForm(Category category) {
        boolean creating = category == null;
        String title = creating ? "Agregar categoría" : "Renombrar categoría";
        TextField name = new TextField(creating ? "" : category.getName());
        name.setId("category-name");
        Label fieldLabel = label("Nombre de la categoría", "product-field-label");
        fieldLabel.setLabelFor(name);
        Label feedback = errorLabel();
        name.textProperty().addListener((property, previous, current) -> feedback.setText(""));
        Button save = action("category-save", "Guardar categoría", "");
        save.setOnAction(event -> {
            String newName = name.getText().strip();
            if (newName.isEmpty()) {
                feedback.setText("Ingresá un nombre para la categoría.");
                name.requestFocus();
                return;
            }
            Category saved = creating ? new Category(0, newName) : category;
            try {
                if (creating) {
                    controller.executeCommand(CommandType.ADD_CATEGORY, saved);
                } else {
                    controller.renameCategory(saved.getId(), newName);
                }
            } catch (SQLIntegrityConstraintViolationException duplicate) {
                feedback.setText(duplicate.getMessage());
                name.requestFocus();
                return;
            } catch (SQLException failure) {
                reportFailure(feedback, "No se pudo guardar la categoría.", failure);
                return;
            }
            String result = (creating ? "Categoría creada: " : "Categoría renombrada: ") + newName;
            activity.accept(result);
            open(saved.getId());
            status.setText(result);
        });
        name.setOnAction(event -> save.fire());
        Button cancel = cancelButton();
        showForm(new VBox(10, label(title, "products-heading"), fieldLabel, name, feedback,
            new FlowPane(8, 8, save, cancel)));
        name.requestFocus();
        name.selectAll();
    }

    private void showRemoval(Category category) {
        int count;
        try {
            count = controller.countProductsInCategory(category.getId());
        } catch (SQLException failure) {
            reportFailure(error, "No se pudo contar los productos de la categoría.", failure);
            return;
        }
        VBox form = new VBox(10, label("Eliminar categoría", "products-heading"),
            label(category.getName(), "products-selection-name"));
        ListView<Category> destination = new ListView<>();
        destination.setId("category-destination");
        Button confirm = action("category-delete-confirm", "Eliminar categoría", "products-danger-confirm");
        Button cancel = cancelButton();
        Label feedback = errorLabel();
        if (count > 0) {
            destination.getItems().setAll(table.getItems().stream()
                .filter(candidate -> candidate.getId() != category.getId()).toList());
            String message = count == 1 ? "Se trasladará 1 producto." : "Se trasladarán " + count + " productos.";
            form.getChildren().add(label(message, "products-detail"));
            if (destination.getItems().isEmpty()) {
                form.getChildren().addAll(label("Creá otra categoría para poder trasladar estos productos.",
                    "products-detail"), cancel);
                showForm(form);
                cancel.requestFocus();
                return;
            }
            Label fieldLabel = label("Categoría de destino", "product-field-label");
            fieldLabel.setLabelFor(destination);
            destination.setAccessibleText("Seleccioná una categoría");
            destination.setPrefHeight(112);
            destination.setMaxWidth(Double.MAX_VALUE);
            destination.getItems().stream().filter(candidate -> candidate.getName().strip().equalsIgnoreCase("Otros"))
                .findFirst().ifPresent(destination.getSelectionModel()::select);
            form.getChildren().addAll(fieldLabel, destination);
            confirm.disableProperty().bind(destination.getSelectionModel().selectedItemProperty().isNull());
        } else {
            form.getChildren().add(label("Esta categoría está vacía.", "products-detail"));
        }
        confirm.setOnAction(event -> {
            Category target = destination.getSelectionModel().getSelectedItem();
            Integer destinationId = target == null ? null : target.getId();
            try {
                controller.removeCategory(category.getId(), destinationId);
            } catch (SQLException failure) {
                reportFailure(feedback, "No se pudo eliminar la categoría. Volvé al listado y revisá el destino.", failure);
                return;
            }
            String result = "Categoría eliminada: " + category.getName();
            activity.accept(result);
            open(destinationId);
            status.setText(result);
        });
        form.getChildren().addAll(feedback, new FlowPane(8, 8, cancel, confirm));
        showForm(form);
        cancel.requestFocus();
    }

    private void showForm(VBox form) {
        back.setText("Volver a Categorías");
        var page = ProductsView.taskScroll(form);
        setCenter(page);
        page.applyCss();
    }

    private Button cancelButton() {
        Button cancel = action("category-cancel", "Cancelar", "products-secondary");
        cancel.setOnAction(event -> showList());
        return cancel;
    }

    private Button selectedAction(String id, String text, String style) {
        Button button = action(id, text, style);
        button.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        return button;
    }

    private static Button action(String id, String text, String style) {
        Button button = button(text);
        button.setId(id);
        if (!style.isEmpty()) {
            button.getStyleClass().add(style);
        }
        return button;
    }

    private static Label errorLabel() {
        Label error = label("", "products-error");
        error.visibleProperty().bind(error.textProperty().isNotEmpty());
        error.managedProperty().bind(error.visibleProperty());
        return error;
    }
}
