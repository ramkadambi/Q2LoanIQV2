package com.bank.loaniq.middleware.service.outbound;

/**
 * Exception thrown when outbound flow processing fails.
 */
public class OutboundFlowException extends Exception {
    
    public OutboundFlowException(String message) {
        super(message);
    }
    
    public OutboundFlowException(String message, Throwable cause) {
        super(message, cause);
    }
}

