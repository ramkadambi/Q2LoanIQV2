package com.bank.loaniq.middleware.config;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for KafkaConfig.
 */
class KafkaConfigTest {
    
    @Test
    void testKafkaConfigCreation() {
        ApplicationProperties props = new ApplicationProperties();
        KafkaConfig kafkaConfig = new KafkaConfig(props);
        
        assertNotNull(kafkaConfig.getBootstrapServers());
        assertNotNull(kafkaConfig.getConsumerGroupId());
        assertNotNull(kafkaConfig.getPacs008Topic());
        assertNotNull(kafkaConfig.getPacs002Topic());
        assertNotNull(kafkaConfig.getPacs004Topic());
    }
    
    @Test
    void testGetProducerProperties() {
        ApplicationProperties props = new ApplicationProperties();
        KafkaConfig kafkaConfig = new KafkaConfig(props);
        
        Map<String, Object> producerProps = kafkaConfig.getProducerProperties();
        
        assertNotNull(producerProps);
        assertTrue(producerProps.containsKey("bootstrap.servers"));
        assertTrue(producerProps.containsKey("acks"));
        assertTrue(producerProps.containsKey("retries"));
        assertTrue(producerProps.containsKey("enable.idempotence"));
    }
    
    @Test
    void testGetConsumerProperties() {
        ApplicationProperties props = new ApplicationProperties();
        KafkaConfig kafkaConfig = new KafkaConfig(props);
        
        Map<String, Object> consumerProps = kafkaConfig.getConsumerProperties();
        
        assertNotNull(consumerProps);
        assertTrue(consumerProps.containsKey("bootstrap.servers"));
        assertTrue(consumerProps.containsKey("group.id"));
        assertTrue(consumerProps.containsKey("auto.offset.reset"));
        assertTrue(consumerProps.containsKey("enable.auto.commit"));
    }
    
    @Test
    void testKafkaConfigToString() {
        ApplicationProperties props = new ApplicationProperties();
        KafkaConfig kafkaConfig = new KafkaConfig(props);
        
        String toString = kafkaConfig.toString();
        assertNotNull(toString);
        assertTrue(toString.contains("KafkaConfig"));
    }
}

