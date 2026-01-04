package com.bank.loaniq.middleware.translation.loaniq;

/**
 * Exception thrown when parsing Loan IQ canonical format fails.
 */
public class LoanIqParseException extends Exception {
    
    public LoanIqParseException(String message) {
        super(message);
    }
    
    public LoanIqParseException(String message, Throwable cause) {
        super(message, cause);
    }
}

