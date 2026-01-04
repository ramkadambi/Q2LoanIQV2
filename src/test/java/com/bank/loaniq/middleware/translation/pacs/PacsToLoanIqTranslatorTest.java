package com.bank.loaniq.middleware.translation.pacs;

import com.bank.loaniq.middleware.translation.TranslationException;
import com.bank.loaniq.middleware.translation.TranslationResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PacsToLoanIqTranslator.
 */
class PacsToLoanIqTranslatorTest {
    
    private final PacsToLoanIqTranslator translator = new PacsToLoanIqTranslator();
    
    @Test
    void testTranslatePacs008() throws TranslationException {
        String pacs008Xml = "<?xml version=\"1.0\"?>" +
            "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08\">" +
            "<FIToFICstmrCdtTrf>" +
            "<GrpHdr><MsgId>MSG001</MsgId><CreDtTm>2024-01-01T10:00:00</CreDtTm></GrpHdr>" +
            "<CdtTrfTxInf>" +
            "<PmtId><InstrId>INSTR001</InstrId><EndToEndId>E2E001</EndToEndId></PmtId>" +
            "<InstdAmt Ccy=\"USD\">1000.00</InstdAmt>" +
            "</CdtTrfTxInf>" +
            "</FIToFICstmrCdtTrf>" +
            "</Document>";
        
        TranslationResult<String> result = translator.translate(pacs008Xml);
        
        assertNotNull(result);
        assertNotNull(result.getTranslatedMessage());
        assertTrue(result.isValid());
        assertEquals("PACS-PACS008", result.getMetadata("sourceFormat"));
        assertEquals("LoanIQ-Canonical", result.getMetadata("targetFormat"));
        
        String json = result.getTranslatedMessage();
        assertTrue(json.contains("MSG001") || json.contains("INSTR001"));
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
    void testTranslateInvalidXml() {
        assertThrows(TranslationException.class, () -> {
            translator.translate("<invalid>xml");
        });
    }
    
    @Test
    void testTranslatePacs002() throws TranslationException {
        String pacs002Xml = "<?xml version=\"1.0\"?>" +
            "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pacs.002.001.10\">" +
            "<FIToFIPmtStsRpt>" +
            "<GrpHdr><MsgId>MSG002</MsgId><CreDtTm>2024-01-01T10:00:00</CreDtTm></GrpHdr>" +
            "<OrgnlGrpInfAndSts>" +
            "<OrgnlMsgId>ORG001</OrgnlMsgId>" +
            "<GrpSts>ACCEPTED</GrpSts>" +
            "</OrgnlGrpInfAndSts>" +
            "</FIToFIPmtStsRpt>" +
            "</Document>";
        
        TranslationResult<String> result = translator.translate(pacs002Xml);
        
        assertNotNull(result);
        assertNotNull(result.getTranslatedMessage());
        assertTrue(result.isValid());
        assertEquals("PACS-PACS002", result.getMetadata("sourceFormat"));
    }
    
    @Test
    void testTranslatePacs004() throws TranslationException {
        String pacs004Xml = "<?xml version=\"1.0\"?>" +
            "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pacs.004.001.09\">" +
            "<PmtCxlReq>" +
            "<GrpHdr><MsgId>MSG003</MsgId><CreDtTm>2024-01-01T10:00:00</CreDtTm></GrpHdr>" +
            "<OrgnlGrpInf>" +
            "<OrgnlMsgId>ORG002</OrgnlMsgId>" +
            "</OrgnlGrpInf>" +
            "</PmtCxlReq>" +
            "</Document>";
        
        TranslationResult<String> result = translator.translate(pacs004Xml);
        
        assertNotNull(result);
        assertNotNull(result.getTranslatedMessage());
        assertTrue(result.isValid());
        assertEquals("PACS-PACS004", result.getMetadata("sourceFormat"));
    }
}

