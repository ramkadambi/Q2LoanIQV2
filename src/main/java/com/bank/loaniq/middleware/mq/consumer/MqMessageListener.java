package com.bank.loaniq.middleware.mq.consumer;

/**
 * MQ Message Listener interface.
 * 
 * Defines the contract for handling messages received from MQ queues.
 */
public interface MqMessageListener {
    
    /**
     * Called when a message is received from MQ.
     * 
     * @param messagePayload The raw message payload as String
     * @param messageId The message ID (if available from MQ)
     * @param correlationId The correlation ID (if available from MQ)
     */
    void onMessage(String messagePayload, String messageId, String correlationId);
    
    /**
     * Called when an error occurs while receiving messages.
     * 
     * @param error The error that occurred
     */
    void onError(Exception error);
}

