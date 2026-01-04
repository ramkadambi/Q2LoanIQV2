package com.bank.loaniq.middleware.kafka.consumer;

/**
 * Exception thrown when message validation fails.
 */
public class MessageValidationException extends Exception {
    
    public MessageValidationException(String message) {
        super(message);
    }
    
    public MessageValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}

