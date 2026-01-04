package com.bank.loaniq.middleware.translation.pacs;

/**
 * Exception thrown when PACS.008 generation fails.
 */
public class Pacs008GenerationException extends Exception {
    
    public Pacs008GenerationException(String message) {
        super(message);
    }
    
    public Pacs008GenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}

