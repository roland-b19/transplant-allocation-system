package com.transplant.config;

import com.transplant.repository.DatabaseConnectionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DatabaseConfig {

    /** Creates the schema before any DAO receives the connection manager. */
    @Bean
    public DatabaseConnectionManager databaseConnectionManager() {
        DatabaseConnectionManager manager = DatabaseConnectionManager.getInstance();
        manager.initializeSchema();
        return manager;
    }
}
