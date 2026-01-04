package com.bank.loaniq.middleware.mq.producer;

import com.bank.loaniq.middleware.config.ApplicationProperties;
import com.bank.loaniq.middleware.config.MqConfig;
import com.bank.loaniq.middleware.mq.connection.MqConnectionManager;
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
import static org.mockito.Mockito.*;

/**
 * Unit tests for MqProducerService.
 */
class MqProducerServiceTest {
    
    private static EntityManager entityManager;
    private static MessageRepository messageRepository;
    private MqConnectionManager connectionManager;
    private MqConfig mqConfig;
    private MqProducerService producerService;
    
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
        ApplicationProperties appProps = new ApplicationProperties("test");
        mqConfig = new MqConfig(appProps);
        connectionManager = mock(MqConnectionManager.class);
        when(connectionManager.isConnected()).thenReturn(true);
        when(connectionManager.connect()).thenReturn(true);
        
        producerService = new MqProducerService(connectionManager, mqConfig, messageRepository);
        
        entityManager.getTransaction().begin();
        entityManager.createNativeQuery("DELETE FROM message_state").executeUpdate();
        entityManager.getTransaction().commit();
    }
    
    @Test
    void testMqProducerServiceCreation() {
        assertNotNull(producerService);
        assertFalse(producerService.isStarted());
    }
    
    @Test
    void testStartAndStop() {
        producerService.start();
        assertTrue(producerService.isStarted());
        
        producerService.stop();
        assertFalse(producerService.isStarted());
    }
    
    @Test
    void testPublishMessageWithoutStart() {
        MessageEntity message = createTestMessage();
        
        assertThrows(MqProducerException.class, () -> {
            producerService.publishMessage(message);
        });
    }
    
    @Test
    void testPublishMessageWithNullEntity() {
        producerService.start();
        
        assertThrows(MqProducerException.class, () -> {
            producerService.publishMessage(null);
        });
    }
    
    @Test
    void testPublishMessageWithoutTranslatedPayload() {
        producerService.start();
        MessageEntity message = createTestMessage();
        message.setTranslatedPayload(null);
        message = messageRepository.save(message);
        final MessageEntity finalMessage = message;
        
        assertThrows(MqProducerException.class, () -> {
            producerService.publishMessage(finalMessage);
        });
    }
    
    @Test
    void testPublishMessageWithEmptyTranslatedPayload() {
        producerService.start();
        MessageEntity message = createTestMessage();
        message.setTranslatedPayload("");
        message = messageRepository.save(message);
        final MessageEntity finalMessage = message;
        
        assertThrows(MqProducerException.class, () -> {
            producerService.publishMessage(finalMessage);
        });
    }
    
    @Test
    void testPublishMessageSuccess() throws MqProducerException {
        producerService.start();
        MessageEntity message = createTestMessage();
        message.setState(MessageState.TRANSLATED);
        message.setTranslatedPayload("{\"loanId\": \"LOAN-123\"}");
        message = messageRepository.save(message);
        UUID messageId = message.getMessageId();
        
        // Publish (will succeed as it's a placeholder implementation)
        producerService.publishMessage(message);
        
        // Verify state is updated to SENT
        Optional<MessageEntity> updated = messageRepository.findById(messageId);
        assertTrue(updated.isPresent());
        assertEquals(MessageState.SENT, updated.get().getState());
    }
    
    @Test
    void testAcknowledgeDelivery() {
        MessageEntity message = createTestMessage();
        message.setState(MessageState.SENT);
        message = messageRepository.save(message);
        UUID messageId = message.getMessageId();
        
        producerService.acknowledgeDelivery(messageId);
        
        Optional<MessageEntity> updated = messageRepository.findById(messageId);
        assertTrue(updated.isPresent());
        assertEquals(MessageState.ACKNOWLEDGED, updated.get().getState());
    }
    
    @Test
    void testStopWhenNotStarted() {
        assertDoesNotThrow(() -> {
            producerService.stop();
        });
    }
    
    // Helper method
    private MessageEntity createTestMessage() {
        MessageEntity message = new MessageEntity();
        message.setSourceSystem("Kafka");
        message.setState(MessageState.RECEIVED);
        message.setOriginalPayload("<?xml version=\"1.0\"?><PACS008>Test</PACS008>");
        message.setDirection(Direction.INBOUND);
        message.setCorrelationId("CORR-001");
        return message;
    }
}

