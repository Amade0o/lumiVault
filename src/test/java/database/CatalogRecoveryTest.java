package database;

import controller.CommandType;
import controller.Controller;
import model.Category;
import model.Product;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class CatalogRecoveryTest {
    @TempDir Path directory;
    private final DatabaseConnection database = DatabaseConnection.getInstance();
    private final Controller controller = new Controller();
    private String originalDirectory;

    @BeforeEach
    void useTemporaryCatalog() {
        database.closeConnection();
        originalDirectory = System.getProperty("lumivault.dataDir");
        System.setProperty("lumivault.dataDir", directory.toString());
    }

    @AfterEach
    void restoreEnvironment() {
        database.closeConnection();
        if (originalDirectory == null) System.clearProperty("lumivault.dataDir");
        else System.setProperty("lumivault.dataDir", originalDirectory);
    }

    @Test
    void reopeningAndRestoringKeepsTheLastConfirmedPrice() throws Exception {
        Category category = new Category(0, "Iluminación");
        controller.executeCommand(CommandType.ADD_CATEGORY, category);
        Product lamp = new Product("000123", "Lámpara", 0, 8000, 0, category);
        controller.executeCommand(CommandType.ADD_PRODUCT, lamp);
        database.closeConnection();

        // Keep another connection open so SQLite retains confirmed changes in its WAL.
        try (var writer = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("lumivault.db"));
             var statement = writer.createStatement()) {
            statement.execute("PRAGMA journal_mode=WAL");
            statement.execute("PRAGMA wal_autocheckpoint=0");
            var existing = backups();
            controller.updatePrice(lamp, 0, 11111.25);
            database.closeConnection();
            var beforeReopen = backups();
            assertThat(beforeReopen).hasSize(existing.size() + 1);
            assertThat(controller.findProductById("000123").orElseThrow().getSalePrice()).isEqualTo(11111.25);
            var newest = backups().stream().filter(path -> !beforeReopen.contains(path)).toList();
            assertThat(newest).hasSize(1);
            database.closeConnection();
            Path restored = Files.createDirectory(directory.resolve("restaurado"));
            Files.copy(newest.getFirst(), restored.resolve("lumivault.db"));
            System.setProperty("lumivault.dataDir", restored.toString());
            var recovered = controller.findProductById("000123").orElseThrow();
            assertThat(recovered.getName()).isEqualTo("Lámpara");
            assertThat(recovered.getSalePrice()).isEqualTo(11111.25);
            assertThat(recovered.getCategory().getName()).isEqualTo("Iluminación");
            assertThat(controller.getMovementsForProduct("000123")).hasSize(2);
        }
    }

    private List<Path> backups() throws Exception {
        Path folder = directory.resolve("backups");
        if (!Files.exists(folder)) return List.of();
        try (var files = Files.list(folder)) {
            return files.filter(p -> p.toString().endsWith(".db")).toList();
        }
    }

    @Test
    void missingLegacyProductKeepsItsHistoryAcrossReopenAndReuse() throws Exception {
        database.getConnection();
        database.closeConnection();
        try (var legacy = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("lumivault.db"));
             var statement = legacy.createStatement()) {
            statement.executeUpdate("""
                INSERT INTO movimiento (id_movimiento,id_producto,tipo,cantidad,descripcion,fecha)
                VALUES (11,'00123','STOCK_ENTRY',1,'Entrada anterior','2025-01-02T09:00:00')
                """);
        }
        for (int opening = 0; opening < 2; opening++) {
            var movements = controller.getAllMovements();
            assertThat(movements).hasSize(1);
            var old = movements.getFirst();
            assertThat(old.getId()).isEqualTo(11);
            assertThat(old.getProduct()).isNull();
            assertThat(old.getDescription()).isEqualTo("Entrada anterior [Código original: 00123]");
            assertThat(old.getQuantity()).isEqualTo(1);
            database.closeConnection();
        }
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("00123", "Otra lámpara", 0, 150, 0, null));
        assertThat(controller.getMovementsForProduct("00123")).hasSize(1);
        assertThat(controller.getAllMovements()).hasSize(2);
    }

    @Test
    void failedBackupWarnsAndLeavesTheCatalogUsable() throws Exception {
        controller.executeCommand(CommandType.ADD_PRODUCT, new Product("00001", "LED", 0, 5, 0, null));
        database.closeConnection();
        Path folder = directory.resolve("backups");
        if (Files.exists(folder)) Files.move(folder, directory.resolve("copias-anteriores"));
        Files.writeString(folder, "ocupa el destino");
        assertThat(controller.findProductById("00001").orElseThrow().getSalePrice()).isEqualTo(5);
        assertThat(database.getBackupWarning()).isNotBlank();
        assertThat(Files.readString(folder)).isEqualTo("ocupa el destino");
    }
}
