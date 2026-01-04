package com.bank.loaniq.middleware.persistence.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Configuration class for JPA persistence.
 * 
 * Creates and manages EntityManagerFactory and EntityManager instances.
 * This is a simple configuration - in production, consider using a connection pool
 * and more sophisticated configuration management.
 */
public class PersistenceConfig {
    
    private static final Logger logger = LoggerFactory.getLogger(PersistenceConfig.class);
    private static final String PERSISTENCE_UNIT_NAME = "loaniq-middleware";
    
    private static EntityManagerFactory entityManagerFactory;
    
    /**
     * Initialize EntityManagerFactory with properties.
     * 
     * @param properties JPA properties (database URL, driver, etc.)
     */
    public static synchronized void initialize(Map<String, String> properties) {
        if (entityManagerFactory == null || !entityManagerFactory.isOpen()) {
            Map<String, String> jpaProperties = new HashMap<>();
            
            // Database connection properties
            jpaProperties.put("jakarta.persistence.jdbc.url", 
                properties.getOrDefault("db.url", "jdbc:h2:mem:loaniqdb"));
            jpaProperties.put("jakarta.persistence.jdbc.user", 
                properties.getOrDefault("db.username", "sa"));
            jpaProperties.put("jakarta.persistence.jdbc.password", 
                properties.getOrDefault("db.password", ""));
            jpaProperties.put("jakarta.persistence.jdbc.driver", 
                properties.getOrDefault("db.driver", "org.h2.Driver"));
            
            // Hibernate properties
            String dbDriver = properties.getOrDefault("db.driver", "org.h2.Driver");
            jpaProperties.put("hibernate.dialect", determineDialect(dbDriver));
            
            // For in-memory databases (like H2), use 'create' to create schema automatically
            // For production databases, use 'validate' and rely on Flyway migrations
            String dbUrl = properties.getOrDefault("db.url", "");
            if (dbUrl.contains(":mem:") || dbUrl.contains("jdbc:h2:mem")) {
                jpaProperties.put("hibernate.hbm2ddl.auto", "create");
            } else {
                jpaProperties.put("hibernate.hbm2ddl.auto", "validate");
            }
            
            jpaProperties.put("hibernate.show_sql", "false");
            jpaProperties.put("hibernate.format_sql", "true");
            
            // Connection pool properties (for production use a proper connection pool)
            jpaProperties.put("hibernate.connection.pool_size", 
                properties.getOrDefault("db.pool.max.size", "20"));
            
            entityManagerFactory = Persistence.createEntityManagerFactory(
                PERSISTENCE_UNIT_NAME, jpaProperties
            );
            
            logger.info("EntityManagerFactory initialized successfully");
        }
    }
    
    /**
     * Get EntityManagerFactory instance.
     * 
     * @return EntityManagerFactory
     */
    public static EntityManagerFactory getEntityManagerFactory() {
        if (entityManagerFactory == null) {
            throw new IllegalStateException("EntityManagerFactory not initialized. Call initialize() first.");
        }
        return entityManagerFactory;
    }
    
    /**
     * Create a new EntityManager instance.
     * 
     * @return EntityManager
     */
    public static EntityManager createEntityManager() {
        return getEntityManagerFactory().createEntityManager();
    }
    
    /**
     * Close EntityManagerFactory and release resources.
     */
    public static synchronized void close() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
            logger.info("EntityManagerFactory closed");
        }
    }
    
    /**
     * Determine Hibernate dialect based on database driver.
     * 
     * @param driverClassName database driver class name
     * @return Hibernate dialect class name
     */
    private static String determineDialect(String driverClassName) {
        if (driverClassName.contains("h2")) {
            return "org.hibernate.dialect.H2Dialect";
        } else if (driverClassName.contains("postgresql")) {
            return "org.hibernate.dialect.PostgreSQLDialect";
        } else if (driverClassName.contains("mysql")) {
            return "org.hibernate.dialect.MySQLDialect";
        } else {
            return "org.hibernate.dialect.H2Dialect"; // default
        }
    }
}

