package view.desktop;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

import java.nio.file.Path;

final class AdministrationView extends VBox {
    private final TextArea activityLog = new TextArea();

    AdministrationView(Path catalogPath, Runnable openProducts, Runnable openCategories, Runnable openStock) {
        super(24);
        getStyleClass().add("container-main");
        setPadding(new Insets(24));

        Label heading = new Label("Administración");
        heading.getStyleClass().add("products-heading");
        Label catalogLocation = new Label("Catálogo en uso: " + catalogPath);
        catalogLocation.setWrapText(true);
        getChildren().addAll(heading, createAdministrationCards(openProducts, openCategories),
            createStockSection(openStock), createActivitySection(), catalogLocation);
    }

    void appendActivity(String activity) {
        activityLog.appendText("✓ " + activity + "\n");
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

    private TilePane createAdministrationCards(Runnable openProducts, Runnable openCategories) {
        TilePane cards = new TilePane(16, 16);
        cards.setPrefTileWidth(310);
        cards.setAlignment(Pos.CENTER);
        cards.getChildren().addAll(
            createLargeActionCard(administrationIcon(
                "M 3 7 L 12 2 L 21 7 V 17 L 12 22 L 3 17 Z M 3 7 L 12 12 L 21 7 M 12 12 V 22", 1.6),
                "Gestión de Productos",
                "Altas, bajas y precios de venta", openProducts),
            createLargeActionCard(administrationIcon(
                "M 3 5 H 9 L 12 8 H 21 V 20 H 3 Z M 3 11 H 21", 1.6),
                "Gestión de Categorías",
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

    private VBox createLargeActionCard(Node icon, String title, String description, Runnable action) {
        Label titleLabel = ProductsView.label(title, "admin-card-title");
        Label detail = ProductsView.label(description, "admin-card-detail");
        detail.setMinHeight(Region.USE_PREF_SIZE);
        Button open = ProductsView.button("Abrir");
        open.setAccessibleText("Abrir " + title);
        open.setMaxWidth(Double.MAX_VALUE);
        open.setOnAction(event -> action.run());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        StackPane iconArea = new StackPane(icon);
        iconArea.setMinHeight(36);
        iconArea.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(12, iconArea, titleLabel, detail, spacer, open);
        card.getStyleClass().add("admin-card");
        return card;
    }

    private VBox createActivitySection() {
        VBox section = new VBox(12);

        Label sectionTitle = new Label("Actividad Reciente");
        sectionTitle.getStyleClass().add("title-section");

        activityLog.setEditable(false);
        activityLog.setPrefRowCount(8);
        activityLog.setWrapText(true);
        activityLog.getStyleClass().add("text-area");

        Button clearActivity = new Button("Limpiar Actividad");
        clearActivity.getStyleClass().add("button-secondary");
        clearActivity.setOnAction(e -> activityLog.clear());

        HBox buttonBox = new HBox(clearActivity);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);

        VBox activityCard = new VBox(12);
        activityCard.getStyleClass().add("card");
        activityCard.getChildren().addAll(activityLog, buttonBox);

        section.getChildren().addAll(sectionTitle, activityCard);
        return section;
    }
}
