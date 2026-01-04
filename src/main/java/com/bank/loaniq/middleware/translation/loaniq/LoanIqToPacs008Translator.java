package com.bank.loaniq.middleware.translation.loaniq;

import com.bank.loaniq.middleware.translation.TranslationException;
import com.bank.loaniq.middleware.translation.TranslationResult;
import com.bank.loaniq.middleware.translation.TranslationService;
import com.bank.loaniq.middleware.translation.pacs.Pacs008GenerationException;
import com.bank.loaniq.middleware.translation.pacs.Pacs008Generator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.XMLConstants;

/**
 * Translator from Loan IQ canonical format to PACS.008 ISO 20022 format.
 * 
 * This translator:
 * 1. Parses Loan IQ canonical format message
 * 2. Transforms it to PACS.008 XML format
 * 3. Validates the output
 */
public class LoanIqToPacs008Translator implements TranslationService<String, String> {
    
    private static final Logger logger = LoggerFactory.getLogger(LoanIqToPacs008Translator.class);
    
    private final LoanIqCanonicalParser parser;
    private final Pacs008Generator generator;
    
    public LoanIqToPacs008Translator() {
        this.parser = new LoanIqCanonicalParser();
        this.generator = new Pacs008Generator();
    }
    
    public LoanIqToPacs008Translator(LoanIqCanonicalParser parser, Pacs008Generator generator) {
        this.parser = parser;
        this.generator = generator;
    }
    
    @Override
    public TranslationResult<String> translate(String sourceMessage) throws TranslationException {
        logger.debug("Starting translation from Loan IQ to PACS.008");
        
        try {
            // Validate source message
            if (!validateSource(sourceMessage)) {
                throw new TranslationException("Source message validation failed");
            }
            
            // Parse Loan IQ message
            LoanIqMessage loanIqMessage;
            try {
                loanIqMessage = parser.parse(sourceMessage);
                logger.debug("Successfully parsed Loan IQ message. LoanId: {}", loanIqMessage.getLoanId());
            } catch (LoanIqParseException e) {
                throw new TranslationException("Failed to parse Loan IQ message", e);
            }
            
            // Generate PACS.008 XML
            String pacs008Xml;
            try {
                pacs008Xml = generator.generate(loanIqMessage);
                logger.debug("Successfully generated PACS.008 XML");
            } catch (Pacs008GenerationException e) {
                throw new TranslationException("Failed to generate PACS.008 XML", e);
            }
            
            // Validate translated message
            boolean isValid = validateTarget(pacs008Xml);
            if (!isValid) {
                logger.warn("Translated PACS.008 message failed validation, but returning result");
            }
            
            // Create result with metadata
            TranslationResult<String> result = new TranslationResult<>(pacs008Xml, isValid);
            result.addMetadata("sourceFormat", "LoanIQ");
            result.addMetadata("targetFormat", "PACS.008");
            result.addMetadata("loanId", loanIqMessage.getLoanId());
            result.addMetadata("transactionType", loanIqMessage.getTransactionType());
            
            logger.info("Translation completed successfully. Valid: {}", isValid);
            return result;
            
        } catch (TranslationException e) {
            logger.error("Translation failed", e);
            throw e;
        } catch (Exception e) {
            logger.error("Unexpected error during translation", e);
            throw new TranslationException("Unexpected error during translation", e);
        }
    }
    
    @Override
    public boolean validateSource(String sourceMessage) {
        if (sourceMessage == null || sourceMessage.trim().isEmpty()) {
            logger.warn("Source message is null or empty");
            return false;
        }
        
        // Additional validation can be added here:
        // - Check for required fields
        // - Validate JSON/XML structure
        // - Check message size limits
        
        return true;
    }
    
    @Override
    public boolean validateTarget(String translatedMessage) {
        if (translatedMessage == null || translatedMessage.trim().isEmpty()) {
            logger.warn("Translated message is null or empty");
            return false;
        }
        
        // Validate XML structure
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.parse(new java.io.ByteArrayInputStream(translatedMessage.getBytes("UTF-8")));
            
            // Basic validation: check if it contains PACS.008 elements
            if (!translatedMessage.contains("FIToFICstmrCdtTrf")) {
                logger.warn("Translated message does not contain expected PACS.008 root element");
                return false;
            }
            
            logger.debug("Translated message XML structure is valid");
            return true;
            
        } catch (Exception e) {
            logger.warn("Translated message XML validation failed", e);
            return false;
        }
    }
}

