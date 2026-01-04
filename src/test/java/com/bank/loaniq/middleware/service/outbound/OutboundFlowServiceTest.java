package com.bank.loaniq.middleware.service.outbound;

import com.bank.loaniq.middleware.kafka.producer.KafkaProducerException;
import com.bank.loaniq.middleware.kafka.producer.KafkaProducerService;
import com.bank.loaniq.middleware.mq.consumer.MqMessageHandler;
import com.bank.loaniq.middleware.persistence.config.PersistenceConfig;
import com.bank.loaniq.middleware.persistence.entity.Direction;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;
import com.bank.loaniq.middleware.persistence.repository.MessageRepository;
import com.bank.loaniq.middleware.persistence.repository.MessageRepositoryImpl;
import com.bank.loaniq.middleware.translation.TranslationException;
import com.bank.loaniq.middleware.translation.loaniq.LoanIqToPacs008Translator;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Future;

import static org.mockito.Mockito.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for OutboundFlowService.
 */
class OutboundFlowServiceTest {
    
    @Mock
    private MqMessageHandler mqMessageHandler;
    
    @Mock
    private LoanIqToPacs008Translator translator;
    
    @Mock
    private KafkaProducerService kafkaProducerService;
    
    private static EntityManager entityManager;
    private static MessageRepository messageRepository;
    private OutboundFlowService outboundFlowService;
    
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
        MockitoAnnotations.openMocks(this);
        outboundFlowService = new OutboundFlowService(
            mqMessageHandler, translator, kafkaProducerService, messageRepository
        );
        
        entityManager.getTransaction().begin();
        entityManager.createNativeQuery("DELETE FROM message_state").executeUpdate();
        entityManager.getTransaction().commit();
    }
    
    @Test
    void testProcessMessageNullEntity() {
        assertThrows(OutboundFlowException.class, () -> {
            outboundFlowService.processMessage(null);
        });
    }
    
    @Test
    void testProcessMessageCompleteFlow() throws Exception {
        // Create a message in RECEIVED state
        MessageEntity message = createTestMessage(MessageState.RECEIVED);
        message = messageRepository.save(message);
        
        // Mock translation
        String translatedPayload = "<?xml version=\"1.0\"?><PACS008>Translated</PACS008>";
        com.bank.loaniq.middleware.translation.TranslationResult<String> translationResult = 
            new com.bank.loaniq.middleware.translation.TranslationResult<>(translatedPayload, true);
        when(translator.translate(anyString())).thenReturn(translationResult);
        
        // Mock Kafka publish (returns Future)
        // Since publishMessage returns Future and callback handles state update asynchronously,
        // we mock it to return a mock Future (state update happens in callback, not tested here)
        @SuppressWarnings("unchecked")
        Future<org.apache.kafka.clients.producer.RecordMetadata> mockFuture = mock(Future.class);
        when(kafkaProducerService.publishMessage(any(MessageEntity.class))).thenReturn(mockFuture);
        
        // Process message
        MessageEntity result = outboundFlowService.processMessage(message);
        
        // Verify state is TRANSLATED (Kafka callback would set it to SENT)
        assertEquals(MessageState.TRANSLATED, result.getState());
        assertNotNull(result.getTranslatedPayload());
        assertEquals(translatedPayload, result.getTranslatedPayload());
        
        // Verify mocks were called
        verify(translator, times(1)).translate(anyString());
        verify(kafkaProducerService, times(1)).publishMessage(any(MessageEntity.class));
    }
    
    @Test
    void testProcessMessageTranslationFailure() throws Exception {
        MessageEntity message = createTestMessage(MessageState.RECEIVED);
        message = messageRepository.save(message);
        UUID messageId = message.getMessageId(); // Make final for lambda
        
        // Mock translation failure
        when(translator.translate(anyString())).thenThrow(new TranslationException("Translation failed"));
        
        // Process message - should throw exception
        final MessageEntity finalMessage = message;
        assertThrows(OutboundFlowException.class, () -> {
            outboundFlowService.processMessage(finalMessage);
        });
        
        // Verify message state is FAILED
        Optional<MessageEntity> updatedMessage = messageRepository.findById(messageId);
        assertTrue(updatedMessage.isPresent());
        assertEquals(MessageState.FAILED, updatedMessage.get().getState());
        assertNotNull(updatedMessage.get().getErrorDetails());
    }
    
    @Test
    void testProcessMessageKafkaFailure() throws Exception {
        MessageEntity message = createTestMessage(MessageState.RECEIVED);
        message = messageRepository.save(message);
        UUID messageId = message.getMessageId(); // Make final for lambda
        
        // Mock translation success
        String translatedPayload = "<?xml version=\"1.0\"?><PACS008>Translated</PACS008>";
        com.bank.loaniq.middleware.translation.TranslationResult<String> translationResult = 
            new com.bank.loaniq.middleware.translation.TranslationResult<>(translatedPayload, true);
        when(translator.translate(anyString())).thenReturn(translationResult);
        
        // Mock Kafka failure
        doThrow(new KafkaProducerException("Kafka failed")).when(kafkaProducerService)
            .publishMessage(any(MessageEntity.class));
        
        // Process message - should throw exception
        final MessageEntity finalMessage = message;
        assertThrows(OutboundFlowException.class, () -> {
            outboundFlowService.processMessage(finalMessage);
        });
        
        // Verify message state is FAILED
        Optional<MessageEntity> updatedMessage = messageRepository.findById(messageId);
        assertTrue(updatedMessage.isPresent());
        assertEquals(MessageState.FAILED, updatedMessage.get().getState());
        assertNotNull(updatedMessage.get().getErrorDetails());
    }
    
    @Test
    void testProcessFromMqPayload() throws Exception {
        String payload = "{\"loanId\": \"LOAN-123\", \"amount\": \"1000.00\"}";
        
        // Mock MQ handler
        MessageEntity receivedMessage = createTestMessage(MessageState.RECEIVED);
        when(mqMessageHandler.handleMessage(eq(payload), anyString(), anyString()))
            .thenReturn(receivedMessage);
        
        // Mock translation
        String translatedPayload = "<?xml version=\"1.0\"?><PACS008>Translated</PACS008>";
        com.bank.loaniq.middleware.translation.TranslationResult<String> translationResult = 
            new com.bank.loaniq.middleware.translation.TranslationResult<>(translatedPayload, true);
        when(translator.translate(anyString())).thenReturn(translationResult);
        
        // Mock Kafka publish (returns Future)
        // Since publishMessage returns Future and callback handles state update asynchronously,
        // we mock it to return a mock Future (state update happens in callback, not tested here)
        @SuppressWarnings("unchecked")
        Future<org.apache.kafka.clients.producer.RecordMetadata> mockFuture = mock(Future.class);
        when(kafkaProducerService.publishMessage(any(MessageEntity.class))).thenReturn(mockFuture);
        
        // Process from MQ payload
        MessageEntity result = outboundFlowService.processFromMqPayload(payload, "MSG-001", "CORR-001");
        
        assertNotNull(result);
        verify(mqMessageHandler, times(1)).handleMessage(eq(payload), anyString(), anyString());
        verify(translator, times(1)).translate(anyString());
        verify(kafkaProducerService, times(1)).publishMessage(any(MessageEntity.class));
    }
    
    // Helper method
    private MessageEntity createTestMessage(MessageState state) {
        MessageEntity message = new MessageEntity();
        message.setSourceSystem("MQ");
        message.setState(state);
        message.setOriginalPayload("{\"loanId\": \"LOAN-123\"}");
        message.setDirection(Direction.OUTBOUND);
        message.setCorrelationId("CORR-001");
        return message;
    }
}

