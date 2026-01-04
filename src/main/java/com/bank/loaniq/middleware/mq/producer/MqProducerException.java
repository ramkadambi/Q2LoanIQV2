package com.bank.loaniq.middleware.mq.producer;

/**
 * Exception thrown when MQ producer operations fail.
 */
public class MqProducerException extends Exception {
    
    public MqProducerException(String message) {
        super(message);
    }
    
    public MqProducerException(String message, Throwable cause) {
        super(message, cause);
    }
}

