package com.bank.loaniq.middleware.service.outbound;

import com.bank.loaniq.middleware.kafka.producer.KafkaProducerException;
import com.bank.loaniq.middleware.kafka.producer.KafkaProducerService;
import com.bank.loaniq.middleware.mq.consumer.MessageValidationException;
import com.bank.loaniq.middleware.mq.consumer.MqMessageHandler;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;
import com.bank.loaniq.middleware.persistence.repository.MessageRepository;
import com.bank.loaniq.middleware.translation.TranslationException;
import com.bank.loaniq.middleware.translation.TranslationResult;
import com.bank.loaniq.middleware.translation.loaniq.LoanIqToPacs008Translator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Outbound Flow Service.
 * 
 * Orchestrates the complete outbound flow:
 * MQ Consumer → Translation → Kafka Producer
 * 
 * Manages state transitions and error handling across all components.
 */
public class OutboundFlowService {
    
    private static final Logger logger = LoggerFactory.getLogger(OutboundFlowService.class);
    
    private final MqMessageHandler mqMessageHandler;
    private final LoanIqToPacs008Translator translator;
    private final KafkaProducerService kafkaProducerService;
    private final MessageRepository messageRepository;
    
    public OutboundFlowService(MqMessageHandler mqMessageHandler,
                              LoanIqToPacs008Translator translator,
                              KafkaProducerService kafkaProducerService,
                              MessageRepository messageRepository) {
        this.mqMessageHandler = mqMessageHandler;
        this.translator = translator;
        this.kafkaProducerService = kafkaProducerService;
        this.messageRepository = messageRepository;
    }
    
    /**
     * Process a message through the complete outbound flow.
     * 
     * Flow:
     * 1. Receive message from MQ (already in RECEIVED state)
     * 2. Translate Loan IQ → PACS.008 (state: TRANSLATED)
     * 3. Publish to Kafka (state: SENT)
     * 
     * @param messageEntity The message entity (should be in RECEIVED state)
     * @return The processed message entity
     * @throws OutboundFlowException If processing fails at any stage
     */
    public MessageEntity processMessage(MessageEntity messageEntity) throws OutboundFlowException {
        if (messageEntity == null) {
            throw new OutboundFlowException("Message entity cannot be null");
        }
        
        UUID messageId = messageEntity.getMessageId();
        logger.info("Processing message through outbound flow. MessageId: {}, CorrelationId: {}", 
            messageId, messageEntity.getCorrelationId());
        
        try {
            // Step 1: Message should already be in RECEIVED state from MQ Consumer
            if (messageEntity.getState() != MessageState.RECEIVED) {
                logger.warn("Message is not in RECEIVED state. Current state: {}. MessageId: {}", 
                    messageEntity.getState(), messageId);
                // Continue processing anyway, as message might have been saved already
            }
            
            // Step 2: Translate Loan IQ to PACS.008
            logger.debug("Step 2: Translating message. MessageId: {}", messageId);
            MessageEntity translatedMessage = translateMessage(messageEntity);
            
            // Step 3: Publish to Kafka
            logger.debug("Step 3: Publishing message to Kafka. MessageId: {}", messageId);
            publishToKafka(translatedMessage);
            
            logger.info("Message processed successfully through outbound flow. MessageId: {}, Final State: {}", 
                messageId, translatedMessage.getState());
            
            return translatedMessage;
            
        } catch (TranslationException e) {
            logger.error("Translation failed in outbound flow. MessageId: {}", messageId, e);
            handleTranslationError(messageEntity, e);
            throw new OutboundFlowException("Translation failed", e);
            
        } catch (KafkaProducerException e) {
            logger.error("Kafka publish failed in outbound flow. MessageId: {}", messageId, e);
            handlePublishError(messageEntity, e);
            throw new OutboundFlowException("Kafka publish failed", e);
            
        } catch (Exception e) {
            logger.error("Unexpected error in outbound flow. MessageId: {}", messageId, e);
            handleUnexpectedError(messageEntity, e);
            throw new OutboundFlowException("Unexpected error in outbound flow", e);
        }
    }
    
    /**
     * Translate message from Loan IQ to PACS.008.
     * 
     * @param messageEntity The message entity with original payload
     * @return Message entity with translated payload and state set to TRANSLATED
     * @throws TranslationException If translation fails
     */
    private MessageEntity translateMessage(MessageEntity messageEntity) throws TranslationException {
        UUID messageId = messageEntity.getMessageId();
        String originalPayload = messageEntity.getOriginalPayload();
        
        try {
            // Translate
            TranslationResult<String> translationResult = translator.translate(originalPayload);
            String pacs008Xml = translationResult.getTranslatedMessage();
            
            // Update message entity
            messageEntity.setTranslatedPayload(pacs008Xml);
            messageEntity.setState(MessageState.TRANSLATED);
            messageEntity = messageRepository.save(messageEntity);
            
            logger.debug("Message translated successfully. MessageId: {}, Valid: {}", 
                messageId, translationResult.isValid());
            
            return messageEntity;
            
        } catch (TranslationException e) {
            // Update state to FAILED
            messageEntity.setState(MessageState.FAILED);
            messageEntity.setErrorDetails("Translation failed: " + e.getMessage());
            messageRepository.save(messageEntity);
            throw e;
        }
    }
    
    /**
     * Publish message to Kafka.
     * 
     * @param messageEntity The message entity with translated payload (should be in TRANSLATED state)
     * @throws KafkaProducerException If publishing fails
     */
    private void publishToKafka(MessageEntity messageEntity) throws KafkaProducerException {
        UUID messageId = messageEntity.getMessageId();
        
        // Verify message is in TRANSLATED state
        if (messageEntity.getState() != MessageState.TRANSLATED) {
            throw new KafkaProducerException(
                String.format("Message must be in TRANSLATED state before publishing. Current state: %s. MessageId: %s",
                    messageEntity.getState(), messageId));
        }
        
        try {
            // Publish (async - callback will update state to SENT)
            kafkaProducerService.publishMessage(messageEntity);
            
            logger.debug("Message sent to Kafka (async). State will be updated by callback. MessageId: {}", messageId);
            
        } catch (KafkaProducerException e) {
            // Update state to FAILED
            messageEntity.setState(MessageState.FAILED);
            messageEntity.setErrorDetails("Kafka publish failed: " + e.getMessage());
            messageRepository.incrementRetryCount(messageId);
            messageRepository.save(messageEntity);
            throw e;
        }
    }
    
    /**
     * Handle translation error.
     */
    private void handleTranslationError(MessageEntity messageEntity, Exception error) {
        try {
            messageEntity.setState(MessageState.FAILED);
            messageEntity.setErrorDetails("Translation error: " + error.getMessage());
            messageRepository.save(messageEntity);
        } catch (Exception e) {
            logger.error("Failed to update message state after translation error. MessageId: {}", 
                messageEntity.getMessageId(), e);
        }
    }
    
    /**
     * Handle Kafka publish error.
     */
    private void handlePublishError(MessageEntity messageEntity, Exception error) {
        try {
            messageEntity.setState(MessageState.FAILED);
            messageEntity.setErrorDetails("Kafka publish error: " + error.getMessage());
            messageRepository.incrementRetryCount(messageEntity.getMessageId());
            messageRepository.save(messageEntity);
        } catch (Exception e) {
            logger.error("Failed to update message state after publish error. MessageId: {}", 
                messageEntity.getMessageId(), e);
        }
    }
    
    /**
     * Handle unexpected error.
     */
    private void handleUnexpectedError(MessageEntity messageEntity, Exception error) {
        try {
            messageEntity.setState(MessageState.FAILED);
            messageEntity.setErrorDetails("Unexpected error: " + error.getMessage());
            messageRepository.save(messageEntity);
        } catch (Exception e) {
            logger.error("Failed to update message state after unexpected error. MessageId: {}", 
                messageEntity.getMessageId(), e);
        }
    }
    
    /**
     * Process a message from raw MQ payload (for integration with MQ Consumer).
     * 
     * This method handles the complete flow from raw MQ message to Kafka.
     * 
     * @param messagePayload The raw message payload from MQ
     * @param messageId Optional message ID from MQ
     * @param correlationId Optional correlation ID from MQ
     * @return The processed message entity (final state: SENT)
     * @throws OutboundFlowException If processing fails
     */
    public MessageEntity processFromMqPayload(String messagePayload, String messageId, String correlationId) 
            throws OutboundFlowException {
        try {
            // Step 1: Handle message from MQ (saves to DB with RECEIVED state)
            MessageEntity messageEntity = mqMessageHandler.handleMessage(messagePayload, messageId, correlationId);
            
            // Step 2-3: Process through translation and Kafka
            return processMessage(messageEntity);
            
        } catch (MessageValidationException e) {
            logger.error("Message validation failed", e);
            throw new OutboundFlowException("Message validation failed", e);
        }
    }
}

