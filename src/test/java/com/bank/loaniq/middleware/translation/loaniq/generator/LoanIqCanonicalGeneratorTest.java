package com.bank.loaniq.middleware.translation.loaniq.generator;

import com.bank.loaniq.middleware.translation.pacs.parser.PacsMessage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LoanIqCanonicalGenerator.
 */
class LoanIqCanonicalGeneratorTest {
    
    private final LoanIqCanonicalGenerator generator = new LoanIqCanonicalGenerator();
    
    @Test
    void testGenerateLoanIqCanonical() throws LoanIqGenerationException {
        PacsMessage pacsMessage = new PacsMessage();
        pacsMessage.setMessageType(PacsMessage.PacsMessageType.PACS008);
        pacsMessage.setCorrelationId("CORR-001");
        pacsMessage.setAmount(new BigDecimal("1000.00"));
        pacsMessage.setCurrency("USD");
        pacsMessage.setDebtorAccountId("ACCT-001");
        pacsMessage.setInstructionId("INSTR-001");
        
        String json = generator.generateLoanIqCanonical(pacsMessage);
        
        assertNotNull(json);
        assertTrue(json.contains("1000.00"));
        assertTrue(json.contains("USD"));
        assertTrue(json.contains("ACCT-001"));
    }
    
    @Test
    void testGenerateNullMessage() {
        assertThrows(LoanIqGenerationException.class, () -> {
            generator.generateLoanIqCanonical(null);
        });
    }
    
    @Test
    void testGeneratePacs002Message() throws LoanIqGenerationException {
        PacsMessage pacsMessage = new PacsMessage();
        pacsMessage.setMessageType(PacsMessage.PacsMessageType.PACS002);
        pacsMessage.setCorrelationId("CORR-002");
        pacsMessage.setStatus("ACCEPTED");
        pacsMessage.setStatusReason("Payment processed");
        
        String json = generator.generateLoanIqCanonical(pacsMessage);
        
        assertNotNull(json);
        assertTrue(json.contains("PAYMENT_STATUS"));
    }
    
    @Test
    void testGeneratePacs004Message() throws LoanIqGenerationException {
        PacsMessage pacsMessage = new PacsMessage();
        pacsMessage.setMessageType(PacsMessage.PacsMessageType.PACS004);
        pacsMessage.setCorrelationId("CORR-003");
        pacsMessage.setCancelled(true);
        pacsMessage.setCancellationReason("Requested by customer");
        
        String json = generator.generateLoanIqCanonical(pacsMessage);
        
        assertNotNull(json);
        assertTrue(json.contains("PAYMENT_CANCELLATION"));
    }
}

