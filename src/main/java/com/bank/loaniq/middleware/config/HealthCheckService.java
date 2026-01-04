package com.bank.loaniq.middleware.config;

import com.bank.loaniq.middleware.kafka.config.KafkaConnectionManager;
import com.bank.loaniq.middleware.mq.connection.MqConnectionManager;
import com.bank.loaniq.middleware.persistence.config.PersistenceConfig;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Health check service for all system dependencies.
 * 
 * Provides health checks for MQ, Kafka, and Database connections.
 */
public class HealthCheckService {
    
    private static final Logger logger = LoggerFactory.getLogger(HealthCheckService.class);
    
    private final MqConnectionManager mqConnectionManager;
    private final KafkaConnectionManager kafkaConnectionManager;
    
    public HealthCheckService(MqConnectionManager mqConnectionManager,
                             KafkaConnectionManager kafkaConnectionManager) {
        this.mqConnectionManager = mqConnectionManager;
        this.kafkaConnectionManager = kafkaConnectionManager;
    }
    
    /**
     * Perform health check on all dependencies.
     * 
     * @return Map with health status of each component
     */
    public Map<String, HealthStatus> checkAll() {
        Map<String, HealthStatus> statuses = new HashMap<>();
        
        statuses.put("mq", checkMq());
        statuses.put("kafka", checkKafka());
        statuses.put("database", checkDatabase());
        
        return statuses;
    }
    
    /**
     * Check MQ connection health.
     * 
     * @return HealthStatus for MQ
     */
    public HealthStatus checkMq() {
        try {
            boolean healthy = mqConnectionManager.healthCheck();
            return new HealthStatus(healthy, healthy ? "MQ connection is healthy" : "MQ connection is not healthy");
        } catch (Exception e) {
            logger.error("MQ health check error", e);
            return new HealthStatus(false, "MQ health check failed: " + e.getMessage());
        }
    }
    
    /**
     * Check Kafka connection health.
     * 
     * @return HealthStatus for Kafka
     */
    public HealthStatus checkKafka() {
        try {
            boolean healthy = kafkaConnectionManager.healthCheck();
            return new HealthStatus(healthy, healthy ? "Kafka connection is healthy" : "Kafka connection is not healthy");
        } catch (Exception e) {
            logger.error("Kafka health check error", e);
            return new HealthStatus(false, "Kafka health check failed: " + e.getMessage());
        }
    }
    
    /**
     * Check Database connection health.
     * 
     * @return HealthStatus for Database
     */
    public HealthStatus checkDatabase() {
        try {
            EntityManagerFactory emf = PersistenceConfig.getEntityManagerFactory();
            if (emf == null || !emf.isOpen()) {
                return new HealthStatus(false, "EntityManagerFactory is not available");
            }
            
            EntityManager em = null;
            try {
                em = emf.createEntityManager();
                // Simple query to test connection
                em.createNativeQuery("SELECT 1").getSingleResult();
                return new HealthStatus(true, "Database connection is healthy");
            } finally {
                if (em != null && em.isOpen()) {
                    em.close();
                }
            }
        } catch (Exception e) {
            logger.error("Database health check error", e);
            return new HealthStatus(false, "Database health check failed: " + e.getMessage());
        }
    }
    
    /**
     * Check if all systems are healthy.
     * 
     * @return true if all systems are healthy, false otherwise
     */
    public boolean isAllHealthy() {
        Map<String, HealthStatus> statuses = checkAll();
        return statuses.values().stream().allMatch(HealthStatus::isHealthy);
    }
    
    /**
     * Health status representation.
     */
    public static class HealthStatus {
        private final boolean healthy;
        private final String message;
        
        public HealthStatus(boolean healthy, String message) {
            this.healthy = healthy;
            this.message = message;
        }
        
        public boolean isHealthy() {
            return healthy;
        }
        
        public String getMessage() {
            return message;
        }
        
        @Override
        public String toString() {
            return "HealthStatus{" +
                    "healthy=" + healthy +
                    ", message='" + message + '\'' +
                    '}';
        }
    }
}

