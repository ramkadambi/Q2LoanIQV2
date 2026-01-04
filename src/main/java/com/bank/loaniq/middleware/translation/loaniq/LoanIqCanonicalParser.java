package com.bank.loaniq.middleware.translation.loaniq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Parser for Loan IQ canonical format messages.
 * 
 * This parser extracts relevant fields from Loan IQ canonical format.
 * The actual format may be JSON or XML - this implementation assumes JSON.
 */
public class LoanIqCanonicalParser {
    
    private static final Logger logger = LoggerFactory.getLogger(LoanIqCanonicalParser.class);
    private final ObjectMapper objectMapper;
    
    public LoanIqCanonicalParser() {
        this.objectMapper = new ObjectMapper();
    }
    
    /**
     * Parse Loan IQ canonical message to extract fields.
     * 
     * @param messagePayload The raw message payload
     * @return Parsed Loan IQ message data
     * @throws LoanIqParseException If parsing fails
     */
    public LoanIqMessage parse(String messagePayload) throws LoanIqParseException {
        if (messagePayload == null || messagePayload.trim().isEmpty()) {
            throw new LoanIqParseException("Message payload cannot be null or empty");
        }
        
        try {
            // Try to parse as JSON first
            JsonNode jsonNode = objectMapper.readTree(messagePayload);
            return parseJsonNode(jsonNode);
        } catch (Exception e) {
            logger.error("Failed to parse Loan IQ message as JSON", e);
            // If JSON parsing fails, try XML or create a simple wrapper
            // For now, we'll create a basic message object with the raw payload
            return createBasicMessage(messagePayload);
        }
    }
    
    /**
     * Parse JSON node to extract Loan IQ message fields.
     * 
     * @param jsonNode The JSON node to parse
     * @return Parsed Loan IQ message
     */
    private LoanIqMessage parseJsonNode(JsonNode jsonNode) {
        LoanIqMessage message = new LoanIqMessage();
        
        // Extract common fields (adjust field names based on actual Loan IQ format)
        if (jsonNode.has("loanId")) {
            message.setLoanId(jsonNode.get("loanId").asText());
        }
        if (jsonNode.has("transactionType")) {
            message.setTransactionType(jsonNode.get("transactionType").asText());
        }
        if (jsonNode.has("amount")) {
            message.setAmount(jsonNode.get("amount").asText());
        }
        if (jsonNode.has("currency")) {
            message.setCurrency(jsonNode.get("currency").asText());
        }
        if (jsonNode.has("accountNumber")) {
            message.setAccountNumber(jsonNode.get("accountNumber").asText());
        }
        if (jsonNode.has("beneficiaryAccount")) {
            message.setBeneficiaryAccount(jsonNode.get("beneficiaryAccount").asText());
        }
        if (jsonNode.has("beneficiaryName")) {
            message.setBeneficiaryName(jsonNode.get("beneficiaryName").asText());
        }
        if (jsonNode.has("instructionId")) {
            message.setInstructionId(jsonNode.get("instructionId").asText());
        }
        if (jsonNode.has("valueDate")) {
            message.setValueDate(jsonNode.get("valueDate").asText());
        }
        if (jsonNode.has("rawPayload")) {
            message.setRawPayload(jsonNode.get("rawPayload").asText());
        } else {
            // Store the full JSON as raw payload
            message.setRawPayload(jsonNode.toString());
        }
        
        return message;
    }
    
    /**
     * Create a basic message object when parsing fails.
     * 
     * @param payload The raw payload
     * @return Basic Loan IQ message
     */
    private LoanIqMessage createBasicMessage(String payload) {
        LoanIqMessage message = new LoanIqMessage();
        message.setRawPayload(payload);
        // Try to extract some basic info if possible
        // For now, just store the raw payload
        return message;
    }
}

