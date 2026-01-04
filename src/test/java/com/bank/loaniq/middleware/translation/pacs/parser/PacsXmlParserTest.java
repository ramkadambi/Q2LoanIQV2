package com.bank.loaniq.middleware.translation.pacs.parser;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PacsXmlParser.
 */
class PacsXmlParserTest {
    
    private final PacsXmlParser parser = new PacsXmlParser();
    
    @Test
    void testParseMinimalPacs008() throws PacsParseException {
        String xml = "<?xml version=\"1.0\"?>" +
            "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08\">" +
            "<FIToFICstmrCdtTrf>" +
            "<GrpHdr><MsgId>MSG001</MsgId><CreDtTm>2024-01-01T10:00:00</CreDtTm></GrpHdr>" +
            "<CdtTrfTxInf>" +
            "<PmtId><InstrId>INSTR001</InstrId><EndToEndId>E2E001</EndToEndId></PmtId>" +
            "<InstdAmt Ccy=\"USD\">1000.00</InstdAmt>" +
            "</CdtTrfTxInf>" +
            "</FIToFICstmrCdtTrf>" +
            "</Document>";
        
        PacsMessage message = parser.parse(xml, PacsMessage.PacsMessageType.PACS008);
        
        assertNotNull(message);
        assertEquals(PacsMessage.PacsMessageType.PACS008, message.getMessageType());
        assertEquals("MSG001", message.getMessageId());
        assertEquals("INSTR001", message.getInstructionId());
        assertEquals("E2E001", message.getEndToEndId());
        assertEquals(new BigDecimal("1000.00"), message.getAmount());
        assertEquals("USD", message.getCurrency());
    }
    
    @Test
    void testParseNullXml() {
        assertThrows(PacsParseException.class, () -> {
            parser.parse(null, PacsMessage.PacsMessageType.PACS008);
        });
    }
    
    @Test
    void testParseEmptyXml() {
        assertThrows(PacsParseException.class, () -> {
            parser.parse("", PacsMessage.PacsMessageType.PACS008);
        });
    }
    
    @Test
    void testParseInvalidXml() {
        assertThrows(PacsParseException.class, () -> {
            parser.parse("<invalid>xml", PacsMessage.PacsMessageType.PACS008);
        });
    }
}

