package com.bank.loaniq.middleware.persistence.entity;

/**
 * Enum representing the direction of message flow.
 * 
 * - OUTBOUND: Message flowing from Loan IQ (MQ) to Payment Engine (Kafka)
 * - INBOUND: Message flowing from Payment Engine (Kafka) to Loan IQ (MQ)
 */
public enum Direction {
    OUTBOUND,
    INBOUND
}

