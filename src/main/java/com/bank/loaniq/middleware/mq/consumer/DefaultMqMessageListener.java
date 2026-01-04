package com.bank.loaniq.middleware.mq.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default implementation of MqMessageListener.
 * 
 * Provides basic logging and can be extended for custom behavior.
 */
public class DefaultMqMessageListener implements MqMessageListener {
    
    private static final Logger logger = LoggerFactory.getLogger(DefaultMqMessageListener.class);
    
    @Override
    public void onMessage(String messagePayload, String messageId, String correlationId) {
        logger.info("Message received from MQ. MessageId: {}, CorrelationId: {}, Payload length: {}", 
            messageId, correlationId, messagePayload != null ? messagePayload.length() : 0);
        
        // Additional processing can be added here:
        // - Metrics collection
        // - Event publishing
        // - Notification sending
    }
    
    @Override
    public void onError(Exception error) {
        logger.error("Error in MQ message listener", error);
        
        // Additional error handling can be added here:
        // - Error metrics
        // - Alerting
        // - Dead letter queue handling
    }
}

