package view;

import javafx.application.Application;
import view.console.ConsoleApp;
import view.desktop.MainApp;
import database.DatabaseConnection;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Main entry point for the LumiVault application.
 * Launches either the JavaFX GUI or console application based on arguments.
 */
public class Main {
    
    public static void main(String[] args) {
        if (args.length == 1 && "--crear-catalogo".equals(args[0])) {
            try {
                DatabaseConnection.getInstance().createEmptyCatalog();
                System.out.println("Catálogo vacío creado.");
            } catch (IOException | SQLException e) {
                System.err.println("No se pudo crear el catálogo: " + e.getMessage());
                System.exit(1);
            }
            return;
        }
        // Check if console mode is requested
        if (args.length > 0 && "console".equals(args[0])) {
            ConsoleApp.main(args);
        } else {
            // Launch JavaFX application
            Application.launch(MainApp.class, args);
        }
    }
}
