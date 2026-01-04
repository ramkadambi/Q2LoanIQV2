package com.bank.loaniq.middleware.translation;

/**
 * Generic translation service interface.
 * 
 * Provides a contract for translating messages between different formats.
 * 
 * @param <S> Source message type
 * @param <T> Target message type
 */
public interface TranslationService<S, T> {
    
    /**
     * Translate a message from source format to target format.
     * 
     * @param sourceMessage The source message to translate
     * @return TranslationResult containing the translated message
     * @throws TranslationException If translation fails
     */
    TranslationResult<T> translate(S sourceMessage) throws TranslationException;
    
    /**
     * Validate the source message format.
     * 
     * @param sourceMessage The source message to validate
     * @return true if valid, false otherwise
     */
    boolean validateSource(S sourceMessage);
    
    /**
     * Validate the translated message format.
     * 
     * @param translatedMessage The translated message to validate
     * @return true if valid, false otherwise
     */
    boolean validateTarget(T translatedMessage);
}

