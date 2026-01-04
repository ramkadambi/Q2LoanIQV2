package com.bank.loaniq.middleware.translation.pacs;

import com.bank.loaniq.middleware.translation.TranslationException;
import com.bank.loaniq.middleware.translation.TranslationResult;
import com.bank.loaniq.middleware.translation.TranslationService;
import com.bank.loaniq.middleware.translation.loaniq.generator.LoanIqCanonicalGenerator;
import com.bank.loaniq.middleware.translation.loaniq.generator.LoanIqGenerationException;
import com.bank.loaniq.middleware.translation.pacs.parser.PacsMessage;
import com.bank.loaniq.middleware.translation.pacs.parser.PacsParseException;
import com.bank.loaniq.middleware.translation.pacs.parser.PacsXmlParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Translator from PACS (002/004/008) to Loan IQ canonical format.
 * 
 * Implements TranslationService interface for PACS to Loan IQ translation.
 */
public class PacsToLoanIqTranslator implements TranslationService<String, String> {
    
    private static final Logger logger = LoggerFactory.getLogger(PacsToLoanIqTranslator.class);
    
    private final PacsXmlParser pacsParser;
    private final LoanIqCanonicalGenerator loanIqGenerator;
    
    public PacsToLoanIqTranslator() {
        this.pacsParser = new PacsXmlParser();
        this.loanIqGenerator = new LoanIqCanonicalGenerator();
    }
    
    /**
     * Translate PACS XML to Loan IQ canonical JSON.
     * 
     * @param sourceMessage The PACS XML message
     * @return TranslationResult containing Loan IQ canonical JSON
     * @throws TranslationException If translation fails
     */
    @Override
    public TranslationResult<String> translate(String sourceMessage) throws TranslationException {
        if (sourceMessage == null || sourceMessage.trim().isEmpty()) {
            throw new TranslationException("Source message cannot be null or empty");
        }
        
        try {
            // Determine PACS message type from XML content
            PacsMessage.PacsMessageType messageType = determineMessageType(sourceMessage);
            
            // Parse PACS XML
            logger.debug("Parsing PACS {} XML", messageType);
            PacsMessage pacsMessage = pacsParser.parse(sourceMessage, messageType);
            
            // Generate Loan IQ canonical JSON
            logger.debug("Generating Loan IQ canonical JSON");
            String loanIqJson = loanIqGenerator.generateLoanIqCanonical(pacsMessage);
            
            // Create translation result
            TranslationResult<String> result = new TranslationResult<>(loanIqJson, true);
            result.addMetadata("sourceFormat", "PACS-" + messageType.name());
            result.addMetadata("targetFormat", "LoanIQ-Canonical");
            
            logger.info("Successfully translated PACS {} to Loan IQ canonical", messageType);
            return result;
            
        } catch (PacsParseException e) {
            logger.error("Failed to parse PACS XML", e);
            throw new TranslationException("Failed to parse PACS XML: " + e.getMessage(), e);
            
        } catch (LoanIqGenerationException e) {
            logger.error("Failed to generate Loan IQ canonical JSON", e);
            throw new TranslationException("Failed to generate Loan IQ canonical JSON: " + e.getMessage(), e);
            
        } catch (Exception e) {
            logger.error("Unexpected error during translation", e);
            throw new TranslationException("Unexpected error during translation: " + e.getMessage(), e);
        }
    }
    
    /**
     * Determine PACS message type from XML content.
     */
    private PacsMessage.PacsMessageType determineMessageType(String xml) {
        String xmlUpper = xml.toUpperCase();
        
        if (xmlUpper.contains("PACS.002") || xmlUpper.contains("PACS002")) {
            return PacsMessage.PacsMessageType.PACS002;
        } else if (xmlUpper.contains("PACS.004") || xmlUpper.contains("PACS004")) {
            return PacsMessage.PacsMessageType.PACS004;
        } else if (xmlUpper.contains("PACS.008") || xmlUpper.contains("PACS008")) {
            return PacsMessage.PacsMessageType.PACS008;
        } else {
            // Default to PACS.008 if cannot determine
            logger.warn("Could not determine PACS message type from XML, defaulting to PACS.008");
            return PacsMessage.PacsMessageType.PACS008;
        }
    }
    
    @Override
    public boolean validateSource(String sourceMessage) {
        if (sourceMessage == null || sourceMessage.trim().isEmpty()) {
            return false;
        }
        
        // Basic validation: check if it contains XML-like structure
        String xmlUpper = sourceMessage.toUpperCase().trim();
        return xmlUpper.startsWith("<?XML") || xmlUpper.startsWith("<DOCUMENT") || 
               xmlUpper.contains("PACS.002") || xmlUpper.contains("PACS.004") || 
               xmlUpper.contains("PACS.008");
    }
    
    @Override
    public boolean validateTarget(String translatedMessage) {
        if (translatedMessage == null || translatedMessage.trim().isEmpty()) {
            return false;
        }
        
        // Basic validation: check if it's valid JSON
        String trimmed = translatedMessage.trim();
        return trimmed.startsWith("{") && trimmed.endsWith("}");
    }
}

