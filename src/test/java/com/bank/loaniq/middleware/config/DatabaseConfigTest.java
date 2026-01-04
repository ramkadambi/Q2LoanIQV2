package com.bank.loaniq.middleware.config;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DatabaseConfig.
 */
class DatabaseConfigTest {
    
    @Test
    void testDatabaseConfigCreation() {
        ApplicationProperties props = new ApplicationProperties();
        DatabaseConfig dbConfig = new DatabaseConfig(props);
        
        assertNotNull(dbConfig.getUrl());
        assertNotNull(dbConfig.getDriver());
        assertNotNull(dbConfig.getUsername());
        assertTrue(dbConfig.getPoolInitialSize() > 0);
        assertTrue(dbConfig.getPoolMaxSize() > 0);
    }
    
    @Test
    void testToMap() {
        ApplicationProperties props = new ApplicationProperties();
        DatabaseConfig dbConfig = new DatabaseConfig(props);
        
        Map<String, String> configMap = dbConfig.toMap();
        
        assertNotNull(configMap);
        assertTrue(configMap.containsKey("db.url"));
        assertTrue(configMap.containsKey("db.driver"));
        assertTrue(configMap.containsKey("db.username"));
    }
    
    @Test
    void testDatabaseConfigToString() {
        ApplicationProperties props = new ApplicationProperties();
        DatabaseConfig dbConfig = new DatabaseConfig(props);
        
        String toString = dbConfig.toString();
        assertNotNull(toString);
        assertTrue(toString.contains("DatabaseConfig"));
    }
}

