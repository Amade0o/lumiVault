package database;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Singleton class for managing SQLite database connection.
 * The installed application opens the catalog of the current user.
 */
public class DatabaseConnection {
    
    private Path activeDatabase;
    private String backupWarning;
    private static final String BACKUPS_FOLDER_NAME = "backups";
    private static final int MAX_BACKUPS = 20;
    
    private static DatabaseConnection instance;
    private Connection connection;
    private static Connection testConnection;
    
    private DatabaseConnection() {
    }
    
    /**
     * Gets the unique instance of DatabaseConnection.
     * Thread-safe implementation.
     */
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }
    
    /**
     * Gets the database connection.
     * Gradle uses a separate development catalog.
     */
    public Connection getConnection() throws SQLException {
        if (testConnection != null && !testConnection.isClosed()) {
            return testConnection;
        }
        
        if (connection == null || connection.isClosed()) {
            boolean development = System.getProperty("lumivault.dataDir") != null;
            Path databasePath;
            try {
                databasePath = CatalogLocation.database();
                if (development) {
                    Files.createDirectories(databasePath.getParent());
                } else if (!Files.isRegularFile(databasePath) || Files.size(databasePath) == 0) {
                    throw new IOException("Falta un catálogo válido en " + databasePath
                        + ". Cerrá v1 y copiá el catálogo vigente antes de abrir v2.");
                }
                if (!Files.isWritable(databasePath.getParent()) ||
                        (Files.exists(databasePath) && !Files.isWritable(databasePath))) {
                    throw new IOException("Se necesita permiso de escritura en " + databasePath);
                }
            } catch (IOException e) {
                throw new SQLException(e.getMessage(), e);
            }
            String mode = development ? "rwc" : "rw";
            String connectionUrl = "jdbc:sqlite:" + databasePath.toUri().toASCIIString() + "?mode=" + mode;
            Connection opened = DriverManager.getConnection(connectionUrl);
            try {
                if (!development) {
                    try (Statement statement = opened.createStatement()) {
                        statement.executeQuery("SELECT id_producto FROM producto LIMIT 0").close();
                    }
                }
                createAutomaticBackup(opened, databasePath);
                createTablesIfNotExist(opened);
                ProductHistory.detachMissingProducts(opened);
                activeDatabase = databasePath;
                connection = opened;
            } catch (SQLException | RuntimeException failure) {
                opened.close();
                throw new SQLException("No se pudo abrir el catálogo en " + databasePath, failure);
            }
            System.out.println("✓ Connected to SQLite: " + databasePath);
        }
        return connection;
    }
    
    /**
     * Closes the database connection.
     * Should be called when the application shuts down.
     */
    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("✓ SQLite connection closed");
            }
        } catch (SQLException exception) {
            System.err.println("Error closing connection: " + exception.getMessage());
        }
    }
    
    /**
     * Clears all data from all tables for testing purposes.
     * This method deletes all records from categoria, producto, and movimiento tables.
     */
    public void clearAllTables() throws SQLException {
        if (connection == null || connection.isClosed()) {
            getConnection();
        }
        
        try (Statement statement = connection.createStatement()) {
            statement.execute("DELETE FROM movimiento");
            statement.execute("DELETE FROM producto");
            statement.execute("DELETE FROM categoria");
            
            statement.execute("DELETE FROM sqlite_sequence WHERE name='categoria'");
            statement.execute("DELETE FROM sqlite_sequence WHERE name='producto'");
            statement.execute("DELETE FROM sqlite_sequence WHERE name='movimiento'");
            
            System.out.println("✓ All tables cleared for testing");
        }
    }
    
    public Path getActiveDatabase() {
        return activeDatabase;
    }

    /** Explicit first-time setup for a new business. Never replaces an existing database. */
    public void createEmptyCatalog() throws IOException, SQLException {
        Path path = CatalogLocation.database();
        Files.createDirectories(path.getParent());
        Files.createFile(path);
        try (Connection empty = DriverManager.getConnection("jdbc:sqlite:" + path.toUri().toASCIIString() + "?mode=rw")) {
            createTablesIfNotExist(empty);
        }
    }

    /**
     * Creates all required tables if they don't exist.
     */
    public static void createTablesIfNotExist(Connection connection) throws SQLException {
        String createCategoryTableSql = """
            CREATE TABLE IF NOT EXISTS categoria (
                id_categoria INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL UNIQUE
            );
            """;
        
        String createProductTableSql = """
            CREATE TABLE IF NOT EXISTS producto (
                id_producto TEXT PRIMARY KEY,
                nombre TEXT NOT NULL UNIQUE,
                precio_costo REAL NOT NULL DEFAULT 0,
                precio_venta REAL NOT NULL DEFAULT 0,
                cantidad_stock INTEGER NOT NULL DEFAULT 0,
                id_categoria INTEGER,
                FOREIGN KEY (id_categoria) REFERENCES categoria(id_categoria)
            );
            """;
        
        String createMovementTableSql = """
            CREATE TABLE IF NOT EXISTS movimiento (
                id_movimiento INTEGER PRIMARY KEY AUTOINCREMENT,
                id_producto TEXT,
                cantidad INTEGER,
                tipo TEXT NOT NULL,
                descripcion TEXT,
                fecha TEXT NOT NULL,
                FOREIGN KEY (id_producto) REFERENCES producto(id_producto)
            );
            """;
        
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute(createCategoryTableSql);
            statement.execute(createProductTableSql);
            statement.execute(createMovementTableSql);
            System.out.println("✓ Tables verified/created successfully");
        }
    }
    
    /**
     * Sets a test connection to be used instead of the production database.
     * This is for testing purposes only.
     */
    public static void setTestConnection(Connection testConn) {
        testConnection = testConn;
    }
    
    /**
     * Clears the test connection and returns to using the production database.
     */
    public static void clearTestConnection() {
        testConnection = null;
    }
    
    public String getBackupWarning() {
        return backupWarning;
    }

    private void createAutomaticBackup(Connection source, Path database) {
        backupWarning = null;

        try {
            if (Files.size(database) == 0) {
                return;
            }

            Path backups = Files.createDirectories(database.resolveSibling(BACKUPS_FOLDER_NAME));
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            Path temporary = Files.createTempFile(backups, "lumivault_" + timestamp + "_", ".tmp");
            try {
                // SQLite includes committed changes that are still in the WAL.
                try (PreparedStatement snapshot = source.prepareStatement("VACUUM INTO ?")) {
                    snapshot.setString(1, temporary.toString());
                    snapshot.executeUpdate();
                }
                verifyBackup(temporary);
                String filename = temporary.getFileName().toString().replace(".tmp", ".db");
                Files.move(temporary, backups.resolve(filename));
                System.out.println("✓ Backup created: " + filename);
            } finally {
                Files.deleteIfExists(temporary);
            }
            cleanOldBackups(backups.toFile());
        } catch (IOException | SQLException e) {
            backupWarning = "No se pudo crear o verificar el respaldo del catálogo. Avisale al responsable.";
            System.err.println(backupWarning + " " + e.getMessage());
        }
    }

    private void verifyBackup(Path file) throws SQLException {
        String url = "jdbc:sqlite:" + file.toUri().toASCIIString() + "?mode=ro";
        try (Connection backup = DriverManager.getConnection(url);
             Statement statement = backup.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA integrity_check")) {
            if (!result.next() || !"ok".equals(result.getString(1)) || result.next()) {
                throw new SQLException("El respaldo no pasó la comprobación de integridad.");
            }
        }
    }

    /**
     * Keeps only the most recent MAX_BACKUPS files and deletes older ones.
     */
    private void cleanOldBackups(File backupsDirectory) {
        File[] backupFiles = backupsDirectory.listFiles((dir, name) -> name.startsWith("lumivault_") && name.endsWith(".db"));
        
        if (backupFiles == null || backupFiles.length <= MAX_BACKUPS) {
            return;
        }
        
        // Ordenar por fecha de modificación (más antiguos primero)
        java.util.Arrays.sort(backupFiles, (f1, f2) -> Long.compare(f1.lastModified(), f2.lastModified()));
        
        // Eliminar los más viejos
        int toDelete = backupFiles.length - MAX_BACKUPS;
        for (int i = 0; i < toDelete; i++) {
            if (backupFiles[i].delete()) {
                System.out.println("✓ Old backup deleted: " + backupFiles[i].getName());
            }
        }
    }
}
