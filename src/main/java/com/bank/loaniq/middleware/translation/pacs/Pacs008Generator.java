package com.bank.loaniq.middleware.translation.pacs;

import com.bank.loaniq.middleware.translation.loaniq.LoanIqMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Generator for PACS.008 (Payment Initiation) ISO 20022 XML messages.
 * 
 * Generates PACS.008 format XML from Loan IQ message data.
 */
public class Pacs008Generator {
    
    private static final Logger logger = LoggerFactory.getLogger(Pacs008Generator.class);
    
    private static final String PACS008_NAMESPACE = "urn:iso:std:iso:20022:tech:xsd:pacs.008.001.10";
    private static final String DOCUMENT_NAMESPACE = "urn:iso:std:iso:20022:tech:xsd:pacs.008.001.10";
    
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    
    /**
     * Generate PACS.008 XML from Loan IQ message.
     * 
     * @param loanIqMessage The Loan IQ message to translate
     * @return PACS.008 XML as String
     * @throws Pacs008GenerationException If generation fails
     */
    public String generate(LoanIqMessage loanIqMessage) throws Pacs008GenerationException {
        try {
            DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
            docFactory.setNamespaceAware(true);
            docFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            
            DocumentBuilder docBuilder = docFactory.newDocumentBuilder();
            org.w3c.dom.Document doc = docBuilder.newDocument();
            
            // Create root element: Document
            org.w3c.dom.Element documentElement = doc.createElementNS(DOCUMENT_NAMESPACE, "Document");
            documentElement.setAttribute("xmlns", PACS008_NAMESPACE);
            doc.appendChild(documentElement);
            
            // Create FIToFICstmrCdtTrf element
            org.w3c.dom.Element fitToFICstmrCdtTrf = doc.createElementNS(PACS008_NAMESPACE, "FIToFICstmrCdtTrf");
            documentElement.appendChild(fitToFICstmrCdtTrf);
            
            // Create GrpHdr (Group Header)
            org.w3c.dom.Element grpHdr = createGroupHeader(doc, loanIqMessage);
            fitToFICstmrCdtTrf.appendChild(grpHdr);
            
            // Create CdtTrfTxInf (Credit Transfer Transaction Information)
            org.w3c.dom.Element cdtTrfTxInf = createCreditTransferTransactionInfo(doc, loanIqMessage);
            fitToFICstmrCdtTrf.appendChild(cdtTrfTxInf);
            
            // Convert to XML string
            return documentToString(doc);
            
        } catch (Exception e) {
            logger.error("Failed to generate PACS.008 XML", e);
            throw new Pacs008GenerationException("Failed to generate PACS.008 XML", e);
        }
    }
    
    /**
     * Create Group Header element.
     */
    private org.w3c.dom.Element createGroupHeader(org.w3c.dom.Document doc, LoanIqMessage loanIqMessage) {
        org.w3c.dom.Element grpHdr = doc.createElementNS(PACS008_NAMESPACE, "GrpHdr");
        
        // MsgId (Message Identification)
        org.w3c.dom.Element msgId = doc.createElementNS(PACS008_NAMESPACE, "MsgId");
        msgId.setTextContent(generateMessageId());
        grpHdr.appendChild(msgId);
        
        // CreDtTm (Creation DateTime)
        org.w3c.dom.Element creDtTm = doc.createElementNS(PACS008_NAMESPACE, "CreDtTm");
        creDtTm.setTextContent(LocalDateTime.now().format(dateTimeFormatter));
        grpHdr.appendChild(creDtTm);
        
        // NbOfTxs (Number of Transactions)
        org.w3c.dom.Element nbOfTxs = doc.createElementNS(PACS008_NAMESPACE, "NbOfTxs");
        nbOfTxs.setTextContent("1");
        grpHdr.appendChild(nbOfTxs);
        
        // CtrlSum (Control Sum) - optional, simplified
        if (loanIqMessage.getAmount() != null) {
            org.w3c.dom.Element ctrlSum = doc.createElementNS(PACS008_NAMESPACE, "CtrlSum");
            ctrlSum.setTextContent(loanIqMessage.getAmount());
            grpHdr.appendChild(ctrlSum);
        }
        
        return grpHdr;
    }
    
    /**
     * Create Credit Transfer Transaction Information element.
     */
    private org.w3c.dom.Element createCreditTransferTransactionInfo(org.w3c.dom.Document doc, LoanIqMessage loanIqMessage) {
        org.w3c.dom.Element cdtTrfTxInf = doc.createElementNS(PACS008_NAMESPACE, "CdtTrfTxInf");
        
        // PmtId (Payment Identification)
        org.w3c.dom.Element pmtId = doc.createElementNS(PACS008_NAMESPACE, "PmtId");
        org.w3c.dom.Element instrId = doc.createElementNS(PACS008_NAMESPACE, "InstrId");
        instrId.setTextContent(loanIqMessage.getInstructionId() != null ? 
            loanIqMessage.getInstructionId() : generateMessageId());
        pmtId.appendChild(instrId);
        
        org.w3c.dom.Element endToEndId = doc.createElementNS(PACS008_NAMESPACE, "EndToEndId");
        endToEndId.setTextContent(loanIqMessage.getLoanId() != null ? 
            loanIqMessage.getLoanId() : generateMessageId());
        pmtId.appendChild(endToEndId);
        cdtTrfTxInf.appendChild(pmtId);
        
        // Amt (Amount)
        if (loanIqMessage.getAmount() != null) {
            org.w3c.dom.Element amt = doc.createElementNS(PACS008_NAMESPACE, "Amt");
            org.w3c.dom.Element instdAmt = doc.createElementNS(PACS008_NAMESPACE, "InstdAmt");
            if (loanIqMessage.getCurrency() != null) {
                instdAmt.setAttribute("Ccy", loanIqMessage.getCurrency());
            } else {
                instdAmt.setAttribute("Ccy", "USD"); // Default currency
            }
            instdAmt.setTextContent(loanIqMessage.getAmount());
            amt.appendChild(instdAmt);
            cdtTrfTxInf.appendChild(amt);
        }
        
        // ChrgBr (Charge Bearer) - optional, set to DEBT (Debtor)
        org.w3c.dom.Element chrgBr = doc.createElementNS(PACS008_NAMESPACE, "ChrgBr");
        chrgBr.setTextContent("DEBT");
        cdtTrfTxInf.appendChild(chrgBr);
        
        // CdtrAgt (Creditor Agent) - optional, simplified
        // Cdtr (Creditor)
        if (loanIqMessage.getBeneficiaryAccount() != null || loanIqMessage.getBeneficiaryName() != null) {
            org.w3c.dom.Element cdtr = doc.createElementNS(PACS008_NAMESPACE, "Cdtr");
            
            if (loanIqMessage.getBeneficiaryName() != null) {
                org.w3c.dom.Element nm = doc.createElementNS(PACS008_NAMESPACE, "Nm");
                nm.setTextContent(loanIqMessage.getBeneficiaryName());
                cdtr.appendChild(nm);
            }
            
            if (loanIqMessage.getBeneficiaryAccount() != null) {
                org.w3c.dom.Element pstlAdr = doc.createElementNS(PACS008_NAMESPACE, "PstlAdr");
                org.w3c.dom.Element acct = doc.createElementNS(PACS008_NAMESPACE, "Acct");
                org.w3c.dom.Element id = doc.createElementNS(PACS008_NAMESPACE, "Id");
                org.w3c.dom.Element othr = doc.createElementNS(PACS008_NAMESPACE, "Othr");
                org.w3c.dom.Element othrId = doc.createElementNS(PACS008_NAMESPACE, "Id");
                othrId.setTextContent(loanIqMessage.getBeneficiaryAccount());
                othr.appendChild(othrId);
                id.appendChild(othr);
                acct.appendChild(id);
                cdtr.appendChild(acct);
            }
            
            cdtTrfTxInf.appendChild(cdtr);
        }
        
        // RmtInf (Remittance Information) - optional
        if (loanIqMessage.getLoanId() != null) {
            org.w3c.dom.Element rmtInf = doc.createElementNS(PACS008_NAMESPACE, "RmtInf");
            org.w3c.dom.Element ustrd = doc.createElementNS(PACS008_NAMESPACE, "Ustrd");
            ustrd.setTextContent("Loan ID: " + loanIqMessage.getLoanId());
            rmtInf.appendChild(ustrd);
            cdtTrfTxInf.appendChild(rmtInf);
        }
        
        return cdtTrfTxInf;
    }
    
    /**
     * Generate a unique message ID.
     */
    private String generateMessageId() {
        return "MSG-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }
    
    /**
     * Convert XML Document to String.
     */
    private String documentToString(org.w3c.dom.Document doc) throws Exception {
        TransformerFactory transformerFactory = TransformerFactory.newInstance();
        transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        Transformer transformer = transformerFactory.newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
        
        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(writer));
        return writer.toString();
    }
}

