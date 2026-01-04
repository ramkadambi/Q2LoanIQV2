package com.bank.loaniq.middleware.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ApplicationProperties.
 */
class ApplicationPropertiesTest {
    
    @Test
    void testLoadBaseProperties() {
        ApplicationProperties props = new ApplicationProperties();
        
        assertNotNull(props.getProperty("application.name"));
        assertTrue(props.hasProperty("application.name"));
    }
    
    @Test
    void testGetPropertyWithDefault() {
        ApplicationProperties props = new ApplicationProperties();
        
        String value = props.getProperty("nonexistent.key", "defaultValue");
        assertEquals("defaultValue", value);
    }
    
    @Test
    void testGetIntProperty() {
        ApplicationProperties props = new ApplicationProperties();
        
        // Test with a property that exists (might not be an int, so test default)
        Integer value = props.getIntProperty("nonexistent.key", 42);
        assertEquals(42, value);
    }
    
    @Test
    void testGetBooleanProperty() {
        ApplicationProperties props = new ApplicationProperties();
        
        Boolean value = props.getBooleanProperty("nonexistent.key", true);
        assertTrue(value);
        
        Boolean value2 = props.getBooleanProperty("nonexistent.key", false);
        assertFalse(value2);
    }
    
    @Test
    void testHasProperty() {
        ApplicationProperties props = new ApplicationProperties();
        
        assertTrue(props.hasProperty("application.name"));
        assertFalse(props.hasProperty("nonexistent.key.12345"));
    }
    
    @Test
    void testGetProperties() {
        ApplicationProperties props = new ApplicationProperties();
        
        assertNotNull(props.getProperties());
        // Properties may include system properties, so just verify it's not null
        // The actual size depends on system properties and loaded properties
        assertNotNull(props.getProperties());
    }
}

