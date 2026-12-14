package database;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

final class CatalogLocation {
    private CatalogLocation() {}

    static Path database() throws IOException {
        String developmentDirectory = System.getProperty("lumivault.dataDir");
        if (developmentDirectory != null) {
            return absoluteDirectory(developmentDirectory).resolve("lumivault.db");
        }

        Path userData;
        if (File.separatorChar == '\\') {
            userData = absoluteDirectory(System.getenv("LOCALAPPDATA"));
        } else {
            userData = absoluteDirectory(System.getProperty("user.home")).resolve(".local/share");
        }
        return userData.resolve("LumiVault/data/lumivault.db");
    }

    private static Path absoluteDirectory(String directory) throws IOException {
        if (directory == null || directory.isBlank() || !Path.of(directory).isAbsolute()) {
            throw new IOException("No se pudo localizar la carpeta de datos del usuario.");
        }
        return Path.of(directory);
    }
}
