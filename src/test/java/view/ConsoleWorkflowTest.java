package view;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import static org.assertj.core.api.Assertions.*;

class ConsoleWorkflowTest {
    @TempDir Path sandbox;

    @Test
    void differentShortcutsOpenTheSameCatalogAndKeepTheSelectedCategory() throws Exception {
        Path first = Files.createDirectory(sandbox.resolve("instalación"));
        Path second = Files.createDirectory(sandbox.resolve("acceso directo"));
        assertThat(run(first, "", "view.Main", "console")).contains("Falta un catálogo");
        Path catalog = catalogPath();
        assertThat(catalog.getParent()).isDirectory();
        assertThat(catalog).doesNotExist();
        assertThat(run(first, "", "view.Main", "--crear-catalogo")).contains("Catálogo vacío creado");
        String output = run(first, """
            2
            Iluminacion
            1
            000123
            Lampara
            0
            1250,50
            0
            1
            1
            999
            Categoria invalida
            0
            10
            0
            999
            0
            """, "view.Main", "console");
        assertThat(output).contains("Product created successfully", "Unknown category ID");
        run(second, "", "view.Main", "--crear-catalogo");
        String reopened = run(second, "3\n0\n", "view.Main", "console");
        assertThat(reopened).contains("ID: 000123 | Lampara | Stock: 0 | Price: $1250.50 | Category: Iluminacion")
            .doesNotContain("ID: 999 |");
        assertThat(first.resolve("data")).doesNotExist();
        assertThat(second.resolve("data")).doesNotExist();
    }

    @Test
    void openingInstallationPreservesAnInvalidCatalog() throws Exception {
        Path catalog = catalogPath();
        Files.createDirectories(catalog.getParent());
        byte[] contents = "Copia incorrecta".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(catalog, contents);

        assertThat(run(sandbox, "", "view.Main", "console")).contains("No se pudo abrir el catálogo");
        assertThat(Files.readAllBytes(catalog)).isEqualTo(contents);
        assertThat(run(sandbox, "", "view.Main", "--crear-catalogo")).contains("No se pudo crear el catálogo");
        assertThat(Files.readAllBytes(catalog)).isEqualTo(contents);
    }

    private Path catalogPath() {
        Path profile = sandbox.resolve("perfil temporal");
        Path userData = java.io.File.separatorChar == '\\' ? profile : profile.resolve(".local/share");
        return userData.resolve("LumiVault/data/lumivault.db");
    }

    private String run(Path workingDirectory, String input, String... arguments) throws Exception {
        Path profile = sandbox.resolve("perfil temporal");
        List<String> command = new ArrayList<>(List.of(
            Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-Duser.home=" + profile, "-Duser.language=en", "-Duser.country=US", "-Dfile.encoding=UTF-8",
            "-cp", System.getProperty("lumivault.testClasspath")));
        command.addAll(List.of(arguments));
        Path output = Files.createTempFile(sandbox, "console-", ".txt");
        var builder = new ProcessBuilder(command).directory(workingDirectory.toFile())
            .redirectErrorStream(true).redirectOutput(output.toFile());
        builder.environment().put("LOCALAPPDATA", profile.toString());
        Process process = builder.start();
        try {
            try (var stdin = process.getOutputStream()) {
                stdin.write(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            assertThat(process.waitFor(20, TimeUnit.SECONDS)).isTrue();
            return Files.readString(output);
        } finally {
            process.destroyForcibly();
        }
    }
}
