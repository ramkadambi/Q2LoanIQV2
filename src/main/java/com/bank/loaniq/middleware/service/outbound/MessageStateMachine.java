package com.bank.loaniq.middleware.service.outbound;

import com.bank.loaniq.middleware.persistence.entity.MessageState;

/**
 * State machine for message state transitions in outbound flow.
 * 
 * Defines valid state transitions and validation rules.
 */
public class MessageStateMachine {
    
    /**
     * Check if a state transition is valid for outbound flow.
     * 
     * Valid transitions:
     * RECEIVED → TRANSLATED
     * TRANSLATED → SENT
     * Any state → FAILED (error state)
     * 
     * @param currentState Current message state
     * @param newState Desired new state
     * @return true if transition is valid, false otherwise
     */
    public static boolean isValidTransition(MessageState currentState, MessageState newState) {
        // Any state can transition to FAILED (error handling)
        if (newState == MessageState.FAILED) {
            return true;
        }
        
        // Valid outbound flow transitions
        switch (currentState) {
            case RECEIVED:
                return newState == MessageState.TRANSLATED || newState == MessageState.FAILED;
            
            case TRANSLATED:
                return newState == MessageState.SENT || newState == MessageState.FAILED;
            
            case SENT:
                return newState == MessageState.ACKNOWLEDGED || newState == MessageState.FAILED;
            
            case ACKNOWLEDGED:
                // Terminal state - no transitions allowed
                return false;
            
            case FAILED:
                // Can retry from FAILED state (go back to previous state or RECEIVED)
                return newState == MessageState.RECEIVED || newState == MessageState.TRANSLATED;
            
            default:
                return false;
        }
    }
    
    /**
     * Get the next expected state in outbound flow.
     * 
     * @param currentState Current message state
     * @return Next expected state, or null if in terminal state
     */
    public static MessageState getNextState(MessageState currentState) {
        switch (currentState) {
            case RECEIVED:
                return MessageState.TRANSLATED;
            
            case TRANSLATED:
                return MessageState.SENT;
            
            case SENT:
                return MessageState.ACKNOWLEDGED;
            
            case ACKNOWLEDGED:
            case FAILED:
            default:
                return null; // Terminal or invalid state
        }
    }
    
    /**
     * Check if state is a terminal state (no further transitions).
     * 
     * @param state The state to check
     * @return true if terminal, false otherwise
     */
    public static boolean isTerminalState(MessageState state) {
        return state == MessageState.ACKNOWLEDGED || state == MessageState.FAILED;
    }
    
    /**
     * Check if state represents a completed outbound flow.
     * 
     * @param state The state to check
     * @return true if flow is completed, false otherwise
     */
    public static boolean isCompleted(MessageState state) {
        return state == MessageState.SENT || state == MessageState.ACKNOWLEDGED;
    }
}

