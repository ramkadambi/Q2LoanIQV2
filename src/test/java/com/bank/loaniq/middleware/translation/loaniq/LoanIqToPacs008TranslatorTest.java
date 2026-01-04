package com.bank.loaniq.middleware.translation.loaniq;

import com.bank.loaniq.middleware.translation.TranslationException;
import com.bank.loaniq.middleware.translation.TranslationResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LoanIqToPacs008Translator.
 */
class LoanIqToPacs008TranslatorTest {
    
    private final LoanIqToPacs008Translator translator = new LoanIqToPacs008Translator();
    
    @Test
    void testTranslateValidMessage() throws TranslationException {
        String loanIqJson = "{\n" +
                "  \"loanId\": \"LOAN-12345\",\n" +
                "  \"transactionType\": \"REPAYMENT\",\n" +
                "  \"amount\": \"1000.00\",\n" +
                "  \"currency\": \"USD\",\n" +
                "  \"accountNumber\": \"ACC-001\",\n" +
                "  \"beneficiaryAccount\": \"BEN-001\",\n" +
                "  \"beneficiaryName\": \"Beneficiary Name\",\n" +
                "  \"instructionId\": \"INST-001\",\n" +
                "  \"valueDate\": \"2024-01-15\"\n" +
                "}";
        
        TranslationResult<String> result = translator.translate(loanIqJson);
        
        assertNotNull(result);
        assertNotNull(result.getTranslatedMessage());
        assertTrue(result.getTranslatedMessage().contains("FIToFICstmrCdtTrf"));
        assertTrue(result.getTranslatedMessage().contains("LOAN-12345"));
        assertTrue(result.getTranslatedMessage().contains("1000.00"));
    }
    
    @Test
    void testTranslateNullMessage() {
        assertThrows(TranslationException.class, () -> {
            translator.translate(null);
        });
    }
    
    @Test
    void testTranslateEmptyMessage() {
        assertThrows(TranslationException.class, () -> {
            translator.translate("");
        });
    }
    
    @Test
    void testTranslateMinimalMessage() throws TranslationException {
        String minimalJson = "{}";
        
        TranslationResult<String> result = translator.translate(minimalJson);
        
        assertNotNull(result);
        assertNotNull(result.getTranslatedMessage());
        assertTrue(result.getTranslatedMessage().contains("FIToFICstmrCdtTrf"));
    }
    
    @Test
    void testValidateSource() {
        assertTrue(translator.validateSource("{\"loanId\": \"123\"}"));
        assertFalse(translator.validateSource(null));
        assertFalse(translator.validateSource(""));
        assertFalse(translator.validateSource("   "));
    }
    
    @Test
    void testValidateTarget() {
        String validXml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
                "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pacs.008.001.10\">\n" +
                "  <FIToFICstmrCdtTrf>\n" +
                "    <GrpHdr><MsgId>TEST</MsgId></GrpHdr>\n" +
                "  </FIToFICstmrCdtTrf>\n" +
                "</Document>";
        
        assertTrue(translator.validateTarget(validXml));
        assertFalse(translator.validateTarget(null));
        assertFalse(translator.validateTarget(""));
        assertFalse(translator.validateTarget("Invalid XML"));
    }
    
    @Test
    void testTranslationResultMetadata() throws TranslationException {
        String loanIqJson = "{\"loanId\": \"LOAN-123\", \"transactionType\": \"REPAYMENT\"}";
        
        TranslationResult<String> result = translator.translate(loanIqJson);
        
        assertNotNull(result.getMetadata());
        assertEquals("LoanIQ", result.getMetadata("sourceFormat"));
        assertEquals("PACS.008", result.getMetadata("targetFormat"));
    }
}

