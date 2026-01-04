package com.bank.loaniq.middleware.kafka.consumer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PacsMessageRouter.
 */
class PacsMessageRouterTest {
    
    private final PacsMessageRouter router = new PacsMessageRouter();
    
    @Test
    void testPacs002Topic() {
        assertEquals(PacsMessageRouter.PacsMessageType.PACS002, router.getMessageType("test.pacs.002"));
        assertEquals(PacsMessageRouter.PacsMessageType.PACS002, router.getMessageType("pacs002"));
        assertEquals(PacsMessageRouter.PacsMessageType.PACS002, router.getMessageType("PACS002"));
    }
    
    @Test
    void testPacs004Topic() {
        assertEquals(PacsMessageRouter.PacsMessageType.PACS004, router.getMessageType("test.pacs.004"));
        assertEquals(PacsMessageRouter.PacsMessageType.PACS004, router.getMessageType("pacs004"));
        assertEquals(PacsMessageRouter.PacsMessageType.PACS004, router.getMessageType("PACS004"));
    }
    
    @Test
    void testPacs008Topic() {
        assertEquals(PacsMessageRouter.PacsMessageType.PACS008, router.getMessageType("test.pacs.008"));
        assertEquals(PacsMessageRouter.PacsMessageType.PACS008, router.getMessageType("pacs008"));
        assertEquals(PacsMessageRouter.PacsMessageType.PACS008, router.getMessageType("PACS008"));
    }
    
    @Test
    void testUnknownTopic() {
        assertEquals(PacsMessageRouter.PacsMessageType.UNKNOWN, router.getMessageType("unknown.topic"));
        assertEquals(PacsMessageRouter.PacsMessageType.UNKNOWN, router.getMessageType(""));
        assertEquals(PacsMessageRouter.PacsMessageType.UNKNOWN, router.getMessageType(null));
    }
}

