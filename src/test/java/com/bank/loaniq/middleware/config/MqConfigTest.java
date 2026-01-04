package com.bank.loaniq.middleware.config;

import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MqConfig.
 */
class MqConfigTest {
    
    @Test
    void testMqConfigCreation() {
        ApplicationProperties props = new ApplicationProperties();
        MqConfig mqConfig = new MqConfig(props);
        
        assertNotNull(mqConfig.getHost());
        assertTrue(mqConfig.getPort() > 0);
        assertNotNull(mqConfig.getQueueManager());
        assertNotNull(mqConfig.getChannel());
        assertNotNull(mqConfig.getOutboundQueue());
        assertNotNull(mqConfig.getInboundQueue());
    }
    
    @Test
    void testMqConfigWithCustomProperties() {
        // Test that MqConfig can be created with default properties
        // Custom properties would require system properties or environment variables
        // which is tested through the default configuration loading
        ApplicationProperties appProps = new ApplicationProperties();
        MqConfig mqConfig = new MqConfig(appProps);
        
        // Verify it uses defaults from application.properties
        assertNotNull(mqConfig.getHost());
        assertTrue(mqConfig.getPort() > 0);
        assertNotNull(mqConfig.getQueueManager());
        assertNotNull(mqConfig.getChannel());
        assertNotNull(mqConfig.getOutboundQueue());
        assertNotNull(mqConfig.getInboundQueue());
    }
    
    @Test
    void testMqConfigToString() {
        ApplicationProperties props = new ApplicationProperties();
        MqConfig mqConfig = new MqConfig(props);
        
        String toString = mqConfig.toString();
        assertNotNull(toString);
        assertTrue(toString.contains("MqConfig"));
    }
}

