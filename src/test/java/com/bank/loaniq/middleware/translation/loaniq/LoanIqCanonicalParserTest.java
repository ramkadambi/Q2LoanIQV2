package com.bank.loaniq.middleware.translation.loaniq;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LoanIqCanonicalParser.
 */
class LoanIqCanonicalParserTest {
    
    private final LoanIqCanonicalParser parser = new LoanIqCanonicalParser();
    
    @Test
    void testParseValidJson() throws LoanIqParseException {
        String json = "{\n" +
                "  \"loanId\": \"LOAN-123\",\n" +
                "  \"transactionType\": \"REPAYMENT\",\n" +
                "  \"amount\": \"1000.00\",\n" +
                "  \"currency\": \"USD\"\n" +
                "}";
        
        LoanIqMessage message = parser.parse(json);
        
        assertNotNull(message);
        assertEquals("LOAN-123", message.getLoanId());
        assertEquals("REPAYMENT", message.getTransactionType());
        assertEquals("1000.00", message.getAmount());
        assertEquals("USD", message.getCurrency());
        assertNotNull(message.getRawPayload());
    }
    
    @Test
    void testParseNull() {
        assertThrows(LoanIqParseException.class, () -> {
            parser.parse(null);
        });
    }
    
    @Test
    void testParseEmpty() {
        assertThrows(LoanIqParseException.class, () -> {
            parser.parse("");
        });
    }
    
    @Test
    void testParseInvalidJson() throws LoanIqParseException {
        // Parser should handle invalid JSON gracefully
        String invalidJson = "Not valid JSON";
        
        LoanIqMessage message = parser.parse(invalidJson);
        
        // Should create a basic message with raw payload
        assertNotNull(message);
        assertNotNull(message.getRawPayload());
    }
    
    @Test
    void testParseMinimalJson() throws LoanIqParseException {
        String json = "{}";
        
        LoanIqMessage message = parser.parse(json);
        
        assertNotNull(message);
        assertNotNull(message.getRawPayload());
    }
}

