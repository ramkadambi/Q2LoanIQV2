package com.bank.loaniq.middleware.service.outbound;

import com.bank.loaniq.middleware.persistence.entity.MessageState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MessageStateMachine.
 */
class MessageStateMachineTest {
    
    @Test
    void testValidTransitions() {
        // RECEIVED → TRANSLATED
        assertTrue(MessageStateMachine.isValidTransition(MessageState.RECEIVED, MessageState.TRANSLATED));
        
        // TRANSLATED → SENT
        assertTrue(MessageStateMachine.isValidTransition(MessageState.TRANSLATED, MessageState.SENT));
        
        // SENT → ACKNOWLEDGED
        assertTrue(MessageStateMachine.isValidTransition(MessageState.SENT, MessageState.ACKNOWLEDGED));
        
        // Any state → FAILED
        assertTrue(MessageStateMachine.isValidTransition(MessageState.RECEIVED, MessageState.FAILED));
        assertTrue(MessageStateMachine.isValidTransition(MessageState.TRANSLATED, MessageState.FAILED));
        assertTrue(MessageStateMachine.isValidTransition(MessageState.SENT, MessageState.FAILED));
    }
    
    @Test
    void testInvalidTransitions() {
        // RECEIVED → SENT (must go through TRANSLATED)
        assertFalse(MessageStateMachine.isValidTransition(MessageState.RECEIVED, MessageState.SENT));
        
        // TRANSLATED → ACKNOWLEDGED (must go through SENT)
        assertFalse(MessageStateMachine.isValidTransition(MessageState.TRANSLATED, MessageState.ACKNOWLEDGED));
        
        // ACKNOWLEDGED → any other state (terminal)
        assertFalse(MessageStateMachine.isValidTransition(MessageState.ACKNOWLEDGED, MessageState.RECEIVED));
        assertFalse(MessageStateMachine.isValidTransition(MessageState.ACKNOWLEDGED, MessageState.SENT));
    }
    
    @Test
    void testGetNextState() {
        assertEquals(MessageState.TRANSLATED, MessageStateMachine.getNextState(MessageState.RECEIVED));
        assertEquals(MessageState.SENT, MessageStateMachine.getNextState(MessageState.TRANSLATED));
        assertEquals(MessageState.ACKNOWLEDGED, MessageStateMachine.getNextState(MessageState.SENT));
        assertNull(MessageStateMachine.getNextState(MessageState.ACKNOWLEDGED));
        assertNull(MessageStateMachine.getNextState(MessageState.FAILED));
    }
    
    @Test
    void testIsTerminalState() {
        assertTrue(MessageStateMachine.isTerminalState(MessageState.ACKNOWLEDGED));
        assertTrue(MessageStateMachine.isTerminalState(MessageState.FAILED));
        assertFalse(MessageStateMachine.isTerminalState(MessageState.RECEIVED));
        assertFalse(MessageStateMachine.isTerminalState(MessageState.TRANSLATED));
        assertFalse(MessageStateMachine.isTerminalState(MessageState.SENT));
    }
    
    @Test
    void testIsCompleted() {
        assertTrue(MessageStateMachine.isCompleted(MessageState.SENT));
        assertTrue(MessageStateMachine.isCompleted(MessageState.ACKNOWLEDGED));
        assertFalse(MessageStateMachine.isCompleted(MessageState.RECEIVED));
        assertFalse(MessageStateMachine.isCompleted(MessageState.TRANSLATED));
        assertFalse(MessageStateMachine.isCompleted(MessageState.FAILED));
    }
    
    @Test
    void testFailedStateRetry() {
        // FAILED → RECEIVED (retry)
        assertTrue(MessageStateMachine.isValidTransition(MessageState.FAILED, MessageState.RECEIVED));
        
        // FAILED → TRANSLATED (retry from translation stage)
        assertTrue(MessageStateMachine.isValidTransition(MessageState.FAILED, MessageState.TRANSLATED));
    }
}

