# LoanIQ to Payment Engine Middleware - Future Architecture Document

**Version:** 1.0  
**Date:** 2024  
**Audience:** Peer Architects, Technical Review Board, Architecture Planning  
**Classification:** Future State Architecture  
**Status:** Proposed Architecture for Next Evolution

---

## Executive Summary

This document outlines the **future state architecture** for the LoanIQ to Payment Engine Middleware, designed to address the limitations of the current synchronous, single-instance architecture. The future architecture enables:

- **Horizontal Scaling**: Multiple instances processing messages independently
- **Async Processing**: Non-blocking, queue-based message flow
- **Reduced DB Latency Impact**: Event sourcing and async state updates
- **Elimination of Synchronous Blocks**: Fully asynchronous processing pipeline
- **Improved Delivery Guarantees**: Outbox pattern and event sourcing for stronger consistency

### Key Improvements Over Current Architecture

| Aspect | Current Architecture | Future Architecture |
|--------|---------------------|---------------------|
| **Scaling** | Vertical only (single instance) | Horizontal (multiple instances) |
| **Processing** | Synchronous (blocking) | Asynchronous (non-blocking) |
| **DB Impact** | Synchronous writes (latency) | Event sourcing + async writes |
| **Consistency** | Best-effort delivery | Outbox pattern + event sourcing |
| **Availability** | Active-passive | Active-active (multiple instances) |
| **Throughput** | ~1000 msg/hour | 10,000+ msg/hour (scalable) |

### Migration Path

- **Phase 1**: Introduce async queues, maintain DB state tracking
- **Phase 2**: Implement outbox pattern for better consistency
- **Phase 3**: Adopt event sourcing for audit and state
- **Phase 4**: Full horizontal scaling with service mesh

---

## 1. Architecture Overview

### 1.1 Target Architecture Pattern

**Pattern**: **Event-Driven Microservices with Event Sourcing and Outbox Pattern**

- **Message Flow**: Queue-based async processing between components
- **State Management**: Event sourcing with CQRS (Command Query Responsibility Segregation)
- **Consistency**: Outbox pattern for transactional message publishing
- **Scaling**: Horizontal scaling via multiple instances and consumer groups

### 1.2 High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         FUTURE STATE ARCHITECTURE                        │
└─────────────────────────────────────────────────────────────────────────┘

┌─────────────┐                    ┌──────────────────────────────────┐                    ┌─────────────┐
│   LoanIQ    │                    │      Middleware Cluster          │                    │   Payment   │
│   System    │◄──────────────────►│   (Multiple Instances)           │◄──────────────────►│   Engine    │
│             │                    │                                  │                    │             │
└─────────────┘                    └──────────────────────────────────┘                    └─────────────┘
      IBM MQ                            Async Queues + Event Store                            Kafka
   (Queues)                                  (Kafka/RabbitMQ)                              (Topics)
      │                                        │          │                                    │
      │                                        │          │                                    │
      └────────────────────────────────────────┴──────────┴────────────────────────────────────┘
                                          Event Store (Event Sourcing)
                                          Read Models (CQRS)
```

### 1.3 Component Architecture (Future State)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    ASYNC QUEUE-BASED PROCESSING LAYER                    │
│                                                                          │
│  ┌──────────────┐      ┌──────────────┐      ┌──────────────┐          │
│  │ MQ Consumer  │─────►│  Translation │─────►│Kafka Producer│          │
│  │   Service    │Queue │    Service   │Queue │   Service    │          │
│  └──────────────┘      └──────────────┘      └──────────────┘          │
│        │                      │                      │                   │
│        │                      │                      │                   │
│        ▼                      ▼                      ▼                   │
│  ┌──────────────┐      ┌──────────────┐      ┌──────────────┐          │
│  │   Outbox     │      │   Outbox     │      │   Outbox     │          │
│  │  Publisher   │      │  Publisher   │      │  Publisher   │          │
│  └──────────────┘      └──────────────┘      └──────────────┘          │
└─────────────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                    EVENT STORE & READ MODELS (CQRS)                      │
│                                                                          │
│  ┌──────────────────┐          ┌──────────────────┐                    │
│  │   Event Store    │          │   Read Models    │                    │
│  │  (Event Sourcing)│          │  (Query Views)   │                    │
│  │                  │          │                  │                    │
│  │ - Message Events │          │ - Message State  │                    │
│  │ - State Changes  │          │ - Metrics        │                    │
│  │ - Audit Trail    │          │ - Reporting      │                    │
│  └──────────────────┘          └──────────────────┘                    │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Key Architectural Changes

### 2.1 Async Queue-Based Processing

#### Current Architecture (Synchronous)
```
MQ Consumer → Translation Service → Kafka Producer
     (blocking)        (blocking)        (blocking)
```

#### Future Architecture (Asynchronous)
```
MQ Consumer → Queue → Translation Service → Queue → Kafka Producer
  (async)    (Kafka)      (async)        (Kafka)      (async)
```

**Benefits**:
- **Non-blocking**: Components don't wait for downstream processing
- **Decoupling**: Components communicate via queues, not direct calls
- **Horizontal Scaling**: Multiple instances can consume from same queue
- **Resilience**: Messages persist in queues (survive instance failures)
- **Backpressure Handling**: Queue depth indicates system load

**Implementation**:
- Use Kafka as internal message queue (or RabbitMQ for simpler cases)
- Topics: `loaniq.inbound`, `translation.outbound`, `kafka.publish.inbound`
- Consumer groups enable horizontal scaling

### 2.2 Outbox Pattern for Transactional Publishing

#### Problem with Current Architecture
- **Best-Effort Delivery**: State update and message send are not atomic
- **Inconsistency Risk**: Message sent but state not updated (or vice versa)

#### Solution: Outbox Pattern

**Pattern**: Write message to outbox table in same transaction as state update, then publish asynchronously

```
1. Begin Transaction
2. Update message state (Event Store)
3. Insert message into Outbox table (same transaction)
4. Commit Transaction
5. Outbox Publisher (async) reads from Outbox and publishes to queue
6. Delete from Outbox after successful publish
```

**Benefits**:
- **Transactional Consistency**: State update and outbox insert are atomic
- **Guaranteed Delivery**: Outbox ensures message is eventually published
- **Idempotency**: Outbox publisher can retry safely (idempotent keys)

**Implementation**:
- Outbox table: `message_outbox` (message_id, payload, topic, partition_key, created_at)
- Outbox Publisher service polls outbox table and publishes to queues
- After successful publish, delete from outbox (or mark as published)

### 2.3 Event Sourcing for State Management

#### Current Architecture
- **State Storage**: Current state in database table
- **Limitation**: Only current state stored (no history, audit trail limited)

#### Future Architecture: Event Sourcing

**Pattern**: Store all state changes as events, derive current state by replaying events

```
Event Store:
- MessageReceivedEvent (messageId, payload, timestamp)
- MessageTranslatedEvent (messageId, translatedPayload, timestamp)
- MessagePublishedEvent (messageId, topic, timestamp)
- MessageAcknowledgedEvent (messageId, timestamp)
- MessageFailedEvent (messageId, error, timestamp)

Current State = Replay all events for messageId
```

**Benefits**:
- **Complete Audit Trail**: Every state change is an event
- **Time Travel**: Can reconstruct state at any point in time
- **Reduced DB Latency**: Events written async, current state derived from read model
- **Event Replay**: Can reprocess events, build new read models

**Read Models (CQRS)**:
- **Write Side**: Event Store (append-only, fast writes)
- **Read Side**: Read Models (materialized views, optimized for queries)
- **Sync**: Event handlers update read models asynchronously

**Implementation**:
- Event Store: Kafka topics or database table (append-only)
- Read Models: Materialized views (message_state_current, message_metrics, etc.)
- Event Handlers: Update read models asynchronously

### 2.4 Horizontal Scaling Architecture

#### Current Architecture Limitation
- **Single Instance**: Cannot run multiple instances (would process same messages)
- **Vertical Scaling Only**: Must scale up (more CPU/memory)

#### Future Architecture: Horizontal Scaling

**Scaling Strategy**:
1. **Queue-Based**: Messages in queues (Kafka topics)
2. **Consumer Groups**: Multiple instances consume from same queue
3. **Partitioning**: Messages partitioned by correlation_id or message_id
4. **Load Distribution**: Kafka/RabbitMQ distributes messages across consumers

**Scaling Points**:
- **MQ Consumer**: Multiple instances consume from MQ (requires MQ clustering or queue distribution)
- **Translation Service**: Multiple instances consume from `loaniq.inbound` topic
- **Kafka Producer**: Multiple instances consume from `translation.outbound` topic
- **Event Store**: Kafka partitions enable horizontal scaling

**Deployment**:
- **Kubernetes**: Deploy multiple pods (instances)
- **Auto-scaling**: Scale based on queue depth or CPU/memory
- **Service Mesh**: Istio/Linkerd for service-to-service communication

### 2.5 Reduction of DB Latency Impact

#### Current Architecture
- **Synchronous DB Writes**: Every state transition writes to database (blocks processing)
- **Latency Impact**: DB write latency adds to end-to-end latency

#### Future Architecture: Async DB Operations

**Strategies**:

1. **Event Sourcing (Append-Only Writes)**
   - Events appended to event store (fast, no updates/deletes)
   - Read models updated asynchronously
   - **Benefit**: Fast writes, no blocking

2. **Write-Behind Caching**
   - Write to cache first (in-memory)
   - Async writer batches writes to database
   - **Benefit**: Non-blocking, reduced DB load

3. **Read Models (CQRS)**
   - Write to event store (fast)
   - Read models updated asynchronously
   - Queries use read models (optimized)
   - **Benefit**: Fast writes, optimized reads

4. **Database Sharding** (Future)
   - Partition events by time or message_id
   - Distribute load across database shards
   - **Benefit**: Horizontal database scaling

**Implementation**:
- Event Store: Kafka topics (no database for events) or append-only database table
- Read Models: Materialized views updated by event handlers
- Write-Behind: Redis/cache for temporary state, async batch writes

### 2.6 Elimination of Synchronous Blocks

#### Current Architecture
- **Blocking Operations**: Translation and Kafka publish block main thread
- **Resource Utilization**: Threads blocked waiting for external systems

#### Future Architecture: Fully Async

**Non-Blocking Operations**:

1. **MQ Consumer**
   - Async message consumption (Kafka consumer API)
   - Non-blocking queue operations

2. **Translation Service**
   - Async processing (CompletableFuture, reactive streams)
   - Non-blocking I/O (if external translation service)

3. **Kafka Producer**
   - Async publishing (already async in current architecture)
   - Callback-based completion

4. **Event Store Writes**
   - Async append to event store
   - Non-blocking writes

5. **Outbox Publisher**
   - Async polling and publishing
   - Non-blocking queue operations

**Reactive Programming**:
- Use reactive frameworks (Spring WebFlux, Project Reactor)
- Non-blocking I/O throughout
- Backpressure handling

---

## 3. Detailed Component Design

### 3.1 Async Queue-Based Flow

#### 3.1.1 Outbound Flow (Async)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        OUTBOUND FLOW (ASYNC)                             │
└─────────────────────────────────────────────────────────────────────────┘

1. MQ Consumer Service
   ├─ Consumes message from MQ queue
   ├─ Publishes to: loaniq.inbound topic (Kafka)
   └─ Async: Non-blocking publish

2. Translation Service (Consumer)
   ├─ Consumes from: loaniq.inbound topic (Kafka Consumer Group)
   ├─ Translates: LoanIQ JSON → PACS.008 XML
   ├─ Publishes event: MessageTranslatedEvent (Event Store)
   ├─ Publishes to: translation.outbound topic (Kafka)
   └─ Async: Non-blocking processing

3. Kafka Producer Service (Consumer)
   ├─ Consumes from: translation.outbound topic (Kafka Consumer Group)
   ├─ Publishes to: Payment Engine Kafka topic
   ├─ Publishes event: MessagePublishedEvent (Event Store)
   └─ Async: Non-blocking publish

All steps are independent, can scale horizontally
```

#### 3.1.2 Inbound Flow (Async)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        INBOUND FLOW (ASYNC)                              │
└─────────────────────────────────────────────────────────────────────────┘

1. Kafka Consumer Service
   ├─ Consumes message from Payment Engine Kafka topic
   ├─ Publishes to: pacs.inbound topic (Kafka)
   └─ Async: Non-blocking publish

2. Translation Service (Consumer)
   ├─ Consumes from: pacs.inbound topic (Kafka Consumer Group)
   ├─ Translates: PACS XML → LoanIQ JSON
   ├─ Publishes event: MessageTranslatedEvent (Event Store)
   ├─ Publishes to: translation.mq.outbound topic (Kafka)
   └─ Async: Non-blocking processing

3. MQ Producer Service (Consumer)
   ├─ Consumes from: translation.mq.outbound topic (Kafka Consumer Group)
   ├─ Publishes to: LoanIQ MQ queue
   ├─ Publishes event: MessagePublishedEvent (Event Store)
   └─ Async: Non-blocking publish
```

### 3.2 Event Sourcing Implementation

#### 3.2.1 Event Store Structure

**Events**:
```java
// Base Event
interface MessageEvent {
    UUID messageId();
    String correlationId();
    LocalDateTime timestamp();
}

// Specific Events
class MessageReceivedEvent implements MessageEvent {
    String sourceSystem;
    String originalPayload;
    Direction direction;
}

class MessageTranslatedEvent implements MessageEvent {
    String translatedPayload;
    String sourceFormat;
    String targetFormat;
}

class MessagePublishedEvent implements MessageEvent {
    String targetSystem;
    String topic;
    String partitionKey;
}

class MessageAcknowledgedEvent implements MessageEvent {
    String acknowledgedBy;
}

class MessageFailedEvent implements MessageEvent {
    String errorDetails;
    MessageState failedState;
    int retryCount;
}
```

**Event Store**:
- **Storage**: Kafka topics (`message-events`) or database table (append-only)
- **Partitioning**: By messageId or correlationId (ensures ordering)
- **Retention**: Configurable (90 days, 1 year, etc.)

#### 3.2.2 Read Models (CQRS)

**Read Models**:
```
1. message_state_current
   - Current state of each message
   - Derived from events (last event determines state)
   - Indexed by messageId, correlationId

2. message_metrics
   - Aggregated metrics (counts, rates)
   - Updated by event handlers
   - Used for monitoring/dashboards

3. message_timeline
   - Complete timeline of events per message
   - Used for troubleshooting/audit
```

**Event Handlers**:
- Consume events from event store
- Update read models asynchronously
- Can have multiple handlers (one per read model)

### 3.3 Outbox Pattern Implementation

#### 3.3.1 Outbox Table Schema

```sql
CREATE TABLE message_outbox (
    outbox_id UUID PRIMARY KEY,
    message_id UUID NOT NULL,
    correlation_id VARCHAR(255),
    topic VARCHAR(255) NOT NULL,
    partition_key VARCHAR(255),
    payload TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    published_at TIMESTAMP,
    retry_count INT DEFAULT 0,
    INDEX idx_unpublished (published_at, created_at)
);
```

#### 3.3.2 Outbox Publisher Service

**Responsibilities**:
- Poll outbox table for unpublished messages
- Publish messages to Kafka topics
- Mark as published (or delete) after successful publish
- Retry failed publishes

**Implementation**:
```java
@Service
class OutboxPublisherService {
    // Poll outbox table
    List<OutboxMessage> findUnpublishedMessages(int limit);
    
    // Publish to Kafka
    void publishToKafka(OutboxMessage message);
    
    // Mark as published
    void markAsPublished(UUID outboxId);
    
    // Retry logic
    void retryFailedPublishes();
}
```

### 3.4 Component Services (Future State)

#### 3.4.1 MQ Consumer Service (Async)

**Changes**:
- Publishes to Kafka topic instead of calling handler directly
- Non-blocking MQ consumption
- Multiple instances can consume (if MQ supports clustering)

**Flow**:
```
MQ Queue → MQ Consumer → Kafka Topic (loaniq.inbound)
                          ↓
                    Outbox Pattern
                          ↓
                    Event Store
```

#### 3.4.2 Translation Service (Async Consumer)

**Changes**:
- Consumes from Kafka topic (not direct method call)
- Processes messages asynchronously
- Publishes to next queue and event store

**Flow**:
```
Kafka Topic → Translation Consumer → Translate → Kafka Topic (translation.outbound)
                                         ↓
                                   Event Store (MessageTranslatedEvent)
```

#### 3.4.3 Kafka Producer Service (Async Consumer)

**Changes**:
- Consumes from Kafka topic (not direct method call)
- Publishes to Payment Engine Kafka
- Publishes event to event store

**Flow**:
```
Kafka Topic → Kafka Producer Consumer → Payment Engine Kafka
                                        ↓
                                  Event Store (MessagePublishedEvent)
```

### 3.5 Resilience Patterns (Enhanced)

#### 3.5.1 Retry Mechanism

**Async Retry**:
- Failed messages go to retry queue (Kafka topic with delay)
- Exponential backoff via Kafka message headers (scheduled delivery)
- No blocking retries

#### 3.5.2 Dead-Letter Queue

**DLQ Topic**:
- Failed messages after retry exhaustion go to DLQ topic
- DLQ monitoring service alerts on DLQ growth
- Manual reprocessing via DLQ consumer

#### 3.5.3 Circuit Breaker

**Circuit Breakers**:
- Circuit breakers for external systems (MQ, Kafka, Database)
- Fail fast when circuit open
- Half-open state for recovery testing

#### 3.5.4 Saga Pattern (Future)

**For Complex Flows**:
- Saga orchestrator coordinates multi-step processes
- Compensating transactions for rollback
- Event-driven saga state management

---

## 4. Performance and Scalability Improvements

### 4.1 Performance Improvements

| Metric | Current Architecture | Future Architecture | Improvement |
|--------|---------------------|---------------------|-------------|
| **End-to-End Latency (P95)** | 400-500ms | 200-300ms | 40-50% reduction |
| **DB Write Latency Impact** | 5-20ms per write | <1ms (async) | 95% reduction |
| **Blocking Operations** | All operations | None (fully async) | 100% elimination |
| **Throughput (per instance)** | 500-1000 msg/hour | 2000-5000 msg/hour | 4-5x increase |
| **Throughput (scalable)** | N/A (single instance) | 10,000+ msg/hour | Unlimited (horizontal) |

### 4.2 Scalability Improvements

**Horizontal Scaling**:
- **Current**: 1 instance max
- **Future**: N instances (limited by infrastructure)
- **Scaling Factor**: Linear (2 instances = 2x throughput)

**Auto-Scaling**:
- Scale based on queue depth (Kafka lag)
- Scale based on CPU/memory utilization
- Scale based on message rate

**Database Scaling**:
- Event store: Kafka (horizontally scalable)
- Read models: Can use read replicas, caching
- Future: Database sharding for read models

### 4.3 Resource Utilization

**Current Architecture**:
- Threads blocked on DB writes
- Threads blocked on external calls
- Low CPU utilization (waiting on I/O)

**Future Architecture**:
- Non-blocking I/O throughout
- High CPU utilization (actual processing)
- Better resource efficiency

---

## 5. Migration Strategy

### 5.1 Migration Phases

#### Phase 1: Introduce Async Queues (3-6 months)

**Goal**: Add async queues while maintaining DB state tracking

**Changes**:
- Introduce Kafka topics for internal messaging
- Keep database state tracking (dual write)
- Migrate one flow at a time (outbound first, then inbound)

**Rollback**: Can revert to synchronous if issues

#### Phase 2: Implement Outbox Pattern (6-9 months)

**Goal**: Better consistency guarantees

**Changes**:
- Implement outbox table and publisher
- Use outbox for all message publishing
- Remove direct queue publishes

**Benefits**: Transactional consistency, guaranteed delivery

#### Phase 3: Adopt Event Sourcing (9-12 months)

**Goal**: Complete audit trail, reduce DB latency

**Changes**:
- Implement event store (Kafka topics or database)
- Implement event handlers for read models
- Migrate state queries to read models
- Phase out direct database state writes

**Benefits**: Complete audit trail, async state updates, time travel

#### Phase 4: Full Horizontal Scaling (12-18 months)

**Goal**: Multiple instances, auto-scaling

**Changes**:
- Deploy multiple instances
- Configure consumer groups
- Implement auto-scaling
- Service mesh integration (if needed)

**Benefits**: Horizontal scaling, high availability, auto-scaling

### 5.2 Migration Approach

**Strategy**: **Strangler Fig Pattern**

- Build new async components alongside existing synchronous components
- Route traffic gradually (10% → 50% → 100%)
- Monitor and validate at each step
- Rollback capability at each phase

**Dual Write Period**:
- Write to both old and new systems during migration
- Validate consistency
- Switch reads to new system
- Phase out old system

### 5.3 Risk Mitigation

**Risks**:
1. **Complexity Increase**: More components, more failure points
2. **Eventual Consistency**: Event sourcing has eventual consistency
3. **Learning Curve**: Team needs to learn event sourcing, CQRS
4. **Migration Effort**: Significant development effort

**Mitigations**:
1. **Gradual Migration**: Phase-by-phase approach reduces risk
2. **Testing**: Comprehensive testing at each phase
3. **Training**: Team training on event sourcing, CQRS
4. **Monitoring**: Enhanced monitoring during migration

---

## 6. Technology Stack (Future State)

### 6.1 Core Technologies

- **Language**: Java 17+ (or Kotlin)
- **Framework**: Spring Boot 3.x with Spring WebFlux (reactive)
- **Messaging**: Apache Kafka (internal queues + event store)
- **Database**: PostgreSQL (read models), Kafka (event store)
- **Caching**: Redis (write-behind cache, read model cache)
- **Orchestration**: Kubernetes
- **Service Mesh**: Istio or Linkerd (optional)

### 6.2 Additional Technologies

- **Event Sourcing**: Kafka topics or dedicated event store (EventStore, Axon Framework)
- **CQRS**: Custom event handlers or Axon Framework
- **Monitoring**: Prometheus, Grafana, Distributed Tracing (Jaeger/Zipkin)
- **Message Broker**: Kafka (primary), RabbitMQ (alternative)

### 6.3 Libraries and Frameworks

- **Reactive**: Project Reactor, Spring WebFlux
- **Event Sourcing**: Axon Framework (optional) or custom implementation
- **Outbox**: Custom implementation or Debezium (change data capture)
- **Distributed Tracing**: OpenTelemetry, Micrometer

---

## 7. Comparison: Current vs. Future Architecture

### 7.1 Architecture Comparison Matrix

| Aspect | Current Architecture | Future Architecture |
|--------|---------------------|---------------------|
| **Pattern** | Synchronous Orchestration | Event-Driven with Event Sourcing |
| **Scaling** | Vertical (single instance) | Horizontal (multiple instances) |
| **Processing** | Synchronous (blocking) | Asynchronous (non-blocking) |
| **State Management** | Database table (current state) | Event Store + Read Models (CQRS) |
| **Consistency** | Best-effort delivery | Outbox pattern (transactional) |
| **DB Latency Impact** | High (synchronous writes) | Low (async writes, event sourcing) |
| **Throughput** | ~1000 msg/hour | 10,000+ msg/hour (scalable) |
| **Availability** | Active-passive | Active-active |
| **Audit Trail** | Limited (state changes) | Complete (all events) |
| **Complexity** | Low | Medium-High |
| **Development Effort** | Low (current) | High (migration) |

### 7.2 When to Migrate

**Migrate When**:
- Volume exceeds 2000 msg/hour consistently
- Need horizontal scaling (multiple instances)
- DB latency becomes bottleneck
- Need stronger consistency guarantees
- Need complete audit trail (regulatory requirements)

**Stay with Current When**:
- Volume < 1000 msg/hour
- Single instance sufficient
- Simplicity preferred
- Limited development resources
- Current architecture meets requirements

---

## 8. Recommendations

### 8.1 Immediate Recommendations

1. **Monitor Current Architecture**
   - Track throughput, latency, DB performance
   - Identify bottlenecks and pain points
   - Set thresholds for migration triggers

2. **Plan Migration**
   - Design future architecture (this document)
   - Identify migration phases and milestones
   - Estimate effort and timeline

3. **Team Preparation**
   - Training on event sourcing, CQRS, reactive programming
   - Proof of concept for key components
   - Knowledge sharing sessions

### 8.2 Migration Priority

**High Priority** (If volume/requirements demand):
- Async queues (Phase 1)
- Horizontal scaling (Phase 4)

**Medium Priority**:
- Outbox pattern (Phase 2)
- Event sourcing (Phase 3)

**Low Priority** (Future enhancements):
- Service mesh
- Advanced observability
- Database sharding

### 8.3 Success Criteria

**Migration Successful When**:
- ✅ Multiple instances running (horizontal scaling)
- ✅ Throughput > 5000 msg/hour
- ✅ Latency (P95) < 300ms
- ✅ Zero message loss
- ✅ Complete audit trail (event sourcing)
- ✅ High availability (active-active)

---

## Appendix

### A. Event Store Schema (Example)

```sql
-- Event Store Table (if using database, otherwise use Kafka topics)
CREATE TABLE message_events (
    event_id UUID PRIMARY KEY,
    message_id UUID NOT NULL,
    correlation_id VARCHAR(255),
    event_type VARCHAR(100) NOT NULL,
    event_data JSONB NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    version INT NOT NULL,
    INDEX idx_message_id (message_id),
    INDEX idx_correlation_id (correlation_id),
    INDEX idx_timestamp (timestamp)
);
```

### B. Read Model Schema (Example)

```sql
-- Current State Read Model
CREATE TABLE message_state_current (
    message_id UUID PRIMARY KEY,
    correlation_id VARCHAR(255),
    state VARCHAR(50) NOT NULL,
    direction VARCHAR(20) NOT NULL,
    last_event_type VARCHAR(100),
    last_updated TIMESTAMP NOT NULL,
    INDEX idx_state (state),
    INDEX idx_correlation_id (correlation_id)
);

-- Metrics Read Model
CREATE TABLE message_metrics (
    metric_date DATE PRIMARY KEY,
    total_received BIGINT,
    total_translated BIGINT,
    total_sent BIGINT,
    total_failed BIGINT,
    avg_latency_ms DECIMAL(10,2)
);
```

### C. Outbox Schema

```sql
CREATE TABLE message_outbox (
    outbox_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID NOT NULL,
    correlation_id VARCHAR(255),
    topic VARCHAR(255) NOT NULL,
    partition_key VARCHAR(255),
    payload TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP,
    retry_count INT DEFAULT 0,
    INDEX idx_unpublished (published_at, created_at) WHERE published_at IS NULL
);
```

### D. Key Abbreviations

- **CQRS**: Command Query Responsibility Segregation
- **ES**: Event Sourcing
- **DLQ**: Dead-Letter Queue
- **2PC**: Two-Phase Commit
- **SLA**: Service Level Agreement
- **MTBF**: Mean Time Between Failures
- **MTTR**: Mean Time To Recovery

### E. References

- Current Architecture: `ARCHITECTURE_DOCUMENT.md`
- Development Roadmap: `DEVELOPMENT_ROADMAP.md`
- Event Sourcing: https://martinfowler.com/eaaDev/EventSourcing.html
- Outbox Pattern: https://microservices.io/patterns/data/transactional-outbox.html
- CQRS: https://martinfowler.com/bliki/CQRS.html

---

**Document End**

