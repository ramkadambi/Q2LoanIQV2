package com.bank.loaniq.middleware.mq.consumer;

import com.bank.loaniq.middleware.persistence.entity.Direction;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;
import com.bank.loaniq.middleware.persistence.repository.MessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Message handler for processing messages received from MQ.
 * 
 * Handles parsing, validation, and persistence of Loan IQ canonical format messages.
 */
public class MqMessageHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(MqMessageHandler.class);
    
    private final MessageRepository messageRepository;
    
    public MqMessageHandler(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }
    
    /**
     * Handle a message received from MQ.
     * 
     * @param messagePayload The raw message payload
     * @param messageId Optional message ID from MQ
     * @param correlationId Optional correlation ID from MQ
     * @return The saved MessageEntity
     * @throws MessageValidationException If message validation fails
     */
    public MessageEntity handleMessage(String messagePayload, String messageId, String correlationId) 
            throws MessageValidationException {
        
        logger.debug("Handling message from MQ. MessageId: {}, CorrelationId: {}", messageId, correlationId);
        
        // Validate message payload
        validateMessage(messagePayload);
        
        // Parse message to extract metadata (if needed)
        // For now, we'll store the raw payload. In Phase 4, we'll parse it properly.
        String sourceSystem = "MQ";
        
        // Create message entity
        MessageEntity messageEntity = new MessageEntity();
        messageEntity.setSourceSystem(sourceSystem);
        messageEntity.setState(MessageState.RECEIVED);
        messageEntity.setOriginalPayload(messagePayload);
        messageEntity.setDirection(Direction.OUTBOUND); // Messages from MQ are outbound (to Kafka)
        
        // Set correlation ID if provided
        if (correlationId != null && !correlationId.isEmpty()) {
            messageEntity.setCorrelationId(correlationId);
        } else {
            // Generate correlation ID if not provided
            messageEntity.setCorrelationId(generateCorrelationId());
        }
        
        // Save to persistence layer
        MessageEntity saved = messageRepository.save(messageEntity);
        
        logger.info("Message saved to persistence layer. MessageId: {}, CorrelationId: {}", 
            saved.getMessageId(), saved.getCorrelationId());
        
        return saved;
    }
    
    /**
     * Validate message payload.
     * 
     * @param messagePayload The message payload to validate
     * @throws MessageValidationException If validation fails
     */
    private void validateMessage(String messagePayload) throws MessageValidationException {
        if (messagePayload == null || messagePayload.trim().isEmpty()) {
            throw new MessageValidationException("Message payload cannot be null or empty");
        }
        
        // Basic validation - check if it's not just whitespace
        if (messagePayload.trim().length() == 0) {
            throw new MessageValidationException("Message payload cannot be empty or whitespace only");
        }
        
        // Additional validation can be added here:
        // - Check for required fields in Loan IQ canonical format
        // - Validate XML/JSON structure if applicable
        // - Check message size limits
        // - Validate encoding
        
        logger.debug("Message validation passed");
    }
    
    /**
     * Generate a correlation ID.
     * 
     * @return Generated correlation ID
     */
    private String generateCorrelationId() {
        return "MQ-" + UUID.randomUUID().toString();
    }
    
    /**
     * Handle error during message processing.
     * 
     * @param messagePayload The message payload that caused the error
     * @param error The error that occurred
     * @return MessageEntity with FAILED state, or null if couldn't be saved
     */
    public MessageEntity handleError(String messagePayload, Exception error) {
        logger.error("Error handling message from MQ", error);
        
        try {
            // Try to save error information
            MessageEntity errorEntity = new MessageEntity();
            errorEntity.setSourceSystem("MQ");
            errorEntity.setState(MessageState.FAILED);
            errorEntity.setOriginalPayload(messagePayload != null ? messagePayload : "Error: No payload available");
            errorEntity.setDirection(Direction.OUTBOUND);
            errorEntity.setCorrelationId(generateCorrelationId());
            errorEntity.setErrorDetails("Error processing message: " + error.getMessage());
            
            return messageRepository.save(errorEntity);
        } catch (Exception e) {
            logger.error("Failed to save error message to persistence", e);
            return null;
        }
    }
}

