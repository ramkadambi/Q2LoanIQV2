package com.bank.loaniq.middleware.persistence.repository;

import com.bank.loaniq.middleware.persistence.entity.Direction;
import com.bank.loaniq.middleware.persistence.entity.MessageEntity;
import com.bank.loaniq.middleware.persistence.entity.MessageState;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA-based implementation of MessageRepository.
 * 
 * Uses EntityManager for persistence operations with transaction management.
 */
public class MessageRepositoryImpl implements MessageRepository {
    
    private static final Logger logger = LoggerFactory.getLogger(MessageRepositoryImpl.class);
    
    private final EntityManager entityManager;
    
    public MessageRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }
    
    @Override
    public MessageEntity save(MessageEntity messageEntity) {
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            if (messageEntity.getMessageId() == null) {
                entityManager.persist(messageEntity);
            } else {
                messageEntity = entityManager.merge(messageEntity);
            }
            transaction.commit();
            logger.debug("Saved message with ID: {}", messageEntity.getMessageId());
            return messageEntity;
        } catch (Exception e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            logger.error("Error saving message", e);
            throw new RuntimeException("Failed to save message", e);
        }
    }
    
    @Override
    public Optional<MessageEntity> findById(UUID messageId) {
        try {
            MessageEntity entity = entityManager.find(MessageEntity.class, messageId);
            return Optional.ofNullable(entity);
        } catch (Exception e) {
            logger.error("Error finding message by ID: {}", messageId, e);
            return Optional.empty();
        }
    }
    
    @Override
    public List<MessageEntity> findAll() {
        try {
            TypedQuery<MessageEntity> query = entityManager.createQuery(
                "SELECT m FROM MessageEntity m ORDER BY m.createdAt DESC", 
                MessageEntity.class
            );
            return query.getResultList();
        } catch (Exception e) {
            logger.error("Error finding all messages", e);
            throw new RuntimeException("Failed to find all messages", e);
        }
    }
    
    @Override
    public List<MessageEntity> findByState(MessageState state) {
        try {
            TypedQuery<MessageEntity> query = entityManager.createQuery(
                "SELECT m FROM MessageEntity m WHERE m.state = :state ORDER BY m.createdAt DESC",
                MessageEntity.class
            );
            query.setParameter("state", state);
            return query.getResultList();
        } catch (Exception e) {
            logger.error("Error finding messages by state: {}", state, e);
            throw new RuntimeException("Failed to find messages by state", e);
        }
    }
    
    @Override
    public List<MessageEntity> findByCorrelationId(String correlationId) {
        try {
            TypedQuery<MessageEntity> query = entityManager.createQuery(
                "SELECT m FROM MessageEntity m WHERE m.correlationId = :correlationId ORDER BY m.createdAt DESC",
                MessageEntity.class
            );
            query.setParameter("correlationId", correlationId);
            return query.getResultList();
        } catch (Exception e) {
            logger.error("Error finding messages by correlation ID: {}", correlationId, e);
            throw new RuntimeException("Failed to find messages by correlation ID", e);
        }
    }
    
    @Override
    public List<MessageEntity> findByDirection(Direction direction) {
        try {
            TypedQuery<MessageEntity> query = entityManager.createQuery(
                "SELECT m FROM MessageEntity m WHERE m.direction = :direction ORDER BY m.createdAt DESC",
                MessageEntity.class
            );
            query.setParameter("direction", direction);
            return query.getResultList();
        } catch (Exception e) {
            logger.error("Error finding messages by direction: {}", direction, e);
            throw new RuntimeException("Failed to find messages by direction", e);
        }
    }
    
    @Override
    public List<MessageEntity> findByStateAndDirection(MessageState state, Direction direction) {
        try {
            TypedQuery<MessageEntity> query = entityManager.createQuery(
                "SELECT m FROM MessageEntity m WHERE m.state = :state AND m.direction = :direction ORDER BY m.createdAt DESC",
                MessageEntity.class
            );
            query.setParameter("state", state);
            query.setParameter("direction", direction);
            return query.getResultList();
        } catch (Exception e) {
            logger.error("Error finding messages by state {} and direction {}", state, direction, e);
            throw new RuntimeException("Failed to find messages by state and direction", e);
        }
    }
    
    @Override
    public List<MessageEntity> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate) {
        try {
            TypedQuery<MessageEntity> query = entityManager.createQuery(
                "SELECT m FROM MessageEntity m WHERE m.createdAt BETWEEN :startDate AND :endDate ORDER BY m.createdAt DESC",
                MessageEntity.class
            );
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
            return query.getResultList();
        } catch (Exception e) {
            logger.error("Error finding messages between dates {} and {}", startDate, endDate, e);
            throw new RuntimeException("Failed to find messages by date range", e);
        }
    }
    
    @Override
    public List<MessageEntity> findByStateAndCreatedAtBefore(MessageState state, LocalDateTime beforeDate) {
        try {
            TypedQuery<MessageEntity> query = entityManager.createQuery(
                "SELECT m FROM MessageEntity m WHERE m.state = :state AND m.createdAt < :beforeDate ORDER BY m.createdAt ASC",
                MessageEntity.class
            );
            query.setParameter("state", state);
            query.setParameter("beforeDate", beforeDate);
            return query.getResultList();
        } catch (Exception e) {
            logger.error("Error finding messages by state {} created before {}", state, beforeDate, e);
            throw new RuntimeException("Failed to find messages by state and date", e);
        }
    }
    
    @Override
    public MessageEntity updateState(UUID messageId, MessageState newState) {
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            MessageEntity entity = entityManager.find(MessageEntity.class, messageId);
            if (entity != null) {
                entity.setState(newState);
                entity = entityManager.merge(entity);
            }
            transaction.commit();
            logger.debug("Updated state for message {} to {}", messageId, newState);
            return entity;
        } catch (Exception e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            logger.error("Error updating state for message {}", messageId, e);
            throw new RuntimeException("Failed to update message state", e);
        }
    }
    
    @Override
    public MessageEntity updateStateAndProcessedAt(UUID messageId, MessageState newState) {
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            MessageEntity entity = entityManager.find(MessageEntity.class, messageId);
            if (entity != null) {
                entity.setState(newState);
                entity.setProcessedAt(LocalDateTime.now());
                entity = entityManager.merge(entity);
            }
            transaction.commit();
            logger.debug("Updated state and processedAt for message {} to {}", messageId, newState);
            return entity;
        } catch (Exception e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            logger.error("Error updating state and processedAt for message {}", messageId, e);
            throw new RuntimeException("Failed to update message state and processedAt", e);
        }
    }
    
    @Override
    public MessageEntity incrementRetryCount(UUID messageId) {
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            MessageEntity entity = entityManager.find(MessageEntity.class, messageId);
            if (entity != null) {
                entity.setRetryCount(entity.getRetryCount() + 1);
                entity = entityManager.merge(entity);
            }
            transaction.commit();
            logger.debug("Incremented retry count for message {}", messageId);
            return entity;
        } catch (Exception e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            logger.error("Error incrementing retry count for message {}", messageId, e);
            throw new RuntimeException("Failed to increment retry count", e);
        }
    }
    
    @Override
    public void deleteById(UUID messageId) {
        EntityTransaction transaction = entityManager.getTransaction();
        try {
            transaction.begin();
            MessageEntity entity = entityManager.find(MessageEntity.class, messageId);
            if (entity != null) {
                entityManager.remove(entity);
            }
            transaction.commit();
            logger.debug("Deleted message with ID: {}", messageId);
        } catch (Exception e) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            logger.error("Error deleting message {}", messageId, e);
            throw new RuntimeException("Failed to delete message", e);
        }
    }
    
    @Override
    public boolean existsById(UUID messageId) {
        try {
            Query query = entityManager.createQuery(
                "SELECT COUNT(m) FROM MessageEntity m WHERE m.messageId = :messageId"
            );
            query.setParameter("messageId", messageId);
            Long count = (Long) query.getSingleResult();
            return count > 0;
        } catch (Exception e) {
            logger.error("Error checking existence of message {}", messageId, e);
            return false;
        }
    }
    
    @Override
    public long countByState(MessageState state) {
        try {
            Query query = entityManager.createQuery(
                "SELECT COUNT(m) FROM MessageEntity m WHERE m.state = :state"
            );
            query.setParameter("state", state);
            return (Long) query.getSingleResult();
        } catch (Exception e) {
            logger.error("Error counting messages by state {}", state, e);
            throw new RuntimeException("Failed to count messages by state", e);
        }
    }
}

