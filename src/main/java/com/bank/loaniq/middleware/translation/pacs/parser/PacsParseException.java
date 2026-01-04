package com.bank.loaniq.middleware.translation.pacs.parser;

/**
 * Exception thrown when PACS XML parsing fails.
 */
public class PacsParseException extends Exception {
    
    public PacsParseException(String message) {
        super(message);
    }
    
    public PacsParseException(String message, Throwable cause) {
        super(message, cause);
    }
}

