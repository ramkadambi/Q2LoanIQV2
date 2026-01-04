package com.bank.loaniq.middleware.persistence.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Entity representing a message in the middleware system.
 * 
 * This entity tracks the state and payload of messages as they are processed
 * through the translation pipeline between Loan IQ (MQ) and Payment Engine (Kafka).
 */
@Entity
@Table(name = "message_state", indexes = {
    @Index(name = "idx_message_state", columnList = "state"),
    @Index(name = "idx_correlation_id", columnList = "correlation_id"),
    @Index(name = "idx_created_at", columnList = "created_at"),
    @Index(name = "idx_direction_state", columnList = "direction,state")
})
public class MessageEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "message_id", updatable = false, nullable = false)
    private UUID messageId;
    
    @Column(name = "correlation_id", length = 100)
    private String correlationId;
    
    @Column(name = "source_system", length = 50, nullable = false)
    private String sourceSystem;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "state", length = 20, nullable = false)
    private MessageState state;
    
    @Column(name = "original_payload", columnDefinition = "CLOB", nullable = false)
    private String originalPayload;
    
    @Column(name = "translated_payload", columnDefinition = "CLOB")
    private String translatedPayload;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "direction", length = 20, nullable = false)
    private Direction direction;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @Column(name = "processed_at")
    private LocalDateTime processedAt;
    
    @Column(name = "retry_count", nullable = false)
    private Integer retryCount = 0;
    
    @Column(name = "error_details", columnDefinition = "CLOB")
    private String errorDetails;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (retryCount == null) {
            retryCount = 0;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    // Constructors
    public MessageEntity() {
    }
    
    public MessageEntity(String sourceSystem, MessageState state, String originalPayload, Direction direction) {
        this.sourceSystem = sourceSystem;
        this.state = state;
        this.originalPayload = originalPayload;
        this.direction = direction;
        this.retryCount = 0;
    }
    
    // Getters and Setters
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
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MessageEntity that = (MessageEntity) o;
        return Objects.equals(messageId, that.messageId);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(messageId);
    }
    
    @Override
    public String toString() {
        return "MessageEntity{" +
                "messageId=" + messageId +
                ", correlationId='" + correlationId + '\'' +
                ", sourceSystem='" + sourceSystem + '\'' +
                ", state=" + state +
                ", direction=" + direction +
                ", retryCount=" + retryCount +
                ", createdAt=" + createdAt +
                '}';
    }
}

