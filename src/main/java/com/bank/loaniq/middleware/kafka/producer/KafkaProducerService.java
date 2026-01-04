package com.bank.loaniq.middleware.kafka.producer;

import com.bank.loaniq.middleware.config.KafkaConfig;
import com.bank.loaniq.middleware.kafka.config.KafkaConnectionManager;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;
import com.bank.loaniq.middleware.persistence.repository.MessageRepository;
import org.apache.kafka.clients.producer.Callback;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;
import java.util.concurrent.Future;

/**
 * Kafka Producer Service.
 * 
 * Publishes translated PACS.008 messages to Kafka topics.
 * Manages producer lifecycle and handles message publishing with callbacks.
 */
public class KafkaProducerService {
    
    private static final Logger logger = LoggerFactory.getLogger(KafkaProducerService.class);
    
    private final KafkaConnectionManager connectionManager;
    private final KafkaConfig kafkaConfig;
    private final MessageRepository messageRepository;
    private Producer<String, String> producer;
    
    public KafkaProducerService(KafkaConnectionManager connectionManager,
                              KafkaConfig kafkaConfig,
                              MessageRepository messageRepository) {
        this.connectionManager = connectionManager;
        this.kafkaConfig = kafkaConfig;
        this.messageRepository = messageRepository;
    }
    
    /**
     * Initialize and start the Kafka producer.
     */
    public void start() {
        if (producer != null) {
            logger.warn("Kafka producer is already started");
            return;
        }
        
        logger.info("Starting Kafka Producer Service");
        
        // Ensure Kafka connection is established
        if (!connectionManager.isConnected()) {
            logger.info("Establishing Kafka connection...");
            if (!connectionManager.connect()) {
                logger.error("Failed to establish Kafka connection. Cannot start producer.");
                return;
            }
        }
        
        // Create producer instance
        producer = connectionManager.createProducer();
        
        logger.info("Kafka Producer Service started successfully");
    }
    
    /**
     * Stop the Kafka producer and close connections.
     */
    public void stop() {
        if (producer == null) {
            logger.warn("Kafka producer is not started");
            return;
        }
        
        logger.info("Stopping Kafka Producer Service...");
        
        try {
            producer.close();
            logger.info("Kafka Producer Service stopped successfully");
        } catch (Exception e) {
            logger.error("Error closing Kafka producer", e);
        } finally {
            producer = null;
        }
    }
    
    /**
     * Check if the producer is started.
     * 
     * @return true if started, false otherwise
     */
    public boolean isStarted() {
        return producer != null;
    }
    
    /**
     * Publish a PACS.008 message to Kafka.
     * 
     * @param messageEntity The message entity containing the PACS.008 payload
     * @return Future for the send operation
     * @throws KafkaProducerException If publishing fails
     */
    public Future<RecordMetadata> publishMessage(MessageEntity messageEntity) throws KafkaProducerException {
        if (producer == null) {
            throw new KafkaProducerException("Kafka producer is not started. Call start() first.");
        }
        
        if (messageEntity == null) {
            throw new KafkaProducerException("Message entity cannot be null");
        }
        
        String pacs008Payload = messageEntity.getTranslatedPayload();
        if (pacs008Payload == null || pacs008Payload.trim().isEmpty()) {
            throw new KafkaProducerException("Translated payload is null or empty. Message must be translated first.");
        }
        
        logger.debug("Publishing message to Kafka. MessageId: {}, CorrelationId: {}", 
            messageEntity.getMessageId(), messageEntity.getCorrelationId());
        
        try {
            // Create producer record
            String topic = kafkaConfig.getPacs008Topic();
            String key = messageEntity.getCorrelationId() != null ? 
                messageEntity.getCorrelationId() : messageEntity.getMessageId().toString();
            
            ProducerRecord<String, String> record = new ProducerRecord<>(topic, key, pacs008Payload);
            
            // Add headers for tracking
            record.headers().add("messageId", messageEntity.getMessageId().toString().getBytes());
            if (messageEntity.getCorrelationId() != null) {
                record.headers().add("correlationId", messageEntity.getCorrelationId().getBytes());
            }
            record.headers().add("sourceSystem", "LoanIQ-Middleware".getBytes());
            
            // Send message with callback
            UUID messageId = messageEntity.getMessageId();
            Future<RecordMetadata> future = producer.send(record, new ProducerCallback(messageId));
            
            logger.info("Message sent to Kafka. Topic: {}, Key: {}, MessageId: {}", 
                topic, key, messageId);
            
            return future;
            
        } catch (Exception e) {
            logger.error("Error publishing message to Kafka. MessageId: {}", 
                messageEntity.getMessageId(), e);
            throw new KafkaProducerException("Failed to publish message to Kafka", e);
        }
    }
    
    /**
     * Publish a PACS.008 message to Kafka synchronously (waits for acknowledgment).
     * 
     * @param messageEntity The message entity containing the PACS.008 payload
     * @return RecordMetadata from Kafka
     * @throws KafkaProducerException If publishing fails
     */
    public RecordMetadata publishMessageSync(MessageEntity messageEntity) throws KafkaProducerException {
        try {
            Future<RecordMetadata> future = publishMessage(messageEntity);
            RecordMetadata metadata = future.get(); // Wait for completion
            logger.debug("Message published synchronously. Topic: {}, Partition: {}, Offset: {}", 
                metadata.topic(), metadata.partition(), metadata.offset());
            return metadata;
        } catch (java.util.concurrent.ExecutionException e) {
            logger.error("Error waiting for message publication", e);
            throw new KafkaProducerException("Failed to publish message synchronously", e);
        } catch (InterruptedException e) {
            logger.error("Interrupted while waiting for message publication", e);
            Thread.currentThread().interrupt();
            throw new KafkaProducerException("Interrupted while publishing message", e);
        }
    }
    
    /**
     * Producer callback to handle send results.
     */
    private class ProducerCallback implements Callback {
        private final UUID messageId;
        
        public ProducerCallback(UUID messageId) {
            this.messageId = messageId;
        }
        
        @Override
        public void onCompletion(RecordMetadata metadata, Exception exception) {
            if (exception == null) {
                // Success
                logger.info("Message successfully published to Kafka. MessageId: {}, Topic: {}, Partition: {}, Offset: {}", 
                    messageId, metadata.topic(), metadata.partition(), metadata.offset());
                
                // Update message state to SENT
                try {
                    messageRepository.updateStateAndProcessedAt(messageId, MessageState.SENT);
                    logger.debug("Updated message state to SENT. MessageId: {}", messageId);
                } catch (Exception e) {
                    logger.error("Failed to update message state to SENT. MessageId: {}", messageId, e);
                }
            } else {
                // Failure
                logger.error("Failed to publish message to Kafka. MessageId: {}", messageId, exception);
                
                // Update message state to FAILED and increment retry count
                try {
                    MessageEntity message = messageRepository.findById(messageId).orElse(null);
                    if (message != null) {
                        messageRepository.incrementRetryCount(messageId);
                        messageRepository.updateState(messageId, MessageState.FAILED);
                        // Store error details
                        message.setErrorDetails("Kafka publish failed: " + exception.getMessage());
                        messageRepository.save(message);
                    }
                    logger.debug("Updated message state to FAILED. MessageId: {}", messageId);
                } catch (Exception e) {
                    logger.error("Failed to update message state to FAILED. MessageId: {}", messageId, e);
                }
            }
        }
    }
}

