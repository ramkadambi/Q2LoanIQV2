package com.bank.loaniq.middleware.translation.loaniq.generator;

import com.bank.loaniq.middleware.translation.loaniq.LoanIqMessage;
import com.bank.loaniq.middleware.translation.pacs.parser.PacsMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Generator for Loan IQ canonical JSON format.
 * 
 * Converts PacsMessage objects to Loan IQ canonical JSON format.
 */
public class LoanIqCanonicalGenerator {
    
    private static final Logger logger = LoggerFactory.getLogger(LoanIqCanonicalGenerator.class);
    
    private final ObjectMapper objectMapper;
    
    public LoanIqCanonicalGenerator() {
        this.objectMapper = new ObjectMapper();
    }
    
    /**
     * Generate Loan IQ canonical JSON from PacsMessage.
     * 
     * @param pacsMessage The PACS message to convert
     * @return JSON string in Loan IQ canonical format
     * @throws LoanIqGenerationException If generation fails
     */
    public String generateLoanIqCanonical(PacsMessage pacsMessage) throws LoanIqGenerationException {
        if (pacsMessage == null) {
            throw new LoanIqGenerationException("PACS message cannot be null");
        }
        
        try {
            // Convert PacsMessage to LoanIqMessage
            LoanIqMessage loanIqMessage = convertToLoanIqMessage(pacsMessage);
            
            // Convert to JSON
            String json = objectMapper.writeValueAsString(loanIqMessage);
            
            logger.debug("Generated Loan IQ canonical JSON for message type: {}", pacsMessage.getMessageType());
            return json;
            
        } catch (Exception e) {
            logger.error("Failed to generate Loan IQ canonical JSON", e);
            throw new LoanIqGenerationException("Failed to generate Loan IQ canonical JSON: " + e.getMessage(), e);
        }
    }
    
    /**
     * Convert PacsMessage to LoanIqMessage.
     */
    private LoanIqMessage convertToLoanIqMessage(PacsMessage pacsMessage) {
        LoanIqMessage loanIqMessage = new LoanIqMessage();
        
        // Map common fields
        loanIqMessage.setAmount(pacsMessage.getAmount() != null ? pacsMessage.getAmount().toString() : null);
        loanIqMessage.setCurrency(pacsMessage.getCurrency());
        loanIqMessage.setAccountNumber(pacsMessage.getDebtorAccountId());
        
        // Map transaction type based on PACS message type
        String transactionType = determineTransactionType(pacsMessage);
        loanIqMessage.setTransactionType(transactionType);
        
        // Status and cancellation information would be stored in transactionType or rawPayload
        // LoanIqMessage model doesn't have separate status/cancellation fields
        
        // Set instruction ID or end-to-end ID
        if (pacsMessage.getInstructionId() != null) {
            loanIqMessage.setInstructionId(pacsMessage.getInstructionId());
        } else if (pacsMessage.getEndToEndId() != null) {
            loanIqMessage.setInstructionId(pacsMessage.getEndToEndId());
        }
        
        // Set additional fields
        loanIqMessage.setBeneficiaryAccount(pacsMessage.getCreditorAccountId());
        loanIqMessage.setBeneficiaryName(pacsMessage.getCreditorName());
        
        return loanIqMessage;
    }
    
    /**
     * Determine Loan IQ transaction type from PACS message type.
     */
    private String determineTransactionType(PacsMessage pacsMessage) {
        switch (pacsMessage.getMessageType()) {
            case PACS002:
                return "PAYMENT_STATUS";
            case PACS004:
                return "PAYMENT_CANCELLATION";
            case PACS008:
                // Determine if it's a repayment or drawdown based on transaction type or amount direction
                String txType = pacsMessage.getTransactionType();
                if (txType != null && txType.contains("REPAYMENT")) {
                    return "REPAYMENT";
                } else if (txType != null && txType.contains("DRAWDOWN")) {
                    return "DRAWDOWN";
                }
                return "PAYMENT_NOTIFICATION";
            default:
                return "UNKNOWN";
        }
    }
}

