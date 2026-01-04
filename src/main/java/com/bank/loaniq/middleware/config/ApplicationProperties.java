package com.bank.loaniq.middleware.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.Properties;

/**
 * Application configuration properties loader.
 * 
 * Loads configuration from application.properties files with support for
 * environment-specific overrides (dev, test, prod).
 */
public class ApplicationProperties {
    
    private static final Logger logger = LoggerFactory.getLogger(ApplicationProperties.class);
    private static final String BASE_PROPERTIES = "application.properties";
    
    private final Properties properties;
    
    public ApplicationProperties() {
        this(null);
    }
    
    public ApplicationProperties(String environment) {
        this.properties = loadProperties(environment);
    }
    
    /**
     * Load properties from application.properties and environment-specific override.
     * 
     * @param environment Environment name (dev, test, prod, or null for base)
     * @return Properties object with all configuration
     */
    private Properties loadProperties(String environment) {
        Properties props = new Properties();
        
        // Load base properties
        loadPropertiesFile(props, BASE_PROPERTIES);
        
        // Load environment-specific overrides if specified
        if (environment != null && !environment.isEmpty()) {
            String envProperties = "application-" + environment + ".properties";
            loadPropertiesFile(props, envProperties);
        }
        
        // Override with system properties and environment variables
        props.putAll(System.getProperties());
        
        // Override with environment variables (convert to property format)
        System.getenv().forEach((key, value) -> {
            String propKey = key.toLowerCase().replace("_", ".");
            props.setProperty(propKey, value);
        });
        
        logger.info("Loaded configuration for environment: {}", environment != null ? environment : "default");
        return props;
    }
    
    private void loadPropertiesFile(Properties props, String filename) {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(filename)) {
            if (inputStream != null) {
                props.load(inputStream);
                logger.debug("Loaded properties from: {}", filename);
            } else {
                logger.warn("Properties file not found: {}", filename);
            }
        } catch (Exception e) {
            logger.error("Error loading properties file: {}", filename, e);
        }
    }
    
    /**
     * Get property value as String.
     * 
     * @param key Property key
     * @return Property value or null if not found
     */
    public String getProperty(String key) {
        return properties.getProperty(key);
    }
    
    /**
     * Get property value as String with default value.
     * 
     * @param key Property key
     * @param defaultValue Default value if key not found
     * @return Property value or defaultValue
     */
    public String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }
    
    /**
     * Get property value as Integer.
     * 
     * @param key Property key
     * @return Property value as Integer or null if not found/invalid
     */
    public Integer getIntProperty(String key) {
        String value = getProperty(key);
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            logger.warn("Invalid integer value for property {}: {}", key, value);
            return null;
        }
    }
    
    /**
     * Get property value as Integer with default value.
     * 
     * @param key Property key
     * @param defaultValue Default value if key not found/invalid
     * @return Property value as Integer or defaultValue
     */
    public Integer getIntProperty(String key, Integer defaultValue) {
        Integer value = getIntProperty(key);
        return value != null ? value : defaultValue;
    }
    
    /**
     * Get property value as Long.
     * 
     * @param key Property key
     * @return Property value as Long or null if not found/invalid
     */
    public Long getLongProperty(String key) {
        String value = getProperty(key);
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            logger.warn("Invalid long value for property {}: {}", key, value);
            return null;
        }
    }
    
    /**
     * Get property value as Long with default value.
     * 
     * @param key Property key
     * @param defaultValue Default value if key not found/invalid
     * @return Property value as Long or defaultValue
     */
    public Long getLongProperty(String key, Long defaultValue) {
        Long value = getLongProperty(key);
        return value != null ? value : defaultValue;
    }
    
    /**
     * Get property value as Boolean.
     * 
     * @param key Property key
     * @return Property value as Boolean or false if not found/invalid
     */
    public Boolean getBooleanProperty(String key) {
        return getBooleanProperty(key, false);
    }
    
    /**
     * Get property value as Boolean with default value.
     * 
     * @param key Property key
     * @param defaultValue Default value if key not found/invalid
     * @return Property value as Boolean or defaultValue
     */
    public Boolean getBooleanProperty(String key, Boolean defaultValue) {
        String value = getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }
    
    /**
     * Get all properties.
     * 
     * @return Properties object
     */
    public Properties getProperties() {
        return new Properties(properties);
    }
    
    /**
     * Check if a property exists.
     * 
     * @param key Property key
     * @return true if property exists, false otherwise
     */
    public boolean hasProperty(String key) {
        return properties.containsKey(key);
    }
}

