package com.bank.loaniq.middleware.translation.pacs.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Parser for PACS XML messages (002, 004, 008).
 * 
 * Parses ISO 20022 PACS XML format into PacsMessage objects.
 */
public class PacsXmlParser {
    
    private static final Logger logger = LoggerFactory.getLogger(PacsXmlParser.class);
    
    private final DocumentBuilderFactory documentBuilderFactory;
    
    public PacsXmlParser() {
        this.documentBuilderFactory = DocumentBuilderFactory.newInstance();
        this.documentBuilderFactory.setNamespaceAware(true);
    }
    
    /**
     * Parse PACS XML string into PacsMessage object.
     * 
     * @param xmlString The PACS XML string
     * @param messageType The expected PACS message type
     * @return Parsed PacsMessage object
     * @throws PacsParseException If parsing fails
     */
    public PacsMessage parse(String xmlString, PacsMessage.PacsMessageType messageType) throws PacsParseException {
        if (xmlString == null || xmlString.trim().isEmpty()) {
            throw new PacsParseException("XML string cannot be null or empty");
        }
        
        try {
            DocumentBuilder builder = documentBuilderFactory.newDocumentBuilder();
            Document doc = builder.parse(new ByteArrayInputStream(xmlString.getBytes("UTF-8")));
            
            PacsMessage message = new PacsMessage();
            message.setMessageType(messageType);
            message.setRawXml(xmlString);
            
            // Determine root element name based on message type
            String rootElementName = getRootElementName(messageType);
            Element root = doc.getDocumentElement();
            
            // Verify root element matches expected type
            if (!root.getLocalName().contains(rootElementName)) {
                logger.warn("Root element name '{}' does not match expected type '{}'", 
                    root.getLocalName(), rootElementName);
            }
            
            // Parse common fields
            parseCommonFields(root, message);
            
            // Parse type-specific fields
            switch (messageType) {
                case PACS002:
                    parsePacs002Fields(root, message);
                    break;
                case PACS004:
                    parsePacs004Fields(root, message);
                    break;
                case PACS008:
                    parsePacs008Fields(root, message);
                    break;
                default:
                    logger.warn("Unknown PACS message type: {}", messageType);
            }
            
            logger.debug("Successfully parsed PACS {} message", messageType);
            return message;
            
        } catch (Exception e) {
            logger.error("Failed to parse PACS XML", e);
            throw new PacsParseException("Failed to parse PACS XML: " + e.getMessage(), e);
        }
    }
    
    /**
     * Get root element name for message type.
     */
    private String getRootElementName(PacsMessage.PacsMessageType messageType) {
        switch (messageType) {
            case PACS002:
                return "Pacs.002";
            case PACS004:
                return "Pacs.004";
            case PACS008:
                return "Pacs.008";
            default:
                return "Pacs";
        }
    }
    
    /**
     * Parse common fields from PACS message.
     */
    private void parseCommonFields(Element root, PacsMessage message) {
        // Parse GrpHdr (Group Header)
        Element grpHdr = getFirstElementByLocalName(root, "GrpHdr");
        if (grpHdr != null) {
            message.setMessageId(getElementText(grpHdr, "MsgId"));
            message.setCreationDateTime(parseDateTime(getElementText(grpHdr, "CreDtTm")));
        }
        
        // Parse instruction/transaction ID
        String instructionId = getElementText(root, "InstrId");
        if (instructionId == null) {
            instructionId = getElementText(root, "TxId");
        }
        message.setInstructionId(instructionId);
        
        // Parse EndToEndId
        message.setEndToEndId(getElementText(root, "EndToEndId"));
    }
    
    /**
     * Parse PACS.002 specific fields.
     */
    private void parsePacs002Fields(Element root, PacsMessage message) {
        // Parse status
        Element orgnlGrpInf = getFirstElementByLocalName(root, "OrgnlGrpInfAndSts");
        if (orgnlGrpInf != null) {
            message.setStatus(getElementText(orgnlGrpInf, "GrpSts"));
            message.setStatusReason(getElementText(orgnlGrpInf, "StsRsnInf"));
        }
        
        // Parse payment details if available
        parsePaymentDetails(root, message);
    }
    
    /**
     * Parse PACS.004 specific fields.
     */
    private void parsePacs004Fields(Element root, PacsMessage message) {
        message.setCancelled(true);
        
        // Parse cancellation reason
        Element cxlRsnInf = getFirstElementByLocalName(root, "CxlRsnInf");
        if (cxlRsnInf != null) {
            message.setCancellationReason(getElementText(cxlRsnInf, "Rsn"));
        }
        
        // Parse original payment details
        parsePaymentDetails(root, message);
    }
    
    /**
     * Parse PACS.008 specific fields.
     */
    private void parsePacs008Fields(Element root, PacsMessage message) {
        // Parse payment details
        parsePaymentDetails(root, message);
        
        // Parse transaction type
        Element cdtTrfTxInf = getFirstElementByLocalName(root, "CdtTrfTxInf");
        if (cdtTrfTxInf != null) {
            message.setTransactionType(getElementText(cdtTrfTxInf, "PmtTpInf"));
        }
    }
    
    /**
     * Parse payment details (amount, currency, accounts, etc.).
     */
    private void parsePaymentDetails(Element root, PacsMessage message) {
        // Try to find payment information in various locations
        Element cdtTrfTxInf = getFirstElementByLocalName(root, "CdtTrfTxInf");
        Element instdAmt = getFirstElementByLocalName(root, "InstdAmt");
        Element orgnlTxRef = getFirstElementByLocalName(root, "OrgnlTxRef");
        
        Element paymentInfo = cdtTrfTxInf != null ? cdtTrfTxInf : 
                             (orgnlTxRef != null ? orgnlTxRef : root);
        
        // Parse amount and currency
        if (instdAmt != null) {
            String amountStr = instdAmt.getTextContent().trim();
            String currency = instdAmt.getAttribute("Ccy");
            if (currency == null || currency.isEmpty()) {
                currency = getElementText(instdAmt, "Ccy");
            }
            
            try {
                message.setAmount(new BigDecimal(amountStr));
                message.setCurrency(currency);
            } catch (NumberFormatException e) {
                logger.warn("Failed to parse amount: {}", amountStr, e);
            }
        }
        
        // Parse debtor information
        Element dbtr = getFirstElementByLocalName(paymentInfo, "Dbtr");
        if (dbtr != null) {
            message.setDebtorName(getElementText(dbtr, "Nm"));
            Element dbtrAcct = getFirstElementByLocalName(dbtr, "Acct");
            if (dbtrAcct != null) {
                message.setDebtorAccountId(getElementText(dbtrAcct, "Id"));
            }
        }
        
        // Parse creditor information
        Element cdtr = getFirstElementByLocalName(paymentInfo, "Cdtr");
        if (cdtr != null) {
            message.setCreditorName(getElementText(cdtr, "Nm"));
            Element cdtrAcct = getFirstElementByLocalName(cdtr, "Acct");
            if (cdtrAcct != null) {
                message.setCreditorAccountId(getElementText(cdtrAcct, "Id"));
            }
        }
    }
    
    /**
     * Get first element by local name (ignoring namespace).
     */
    private Element getFirstElementByLocalName(Element parent, String localName) {
        NodeList nodes = parent.getElementsByTagNameNS("*", localName);
        if (nodes.getLength() > 0 && nodes.item(0) instanceof Element) {
            return (Element) nodes.item(0);
        }
        return null;
    }
    
    /**
     * Get text content of first child element by local name.
     */
    private String getElementText(Element parent, String localName) {
        Element element = getFirstElementByLocalName(parent, localName);
        if (element != null) {
            return element.getTextContent().trim();
        }
        return null;
    }
    
    /**
     * Parse date-time string to LocalDateTime.
     */
    private LocalDateTime parseDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isEmpty()) {
            return null;
        }
        
        // Try common ISO 20022 date-time formats
        String[] formats = {
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
        };
        
        for (String format : formats) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
                return LocalDateTime.parse(dateTimeStr, formatter);
            } catch (DateTimeParseException e) {
                // Try next format
            }
        }
        
        logger.warn("Failed to parse date-time: {}", dateTimeStr);
        return null;
    }
}

