package controller;

import database.DatabaseConnection;
import database.TestDatabaseConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.sql.Connection;
import java.sql.SQLException;

interface InventoryTestDatabase {
    @BeforeEach
    default void setUp() throws SQLException {
        TestDatabaseConnection.resetDatabase();
        Connection connection = TestDatabaseConnection.getTestConnection();
        DatabaseConnection.setTestConnection(connection);
    }

    @AfterEach
    default void tearDown() throws SQLException {
        DatabaseConnection.clearTestConnection();
        TestDatabaseConnection.closeTestConnection();
    }
}
