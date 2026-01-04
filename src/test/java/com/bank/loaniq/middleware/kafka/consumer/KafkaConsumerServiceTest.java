package com.bank.loaniq.middleware.kafka.consumer;

import com.bank.loaniq.middleware.config.ApplicationProperties;
import com.bank.loaniq.middleware.config.KafkaConfig;
import com.bank.loaniq.middleware.kafka.config.KafkaConnectionManager;
import com.bank.loaniq.middleware.persistence.config.PersistenceConfig;
import com.bank.loaniq.middleware.persistence.repository.MessageRepository;
import com.bank.loaniq.middleware.persistence.repository.MessageRepositoryImpl;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for KafkaConsumerService.
 */
class KafkaConsumerServiceTest {
    
    private static EntityManager entityManager;
    private static MessageRepository messageRepository;
    private static KafkaConnectionManager connectionManager;
    private static KafkaConfig kafkaConfig;
    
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
        
        ApplicationProperties appProps = new ApplicationProperties("test");
        kafkaConfig = new KafkaConfig(appProps);
        connectionManager = new KafkaConnectionManager(kafkaConfig);
    }
    
    @AfterAll
    static void tearDownAll() {
        if (entityManager != null && entityManager.isOpen()) {
            entityManager.close();
        }
        PersistenceConfig.close();
    }
    
    @Test
    void testKafkaConsumerServiceCreation() {
        KafkaMessageHandler handler = new KafkaMessageHandler(messageRepository);
        KafkaMessageListener listener = new DefaultKafkaMessageListener();
        KafkaConsumerService service = new KafkaConsumerService(
            connectionManager, kafkaConfig, handler, listener
        );
        
        assertNotNull(service);
        assertFalse(service.isRunning());
    }
    
    @Test
    void testStopWhenNotStarted() {
        KafkaMessageHandler handler = new KafkaMessageHandler(messageRepository);
        KafkaMessageListener listener = new DefaultKafkaMessageListener();
        KafkaConsumerService service = new KafkaConsumerService(
            connectionManager, kafkaConfig, handler, listener
        );
        
        // Should not throw exception
        assertDoesNotThrow(() -> service.stop());
    }
}

