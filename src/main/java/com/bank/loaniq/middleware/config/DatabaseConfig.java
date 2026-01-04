package com.bank.loaniq.middleware.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Database configuration class.
 * 
 * Holds configuration for database connections.
 */
public class DatabaseConfig {
    
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConfig.class);
    
    private final String url;
    private final String driver;
    private final String username;
    private final String password;
    private final int poolInitialSize;
    private final int poolMaxSize;
    
    public DatabaseConfig(ApplicationProperties properties) {
        this.url = properties.getProperty("db.url", "jdbc:h2:mem:loaniqdb");
        this.driver = properties.getProperty("db.driver", "org.h2.Driver");
        this.username = properties.getProperty("db.username", "sa");
        this.password = properties.getProperty("db.password", "");
        this.poolInitialSize = properties.getIntProperty("db.pool.initial.size", 5);
        this.poolMaxSize = properties.getIntProperty("db.pool.max.size", 20);
        
        logger.info("Database Configuration loaded: url={}, driver={}", url, driver);
    }
    
    public String getUrl() {
        return url;
    }
    
    public String getDriver() {
        return driver;
    }
    
    public String getUsername() {
        return username;
    }
    
    public String getPassword() {
        return password;
    }
    
    public int getPoolInitialSize() {
        return poolInitialSize;
    }
    
    public int getPoolMaxSize() {
        return poolMaxSize;
    }
    
    /**
     * Get database configuration as a map for JPA/Hibernate.
     * 
     * @return Map of database configuration properties
     */
    public Map<String, String> toMap() {
        Map<String, String> configMap = new HashMap<>();
        configMap.put("db.url", url);
        configMap.put("db.driver", driver);
        configMap.put("db.username", username);
        configMap.put("db.password", password);
        configMap.put("db.pool.initial.size", String.valueOf(poolInitialSize));
        configMap.put("db.pool.max.size", String.valueOf(poolMaxSize));
        return configMap;
    }
    
    @Override
    public String toString() {
        return "DatabaseConfig{" +
                "url='" + url + '\'' +
                ", driver='" + driver + '\'' +
                ", username='" + username + '\'' +
                ", poolMaxSize=" + poolMaxSize +
                '}';
    }
}

