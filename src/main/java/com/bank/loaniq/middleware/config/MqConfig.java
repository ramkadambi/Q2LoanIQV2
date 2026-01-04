package com.bank.loaniq.middleware.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MQ configuration class.
 * 
 * Holds configuration for IBM MQ connections.
 */
public class MqConfig {
    
    private static final Logger logger = LoggerFactory.getLogger(MqConfig.class);
    
    private final String host;
    private final int port;
    private final String queueManager;
    private final String channel;
    private final String username;
    private final String password;
    private final int connectionTimeout;
    private final String outboundQueue;
    private final String inboundQueue;
    
    public MqConfig(ApplicationProperties properties) {
        this.host = properties.getProperty("mq.host", "localhost");
        this.port = properties.getIntProperty("mq.port", 1414);
        this.queueManager = properties.getProperty("mq.queueManager", "QM1");
        this.channel = properties.getProperty("mq.channel", "DEV.APP.SVRCONN");
        this.username = properties.getProperty("mq.username", "");
        this.password = properties.getProperty("mq.password", "");
        this.connectionTimeout = properties.getIntProperty("mq.connectionTimeout", 30000);
        this.outboundQueue = properties.getProperty("mq.queues.outbound", "DEV.LOANIQ.OUTBOUND");
        this.inboundQueue = properties.getProperty("mq.queues.inbound", "DEV.LOANIQ.INBOUND");
        
        logger.info("MQ Configuration loaded: host={}, port={}, queueManager={}", host, port, queueManager);
    }
    
    public String getHost() {
        return host;
    }
    
    public int getPort() {
        return port;
    }
    
    public String getQueueManager() {
        return queueManager;
    }
    
    public String getChannel() {
        return channel;
    }
    
    public String getUsername() {
        return username;
    }
    
    public String getPassword() {
        return password;
    }
    
    public int getConnectionTimeout() {
        return connectionTimeout;
    }
    
    public String getOutboundQueue() {
        return outboundQueue;
    }
    
    public String getInboundQueue() {
        return inboundQueue;
    }
    
    @Override
    public String toString() {
        return "MqConfig{" +
                "host='" + host + '\'' +
                ", port=" + port +
                ", queueManager='" + queueManager + '\'' +
                ", channel='" + channel + '\'' +
                ", outboundQueue='" + outboundQueue + '\'' +
                ", inboundQueue='" + inboundQueue + '\'' +
                '}';
    }
}

