package com.bank.loaniq.middleware.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Kafka configuration class.
 * 
 * Holds configuration for Kafka producer and consumer connections.
 */
public class KafkaConfig {
    
    private static final Logger logger = LoggerFactory.getLogger(KafkaConfig.class);
    
    private final String bootstrapServers;
    private final String consumerGroupId;
    private final String pacs008Topic;
    private final String pacs002Topic;
    private final String pacs004Topic;
    
    // Producer configuration
    private final String producerAcks;
    private final int producerRetries;
    private final boolean producerIdempotence;
    
    // Consumer configuration
    private final String consumerAutoOffsetReset;
    private final boolean consumerEnableAutoCommit;
    
    public KafkaConfig(ApplicationProperties properties) {
        this.bootstrapServers = properties.getProperty("kafka.bootstrap.servers", "localhost:9092");
        this.consumerGroupId = properties.getProperty("kafka.consumer.group.id", "loaniq-middleware");
        this.pacs008Topic = properties.getProperty("kafka.topics.pacs008", "pacs.008");
        this.pacs002Topic = properties.getProperty("kafka.topics.pacs002", "pacs.002");
        this.pacs004Topic = properties.getProperty("kafka.topics.pacs004", "pacs.004");
        
        this.producerAcks = properties.getProperty("kafka.producer.acks", "all");
        this.producerRetries = properties.getIntProperty("kafka.producer.retries", 3);
        this.producerIdempotence = properties.getBooleanProperty("kafka.producer.idempotence", true);
        
        this.consumerAutoOffsetReset = properties.getProperty("kafka.consumer.auto.offset.reset", "earliest");
        this.consumerEnableAutoCommit = properties.getBooleanProperty("kafka.consumer.enable.auto.commit", false);
        
        logger.info("Kafka Configuration loaded: bootstrapServers={}, consumerGroupId={}", 
            bootstrapServers, consumerGroupId);
    }
    
    public String getBootstrapServers() {
        return bootstrapServers;
    }
    
    public String getConsumerGroupId() {
        return consumerGroupId;
    }
    
    public String getPacs008Topic() {
        return pacs008Topic;
    }
    
    public String getPacs002Topic() {
        return pacs002Topic;
    }
    
    public String getPacs004Topic() {
        return pacs004Topic;
    }
    
    /**
     * Get Kafka producer configuration properties.
     * 
     * @return Map of producer configuration properties
     */
    public Map<String, Object> getProducerProperties() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.ACKS_CONFIG, producerAcks);
        props.put(ProducerConfig.RETRIES_CONFIG, producerRetries);
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, producerIdempotence);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringSerializer");
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringSerializer");
        return props;
    }
    
    /**
     * Get Kafka consumer configuration properties.
     * 
     * @return Map of consumer configuration properties
     */
    public Map<String, Object> getConsumerProperties() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, consumerGroupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, consumerAutoOffsetReset);
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, consumerEnableAutoCommit);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringDeserializer");
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringDeserializer");
        return props;
    }
    
    @Override
    public String toString() {
        return "KafkaConfig{" +
                "bootstrapServers='" + bootstrapServers + '\'' +
                ", consumerGroupId='" + consumerGroupId + '\'' +
                ", pacs008Topic='" + pacs008Topic + '\'' +
                ", pacs002Topic='" + pacs002Topic + '\'' +
                ", pacs004Topic='" + pacs004Topic + '\'' +
                '}';
    }
}

