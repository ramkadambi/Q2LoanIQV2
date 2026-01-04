package com.bank.loaniq.middleware.kafka.producer;

import com.bank.loaniq.middleware.config.ApplicationProperties;
import com.bank.loaniq.middleware.config.KafkaConfig;
import com.bank.loaniq.middleware.kafka.config.KafkaConnectionManager;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for KafkaProducerService.
 */
class KafkaProducerServiceTest {
    
    private static EntityManager entityManager;
    private static MessageRepository messageRepository;
    private static KafkaConnectionManager connectionManager;
    private static KafkaConfig kafkaConfig;
    private static KafkaProducerService producerService;
    
    @BeforeAll
    static void setUpAll() {
        // Initialize persistence
        Map<String, String> properties = Map.of(
            "db.url", "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
            "db.driver", "org.h2.Driver",
            "db.username", "sa",
            "db.password", ""
        );
        PersistenceConfig.initialize(properties);
        entityManager = PersistenceConfig.createEntityManager();
        messageRepository = new MessageRepositoryImpl(entityManager);
        
        // Initialize Kafka config and connection manager
        ApplicationProperties appProps = new ApplicationProperties("test");
        kafkaConfig = new KafkaConfig(appProps);
        connectionManager = new KafkaConnectionManager(kafkaConfig);
        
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
        if (producerService != null && producerService.isStarted()) {
            producerService.stop();
        }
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
        
        producerService = new KafkaProducerService(connectionManager, kafkaConfig, messageRepository);
    }
    
    @Test
    void testKafkaProducerServiceCreation() {
        assertNotNull(producerService);
        assertFalse(producerService.isStarted());
    }
    
    @Test
    void testStartAndStop() {
        // Note: start() may fail if Kafka is not available, but should not throw exception
        // The producer will be null if connection fails, so isStarted() will be false
        assertDoesNotThrow(() -> {
            producerService.start();
        });
        
        // Producer may or may not be started depending on Kafka availability
        // Just verify stop() doesn't throw exception
        assertDoesNotThrow(() -> {
            producerService.stop();
        });
        
        // After stop, should not be started
        assertFalse(producerService.isStarted());
    }
    
    @Test
    void testPublishMessageWithoutStart() {
        MessageEntity message = createTestMessage();
        
        assertThrows(KafkaProducerException.class, () -> {
            producerService.publishMessage(message);
        });
    }
    
    @Test
    void testPublishMessageWithNullEntity() {
        producerService.start();
        
        assertThrows(KafkaProducerException.class, () -> {
            producerService.publishMessage(null);
        });
    }
    
    @Test
    void testPublishMessageWithoutTranslatedPayload() {
        producerService.start();
        MessageEntity message = createTestMessage();
        message.setTranslatedPayload(null);
        
        assertThrows(KafkaProducerException.class, () -> {
            producerService.publishMessage(message);
        });
    }
    
    @Test
    void testPublishMessageWithEmptyTranslatedPayload() {
        producerService.start();
        MessageEntity message = createTestMessage();
        message.setTranslatedPayload("");
        
        assertThrows(KafkaProducerException.class, () -> {
            producerService.publishMessage(message);
        });
    }
    
    @Test
    void testStopWhenNotStarted() {
        // Should not throw exception
        assertDoesNotThrow(() -> {
            producerService.stop();
        });
    }
    
    // Helper method to create test messages
    private MessageEntity createTestMessage() {
        MessageEntity message = new MessageEntity();
        message.setSourceSystem("MQ");
        message.setState(MessageState.TRANSLATED);
        message.setOriginalPayload("Original payload");
        message.setTranslatedPayload("<?xml version=\"1.0\"?><PACS008>Translated payload</PACS008>");
        message.setDirection(Direction.OUTBOUND);
        message.setCorrelationId("CORR-001");
        return messageRepository.save(message);
    }
}

