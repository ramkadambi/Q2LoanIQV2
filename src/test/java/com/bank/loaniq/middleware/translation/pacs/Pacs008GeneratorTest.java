package com.bank.loaniq.middleware.translation.pacs;

import com.bank.loaniq.middleware.translation.loaniq.LoanIqMessage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Pacs008Generator.
 */
class Pacs008GeneratorTest {
    
    private final Pacs008Generator generator = new Pacs008Generator();
    
    @Test
    void testGeneratePacs008() throws Pacs008GenerationException {
        LoanIqMessage loanIqMessage = new LoanIqMessage();
        loanIqMessage.setLoanId("LOAN-123");
        loanIqMessage.setAmount("1000.00");
        loanIqMessage.setCurrency("USD");
        loanIqMessage.setInstructionId("INST-001");
        loanIqMessage.setBeneficiaryAccount("BEN-001");
        loanIqMessage.setBeneficiaryName("Test Beneficiary");
        
        String pacs008Xml = generator.generate(loanIqMessage);
        
        assertNotNull(pacs008Xml);
        assertTrue(pacs008Xml.contains("FIToFICstmrCdtTrf"));
        assertTrue(pacs008Xml.contains("LOAN-123"));
        assertTrue(pacs008Xml.contains("1000.00"));
        assertTrue(pacs008Xml.contains("USD"));
        assertTrue(pacs008Xml.contains("<?xml"));
    }
    
    @Test
    void testGenerateMinimalMessage() throws Pacs008GenerationException {
        LoanIqMessage loanIqMessage = new LoanIqMessage();
        
        String pacs008Xml = generator.generate(loanIqMessage);
        
        assertNotNull(pacs008Xml);
        assertTrue(pacs008Xml.contains("FIToFICstmrCdtTrf"));
        assertTrue(pacs008Xml.contains("GrpHdr"));
    }
    
    @Test
    void testGenerateWithAllFields() throws Pacs008GenerationException {
        LoanIqMessage loanIqMessage = new LoanIqMessage();
        loanIqMessage.setLoanId("LOAN-456");
        loanIqMessage.setTransactionType("DRAWDOWN");
        loanIqMessage.setAmount("5000.50");
        loanIqMessage.setCurrency("EUR");
        loanIqMessage.setAccountNumber("ACC-001");
        loanIqMessage.setBeneficiaryAccount("BEN-002");
        loanIqMessage.setBeneficiaryName("Full Beneficiary Name");
        loanIqMessage.setInstructionId("INST-002");
        loanIqMessage.setValueDate("2024-12-31");
        
        String pacs008Xml = generator.generate(loanIqMessage);
        
        assertNotNull(pacs008Xml);
        assertTrue(pacs008Xml.contains("LOAN-456"));
        assertTrue(pacs008Xml.contains("5000.50"));
        assertTrue(pacs008Xml.contains("EUR"));
    }
}

