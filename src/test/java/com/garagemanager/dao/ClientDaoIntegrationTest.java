package com.garagemanager.dao;

import com.garagemanager.model.Client;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests JDBC reels contre un PostgreSQL ephemere, jamais contre Supabase. */
@Testcontainers
class ClientDaoIntegrationTest {

    @SuppressWarnings("resource")
    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("garagemanager_test")
                    .withUsername("postgres")
                    .withPassword("postgres_test_password")
                    .withInitScript("db/integration-test-init.sql");

    private final ClientDao dao = new ClientDao();

    @BeforeAll
    static void configureDatabase() {
        // Database lit ces proprietes au premier getConnection().
        System.setProperty("garagemanager.db.url", POSTGRES.getJdbcUrl());
        System.setProperty("garagemanager.db.user", "garage_test");
        System.setProperty("garagemanager.db.password", "garage_test_password");
    }

    @AfterAll
    static void clearDatabaseOverrides() {
        System.clearProperty("garagemanager.db.url");
        System.clearProperty("garagemanager.db.user");
        System.clearProperty("garagemanager.db.password");
    }

    @BeforeEach
    void cleanTables() throws SQLException {
        // Nettoyage via le compte admin du conteneur, limite a cette base jetable.
        try (Connection cn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             PreparedStatement ps = cn.prepareStatement("TRUNCATE TABLE vehicles, clients RESTART IDENTITY CASCADE")) {
            ps.executeUpdate();
        }
    }

    @Test
    void daoShouldInsertSearchUpdateAndDeleteClient() throws SQLException {
        Client client = client("Integration Client", "0600000001", "integration@example.test");
        int id = dao.insert(client);
        assertTrue(id > 0);

        List<Client> found = dao.search("INTEGRATION");
        assertEquals(1, found.size());
        assertEquals(id, found.get(0).getId());
        assertEquals("Integration Client", found.get(0).getFullName());
        assertEquals("integration@example.test", found.get(0).getEmail());

        Client updated = found.get(0);
        updated.setFullName("Updated Integration Client");
        updated.setPhone("0600000002");
        updated.setEmail("updated@example.test");
        updated.setAddress("Test address");
        dao.update(updated);

        Client reread = dao.search("updated@example.test").get(0);
        assertEquals("Updated Integration Client", reread.getFullName());
        assertEquals("0600000002", reread.getPhone());
        assertEquals("Test address", reread.getAddress());

        dao.delete(id);
        assertTrue(dao.search("updated@example.test").isEmpty());
    }

    @Test
    void searchShouldIncludeVehicleCountAndDatabaseShouldEnforceForeignKey() throws SQLException {
        int clientId = dao.insert(client("Vehicle Owner", "0600000003", "vehicle@example.test"));
        try (Connection cn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             PreparedStatement ps = cn.prepareStatement(
                     "INSERT INTO vehicles (client_id, plate, brand, model) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, clientId);
            ps.setString(2, "TEST-001");
            ps.setString(3, "Dacia");
            ps.setString(4, "Logan");
            ps.executeUpdate();
        }

        Client found = dao.search("Vehicle Owner").get(0);
        assertEquals(1, found.getVehicleCount());
        assertThrows(SQLException.class, () -> dao.delete(clientId),
                "La cle etrangere doit empecher la suppression d'un client avec vehicule.");

        try (Connection cn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             PreparedStatement ps = cn.prepareStatement("SELECT COUNT(*) FROM clients WHERE id = ?")) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
        }
    }

    private static Client client(String name, String phone, String email) {
        Client client = new Client();
        client.setFullName(name);
        client.setPhone(phone);
        client.setEmail(email);
        client.setAddress("Initial address");
        return client;
    }
}
