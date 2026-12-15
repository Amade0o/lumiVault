package database;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

// Resuelve la ubicación del catálogo SQLite según el entorno.
final class CatalogLocation {
    private CatalogLocation() {}

    static Path database() throws IOException {
        // Lee la carpeta de desarrollo configurada por Gradle.
        String developmentDirectory = System.getProperty("lumivault.dataDir");
        if (developmentDirectory != null) {
            // Guarda el catálogo en esa carpeta (si es nulo).
            return absoluteDirectory(developmentDirectory).resolve("lumivault.db");
        }

        // En una instalación, guarda el catálogo en la carpeta de datos del usuario.
        Path userData;
        if (File.separatorChar == '\\') {
            userData = absoluteDirectory(System.getenv("LOCALAPPDATA"));
        } else {
            userData = absoluteDirectory(System.getProperty("user.home")).resolve(".local/share");
        }
        return userData.resolve("LumiVault/data/lumivault.db");
    }

    private static Path absoluteDirectory(String directory) throws IOException {
        // Evita continuar si la carpeta no está configurada o no es una ruta absoluta.
        if (directory == null || directory.isBlank() || !Path.of(directory).isAbsolute()) {
            throw new IOException("No se pudo localizar la carpeta de datos del usuario.");
        }
        return Path.of(directory);
    }
}
