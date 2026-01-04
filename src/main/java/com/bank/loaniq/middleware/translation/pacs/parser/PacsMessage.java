package com.bank.loaniq.middleware.translation.pacs.parser;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Data model representing a PACS message (002, 004, or 008).
 * 
 * This is a simplified model that captures common fields across PACS message types.
 */
public class PacsMessage {
    
    private PacsMessageType messageType;
    
    // Common fields
    private String messageId;
    private String correlationId;
    private LocalDateTime creationDateTime;
    private String instructionId;
    
    // Payment details
    private BigDecimal amount;
    private String currency;
    private String debtorAccountId;
    private String creditorAccountId;
    private String debtorName;
    private String creditorName;
    
    // Status (for PACS.002)
    private String status;
    private String statusReason;
    
    // Cancellation (for PACS.004)
    private boolean cancelled;
    private String cancellationReason;
    
    // Additional fields
    private String endToEndId;
    private String transactionType;
    private String reference;
    
    // Raw XML payload
    private String rawXml;
    
    public PacsMessage() {
    }
    
    public PacsMessageType getMessageType() {
        return messageType;
    }
    
    public void setMessageType(PacsMessageType messageType) {
        this.messageType = messageType;
    }
    
    public String getMessageId() {
        return messageId;
    }
    
    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }
    
    public String getCorrelationId() {
        return correlationId;
    }
    
    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }
    
    public LocalDateTime getCreationDateTime() {
        return creationDateTime;
    }
    
    public void setCreationDateTime(LocalDateTime creationDateTime) {
        this.creationDateTime = creationDateTime;
    }
    
    public String getInstructionId() {
        return instructionId;
    }
    
    public void setInstructionId(String instructionId) {
        this.instructionId = instructionId;
    }
    
    public BigDecimal getAmount() {
        return amount;
    }
    
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
    
    public String getCurrency() {
        return currency;
    }
    
    public void setCurrency(String currency) {
        this.currency = currency;
    }
    
    public String getDebtorAccountId() {
        return debtorAccountId;
    }
    
    public void setDebtorAccountId(String debtorAccountId) {
        this.debtorAccountId = debtorAccountId;
    }
    
    public String getCreditorAccountId() {
        return creditorAccountId;
    }
    
    public void setCreditorAccountId(String creditorAccountId) {
        this.creditorAccountId = creditorAccountId;
    }
    
    public String getDebtorName() {
        return debtorName;
    }
    
    public void setDebtorName(String debtorName) {
        this.debtorName = debtorName;
    }
    
    public String getCreditorName() {
        return creditorName;
    }
    
    public void setCreditorName(String creditorName) {
        this.creditorName = creditorName;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public String getStatusReason() {
        return statusReason;
    }
    
    public void setStatusReason(String statusReason) {
        this.statusReason = statusReason;
    }
    
    public boolean isCancelled() {
        return cancelled;
    }
    
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
    
    public String getCancellationReason() {
        return cancellationReason;
    }
    
    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }
    
    public String getEndToEndId() {
        return endToEndId;
    }
    
    public void setEndToEndId(String endToEndId) {
        this.endToEndId = endToEndId;
    }
    
    public String getTransactionType() {
        return transactionType;
    }
    
    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }
    
    public String getReference() {
        return reference;
    }
    
    public void setReference(String reference) {
        this.reference = reference;
    }
    
    public String getRawXml() {
        return rawXml;
    }
    
    public void setRawXml(String rawXml) {
        this.rawXml = rawXml;
    }
    
    /**
     * Enum representing PACS message types.
     */
    public enum PacsMessageType {
        PACS002,  // Payment Status Report
        PACS004,  // Payment Cancellation Request
        PACS008   // Payment Initiation/Notification
    }
}

