package com.bank.loaniq.middleware.kafka.config;

import com.bank.loaniq.middleware.config.ApplicationProperties;
import com.bank.loaniq.middleware.config.KafkaConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for KafkaConnectionManager.
 */
class KafkaConnectionManagerTest {
    
    @Test
    void testKafkaConnectionManagerCreation() {
        ApplicationProperties props = new ApplicationProperties("test");
        KafkaConfig kafkaConfig = new KafkaConfig(props);
        KafkaConnectionManager manager = new KafkaConnectionManager(kafkaConfig);
        
        assertNotNull(manager);
        assertNotNull(manager.getKafkaConfig());
        assertEquals(kafkaConfig, manager.getKafkaConfig());
    }
    
    @Test
    void testIsConnectedInitialState() {
        ApplicationProperties props = new ApplicationProperties("test");
        KafkaConfig kafkaConfig = new KafkaConfig(props);
        KafkaConnectionManager manager = new KafkaConnectionManager(kafkaConfig);
        
        // Initially not connected
        assertFalse(manager.isConnected());
    }
    
    @Test
    void testDisconnectWhenNotConnected() {
        ApplicationProperties props = new ApplicationProperties("test");
        KafkaConfig kafkaConfig = new KafkaConfig(props);
        KafkaConnectionManager manager = new KafkaConnectionManager(kafkaConfig);
        
        // Should not throw exception
        assertDoesNotThrow(() -> manager.disconnect());
    }
    
    @Test
    void testGetKafkaConfig() {
        ApplicationProperties props = new ApplicationProperties("test");
        KafkaConfig kafkaConfig = new KafkaConfig(props);
        KafkaConnectionManager manager = new KafkaConnectionManager(kafkaConfig);
        
        assertEquals(kafkaConfig, manager.getKafkaConfig());
    }
}

