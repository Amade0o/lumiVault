package database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Abre y reutiliza la conexión al catálogo SQLite y crea su respaldo al abrirlo.
public class DatabaseConnection {
    
    private Path activeDatabase;
    private String backupWarning;
    
    private static DatabaseConnection instance;
    private Connection connection;
    private static Connection testConnection;
    
    private DatabaseConnection() {
    }
    
    // Comparte una sola instancia en toda la aplicación.
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }
    
    public Connection getConnection() throws SQLException {
        // Usa la conexión temporal cuando hay una prueba.
        if (testConnection != null && !testConnection.isClosed()) {
            return testConnection;
        }
        
        // Abre el catálogo solo si todavía no hay una conexión abierta.
        if (connection == null || connection.isClosed()) {
            boolean development = System.getProperty("lumivault.dataDir") != null;
            Path databasePath;
            try {
                databasePath = getCatalogPath();
                Files.createDirectories(databasePath.getParent());
                if (!development && Files.notExists(databasePath)) {
                    throw new IOException("Falta un catálogo en " + databasePath);
                }
                if (!development && (!Files.isRegularFile(databasePath) || Files.size(databasePath) == 0)) {
                    throw new IOException("El catálogo debe ser un archivo SQLite válido: " + databasePath);
                }
                if (!Files.isWritable(databasePath.getParent()) ||
                        (Files.exists(databasePath) && !Files.isWritable(databasePath))) {
                    throw new IOException("Se necesita permiso de escritura en " + databasePath);
                }
            } catch (IOException e) {
                throw new SQLException(e.getMessage(), e);
            }
            // Solo el entorno de desarrollo puede crear la base al conectarse.
            String mode = development ? "rwc" : "rw";
            String connectionUrl = "jdbc:sqlite:" + databasePath.toUri().toASCIIString() + "?mode=" + mode;
            Connection opened = DriverManager.getConnection(connectionUrl);
            try {
                if (!development) {
                    try (Statement statement = opened.createStatement()) {
                        // Comprueba que la base instalada tenga la tabla de productos.
                        statement.executeQuery("SELECT id_producto FROM producto LIMIT 0").close();
                    }
                }
                // Respalda el catálogo antes de preparar las tablas y el historial.
                backupWarning = CatalogBackup.create(opened, databasePath);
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
    
    // Se llama al cerrar la aplicación.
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
    
    public Path getCatalogPath() throws IOException {
        return CatalogLocation.database();
    }

    public Path getActiveDatabase() {
        return activeDatabase;
    }

    // Crea el catálogo inicial. Si el archivo ya existe, falla y lo conserva.
    public void createEmptyCatalog() throws IOException, SQLException {
        Path path = CatalogLocation.database();
        Files.createDirectories(path.getParent());
        Files.createFile(path);
        try (Connection empty = DriverManager.getConnection("jdbc:sqlite:" + path.toUri().toASCIIString() + "?mode=rw")) {
            createTablesIfNotExist(empty);
        }
    }

    // Crea las tablas que falten y activa las claves foráneas de SQLite.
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
                fecha_cambio_venta TEXT,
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
            ensureSalePriceDateColumn(connection);
            statement.execute(createMovementTableSql);
            statement.execute("""
                CREATE INDEX IF NOT EXISTS idx_movimiento_alta_producto ON movimiento(id_producto, id_movimiento)
                WHERE tipo = 'PRODUCT_CREATED'
                """);
            System.out.println("✓ Tables verified/created successfully");
        }
    }
    
    private static void ensureSalePriceDateColumn(Connection connection) throws SQLException {
        if (hasSalePriceDateColumn(connection)) {
            return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE producto ADD COLUMN fecha_cambio_venta TEXT");
        } catch (SQLException failure) {
            // Otra instancia puede haber actualizado la misma base entre la consulta y el ALTER.
            if (!hasSalePriceDateColumn(connection)) {
                throw failure;
            }
        }
    }

    private static boolean hasSalePriceDateColumn(Connection connection) throws SQLException {
        try (ResultSet columns = connection.getMetaData().getColumns(null, null, "producto", "fecha_cambio_venta")) {
            return columns.next();
        }
    }

    // Redirige las consultas de las pruebas a una base separada.
    public static void setTestConnection(Connection testConn) {
        testConnection = testConn;
    }
    
    // Quita la conexión de prueba al terminar.
    public static void clearTestConnection() {
        testConnection = null;
    }
    
    public String getBackupWarning() {
        return backupWarning;
    }
}
