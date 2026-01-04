package com.bank.loaniq.middleware.mq.consumer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DefaultMqMessageListener.
 */
class DefaultMqMessageListenerTest {
    
    @Test
    void testOnMessage() {
        DefaultMqMessageListener listener = new DefaultMqMessageListener();
        
        String payload = "Test message";
        String messageId = "MSG-001";
        String correlationId = "CORR-001";
        
        // Should not throw exception
        assertDoesNotThrow(() -> {
            listener.onMessage(payload, messageId, correlationId);
        });
    }
    
    @Test
    void testOnMessageWithNullPayload() {
        DefaultMqMessageListener listener = new DefaultMqMessageListener();
        
        // Should handle null payload gracefully
        assertDoesNotThrow(() -> {
            listener.onMessage(null, "MSG-002", "CORR-002");
        });
    }
    
    @Test
    void testOnError() {
        DefaultMqMessageListener listener = new DefaultMqMessageListener();
        
        Exception error = new RuntimeException("Test error");
        
        // Should not throw exception
        assertDoesNotThrow(() -> {
            listener.onError(error);
        });
    }
}

