package com.bank.loaniq.middleware.kafka.producer;

/**
 * Exception thrown when Kafka producer operations fail.
 */
public class KafkaProducerException extends Exception {
    
    public KafkaProducerException(String message) {
        super(message);
    }
    
    public KafkaProducerException(String message, Throwable cause) {
        super(message, cause);
    }
}

