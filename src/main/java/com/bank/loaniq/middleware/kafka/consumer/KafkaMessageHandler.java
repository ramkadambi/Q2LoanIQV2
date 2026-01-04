package com.bank.loaniq.middleware.kafka.consumer;

import com.bank.loaniq.middleware.persistence.entity.Direction;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;
import com.bank.loaniq.middleware.persistence.repository.MessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Message handler for processing messages received from Kafka.
 * 
 * Handles parsing, validation, and persistence of PACS format messages.
 */
public class KafkaMessageHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(KafkaMessageHandler.class);
    
    private final MessageRepository messageRepository;
    private final PacsMessageRouter messageRouter;
    
    public KafkaMessageHandler(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
        this.messageRouter = new PacsMessageRouter();
    }
    
    /**
     * Handle a message received from Kafka.
     * 
     * @param topic The Kafka topic
     * @param messagePayload The raw message payload
     * @param key The message key (correlation ID if available)
     * @param partition The partition number
     * @param offset The message offset
     * @return The saved MessageEntity
     * @throws MessageValidationException If message validation fails
     */
    public MessageEntity handleMessage(String topic, String messagePayload, String key, 
                                      int partition, long offset) throws MessageValidationException {
        
        logger.debug("Handling message from Kafka. Topic: {}, Partition: {}, Offset: {}", 
            topic, partition, offset);
        
        // Validate message payload
        validateMessage(messagePayload);
        
        // Determine PACS message type from topic
        PacsMessageRouter.PacsMessageType messageType = messageRouter.getMessageType(topic);
        
        // Create message entity
        MessageEntity messageEntity = new MessageEntity();
        messageEntity.setSourceSystem("Kafka");
        messageEntity.setState(MessageState.RECEIVED);
        messageEntity.setOriginalPayload(messagePayload);
        messageEntity.setDirection(Direction.INBOUND); // Messages from Kafka are inbound (to MQ)
        
        // Set correlation ID from key if available
        if (key != null && !key.isEmpty()) {
            messageEntity.setCorrelationId(key);
        } else {
            // Generate correlation ID if not provided
            messageEntity.setCorrelationId(generateCorrelationId(messageType));
        }
        
        // Save to persistence layer
        MessageEntity saved = messageRepository.save(messageEntity);
        
        logger.info("Message saved to persistence layer. MessageId: {}, CorrelationId: {}, Type: {}", 
            saved.getMessageId(), saved.getCorrelationId(), messageType);
        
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
        // - Check for PACS XML structure
        // - Validate XML schema
        // - Check message size limits
        // - Validate encoding
        
        logger.debug("Message validation passed");
    }
    
    /**
     * Generate a correlation ID based on message type.
     * 
     * @param messageType The PACS message type
     * @return Generated correlation ID
     */
    private String generateCorrelationId(PacsMessageRouter.PacsMessageType messageType) {
        String prefix = "KAFKA-";
        if (messageType != PacsMessageRouter.PacsMessageType.UNKNOWN) {
            prefix += messageType.name() + "-";
        }
        return prefix + UUID.randomUUID().toString();
    }
    
    /**
     * Handle error during message processing.
     * 
     * @param topic The Kafka topic
     * @param messagePayload The message payload that caused the error
     * @param error The error that occurred
     * @return MessageEntity with FAILED state, or null if couldn't be saved
     */
    public MessageEntity handleError(String topic, String messagePayload, Exception error) {
        logger.error("Error handling message from Kafka. Topic: {}", topic, error);
        
        try {
            PacsMessageRouter.PacsMessageType messageType = messageRouter.getMessageType(topic);
            
            // Try to save error information
            MessageEntity errorEntity = new MessageEntity();
            errorEntity.setSourceSystem("Kafka");
            errorEntity.setState(MessageState.FAILED);
            errorEntity.setOriginalPayload(messagePayload != null ? messagePayload : "Error: No payload available");
            errorEntity.setDirection(Direction.INBOUND);
            errorEntity.setCorrelationId(generateCorrelationId(messageType));
            errorEntity.setErrorDetails("Error processing message from Kafka topic " + topic + ": " + error.getMessage());
            
            return messageRepository.save(errorEntity);
        } catch (Exception e) {
            logger.error("Failed to save error message to persistence", e);
            return null;
        }
    }
}

