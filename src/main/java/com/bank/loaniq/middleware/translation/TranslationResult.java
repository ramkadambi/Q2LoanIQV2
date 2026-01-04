package com.bank.loaniq.middleware.translation;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Result of a translation operation.
 * 
 * Contains the translated message and metadata about the translation.
 * 
 * @param <T> The type of the translated message
 */
public class TranslationResult<T> {
    
    private final T translatedMessage;
    private final LocalDateTime translatedAt;
    private final Map<String, String> metadata;
    private final boolean isValid;
    
    public TranslationResult(T translatedMessage, boolean isValid) {
        this.translatedMessage = translatedMessage;
        this.translatedAt = LocalDateTime.now();
        this.metadata = new HashMap<>();
        this.isValid = isValid;
    }
    
    public TranslationResult(T translatedMessage, boolean isValid, Map<String, String> metadata) {
        this.translatedMessage = translatedMessage;
        this.translatedAt = LocalDateTime.now();
        this.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
        this.isValid = isValid;
    }
    
    public T getTranslatedMessage() {
        return translatedMessage;
    }
    
    public LocalDateTime getTranslatedAt() {
        return translatedAt;
    }
    
    public Map<String, String> getMetadata() {
        return new HashMap<>(metadata);
    }
    
    public void addMetadata(String key, String value) {
        this.metadata.put(key, value);
    }
    
    public String getMetadata(String key) {
        return this.metadata.get(key);
    }
    
    public boolean isValid() {
        return isValid;
    }
    
    @Override
    public String toString() {
        return "TranslationResult{" +
                "translatedAt=" + translatedAt +
                ", isValid=" + isValid +
                ", metadata=" + metadata +
                '}';
    }
}

