package com.bank.loaniq.middleware.mq.consumer;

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
 * Unit tests for MqMessageHandler.
 */
class MqMessageHandlerTest {
    
    private static EntityManager entityManager;
    private static MessageRepository messageRepository;
    private static MqMessageHandler messageHandler;
    
    @BeforeAll
    static void setUpAll() {
        // Initialize with H2 in-memory database
        Map<String, String> properties = Map.of(
            "db.url", "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
            "db.driver", "org.h2.Driver",
            "db.username", "sa",
            "db.password", ""
        );
        PersistenceConfig.initialize(properties);
        entityManager = PersistenceConfig.createEntityManager();
        messageRepository = new MessageRepositoryImpl(entityManager);
        messageHandler = new MqMessageHandler(messageRepository);
        
        // Create schema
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
        // Clean up before each test
        entityManager.getTransaction().begin();
        entityManager.createNativeQuery("DELETE FROM message_state").executeUpdate();
        entityManager.getTransaction().commit();
    }
    
    @Test
    void testHandleValidMessage() throws MessageValidationException {
        String payload = "<?xml version=\"1.0\"?><LoanIQMessage><LoanId>12345</LoanId></LoanIQMessage>";
        String messageId = "MSG-001";
        String correlationId = "CORR-001";
        
        MessageEntity saved = messageHandler.handleMessage(payload, messageId, correlationId);
        
        assertNotNull(saved);
        assertNotNull(saved.getMessageId());
        assertEquals(MessageState.RECEIVED, saved.getState());
        assertEquals(Direction.OUTBOUND, saved.getDirection());
        assertEquals("MQ", saved.getSourceSystem());
        assertEquals(payload, saved.getOriginalPayload());
        assertEquals(correlationId, saved.getCorrelationId());
    }
    
    @Test
    void testHandleMessageWithoutCorrelationId() throws MessageValidationException {
        String payload = "Test message payload";
        String messageId = "MSG-002";
        
        MessageEntity saved = messageHandler.handleMessage(payload, messageId, null);
        
        assertNotNull(saved);
        assertNotNull(saved.getCorrelationId());
        assertTrue(saved.getCorrelationId().startsWith("MQ-"));
    }
    
    @Test
    void testHandleNullMessage() {
        assertThrows(MessageValidationException.class, () -> {
            messageHandler.handleMessage(null, "MSG-003", "CORR-003");
        });
    }
    
    @Test
    void testHandleEmptyMessage() {
        assertThrows(MessageValidationException.class, () -> {
            messageHandler.handleMessage("", "MSG-004", "CORR-004");
        });
    }
    
    @Test
    void testHandleWhitespaceOnlyMessage() {
        assertThrows(MessageValidationException.class, () -> {
            messageHandler.handleMessage("   ", "MSG-005", "CORR-005");
        });
    }
    
    @Test
    void testHandleError() {
        String payload = "Test payload";
        Exception error = new RuntimeException("Test error");
        
        MessageEntity errorEntity = messageHandler.handleError(payload, error);
        
        assertNotNull(errorEntity);
        assertEquals(MessageState.FAILED, errorEntity.getState());
        assertNotNull(errorEntity.getErrorDetails());
        assertTrue(errorEntity.getErrorDetails().contains("Test error"));
    }
    
    @Test
    void testHandleErrorWithNullPayload() {
        Exception error = new RuntimeException("Test error");
        
        MessageEntity errorEntity = messageHandler.handleError(null, error);
        
        assertNotNull(errorEntity);
        assertEquals(MessageState.FAILED, errorEntity.getState());
        assertNotNull(errorEntity.getOriginalPayload());
    }
    
    @Test
    void testMessageIsPersisted() throws MessageValidationException {
        String payload = "Test message";
        MessageEntity saved = messageHandler.handleMessage(payload, "MSG-006", "CORR-006");
        
        Optional<MessageEntity> found = messageRepository.findById(saved.getMessageId());
        assertTrue(found.isPresent());
        assertEquals(saved.getMessageId(), found.get().getMessageId());
    }
}

