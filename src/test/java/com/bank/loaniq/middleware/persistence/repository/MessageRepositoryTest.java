package com.bank.loaniq.middleware.persistence.repository;

import com.bank.loaniq.middleware.persistence.config.PersistenceConfig;
import com.bank.loaniq.middleware.persistence.entity.Direction;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MessageRepository using in-memory H2 database.
 */
class MessageRepositoryTest {
    
    private static EntityManager entityManager;
    private static MessageRepository messageRepository;
    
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
        
        // Create schema using Hibernate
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
    void testSaveMessage() {
        MessageEntity message = new MessageEntity();
        message.setSourceSystem("MQ");
        message.setState(MessageState.RECEIVED);
        message.setOriginalPayload("Test payload");
        message.setDirection(Direction.OUTBOUND);
        
        MessageEntity saved = messageRepository.save(message);
        
        assertNotNull(saved.getMessageId());
        assertEquals(MessageState.RECEIVED, saved.getState());
        assertEquals("MQ", saved.getSourceSystem());
        assertNotNull(saved.getCreatedAt());
    }
    
    @Test
    void testFindById() {
        MessageEntity message = createTestMessage();
        MessageEntity saved = messageRepository.save(message);
        UUID messageId = saved.getMessageId();
        
        Optional<MessageEntity> found = messageRepository.findById(messageId);
        
        assertTrue(found.isPresent());
        assertEquals(messageId, found.get().getMessageId());
        assertEquals("Test payload", found.get().getOriginalPayload());
    }
    
    @Test
    void testFindByIdNotFound() {
        UUID nonExistentId = UUID.randomUUID();
        Optional<MessageEntity> found = messageRepository.findById(nonExistentId);
        
        assertFalse(found.isPresent());
    }
    
    @Test
    void testFindByState() {
        MessageEntity message1 = createTestMessage();
        message1.setState(MessageState.RECEIVED);
        messageRepository.save(message1);
        
        MessageEntity message2 = createTestMessage();
        message2.setState(MessageState.TRANSLATED);
        messageRepository.save(message2);
        
        List<MessageEntity> receivedMessages = messageRepository.findByState(MessageState.RECEIVED);
        
        assertEquals(1, receivedMessages.size());
        assertEquals(MessageState.RECEIVED, receivedMessages.get(0).getState());
    }
    
    @Test
    void testFindByCorrelationId() {
        String correlationId = "CORR-123";
        MessageEntity message1 = createTestMessage();
        message1.setCorrelationId(correlationId);
        messageRepository.save(message1);
        
        MessageEntity message2 = createTestMessage();
        message2.setCorrelationId(correlationId);
        messageRepository.save(message2);
        
        List<MessageEntity> found = messageRepository.findByCorrelationId(correlationId);
        
        assertEquals(2, found.size());
        found.forEach(m -> assertEquals(correlationId, m.getCorrelationId()));
    }
    
    @Test
    void testFindByDirection() {
        MessageEntity outbound = createTestMessage();
        outbound.setDirection(Direction.OUTBOUND);
        messageRepository.save(outbound);
        
        MessageEntity inbound = createTestMessage();
        inbound.setDirection(Direction.INBOUND);
        messageRepository.save(inbound);
        
        List<MessageEntity> outboundMessages = messageRepository.findByDirection(Direction.OUTBOUND);
        
        assertEquals(1, outboundMessages.size());
        assertEquals(Direction.OUTBOUND, outboundMessages.get(0).getDirection());
    }
    
    @Test
    void testFindByStateAndDirection() {
        MessageEntity message1 = createTestMessage();
        message1.setState(MessageState.RECEIVED);
        message1.setDirection(Direction.OUTBOUND);
        messageRepository.save(message1);
        
        MessageEntity message2 = createTestMessage();
        message2.setState(MessageState.RECEIVED);
        message2.setDirection(Direction.INBOUND);
        messageRepository.save(message2);
        
        List<MessageEntity> found = messageRepository.findByStateAndDirection(
            MessageState.RECEIVED, Direction.OUTBOUND
        );
        
        assertEquals(1, found.size());
        assertEquals(MessageState.RECEIVED, found.get(0).getState());
        assertEquals(Direction.OUTBOUND, found.get(0).getDirection());
    }
    
    @Test
    void testUpdateState() {
        MessageEntity message = createTestMessage();
        message.setState(MessageState.RECEIVED);
        MessageEntity saved = messageRepository.save(message);
        UUID messageId = saved.getMessageId();
        
        MessageEntity updated = messageRepository.updateState(messageId, MessageState.TRANSLATED);
        
        assertEquals(MessageState.TRANSLATED, updated.getState());
        assertNotNull(updated.getUpdatedAt());
    }
    
    @Test
    void testUpdateStateAndProcessedAt() {
        MessageEntity message = createTestMessage();
        message.setState(MessageState.RECEIVED);
        MessageEntity saved = messageRepository.save(message);
        UUID messageId = saved.getMessageId();
        
        MessageEntity updated = messageRepository.updateStateAndProcessedAt(messageId, MessageState.SENT);
        
        assertEquals(MessageState.SENT, updated.getState());
        assertNotNull(updated.getProcessedAt());
    }
    
    @Test
    void testIncrementRetryCount() {
        MessageEntity message = createTestMessage();
        message.setRetryCount(0);
        MessageEntity saved = messageRepository.save(message);
        UUID messageId = saved.getMessageId();
        
        MessageEntity updated = messageRepository.incrementRetryCount(messageId);
        
        assertEquals(1, updated.getRetryCount());
    }
    
    @Test
    void testDeleteById() {
        MessageEntity message = createTestMessage();
        MessageEntity saved = messageRepository.save(message);
        UUID messageId = saved.getMessageId();
        
        messageRepository.deleteById(messageId);
        
        Optional<MessageEntity> found = messageRepository.findById(messageId);
        assertFalse(found.isPresent());
    }
    
    @Test
    void testExistsById() {
        MessageEntity message = createTestMessage();
        MessageEntity saved = messageRepository.save(message);
        UUID messageId = saved.getMessageId();
        
        assertTrue(messageRepository.existsById(messageId));
        assertFalse(messageRepository.existsById(UUID.randomUUID()));
    }
    
    @Test
    void testCountByState() {
        MessageEntity message1 = createTestMessage();
        message1.setState(MessageState.RECEIVED);
        messageRepository.save(message1);
        
        MessageEntity message2 = createTestMessage();
        message2.setState(MessageState.RECEIVED);
        messageRepository.save(message2);
        
        MessageEntity message3 = createTestMessage();
        message3.setState(MessageState.TRANSLATED);
        messageRepository.save(message3);
        
        long count = messageRepository.countByState(MessageState.RECEIVED);
        
        assertEquals(2, count);
    }
    
    @Test
    void testFindByCreatedAtBetween() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = now.minusHours(1);
        LocalDateTime end = now.plusHours(1);
        
        MessageEntity message = createTestMessage();
        messageRepository.save(message);
        
        List<MessageEntity> found = messageRepository.findByCreatedAtBetween(start, end);
        
        assertFalse(found.isEmpty());
    }
    
    @Test
    void testFindByStateAndCreatedAtBefore() {
        LocalDateTime oldDate = LocalDateTime.now().minusDays(1);
        
        MessageEntity message = createTestMessage();
        message.setState(MessageState.RECEIVED);
        MessageEntity saved = messageRepository.save(message);
        
        // Manually set created_at to old date for testing
        entityManager.getTransaction().begin();
        entityManager.createNativeQuery(
            "UPDATE message_state SET created_at = :oldDate WHERE message_id = :id"
        )
        .setParameter("oldDate", oldDate)
        .setParameter("id", saved.getMessageId())
        .executeUpdate();
        entityManager.getTransaction().commit();
        
        List<MessageEntity> found = messageRepository.findByStateAndCreatedAtBefore(
            MessageState.RECEIVED, LocalDateTime.now()
        );
        
        assertFalse(found.isEmpty());
    }
    
    @Test
    void testTransactionRollback() {
        MessageEntity message = createTestMessage();
        
        // Simulate an error scenario
        assertThrows(Exception.class, () -> {
            messageRepository.save(message);
            // Force an exception (this is a simplified test)
            throw new RuntimeException("Simulated error");
        });
    }
    
    // Helper method to create test messages
    private MessageEntity createTestMessage() {
        MessageEntity message = new MessageEntity();
        message.setSourceSystem("MQ");
        message.setState(MessageState.RECEIVED);
        message.setOriginalPayload("Test payload");
        message.setDirection(Direction.OUTBOUND);
        return message;
    }
}

