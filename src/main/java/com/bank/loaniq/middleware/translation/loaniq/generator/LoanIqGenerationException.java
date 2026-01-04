package com.bank.loaniq.middleware.translation.loaniq.generator;

/**
 * Exception thrown when Loan IQ canonical JSON generation fails.
 */
public class LoanIqGenerationException extends Exception {
    
    public LoanIqGenerationException(String message) {
        super(message);
    }
    
    public LoanIqGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}

