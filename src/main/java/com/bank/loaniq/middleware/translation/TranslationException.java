package com.bank.loaniq.middleware.translation;

/**
 * Exception thrown when translation fails.
 */
public class TranslationException extends Exception {
    
    public TranslationException(String message) {
        super(message);
    }
    
    public TranslationException(String message, Throwable cause) {
        super(message, cause);
    }
}

