package com.bank.loaniq.middleware.kafka.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default implementation of KafkaMessageListener.
 * 
 * Provides basic logging and can be extended for custom behavior.
 */
public class DefaultKafkaMessageListener implements KafkaMessageListener {
    
    private static final Logger logger = LoggerFactory.getLogger(DefaultKafkaMessageListener.class);
    
    @Override
    public void onMessage(String topic, String messagePayload, String key, int partition, long offset) {
        logger.info("Message received from Kafka. Topic: {}, Partition: {}, Offset: {}, Key: {}, Payload length: {}", 
            topic, partition, offset, key, messagePayload != null ? messagePayload.length() : 0);
        
        // Additional processing can be added here:
        // - Metrics collection
        // - Event publishing
        // - Notification sending
    }
    
    @Override
    public void onError(Exception error) {
        logger.error("Error in Kafka message listener", error);
        
        // Additional error handling can be added here:
        // - Error metrics
        // - Alerting
        // - Dead letter queue handling
    }
}

