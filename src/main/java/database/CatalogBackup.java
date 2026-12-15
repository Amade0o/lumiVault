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

// Crea y verifica los respaldos del catálogo al abrir la base.
final class CatalogBackup {
    private static final String BACKUPS_FOLDER_NAME = "backups";
    private static final int MAX_BACKUPS = 20;

    private CatalogBackup() {}

    // Devuelve el aviso que verá el usuario si falla el respaldo.
    static String create(Connection source, Path database) {
        try {
            if (Files.size(database) == 0) {
                return null;
            }

            Path backups = Files.createDirectories(database.resolveSibling(BACKUPS_FOLDER_NAME));
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            Path temporary = Files.createTempFile(backups, "lumivault_" + timestamp + "_", ".tmp");
            try {
                // SQLite incluye los cambios guardados que siguen en el archivo auxiliar (WAL).
                try (PreparedStatement snapshot = source.prepareStatement("VACUUM INTO ?")) {
                    snapshot.setString(1, temporary.toString());
                    snapshot.executeUpdate();
                }
                // Verifica la copia antes de dejarla como respaldo definitivo.
                verifyBackup(temporary);
                String filename = temporary.getFileName().toString().replace(".tmp", ".db");
                Files.move(temporary, backups.resolve(filename));
                System.out.println("✓ Backup created: " + filename);
            } finally {
                Files.deleteIfExists(temporary);
            }
            cleanOldBackups(backups.toFile());
            return null;
        } catch (IOException | SQLException e) {
            String warning = "No se pudo crear o verificar el respaldo del catálogo. Avisale al responsable.";
            System.err.println(warning + " " + e.getMessage());
            return warning;
        }
    }

    private static void verifyBackup(Path file) throws SQLException {
        String url = "jdbc:sqlite:" + file.toUri().toASCIIString() + "?mode=ro";
        try (Connection backup = DriverManager.getConnection(url);
             Statement statement = backup.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA integrity_check")) {
            if (!result.next() || !"ok".equals(result.getString(1)) || result.next()) {
                throw new SQLException("El respaldo no pasó la comprobación de integridad.");
            }
        }
    }

    // Conserva los respaldos más recientes, hasta el límite configurado.
    private static void cleanOldBackups(File backupsDirectory) {
        File[] backupFiles = backupsDirectory.listFiles((dir, name) -> name.startsWith("lumivault_") && name.endsWith(".db"));

        if (backupFiles == null || backupFiles.length <= MAX_BACKUPS) {
            return;
        }

        java.util.Arrays.sort(backupFiles, (f1, f2) -> Long.compare(f1.lastModified(), f2.lastModified()));

        // Borra solo las copias más antiguas que exceden el límite.
        int toDelete = backupFiles.length - MAX_BACKUPS;
        for (int i = 0; i < toDelete; i++) {
            if (backupFiles[i].delete()) {
                System.out.println("✓ Old backup deleted: " + backupFiles[i].getName());
            }
        }
    }
}
