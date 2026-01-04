package com.bank.loaniq.middleware.kafka.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Router for PACS messages based on topic and message type.
 * 
 * Determines the PACS message type (002, 004, 008) from the topic name.
 */
public class PacsMessageRouter {
    
    private static final Logger logger = LoggerFactory.getLogger(PacsMessageRouter.class);
    
    /**
     * Determine PACS message type from topic name.
     * 
     * @param topic The Kafka topic name
     * @return PACS message type (PACS002, PACS004, PACS008) or UNKNOWN
     */
    public PacsMessageType getMessageType(String topic) {
        if (topic == null || topic.isEmpty()) {
            logger.warn("Topic is null or empty, returning UNKNOWN");
            return PacsMessageType.UNKNOWN;
        }
        
        String topicLower = topic.toLowerCase();
        
        if (topicLower.contains("pacs.002") || topicLower.contains("pacs002")) {
            return PacsMessageType.PACS002;
        } else if (topicLower.contains("pacs.004") || topicLower.contains("pacs004")) {
            return PacsMessageType.PACS004;
        } else if (topicLower.contains("pacs.008") || topicLower.contains("pacs008")) {
            return PacsMessageType.PACS008;
        } else {
            logger.warn("Unknown PACS topic: {}, returning UNKNOWN", topic);
            return PacsMessageType.UNKNOWN;
        }
    }
    
    /**
     * Enum representing PACS message types.
     */
    public enum PacsMessageType {
        PACS002,  // Payment Status Report
        PACS004,  // Payment Cancellation Request
        PACS008,  // Payment Initiation (also used for notifications)
        UNKNOWN
    }
}

