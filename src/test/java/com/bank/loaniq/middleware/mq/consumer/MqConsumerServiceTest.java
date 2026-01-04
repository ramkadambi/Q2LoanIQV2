package com.bank.loaniq.middleware.mq.consumer;

import com.bank.loaniq.middleware.config.ApplicationProperties;
import com.bank.loaniq.middleware.config.MqConfig;
import com.bank.loaniq.middleware.mq.connection.MqConnectionManager;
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
 * Unit tests for MqConsumerService.
 */
class MqConsumerServiceTest {
    
    private static EntityManager entityManager;
    private static MessageRepository messageRepository;
    private static MqMessageHandler messageHandler;
    private static MqConnectionManager connectionManager;
    private static MqConfig mqConfig;
    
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
        messageHandler = new MqMessageHandler(messageRepository);
        
        // Initialize MQ config and connection manager
        ApplicationProperties appProps = new ApplicationProperties("test");
        mqConfig = new MqConfig(appProps);
        connectionManager = new MqConnectionManager(mqConfig);
    }
    
    @AfterAll
    static void tearDownAll() {
        if (entityManager != null && entityManager.isOpen()) {
            entityManager.close();
        }
        PersistenceConfig.close();
    }
    
    @Test
    void testMqConsumerServiceCreation() {
        MqMessageListener listener = new DefaultMqMessageListener();
        MqConsumerService service = new MqConsumerService(
            connectionManager, mqConfig, messageHandler, listener
        );
        
        assertNotNull(service);
        assertFalse(service.isRunning());
    }
    
    @Test
    void testStartAndStop() throws InterruptedException {
        MqMessageListener listener = new DefaultMqMessageListener();
        MqConsumerService service = new MqConsumerService(
            connectionManager, mqConfig, messageHandler, listener
        );
        
        // Start service
        service.start();
        
        // Give it a moment to start
        Thread.sleep(100);
        
        // Note: Since MQ connection is not actually established (placeholder),
        // the service may not be fully running, but start() should not throw
        assertDoesNotThrow(() -> service.start()); // Starting again should be safe
        
        // Stop service
        service.stop();
        
        // Give it a moment to stop
        Thread.sleep(100);
        
        assertFalse(service.isRunning());
    }
    
    @Test
    void testProcessMessage() {
        MqMessageListener listener = new DefaultMqMessageListener();
        MqConsumerService service = new MqConsumerService(
            connectionManager, mqConfig, messageHandler, listener
        );
        
        String payload = "Test message payload";
        String messageId = "MSG-001";
        String correlationId = "CORR-001";
        
        // Process message should not throw exception
        assertDoesNotThrow(() -> {
            service.processMessage(payload, messageId, correlationId);
        });
    }
    
    @Test
    void testProcessInvalidMessage() {
        MqMessageListener listener = new DefaultMqMessageListener();
        MqConsumerService service = new MqConsumerService(
            connectionManager, mqConfig, messageHandler, listener
        );
        
        // Process invalid message (null) should handle error gracefully
        assertDoesNotThrow(() -> {
            service.processMessage(null, "MSG-002", "CORR-002");
        });
    }
}

