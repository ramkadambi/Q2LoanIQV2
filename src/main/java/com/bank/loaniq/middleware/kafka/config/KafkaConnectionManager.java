package com.bank.loaniq.middleware.kafka.config;

import com.bank.loaniq.middleware.config.KafkaConfig;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.ListTopicsResult;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/**
 * Kafka Connection Manager.
 * 
 * Manages Kafka producer and consumer connections.
 */
public class KafkaConnectionManager {
    
    private static final Logger logger = LoggerFactory.getLogger(KafkaConnectionManager.class);
    
    private final KafkaConfig kafkaConfig;
    private AdminClient adminClient;
    private boolean connected = false;
    
    public KafkaConnectionManager(KafkaConfig kafkaConfig) {
        this.kafkaConfig = kafkaConfig;
        logger.info("Kafka Connection Manager initialized with config: {}", kafkaConfig);
    }
    
    /**
     * Establish connection to Kafka (create admin client).
     * 
     * @return true if connection successful, false otherwise
     */
    public boolean connect() {
        if (connected && adminClient != null) {
            logger.debug("Kafka connection already established");
            return true;
        }
        
        try {
            Properties props = new Properties();
            props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaConfig.getBootstrapServers());
            
            adminClient = AdminClient.create(props);
            
            // Test connection by listing topics
            ListTopicsResult topicsResult = adminClient.listTopics();
            topicsResult.names().get(5, TimeUnit.SECONDS);
            
            logger.info("Kafka connection established to {}", kafkaConfig.getBootstrapServers());
            connected = true;
            return true;
        } catch (Exception e) {
            logger.error("Failed to establish Kafka connection", e);
            connected = false;
            return false;
        }
    }
    
    /**
     * Close Kafka connection.
     */
    public void disconnect() {
        if (adminClient != null) {
            try {
                adminClient.close();
                logger.info("Kafka connection closed");
            } catch (Exception e) {
                logger.error("Error closing Kafka connection", e);
            } finally {
                adminClient = null;
                connected = false;
            }
        }
    }
    
    /**
     * Check if Kafka connection is established.
     * 
     * @return true if connected, false otherwise
     */
    public boolean isConnected() {
        return connected && adminClient != null;
    }
    
    /**
     * Perform health check on Kafka connection.
     * 
     * @return true if connection is healthy, false otherwise
     */
    public boolean healthCheck() {
        if (!connected || adminClient == null) {
            logger.warn("Kafka connection not established for health check");
            return false;
        }
        
        try {
            // Test connection by listing topics with short timeout
            ListTopicsResult topicsResult = adminClient.listTopics();
            topicsResult.names().get(2, TimeUnit.SECONDS);
            return true;
        } catch (Exception e) {
            logger.error("Kafka health check failed", e);
            return false;
        }
    }
    
    /**
     * Create a new Kafka producer instance.
     * 
     * @param <K> Key type
     * @param <V> Value type
     * @return Kafka Producer instance
     */
    public <K, V> Producer<K, V> createProducer() {
        Map<String, Object> props = new HashMap<>(kafkaConfig.getProducerProperties());
        return new KafkaProducer<>(props);
    }
    
    /**
     * Create a new Kafka consumer instance.
     * 
     * @param <K> Key type
     * @param <V> Value type
     * @return Kafka Consumer instance
     */
    public <K, V> Consumer<K, V> createConsumer() {
        Map<String, Object> props = new HashMap<>(kafkaConfig.getConsumerProperties());
        return new KafkaConsumer<>(props);
    }
    
    /**
     * Get Kafka configuration.
     * 
     * @return KafkaConfig instance
     */
    public KafkaConfig getKafkaConfig() {
        return kafkaConfig;
    }
    
    /**
     * Get AdminClient instance (for topic management, etc.).
     * 
     * @return AdminClient instance
     */
    public AdminClient getAdminClient() {
        return adminClient;
    }
}

