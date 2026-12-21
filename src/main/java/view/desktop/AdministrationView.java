package view.desktop;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

import java.nio.file.Path;

final class AdministrationView extends VBox {
    private final ListView<String> activityLog = new ListView<>();

    AdministrationView(Path catalogPath, Runnable openProducts, Runnable openCategories, Runnable openStock) {
        super(24);
        getStyleClass().add("container-main");
        setPadding(new Insets(24));

        Label heading = new Label("Administración");
        heading.getStyleClass().add("products-heading");
        Label catalogLocation = new Label("Catálogo en uso: " + catalogPath);
        catalogLocation.setWrapText(true);
        catalogLocation.getStyleClass().add("products-detail");
        getChildren().addAll(heading, createAdministrationCards(openProducts, openCategories),
            createStockSection(openStock), createActivitySection(), catalogLocation);
    }

    void appendActivity(String activity) {
        activityLog.getItems().addFirst(activity);
        activityLog.scrollTo(0);
    }

    private HBox createStockSection(Runnable openStock) {
        Label title = ProductsView.label("Stock", "product-field-label");
        title.setGraphic(administrationIcon("M 3 7 H 21 V 21 H 3 Z M 2 3 H 22 V 7 H 2 Z M 9 12 H 15", 0.8));
        title.setGraphicTextGap(8);
        Button stock = ProductsView.button("Registrar movimientos");
        stock.setId("admin-stock");
        stock.setAccessibleText("Registrar movimientos de stock");
        stock.getStyleClass().add("products-add");
        stock.setOnAction(event -> openStock.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox section = new HBox(12, title, spacer, stock);
        section.setAlignment(Pos.CENTER_LEFT);
        section.getStyleClass().add("products-list");
        return section;
    }

    private FlowPane createAdministrationCards(Runnable openProducts, Runnable openCategories) {
        FlowPane cards = new FlowPane(16, 16);
        cards.setAlignment(Pos.CENTER);
        cards.getChildren().addAll(
            createLargeActionCard(administrationIcon(
                "M 3 7 L 12 2 L 21 7 V 17 L 12 22 L 3 17 Z M 3 7 L 12 12 L 21 7 M 12 12 V 22", 1.6),
                "Gestión de productos",
                "Altas, bajas y precios de venta", openProducts),
            createLargeActionCard(administrationIcon(
                "M 3 5 H 9 L 12 8 H 21 V 20 H 3 Z M 3 11 H 21", 1.6),
                "Gestión de categorías",
                "Organizá el catálogo por categorías", openCategories)
        );
        return cards;
    }

    private Node administrationIcon(String outline, double size) {
        SVGPath icon = new SVGPath();
        icon.setContent(outline);
        icon.getStyleClass().add("admin-icon");
        icon.getTransforms().add(new Scale(size, size));
        return new Group(icon);
    }

    private Button createLargeActionCard(Node icon, String title, String description, Runnable action) {
        Label heading = ProductsView.label(title, "admin-card-title");
        Label detail = ProductsView.label(description, "admin-card-detail");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Node arrow = administrationIcon("M 8 5 L 15 12 L 8 19", 0.8);
        HBox symbols = new HBox(icon, spacer, arrow);
        symbols.setAlignment(Pos.CENTER_LEFT);
        VBox content = new VBox(8, symbols, heading, detail);
        content.setMouseTransparent(true);
        Button card = ProductsView.button("");
        card.getStyleClass().add("admin-card");
        content.setPrefWidth(265);
        card.setGraphic(content);
        card.setAccessibleText(title);
        card.setAccessibleHelp(description);
        card.setOnAction(event -> action.run());
        return card;
    }

    private VBox createActivitySection() {
        Label heading = ProductsView.label("Actividad reciente", "admin-card-title");
        Button clear = ProductsView.button("Limpiar");
        clear.getStyleClass().add("products-secondary");
        clear.setAccessibleText("Limpiar actividad reciente");
        clear.setOnAction(event -> activityLog.getItems().clear());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, heading, spacer, clear);
        header.setAlignment(Pos.CENTER_LEFT);

        activityLog.setAccessibleText("Actividad de esta sesión");
        activityLog.setPlaceholder(ProductsView.label("Todavía no hubo cambios en esta sesión.", "products-detail"));
        activityLog.setCellFactory(list -> new ListCell<>() {
            {
                setWrapText(true);
                prefWidthProperty().bind(list.widthProperty().subtract(22));
            }

            @Override
            protected void updateItem(String activity, boolean empty) {
                super.updateItem(activity, empty);
                setText(empty ? null : activity);
            }
        });
        activityLog.setPrefHeight(144);
        activityLog.getStyleClass().add("admin-activity");
        VBox section = new VBox(10, header, activityLog);
        section.getStyleClass().add("products-list");
        return section;
    }
}
