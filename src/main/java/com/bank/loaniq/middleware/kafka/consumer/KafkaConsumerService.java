package com.bank.loaniq.middleware.kafka.consumer;

import com.bank.loaniq.middleware.config.KafkaConfig;
import com.bank.loaniq.middleware.kafka.config.KafkaConnectionManager;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.errors.WakeupException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Kafka Consumer Service.
 * 
 * Consumes messages from Payment Engine Kafka topics (PACS.002, PACS.004, PACS.008)
 * and processes them through the message handler.
 */
public class KafkaConsumerService {
    
    private static final Logger logger = LoggerFactory.getLogger(KafkaConsumerService.class);
    
    private final KafkaConnectionManager connectionManager;
    private final KafkaConfig kafkaConfig;
    private final KafkaMessageHandler messageHandler;
    private final KafkaMessageListener messageListener;
    
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread consumerThread;
    private Consumer<String, String> consumer;
    
    private static final Duration POLL_TIMEOUT = Duration.ofMillis(100);
    
    public KafkaConsumerService(KafkaConnectionManager connectionManager,
                               KafkaConfig kafkaConfig,
                               KafkaMessageHandler messageHandler,
                               KafkaMessageListener messageListener) {
        this.connectionManager = connectionManager;
        this.kafkaConfig = kafkaConfig;
        this.messageHandler = messageHandler;
        this.messageListener = messageListener;
    }
    
    /**
     * Start consuming messages from Kafka.
     */
    public void start() {
        if (running.get()) {
            logger.warn("Kafka Consumer Service is already running");
            return;
        }
        
        logger.info("Starting Kafka Consumer Service for topics: {}, {}, {}", 
            kafkaConfig.getPacs002Topic(), kafkaConfig.getPacs004Topic(), kafkaConfig.getPacs008Topic());
        
        // Ensure Kafka connection is established
        if (!connectionManager.isConnected()) {
            logger.info("Establishing Kafka connection...");
            if (!connectionManager.connect()) {
                logger.error("Failed to establish Kafka connection. Cannot start consumer.");
                return;
            }
        }
        
        try {
            // Create consumer instance
            consumer = connectionManager.createConsumer();
            
            // Subscribe to PACS topics
            List<String> topics = Arrays.asList(
                kafkaConfig.getPacs002Topic(),
                kafkaConfig.getPacs004Topic(),
                kafkaConfig.getPacs008Topic()
            );
            consumer.subscribe(topics);
            
            logger.info("Subscribed to Kafka topics: {}", topics);
            
            running.set(true);
            
            // Start consumer thread
            consumerThread = new Thread(this::consumeMessages, "Kafka-Consumer-Thread");
            consumerThread.setDaemon(true);
            consumerThread.start();
            
            logger.info("Kafka Consumer Service started successfully");
            
        } catch (Exception e) {
            logger.error("Failed to start Kafka Consumer Service", e);
            running.set(false);
        }
    }
    
    /**
     * Stop consuming messages from Kafka.
     */
    public void stop() {
        if (!running.get()) {
            logger.warn("Kafka Consumer Service is not running");
            return;
        }
        
        logger.info("Stopping Kafka Consumer Service...");
        running.set(false);
        
        // Wake up consumer to exit poll loop
        if (consumer != null) {
            try {
                consumer.wakeup();
            } catch (Exception e) {
                logger.warn("Error waking up consumer", e);
            }
        }
        
        // Wait for consumer thread to finish
        if (consumerThread != null && consumerThread.isAlive()) {
            try {
                consumerThread.join(5000); // Wait up to 5 seconds
            } catch (InterruptedException e) {
                logger.warn("Interrupted while waiting for consumer thread to stop", e);
                Thread.currentThread().interrupt();
            }
        }
        
        // Close consumer
        if (consumer != null) {
            try {
                consumer.close();
                logger.info("Kafka consumer closed");
            } catch (Exception e) {
                logger.error("Error closing Kafka consumer", e);
            } finally {
                consumer = null;
            }
        }
        
        logger.info("Kafka Consumer Service stopped");
    }
    
    /**
     * Check if the consumer service is running.
     * 
     * @return true if running, false otherwise
     */
    public boolean isRunning() {
        return running.get();
    }
    
    /**
     * Main message consumption loop.
     * This method runs in a separate thread.
     */
    private void consumeMessages() {
        logger.info("Kafka Consumer thread started. Polling for messages...");
        
        try {
            while (running.get()) {
                try {
                    // Poll for messages
                    ConsumerRecords<String, String> records = consumer.poll(POLL_TIMEOUT);
                    
                    if (records.isEmpty()) {
                        continue; // No messages, continue polling
                    }
                    
                    logger.debug("Received {} messages from Kafka", records.count());
                    
                    // Process each record
                    for (ConsumerRecord<String, String> record : records) {
                        try {
                            processRecord(record);
                        } catch (Exception e) {
                            logger.error("Error processing record. Topic: {}, Partition: {}, Offset: {}", 
                                record.topic(), record.partition(), record.offset(), e);
                            messageListener.onError(e);
                            // Continue processing other records
                        }
                    }
                    
                    // Manual commit if auto-commit is disabled
                    if (!kafkaConfig.getConsumerProperties().containsKey("enable.auto.commit") ||
                        !Boolean.parseBoolean(kafkaConfig.getConsumerProperties().get("enable.auto.commit").toString())) {
                        try {
                            consumer.commitSync();
                            logger.debug("Committed offsets");
                        } catch (Exception e) {
                            logger.error("Error committing offsets", e);
                        }
                    }
                    
                } catch (WakeupException e) {
                    // WakeupException is expected when stopping the consumer
                    logger.debug("Consumer woken up, checking if should continue");
                    if (!running.get()) {
                        break;
                    }
                } catch (Exception e) {
                    logger.error("Error consuming messages from Kafka", e);
                    messageListener.onError(e);
                    
                    // Wait before retrying
                    try {
                        Thread.sleep(5000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        } finally {
            logger.info("Kafka Consumer thread stopped");
        }
    }
    
    /**
     * Process a single Kafka record.
     * 
     * @param record The consumer record to process
     */
    private void processRecord(ConsumerRecord<String, String> record) {
        try {
            logger.debug("Processing record. Topic: {}, Partition: {}, Offset: {}, Key: {}", 
                record.topic(), record.partition(), record.offset(), record.key());
            
            // Handle message through message handler
            messageHandler.handleMessage(
                record.topic(),
                record.value(),
                record.key(),
                record.partition(),
                record.offset()
            );
            
            // Notify listener
            messageListener.onMessage(
                record.topic(),
                record.value(),
                record.key(),
                record.partition(),
                record.offset()
            );
            
        } catch (MessageValidationException e) {
            logger.error("Message validation failed. Topic: {}, Partition: {}, Offset: {}", 
                record.topic(), record.partition(), record.offset(), e);
            
            // Handle error
            messageHandler.handleError(record.topic(), record.value(), e);
            messageListener.onError(e);
            
        } catch (Exception e) {
            logger.error("Error processing record. Topic: {}, Partition: {}, Offset: {}", 
                record.topic(), record.partition(), record.offset(), e);
            
            // Handle error
            messageHandler.handleError(record.topic(), record.value(), e);
            messageListener.onError(e);
        }
    }
}

