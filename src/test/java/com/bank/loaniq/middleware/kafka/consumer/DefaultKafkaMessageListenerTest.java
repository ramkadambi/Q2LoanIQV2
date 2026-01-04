package com.bank.loaniq.middleware.kafka.consumer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DefaultKafkaMessageListener.
 */
class DefaultKafkaMessageListenerTest {
    
    @Test
    void testOnMessage() {
        DefaultKafkaMessageListener listener = new DefaultKafkaMessageListener();
        
        String payload = "Test message";
        String topic = "test.topic";
        String key = "KEY-001";
        
        // Should not throw exception
        assertDoesNotThrow(() -> {
            listener.onMessage(topic, payload, key, 0, 100L);
        });
    }
    
    @Test
    void testOnMessageWithNullPayload() {
        DefaultKafkaMessageListener listener = new DefaultKafkaMessageListener();
        
        // Should handle null payload gracefully
        assertDoesNotThrow(() -> {
            listener.onMessage("test.topic", null, "KEY-001", 0, 100L);
        });
    }
    
    @Test
    void testOnError() {
        DefaultKafkaMessageListener listener = new DefaultKafkaMessageListener();
        
        Exception error = new RuntimeException("Test error");
        
        // Should not throw exception
        assertDoesNotThrow(() -> {
            listener.onError(error);
        });
    }
}

