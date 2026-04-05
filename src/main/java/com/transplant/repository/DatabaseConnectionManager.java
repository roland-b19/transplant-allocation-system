package com.transplant.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnectionManager {
    private String databaseUrl = "jdbc:sqlite:transplant_system.db";
    private static DatabaseConnectionManager instance;

    private DatabaseConnectionManager() {
        // Private constructor for singleton
    }

    public static synchronized DatabaseConnectionManager getInstance() {
        if (instance == null) {
            instance = new DatabaseConnectionManager();
        }
        return instance;
    }

    public void setDatabaseUrl(String newUrl) {
        this.databaseUrl = newUrl;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(databaseUrl);
    }

    public void initializeSchema() {
        String[] queries = {
            "CREATE TABLE IF NOT EXISTS hospitals (id TEXT PRIMARY KEY, name TEXT NOT NULL, region TEXT NOT NULL, latitude REAL, longitude REAL, has_heliport INTEGER NOT NULL DEFAULT 0);",
            "CREATE TABLE IF NOT EXISTS patients (id TEXT PRIMARY KEY, name TEXT NOT NULL, blood_type TEXT NOT NULL, region TEXT NOT NULL, required_organ_type TEXT NOT NULL, urgency_score INTEGER NOT NULL, time_waiting_days INTEGER NOT NULL, hospital_id TEXT);",
            "CREATE TABLE IF NOT EXISTS donors (id TEXT PRIMARY KEY, name TEXT NOT NULL, blood_type TEXT NOT NULL, region TEXT NOT NULL, cause_of_death TEXT);",
            "CREATE TABLE IF NOT EXISTS organs (id TEXT PRIMARY KEY, donor_id TEXT NOT NULL, organ_type TEXT NOT NULL, origin_hospital_id TEXT NOT NULL, extraction_timestamp TEXT NOT NULL);"
        };

        try (Connection conn = getConnection();
            Statement stmt = conn.createStatement()) {
            for (String q : queries) {
                stmt.execute(q);
            }
        } catch (SQLException e) {
            System.err.println("Failed to initialize database schema: " + e.getMessage());
        }
    }

    public void resetDatabase() {
        String[] queries = {
            "DELETE FROM hospitals;",
            "DELETE FROM patients;",
            "DELETE FROM donors;",
            "DELETE FROM organs;"
        };
        try (Connection conn = getConnection();
            Statement stmt = conn.createStatement()) {
            for (String q : queries) {
                stmt.execute(q);
            }
        } catch (SQLException e) {
            System.err.println("Failed to reset database: " + e.getMessage());
        }
    }
}
