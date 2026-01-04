package com.bank.loaniq.middleware;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main Application class for Loan IQ to Payment Engine Middleware.
 * 
 * This is the entry point for the middleware application.
 * Phase 0: Basic structure - will be enhanced in subsequent phases.
 */
public class Application {
    private static final Logger logger = LoggerFactory.getLogger(Application.class);

    public static void main(String[] args) {
        logger.info("Starting Loan IQ Middleware Application");
        logger.info("Version: 1.0.0-SNAPSHOT");
        
        // Application initialization will be added in subsequent phases
        logger.info("Application started successfully");
        
        // Keep application running (will be replaced with proper lifecycle management)
        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            logger.error("Application interrupted", e);
            Thread.currentThread().interrupt();
        }
    }
}

