package database;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The catalog is backed up on every start and the folder keeps at most
 * {@code MAX_BACKUPS} files. Editing a price starts a new backup, so the
 * rotation has to discard the oldest copies without touching the newest ones.
 */
class BackupRetentionTest {
    @TempDir Path directory;

    private final DatabaseConnection database = DatabaseConnection.getInstance();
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
    void keepsOnlyTheTwentyMostRecentBackups() throws Exception {
        database.getConnection();
        database.closeConnection();

        Path backups = directory.resolve("backups");
        Files.createDirectories(backups);
        for (Path previous : dbFiles(backups)) {
            Files.delete(previous);
        }

        // Thirty older copies with growing modification times, all before the new backup.
        Instant base = Instant.now().minusSeconds(86_400);
        for (int index = 0; index < 30; index++) {
            Path old = backups.resolve("lumivault_2026-01-01_00-00-" + String.format("%02d", index) + ".db");
            Files.copy(directory.resolve("lumivault.db"), old);
            Files.setLastModifiedTime(old, FileTime.from(base.plusSeconds(index)));
        }

        database.getConnection();

        List<Path> remaining = dbFiles(backups);
        assertThat(remaining).hasSize(20);
        assertThat(remaining.stream().map(path -> path.getFileName().toString()))
            .doesNotContain(
                "lumivault_2026-01-01_00-00-00.db",
                "lumivault_2026-01-01_00-00-10.db")
            .contains(
                "lumivault_2026-01-01_00-00-11.db",
                "lumivault_2026-01-01_00-00-29.db");
        assertThat(remaining).allSatisfy(path -> assertThat(path).isRegularFile());
    }

    private static List<Path> dbFiles(Path folder) throws Exception {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (var files = Files.list(folder)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".db")).toList();
        }
    }
}
