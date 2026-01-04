package com.bank.loaniq.middleware.persistence.model;

import com.bank.loaniq.middleware.persistence.entity.Direction;
import com.bank.loaniq.middleware.persistence.entity.MessageState;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Data Transfer Object for MessageEntity.
 * Used for transferring message data without exposing entity details.
 */
public class MessageDto {
    private UUID messageId;
    private String correlationId;
    private String sourceSystem;
    private MessageState state;
    private String originalPayload;
    private String translatedPayload;
    private Direction direction;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime processedAt;
    private Integer retryCount;
    private String errorDetails;
    
    public MessageDto() {
    }
    
    public UUID getMessageId() {
        return messageId;
    }
    
    public void setMessageId(UUID messageId) {
        this.messageId = messageId;
    }
    
    public String getCorrelationId() {
        return correlationId;
    }
    
    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }
    
    public String getSourceSystem() {
        return sourceSystem;
    }
    
    public void setSourceSystem(String sourceSystem) {
        this.sourceSystem = sourceSystem;
    }
    
    public MessageState getState() {
        return state;
    }
    
    public void setState(MessageState state) {
        this.state = state;
    }
    
    public String getOriginalPayload() {
        return originalPayload;
    }
    
    public void setOriginalPayload(String originalPayload) {
        this.originalPayload = originalPayload;
    }
    
    public String getTranslatedPayload() {
        return translatedPayload;
    }
    
    public void setTranslatedPayload(String translatedPayload) {
        this.translatedPayload = translatedPayload;
    }
    
    public Direction getDirection() {
        return direction;
    }
    
    public void setDirection(Direction direction) {
        this.direction = direction;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public LocalDateTime getProcessedAt() {
        return processedAt;
    }
    
    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
    
    public Integer getRetryCount() {
        return retryCount;
    }
    
    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }
    
    public String getErrorDetails() {
        return errorDetails;
    }
    
    public void setErrorDetails(String errorDetails) {
        this.errorDetails = errorDetails;
    }
}

