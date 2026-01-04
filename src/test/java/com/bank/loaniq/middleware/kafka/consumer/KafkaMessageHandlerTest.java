package com.bank.loaniq.middleware.kafka.consumer;

import com.bank.loaniq.middleware.persistence.config.PersistenceConfig;
import com.bank.loaniq.middleware.persistence.entity.Direction;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;
import com.bank.loaniq.middleware.persistence.repository.MessageRepository;
import com.bank.loaniq.middleware.persistence.repository.MessageRepositoryImpl;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for KafkaMessageHandler.
 */
class KafkaMessageHandlerTest {
    
    private static EntityManager entityManager;
    private static MessageRepository messageRepository;
    private static KafkaMessageHandler messageHandler;
    
    @BeforeAll
    static void setUpAll() {
        Map<String, String> properties = Map.of(
            "db.url", "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
            "db.driver", "org.h2.Driver",
            "db.username", "sa",
            "db.password", ""
        );
        PersistenceConfig.initialize(properties);
        entityManager = PersistenceConfig.createEntityManager();
        messageRepository = new MessageRepositoryImpl(entityManager);
        messageHandler = new KafkaMessageHandler(messageRepository);
        
        entityManager.getTransaction().begin();
        entityManager.createNativeQuery(
            "CREATE TABLE IF NOT EXISTS message_state (" +
            "message_id UUID PRIMARY KEY, " +
            "correlation_id VARCHAR(100), " +
            "source_system VARCHAR(50) NOT NULL, " +
            "state VARCHAR(20) NOT NULL, " +
            "original_payload CLOB NOT NULL, " +
            "translated_payload CLOB, " +
            "direction VARCHAR(20) NOT NULL, " +
            "created_at TIMESTAMP NOT NULL, " +
            "updated_at TIMESTAMP, " +
            "processed_at TIMESTAMP, " +
            "retry_count INTEGER NOT NULL DEFAULT 0, " +
            "error_details CLOB)"
        ).executeUpdate();
        entityManager.getTransaction().commit();
    }
    
    @AfterAll
    static void tearDownAll() {
        if (entityManager != null && entityManager.isOpen()) {
            entityManager.close();
        }
        PersistenceConfig.close();
    }
    
    @BeforeEach
    void setUp() {
        entityManager.getTransaction().begin();
        entityManager.createNativeQuery("DELETE FROM message_state").executeUpdate();
        entityManager.getTransaction().commit();
    }
    
    @Test
    void testHandleValidMessage() throws MessageValidationException {
        String payload = "<?xml version=\"1.0\"?><PACS002>Test payload</PACS002>";
        String topic = "test.pacs.002";
        String key = "CORR-001";
        
        MessageEntity saved = messageHandler.handleMessage(topic, payload, key, 0, 100L);
        
        assertNotNull(saved);
        assertNotNull(saved.getMessageId());
        assertEquals(MessageState.RECEIVED, saved.getState());
        assertEquals(Direction.INBOUND, saved.getDirection());
        assertEquals("Kafka", saved.getSourceSystem());
        assertEquals(payload, saved.getOriginalPayload());
        assertEquals(key, saved.getCorrelationId());
    }
    
    @Test
    void testHandleMessageWithoutKey() throws MessageValidationException {
        String payload = "<?xml version=\"1.0\"?><PACS004>Test payload</PACS004>";
        String topic = "test.pacs.004";
        
        MessageEntity saved = messageHandler.handleMessage(topic, payload, null, 0, 100L);
        
        assertNotNull(saved);
        assertNotNull(saved.getCorrelationId());
        assertTrue(saved.getCorrelationId().startsWith("KAFKA-"));
    }
    
    @Test
    void testHandleNullMessage() {
        assertThrows(MessageValidationException.class, () -> {
            messageHandler.handleMessage("test.pacs.008", null, "KEY-001", 0, 100L);
        });
    }
    
    @Test
    void testHandleEmptyMessage() {
        assertThrows(MessageValidationException.class, () -> {
            messageHandler.handleMessage("test.pacs.008", "", "KEY-001", 0, 100L);
        });
    }
    
    @Test
    void testHandleError() {
        String payload = "Test payload";
        String topic = "test.pacs.008";
        Exception error = new RuntimeException("Test error");
        
        MessageEntity errorEntity = messageHandler.handleError(topic, payload, error);
        
        assertNotNull(errorEntity);
        assertEquals(MessageState.FAILED, errorEntity.getState());
        assertNotNull(errorEntity.getErrorDetails());
        assertTrue(errorEntity.getErrorDetails().contains("Test error"));
    }
    
    @Test
    void testMessageIsPersisted() throws MessageValidationException {
        String payload = "<?xml version=\"1.0\"?><PACS008>Test</PACS008>";
        MessageEntity saved = messageHandler.handleMessage("test.pacs.008", payload, "CORR-002", 0, 100L);
        
        Optional<MessageEntity> found = messageRepository.findById(saved.getMessageId());
        assertTrue(found.isPresent());
        assertEquals(saved.getMessageId(), found.get().getMessageId());
    }
}

