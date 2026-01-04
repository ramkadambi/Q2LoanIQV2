package com.bank.loaniq.middleware.persistence.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MessageEntity.
 */
class MessageEntityTest {
    
    @Test
    void testMessageEntityCreation() {
        MessageEntity message = new MessageEntity();
        message.setSourceSystem("MQ");
        message.setState(MessageState.RECEIVED);
        message.setOriginalPayload("Test payload");
        message.setDirection(Direction.OUTBOUND);
        
        assertEquals("MQ", message.getSourceSystem());
        assertEquals(MessageState.RECEIVED, message.getState());
        assertEquals("Test payload", message.getOriginalPayload());
        assertEquals(Direction.OUTBOUND, message.getDirection());
    }
    
    @Test
    void testMessageEntityConstructor() {
        MessageEntity message = new MessageEntity(
            "Kafka",
            MessageState.TRANSLATED,
            "Original payload",
            Direction.INBOUND
        );
        
        assertEquals("Kafka", message.getSourceSystem());
        assertEquals(MessageState.TRANSLATED, message.getState());
        assertEquals("Original payload", message.getOriginalPayload());
        assertEquals(Direction.INBOUND, message.getDirection());
        assertEquals(0, message.getRetryCount());
    }
    
    @Test
    void testMessageEntityEqualsAndHashCode() {
        UUID id = UUID.randomUUID();
        
        MessageEntity message1 = new MessageEntity();
        message1.setMessageId(id);
        
        MessageEntity message2 = new MessageEntity();
        message2.setMessageId(id);
        
        MessageEntity message3 = new MessageEntity();
        message3.setMessageId(UUID.randomUUID());
        
        assertEquals(message1, message2);
        assertNotEquals(message1, message3);
        assertEquals(message1.hashCode(), message2.hashCode());
    }
    
    @Test
    void testMessageEntityToString() {
        MessageEntity message = new MessageEntity();
        message.setMessageId(UUID.randomUUID());
        message.setCorrelationId("CORR-123");
        message.setSourceSystem("MQ");
        message.setState(MessageState.RECEIVED);
        message.setDirection(Direction.OUTBOUND);
        
        String toString = message.toString();
        
        assertTrue(toString.contains("MessageEntity"));
        assertTrue(toString.contains("RECEIVED"));
        assertTrue(toString.contains("OUTBOUND"));
    }
    
    @Test
    void testMessageStateEnum() {
        assertEquals(MessageState.RECEIVED, MessageState.valueOf("RECEIVED"));
        assertEquals(MessageState.TRANSLATED, MessageState.valueOf("TRANSLATED"));
        assertEquals(MessageState.SENT, MessageState.valueOf("SENT"));
        assertEquals(MessageState.ACKNOWLEDGED, MessageState.valueOf("ACKNOWLEDGED"));
        assertEquals(MessageState.FAILED, MessageState.valueOf("FAILED"));
    }
    
    @Test
    void testDirectionEnum() {
        assertEquals(Direction.OUTBOUND, Direction.valueOf("OUTBOUND"));
        assertEquals(Direction.INBOUND, Direction.valueOf("INBOUND"));
    }
    
    @Test
    void testSettersAndGetters() {
        MessageEntity message = new MessageEntity();
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        
        message.setMessageId(id);
        message.setCorrelationId("CORR-123");
        message.setTranslatedPayload("Translated payload");
        message.setProcessedAt(now);
        message.setRetryCount(3);
        message.setErrorDetails("Error occurred");
        
        assertEquals(id, message.getMessageId());
        assertEquals("CORR-123", message.getCorrelationId());
        assertEquals("Translated payload", message.getTranslatedPayload());
        assertEquals(now, message.getProcessedAt());
        assertEquals(3, message.getRetryCount());
        assertEquals("Error occurred", message.getErrorDetails());
    }
}

