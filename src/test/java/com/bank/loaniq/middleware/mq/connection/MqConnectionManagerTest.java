package com.bank.loaniq.middleware.mq.connection;

import com.bank.loaniq.middleware.config.ApplicationProperties;
import com.bank.loaniq.middleware.config.MqConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MqConnectionManager.
 */
class MqConnectionManagerTest {
    
    @Test
    void testMqConnectionManagerCreation() {
        ApplicationProperties props = new ApplicationProperties();
        MqConfig mqConfig = new MqConfig(props);
        MqConnectionManager manager = new MqConnectionManager(mqConfig);
        
        assertNotNull(manager);
        assertNotNull(manager.getMqConfig());
        assertEquals(mqConfig, manager.getMqConfig());
    }
    
    @Test
    void testIsConnectedInitialState() {
        ApplicationProperties props = new ApplicationProperties();
        MqConfig mqConfig = new MqConfig(props);
        MqConnectionManager manager = new MqConnectionManager(mqConfig);
        
        // Initially not connected (since actual MQ connection is not implemented)
        assertFalse(manager.isConnected());
    }
    
    @Test
    void testDisconnectWhenNotConnected() {
        ApplicationProperties props = new ApplicationProperties();
        MqConfig mqConfig = new MqConfig(props);
        MqConnectionManager manager = new MqConnectionManager(mqConfig);
        
        // Should not throw exception
        assertDoesNotThrow(() -> manager.disconnect());
    }
    
    @Test
    void testGetMqConfig() {
        ApplicationProperties props = new ApplicationProperties();
        MqConfig mqConfig = new MqConfig(props);
        MqConnectionManager manager = new MqConnectionManager(mqConfig);
        
        assertEquals(mqConfig, manager.getMqConfig());
    }
}

