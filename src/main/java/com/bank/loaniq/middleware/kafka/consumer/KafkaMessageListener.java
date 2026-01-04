package com.bank.loaniq.middleware.kafka.consumer;

/**
 * Kafka Message Listener interface.
 * 
 * Defines the contract for handling messages received from Kafka topics.
 */
public interface KafkaMessageListener {
    
    /**
     * Called when a message is received from Kafka.
     * 
     * @param topic The Kafka topic from which the message was received
     * @param messagePayload The raw message payload as String
     * @param key The message key (if available)
     * @param partition The partition number
     * @param offset The offset of the message
     */
    void onMessage(String topic, String messagePayload, String key, int partition, long offset);
    
    /**
     * Called when an error occurs while consuming messages.
     * 
     * @param error The error that occurred
     */
    void onError(Exception error);
}

