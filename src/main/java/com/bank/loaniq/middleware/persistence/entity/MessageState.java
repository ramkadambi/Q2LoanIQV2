package com.bank.loaniq.middleware.persistence.entity;

/**
 * Enum representing the state of a message in the processing pipeline.
 * 
 * State transitions:
 * - RECEIVED: Message received from source (MQ or Kafka)
 * - TRANSLATED: Message has been translated to target format
 * - SENT: Message has been sent to destination (Kafka or MQ)
 * - ACKNOWLEDGED: Message delivery has been acknowledged
 * - FAILED: Message processing has failed
 */
public enum MessageState {
    RECEIVED,
    TRANSLATED,
    SENT,
    ACKNOWLEDGED,
    FAILED
}

