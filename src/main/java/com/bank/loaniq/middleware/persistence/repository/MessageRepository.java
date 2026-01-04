package com.bank.loaniq.middleware.persistence.repository;

import com.bank.loaniq.middleware.persistence.entity.Direction;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for MessageEntity operations.
 * 
 * Provides CRUD operations and query methods for message state management.
 */
public interface MessageRepository {
    
    /**
     * Save a message entity.
     * 
     * @param messageEntity the message entity to save
     * @return the saved message entity
     */
    MessageEntity save(MessageEntity messageEntity);
    
    /**
     * Find a message by its ID.
     * 
     * @param messageId the message ID
     * @return Optional containing the message if found
     */
    Optional<MessageEntity> findById(UUID messageId);
    
    /**
     * Find all messages.
     * 
     * @return list of all messages
     */
    List<MessageEntity> findAll();
    
    /**
     * Find messages by state.
     * 
     * @param state the message state
     * @return list of messages with the specified state
     */
    List<MessageEntity> findByState(MessageState state);
    
    /**
     * Find messages by correlation ID.
     * 
     * @param correlationId the correlation ID
     * @return list of messages with the specified correlation ID
     */
    List<MessageEntity> findByCorrelationId(String correlationId);
    
    /**
     * Find messages by direction.
     * 
     * @param direction the message direction
     * @return list of messages with the specified direction
     */
    List<MessageEntity> findByDirection(Direction direction);
    
    /**
     * Find messages by state and direction.
     * 
     * @param state the message state
     * @param direction the message direction
     * @return list of messages matching both criteria
     */
    List<MessageEntity> findByStateAndDirection(MessageState state, Direction direction);
    
    /**
     * Find messages created between two dates.
     * 
     * @param startDate the start date (inclusive)
     * @param endDate the end date (inclusive)
     * @return list of messages created in the date range
     */
    List<MessageEntity> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);
    
    /**
     * Find messages in a specific state created before a certain date.
     * Used for recovery of stuck messages.
     * 
     * @param state the message state
     * @param beforeDate messages created before this date
     * @return list of matching messages
     */
    List<MessageEntity> findByStateAndCreatedAtBefore(MessageState state, LocalDateTime beforeDate);
    
    /**
     * Update message state.
     * 
     * @param messageId the message ID
     * @param newState the new state
     * @return the updated message entity
     */
    MessageEntity updateState(UUID messageId, MessageState newState);
    
    /**
     * Update message state and set processed timestamp.
     * 
     * @param messageId the message ID
     * @param newState the new state
     * @return the updated message entity
     */
    MessageEntity updateStateAndProcessedAt(UUID messageId, MessageState newState);
    
    /**
     * Increment retry count for a message.
     * 
     * @param messageId the message ID
     * @return the updated message entity
     */
    MessageEntity incrementRetryCount(UUID messageId);
    
    /**
     * Delete a message by ID.
     * 
     * @param messageId the message ID
     */
    void deleteById(UUID messageId);
    
    /**
     * Check if a message exists by ID.
     * 
     * @param messageId the message ID
     * @return true if message exists, false otherwise
     */
    boolean existsById(UUID messageId);
    
    /**
     * Count messages by state.
     * 
     * @param state the message state
     * @return count of messages with the specified state
     */
    long countByState(MessageState state);
}

