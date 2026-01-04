# Development Roadmap: Loan IQ to Payment Engine Middleware

## Project Overview
This document outlines the step-by-step development roadmap for building a middleware that bridges Loan IQ (MQ-based) and Payment Engine (Kafka-based) systems. The project will be developed incrementally, with each module being tested and validated before proceeding to the next.

**Technology Stack:**
- Java
- Gradle (Build Tool)
- Kafka (Message Queue)
- IBM MQ (Message Queue)
- Database (for persistence layer)

---

## Phase 0: Project Foundation & Setup

**Objective:** Establish the Java project structure with Gradle and core dependencies

### Modules/Components:
1. **Gradle Project Structure**
   - Initialize Gradle project (multi-module or single module with clear package structure)
   - Configure `build.gradle` or `build.gradle.kts`
   - Set up Gradle wrapper
   - Define project structure and packages
   - Configure build scripts and tasks

2. **Core Dependencies Setup**
   - Kafka client libraries (`org.apache.kafka:kafka-clients`)
   - IBM MQ client (`com.ibm.mq:allclient` or JMS dependencies)
   - Database driver (H2 for testing, PostgreSQL/MySQL for production)
   - Testing frameworks (JUnit 5, Mockito, Testcontainers)
   - Logging framework (SLF4J with Logback)
   - JSON/XML processing (Jackson, JAXB for PACS formats)
   - Spring Boot (optional, if using Spring ecosystem)
   - Gradle plugins (Java, Application, Docker if needed)

### Deliverables:
- ✅ Buildable Gradle project
- ✅ Unit test skeleton
- ✅ Configuration framework (application.properties/YAML)
- ✅ `build.gradle` with all dependencies defined

### Testing/Validation:
- ✅ Project builds successfully (`./gradlew build`)
- ✅ All dependencies resolve correctly
- ✅ Test skeleton runs successfully
- ✅ Configuration loads properly

---

## Phase 1: Persistence Layer (Foundation)

**Objective:** Implement the minimal persistence layer for message state tracking

### Modules/Components:
1. **Database Schema Design**
   - Design message state table structure
   - Fields: `message_id`, `correlation_id`, `source_system`, `state`, `original_payload`, `translated_payload`, `direction`, `created_at`, `updated_at`, `processed_at`, `retry_count`, `error_details`
   - Create indexes for performance (state, correlation_id, created_at)
   - Database migration scripts (Flyway or Liquibase)

2. **Repository/DAO Layer**
   - Repository interfaces (JPA Repository or custom DAO)
   - CRUD operations for message state
   - Query methods (find by state, correlation ID, date ranges)
   - Transaction management configuration

3. **Entity/Model Classes**
   - Message entity class with JPA annotations or JDBC mappings
   - State enum (RECEIVED, TRANSLATED, SENT, ACKNOWLEDGED, FAILED)
   - DTOs for persistence operations
   - Direction enum (OUTBOUND, INBOUND)

### Deliverables:
- ✅ Database schema (SQL scripts/migration files)
- ✅ Repository interfaces and implementations
- ✅ Entity classes with proper annotations
- ✅ Database configuration in Gradle (test dependencies)

### Testing/Validation:
- ✅ Unit tests with in-memory database (H2)
- ✅ Integration tests using Testcontainers for database
- ✅ All CRUD operations work correctly
- ✅ Transaction rollback works on failures
- ✅ Concurrent access handling verified
- ✅ Query performance tested

---

## Phase 2: Configuration & Connection Management

**Objective:** Establish connections to MQ and Kafka with proper configuration management

### Modules/Components:
1. **Configuration Management**
   - Application properties/YAML files
   - MQ connection properties (host, port, queue manager, queue names, channel, SSL settings)
   - Kafka connection properties (bootstrap servers, topics, consumer groups, producer/consumer configs)
   - Database connection properties
   - Environment-specific configurations (dev, test, prod)

2. **Connection Factories/Managers**
   - MQ connection factory (JMS or native MQ API)
   - Kafka producer factory/builder
   - Kafka consumer factory/builder
   - Connection pooling/management
   - Connection lifecycle management

3. **Health Checks**
   - MQ connectivity check utility
   - Kafka connectivity check utility
   - Database connectivity check
   - Health check service/endpoint

### Deliverables:
- ✅ Configuration classes/utilities
- ✅ Connection manager/factory classes
- ✅ Health check endpoints or utilities
- ✅ Configuration validation

### Testing/Validation:
- ✅ Successfully connects to MQ (test/local environment)
- ✅ Successfully connects to Kafka (test/local environment)
- ✅ All health checks pass
- ✅ Connection failures are handled gracefully
- ✅ Connection retry logic works correctly
- ✅ Configuration validation catches invalid settings

---

## Phase 3: MQ Consumer (Outbound Path - Part 1)

**Objective:** Consume messages from Loan IQ MQ queues

### Modules/Components:
1. **MQ Consumer Service**
   - MQ queue listener implementation
   - Message listener service
   - Message acknowledgment handling (auto/manual)
   - Consumer lifecycle management

2. **Message Handler**
   - Receive raw Loan IQ canonical format messages
   - Parse/validate message format
   - Error handling for malformed messages
   - Message preprocessing

3. **Integration with Persistence**
   - Save received messages to database
   - Set initial state (RECEIVED)
   - Correlation ID generation/tracking
   - Transaction management for persistence

### Deliverables:
- ✅ MQ consumer service implementation
- ✅ Message listener implementation
- ✅ Basic error handling and logging
- ✅ Integration with persistence layer

### Testing/Validation:
- ✅ Unit tests with mocked MQ connection
- ✅ Integration tests with test MQ server (Testcontainers or embedded MQ)
- ✅ Messages are successfully consumed from MQ
- ✅ Messages are persisted with correct state
- ✅ Malformed message handling works
- ✅ Message acknowledgment behavior verified
- ✅ Consumer restart/recovery tested

---

## Phase 4: Translation Layer - Loan IQ to PACS.008 (Outbound Path - Part 2)

**Objective:** Translate Loan IQ canonical format to PACS.008 ISO 20022 format

### Modules/Components:
1. **Translation Service Interface**
   - Generic translation interface/contract
   - Translation result/response model
   - Translation exception handling

2. **Loan IQ to PACS.008 Translator**
   - Mapping logic (field mapping, transformation rules)
   - PACS.008 XML generation (JAXB binding or XML template engine)
   - Validation of translated PACS.008 (XML schema validation)
   - Mapping configuration (properties/JSON/YAML)

3. **Translation Error Handling**
   - Invalid mapping scenarios
   - Missing required fields handling
   - Data type conversion errors
   - Validation error reporting

### Deliverables:
- ✅ Translation service implementation
- ✅ Mapping configuration/rules file
- ✅ PACS.008 XML generation logic
- ✅ XML schema files for validation

### Testing/Validation:
- ✅ Unit tests with sample Loan IQ messages
- ✅ Validate PACS.008 XML structure (schema validation)
- ✅ Field mapping accuracy verified
- ✅ Edge cases handled (missing fields, null values, special characters)
- ✅ Integration test: end-to-end from sample Loan IQ message to valid PACS.008
- ✅ Performance test: translation speed

---

## Phase 5: Kafka Producer (Outbound Path - Part 3)

**Objective:** Publish translated PACS.008 messages to Kafka topics

### Modules/Components:
1. **Kafka Producer Service**
   - Producer configuration (acks, retries, idempotence, compression)
   - Message publishing logic
   - Error handling and retry logic
   - Producer lifecycle management

2. **Integration with Translation**
   - Receive translated PACS.008 messages
   - Publish to appropriate Kafka topic
   - Update persistence state (TRANSLATED → SENT)
   - Transaction coordination

3. **Producer Callbacks**
   - Success callback (update state to SENT)
   - Failure callback (update state to FAILED, trigger retry logic)
   - Metadata handling (partition, offset)

### Deliverables:
- ✅ Kafka producer service implementation
- ✅ Producer configuration
- ✅ State update logic on send
- ✅ Error handling and callbacks

### Testing/Validation:
- ✅ Unit tests with mocked Kafka producer
- ✅ Integration tests with test Kafka cluster (Testcontainers)
- ✅ Messages successfully published to Kafka
- ✅ State updated correctly in database
- ✅ Failure scenarios handled (Kafka down, network issues)
- ✅ Idempotency verified (duplicate publishing)
- ✅ Producer performance tested

---

## Phase 6: Outbound Flow Integration & Testing

**Objective:** Integrate MQ Consumer → Translation → Kafka Producer end-to-end for outbound flow

### Modules/Components:
1. **Outbound Orchestrator/Service**
   - Coordinate MQ Consumer → Translation → Kafka Producer flow
   - Error handling across all components
   - Transaction boundaries and management
   - Flow control and backpressure handling

2. **State Machine Management**
   - State transitions (RECEIVED → TRANSLATED → SENT → ACKNOWLEDGED)
   - State validation and consistency checks
   - State transition logging

3. **Error Recovery**
   - Failed translation handling
   - Failed Kafka publish handling
   - Retry mechanisms integration
   - Dead letter queue preparation

### Deliverables:
- ✅ Integrated outbound flow service
- ✅ End-to-end processing pipeline
- ✅ Error recovery logic
- ✅ State machine implementation

### Testing/Validation:
- ✅ End-to-end integration test (MQ → Kafka)
- ✅ Test with real sample data (Loan IQ format)
- ✅ Error scenarios tested (translation failure, Kafka failure, MQ failure)
- ✅ State transitions verified in database
- ✅ No message loss on failures
- ✅ Performance testing (throughput, latency, concurrent processing)
- ✅ Load testing with multiple messages

---

## Phase 7: Kafka Consumer (Inbound Path - Part 1)

**Objective:** Consume notification messages from Payment Engine Kafka topics

### Modules/Components:
1. **Kafka Consumer Service**
   - Subscribe to Kafka topics (PACS.002, PACS.004, PACS.008 notifications)
   - Consumer group configuration
   - Message listener implementation
   - Consumer lifecycle management

2. **Message Routing**
   - Route based on message type (PACS.002, PACS.004, PACS.008)
   - Parse message type/format
   - Topic-to-message-type mapping
   - Message preprocessing

3. **Integration with Persistence**
   - Save received Kafka messages to database
   - Set initial state (RECEIVED)
   - Correlation ID extraction/tracking
   - Link with outbound messages if applicable

### Deliverables:
- ✅ Kafka consumer service implementation
- ✅ Message routing logic
- ✅ Message persistence integration
- ✅ Consumer configuration

### Testing/Validation:
- ✅ Unit tests with mocked Kafka consumer
- ✅ Integration tests with test Kafka cluster
- ✅ Messages consumed from multiple topics
- ✅ Messages persisted correctly
- ✅ Consumer group behavior verified
- ✅ Offset management works correctly
- ✅ Consumer rebalancing tested

---

## Phase 8: Translation Layer - PACS to Loan IQ Canonical (Inbound Path - Part 2)

**Objective:** Translate PACS.002/004/008 formats to Loan IQ canonical format

### Modules/Components:
1. **PACS Parser**
   - Parse PACS.002, PACS.004, PACS.008 XML
   - Extract relevant fields from each PACS type
   - Handle different PACS message structures
   - XML schema validation

2. **PACS to Loan IQ Translator**
   - Mapping logic for each PACS type (separate translators)
   - Loan IQ canonical format generation
   - Field mapping and transformation rules
   - Mapping configuration for each PACS type

3. **Translation Router**
   - Route to appropriate translator based on PACS type
   - Handle translation errors per message type
   - Translation result aggregation

### Deliverables:
- ✅ PACS parser implementation
- ✅ Multiple translator implementations (one per PACS type)
- ✅ Translation router/service
- ✅ Mapping configurations for each PACS type

### Testing/Validation:
- ✅ Unit tests with sample PACS messages (all types)
- ✅ Validate translated Loan IQ format
- ✅ Each PACS type handled correctly (002, 004, 008)
- ✅ Schema validation for Loan IQ format
- ✅ Integration test: PACS message → Loan IQ canonical
- ✅ Edge cases: incomplete PACS messages, optional fields

---

## Phase 9: MQ Producer (Inbound Path - Part 3)

**Objective:** Publish translated Loan IQ messages back to MQ queues

### Modules/Components:
1. **MQ Producer Service**
   - Message publishing to MQ queues
   - Queue selection logic (which queue for which message type)
   - Error handling and retry logic
   - Producer lifecycle management

2. **Integration with Translation**
   - Receive translated Loan IQ messages
   - Publish to appropriate MQ queue
   - Update persistence state (TRANSLATED → SENT)
   - Transaction coordination

3. **Delivery Confirmation**
   - Handle MQ acknowledgments/confirmations
   - Update state to ACKNOWLEDGED
   - Track delivery status

### Deliverables:
- ✅ MQ producer service implementation
- ✅ Queue routing logic
- ✅ State update on successful delivery
- ✅ Delivery confirmation handling

### Testing/Validation:
- ✅ Unit tests with mocked MQ producer
- ✅ Integration tests with test MQ server
- ✅ Messages successfully published to MQ
- ✅ Correct queue selection verified
- ✅ State updated correctly
- ✅ Error handling verified (MQ down, queue full)
- ✅ Message delivery confirmation works

---

## Phase 10: Inbound Flow Integration & Testing

**Objective:** Integrate Kafka Consumer → Translation → MQ Producer end-to-end for inbound flow

### Modules/Components:
1. **Inbound Orchestrator/Service**
   - Coordinate Kafka Consumer → Translation → MQ Producer flow
   - Error handling across components
   - Transaction management
   - Flow control

2. **State Management**
   - State transitions for inbound flow
   - Correlation with outbound messages (if applicable)
   - State consistency checks

3. **Error Recovery**
   - Failed translation handling
   - Failed MQ publish handling
   - Retry mechanisms
   - Error notification

### Deliverables:
- ✅ Integrated inbound flow service
- ✅ End-to-end inbound pipeline
- ✅ Error recovery logic
- ✅ State management for inbound

### Testing/Validation:
- ✅ End-to-end integration test (Kafka → MQ)
- ✅ Test with real PACS sample data
- ✅ Error scenarios handled correctly
- ✅ State transitions verified
- ✅ Performance testing (throughput, latency)
- ✅ Load testing with multiple PACS messages

---

## Phase 11: Resilience & Atomicity Enhancements

**Objective:** Add resilience patterns and ensure atomicity guarantees

### Modules/Components:
1. **Retry Mechanism**
   - Configurable retry policies
   - Exponential backoff implementation
   - Retry queue/service
   - Retry limit configuration
   - Retry state tracking

2. **Dead-Letter Queue (DLQ) Handling**
   - DLQ for permanently failed messages
   - DLQ monitoring/alerting
   - Manual reprocessing capability
   - DLQ message analysis tools

3. **Transaction Management**
   - Ensure atomicity between persistence and message publishing
   - Two-phase commit or compensating transactions
   - Idempotency handlers
   - Transaction recovery

4. **Circuit Breaker Pattern**
   - Circuit breakers for MQ connections
   - Circuit breakers for Kafka connections
   - Fallback mechanisms
   - Circuit state monitoring

5. **Message Recovery Service**
   - Recover stuck messages (in-flight state)
   - Scheduled recovery jobs
   - Reprocessing capability
   - Recovery metrics and reporting

### Deliverables:
- ✅ Retry service implementation
- ✅ DLQ handlers and management
- ✅ Transaction management implementation
- ✅ Circuit breaker implementation
- ✅ Recovery service and scheduled jobs

### Testing/Validation:
- ✅ Retry logic tested with various failure scenarios
- ✅ DLQ functionality verified
- ✅ Atomicity guarantees tested (simulate failures at different stages)
- ✅ Circuit breaker behavior verified
- ✅ Recovery service processes stuck messages correctly
- ✅ Idempotency verified (duplicate message handling)
- ✅ Transaction rollback works correctly

---

## Phase 12: Monitoring, Logging & Observability

**Objective:** Add comprehensive monitoring, logging, and observability features

### Modules/Components:
1. **Logging Framework**
   - Structured logging (JSON format)
   - Log levels configuration
   - Correlation IDs in all logs
   - MDC (Mapped Diagnostic Context) for tracing
   - Log aggregation preparation

2. **Metrics Collection**
   - Message processing metrics (count, latency, throughput)
   - Error rates by type
   - Translation success/failure rates
   - Queue depth metrics
   - System resource metrics
   - Micrometer or similar metrics library integration

3. **Health Checks**
   - Component health endpoints (REST or similar)
   - Dependency health (MQ, Kafka, DB)
   - Health check aggregation
   - Health status reporting

4. **Alerting**
   - Error threshold alerts
   - Processing delay alerts
   - Connection failure alerts
   - DLQ size alerts
   - Alert configuration and routing

### Deliverables:
- ✅ Logging configuration and structured logging
- ✅ Metrics collection and exposure (Prometheus format)
- ✅ Health check endpoints
- ✅ Alerting configuration
- ✅ Monitoring dashboard configuration (if applicable)

### Testing/Validation:
- ✅ Logs contain correlation IDs and proper structure
- ✅ Metrics exposed correctly and accurate
- ✅ Health checks reflect actual system state
- ✅ Alerts trigger appropriately
- ✅ Log aggregation works (if configured)
- ✅ Metrics dashboard displays data correctly

---

## Phase 13: End-to-End Testing & Validation

**Objective:** Comprehensive testing of the complete system

### Modules/Components:
1. **End-to-End Test Scenarios**
   - Complete outbound flow (MQ → Kafka)
   - Complete inbound flow (Kafka → MQ)
   - Error scenarios (all failure points)
   - High volume scenarios
   - Concurrent processing scenarios

2. **Performance Testing**
   - Load testing (expected message volume)
   - Stress testing (beyond expected volume)
   - Latency measurement (end-to-end)
   - Throughput measurement
   - Resource utilization monitoring

3. **Chaos Testing**
   - Simulate MQ failures
   - Simulate Kafka failures
   - Simulate database failures
   - Simulate network partitions
   - Verify recovery behavior in all scenarios

4. **Integration Testing with Test Environments**
   - Test with test MQ environment
   - Test with test Kafka environment
   - Validate with actual format samples from both systems
   - Cross-system integration validation

### Deliverables:
- ✅ Comprehensive test suite (E2E tests)
- ✅ Performance test results and reports
- ✅ Chaos test results and recovery verification
- ✅ Test documentation and test cases
- ✅ Test data samples

### Testing/Validation:
- ✅ All test scenarios pass
- ✅ Performance meets requirements (latency, throughput)
- ✅ System recovers from all failure scenarios
- ✅ No message loss in any scenario
- ✅ Atomicity maintained in all failure scenarios
- ✅ System handles expected load
- ✅ All acceptance criteria met

---

## Phase 14: Documentation & Deployment Preparation

**Objective:** Prepare comprehensive documentation and deployment artifacts

### Modules/Components:
1. **Technical Documentation**
   - Architecture documentation
   - System design document
   - Component documentation
   - API documentation (if applicable)
   - Configuration reference guide

2. **Operational Documentation**
   - Deployment guide
   - Configuration guide (environment-specific)
   - Troubleshooting guide
   - Runbooks for common scenarios
   - Disaster recovery procedures

3. **Deployment Artifacts**
   - Docker images (if containerized)
   - Gradle build scripts for deployment
   - Database migration scripts (finalized)
   - Deployment automation scripts
   - Environment configuration templates

4. **Runbooks**
   - Operational procedures
   - Monitoring procedures
   - Recovery procedures
   - Maintenance procedures
   - Incident response procedures

### Deliverables:
- ✅ Complete technical documentation
- ✅ Operational documentation and runbooks
- ✅ Deployment artifacts and scripts
- ✅ Configuration templates
- ✅ Deployment checklist

### Testing/Validation:
- ✅ Documentation reviewed and approved
- ✅ Deployment tested in test/staging environment
- ✅ All procedures validated
- ✅ Runbooks tested with actual scenarios
- ✅ Deployment automation works correctly

---

## Development Principles Throughout All Phases

### Core Principles:
1. **Test-Driven Development (TDD)** - Write tests before or alongside implementation where applicable
2. **Continuous Integration** - Build and test after each phase completion
3. **Code Reviews** - Review code after each module completion
4. **Incremental Commits** - Commit working code after each component
5. **Mock External Dependencies** - Use mocks in early phases, Testcontainers in later phases
6. **Configuration Externalization** - All configuration externalized from day one
7. **Comprehensive Logging** - Log all important operations and errors
8. **Error Handling** - Proper error handling in every component
9. **Code Quality** - Maintain code quality standards (static analysis, code coverage)
10. **Documentation** - Document as you build, not as an afterthought

---

## Recommended Module Structure (Java Package Organization)

```
com.bank.loaniq.middleware
├── config/                    # Phase 2
│   ├── MqConfig.java
│   ├── KafkaConfig.java
│   ├── DatabaseConfig.java
│   └── ApplicationProperties.java
│
├── persistence/               # Phase 1
│   ├── entity/
│   │   ├── MessageEntity.java
│   │   └── MessageState.java (enum)
│   ├── repository/
│   │   └── MessageRepository.java
│   └── model/
│       └── MessageDto.java
│
├── mq/                        # Phases 3, 9
│   ├── consumer/
│   │   ├── MqConsumerService.java
│   │   └── MqMessageListener.java
│   ├── producer/
│   │   ├── MqProducerService.java
│   │   └── MqQueueRouter.java
│   └── connection/
│       └── MqConnectionManager.java
│
├── kafka/                     # Phases 5, 7
│   ├── producer/
│   │   ├── KafkaProducerService.java
│   │   └── KafkaTopicRouter.java
│   ├── consumer/
│   │   ├── KafkaConsumerService.java
│   │   └── KafkaMessageListener.java
│   └── config/
│       └── KafkaConfig.java
│
├── translation/               # Phases 4, 8
│   ├── loaniq/
│   │   ├── LoanIqToPacs008Translator.java
│   │   └── LoanIqCanonicalParser.java
│   ├── pacs/
│   │   ├── PacsParser.java
│   │   ├── Pacs002ToLoanIqTranslator.java
│   │   ├── Pacs004ToLoanIqTranslator.java
│   │   └── Pacs008ToLoanIqTranslator.java
│   ├── mapper/
│   │   └── MappingConfiguration.java
│   └── service/
│       └── TranslationService.java
│
├── service/                   # Phases 6, 10
│   ├── outbound/
│   │   ├── OutboundOrchestrator.java
│   │   └── OutboundFlowService.java
│   ├── inbound/
│   │   ├── InboundOrchestrator.java
│   │   └── InboundFlowService.java
│   └── statemachine/
│       └── MessageStateMachine.java
│
├── resilience/                # Phase 11
│   ├── retry/
│   │   ├── RetryService.java
│   │   └── RetryPolicy.java
│   ├── circuitbreaker/
│   │   ├── MqCircuitBreaker.java
│   │   └── KafkaCircuitBreaker.java
│   ├── recovery/
│   │   ├── MessageRecoveryService.java
│   │   └── RecoveryScheduler.java
│   └── dlq/
│       └── DeadLetterQueueHandler.java
│
├── monitoring/                # Phase 12
│   ├── metrics/
│   │   └── MetricsCollector.java
│   ├── health/
│   │   └── HealthCheckService.java
│   └── logging/
│       └── LoggingConfig.java
│
└── util/
    ├── CorrelationIdGenerator.java
    └── DateTimeUtil.java
```

---

## Gradle Project Structure

### Recommended Gradle Setup:

```
project-root/
├── build.gradle (or build.gradle.kts)
├── settings.gradle (or settings.gradle.kts)
├── gradle/
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/bank/loaniq/middleware/
│   │   ├── resources/
│   │   │   ├── application.properties
│   │   │   ├── application-dev.properties
│   │   │   ├── application-test.properties
│   │   │   ├── application-prod.properties
│   │   │   └── db/migration/ (for Flyway/Liquibase)
│   │   └── config/
│   │       └── logback.xml
│   └── test/
│       ├── java/
│       │   └── com/bank/loaniq/middleware/
│       └── resources/
│           └── test-application.properties
├── docs/
│   ├── architecture/
│   ├── api/
│   └── operations/
└── scripts/
    ├── build.sh
    ├── deploy.sh
    └── test.sh
```

### Key Gradle Dependencies (to be added incrementally):

```groovy
// Core
implementation 'org.springframework.boot:spring-boot-starter' (optional)
implementation 'org.apache.kafka:kafka-clients:3.x.x'
implementation 'com.ibm.mq:allclient:9.x.x'
implementation 'com.fasterxml.jackson.core:jackson-databind'
implementation 'javax.xml.bind:jaxb-api'
implementation 'org.glassfish.jaxb:jaxb-runtime'

// Database (choose one)
implementation 'org.postgresql:postgresql'
implementation 'com.h2database:h2' // for testing

// JPA (if using)
implementation 'org.springframework.boot:spring-boot-starter-data-jpa' (optional)
// OR
implementation 'org.hibernate:hibernate-core'

// Testing
testImplementation 'org.junit.jupiter:junit-jupiter'
testImplementation 'org.mockito:mockito-core'
testImplementation 'org.testcontainers:testcontainers'
testImplementation 'org.testcontainers:kafka'
testImplementation 'org.testcontainers:postgresql'
testImplementation 'com.h2database:h2'

// Logging
implementation 'org.slf4j:slf4j-api'
implementation 'ch.qos.logback:logback-classic'

// Metrics (Phase 12)
implementation 'io.micrometer:micrometer-core'
implementation 'io.micrometer:micrometer-registry-prometheus'

// Resilience (Phase 11)
implementation 'io.github.resilience4j:resilience4j-retry'
implementation 'io.github.resilience4j:resilience4j-circuitbreaker'
```

---

## Success Criteria Summary

### Functional Requirements:
- ✅ Successfully consumes messages from Loan IQ MQ
- ✅ Translates Loan IQ format to PACS.008
- ✅ Publishes PACS.008 to Payment Engine Kafka
- ✅ Consumes PACS.002/004/008 from Payment Engine Kafka
- ✅ Translates PACS formats to Loan IQ canonical
- ✅ Publishes Loan IQ format back to MQ
- ✅ Maintains message state in persistence layer
- ✅ Ensures atomicity of operations
- ✅ Handles errors and retries gracefully

### Non-Functional Requirements:
- ✅ System is resilient to failures
- ✅ No message loss
- ✅ Atomicity guaranteed
- ✅ Performance meets requirements
- ✅ System is observable (logging, metrics, health checks)
- ✅ System is maintainable and well-documented
- ✅ Code quality standards met
- ✅ Comprehensive test coverage

---

## Notes

- Each phase should be completed, tested, and validated before moving to the next
- Use feature branches for each phase/module
- Merge to main/master only after phase completion and validation
- Regular code reviews throughout development
- Update this roadmap as needed based on learnings and requirements changes
- Consider using Gradle multi-module setup if the project grows large
- Keep dependencies up to date and monitor security vulnerabilities

---

**Document Version:** 1.0  
**Last Updated:** [Current Date]  
**Owner:** Development Team

