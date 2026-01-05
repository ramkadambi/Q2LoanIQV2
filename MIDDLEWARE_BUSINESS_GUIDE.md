# LoanIQ to Payment Engine Middleware - Business Guide

## Document Purpose

This document provides Product Managers, Business Analysts, and UAT (User Acceptance Testing) teams with a comprehensive understanding of the LoanIQ to Payment Engine middleware system. It explains the business flows, key components, message formats, and testing approach in business terms.

---

## Table of Contents

1. [Executive Summary](#executive-summary)
2. [Business Context](#business-context)
3. [System Architecture Overview](#system-architecture-overview)
4. [Outbound Flow (LoanIQ → Payment Engine)](#outbound-flow-loaniq--payment-engine)
5. [Inbound Flow (Payment Engine → LoanIQ)](#inbound-flow-payment-engine--loaniq)
6. [Key Components and Their Functions](#key-components-and-their-functions)
7. [Message Formats and Examples](#message-formats-and-examples)
8. [Message States and Lifecycle](#message-states-and-lifecycle)
9. [Error Handling and Resilience](#error-handling-and-resilience)
10. [Testing Guide](#testing-guide)
11. [Monitoring and Observability](#monitoring-and-observability)

---

## Executive Summary

The LoanIQ to Payment Engine Middleware is a **message translation and routing system** that acts as a bridge between two distinct systems:

- **LoanIQ**: Uses IBM MQ (Message Queue) for messaging and sends/re receives messages in a custom JSON format
- **Payment Engine**: Uses Apache Kafka for messaging and requires ISO 20022 PACS.008 format (XML)

**Core Function**: The middleware translates payment instructions and notifications between these two systems, ensuring that:
- Payment instructions (repayments and drawdowns) from LoanIQ reach the Payment Engine correctly
- Payment status updates and notifications from the Payment Engine reach LoanIQ correctly

**Key Benefits**:
- Decouples LoanIQ and Payment Engine systems
- Ensures message format compatibility
- Provides message tracking and audit trail
- Handles errors and retries automatically
- Maintains message state for troubleshooting

---

## Business Context

### The Problem

LoanIQ and Payment Engine are two separate systems with different messaging technologies and message formats:

| Aspect | LoanIQ | Payment Engine |
|--------|--------|----------------|
| **Messaging Technology** | IBM MQ (Queue-based) | Apache Kafka (Event streaming) |
| **Message Format** | Custom JSON (Canonical format) | ISO 20022 PACS.008/002/004 (XML) |
| **Communication Style** | Synchronous/Queue-based | Asynchronous/Event-based |
| **Payment Types** | Repayments, Drawdowns | Payment Instructions, Status Updates |

**Without the middleware**, these systems cannot communicate directly.

### The Solution

The middleware acts as a **translator and router** that:
1. Receives messages from LoanIQ (via MQ) in LoanIQ's format
2. Translates them to Payment Engine format (ISO 20022 PACS.008)
3. Sends them to Payment Engine (via Kafka)
4. Does the reverse for responses and notifications

---

## System Architecture Overview

```
┌─────────────┐                    ┌──────────────┐                    ┌─────────────┐
│   LoanIQ    │                    │  Middleware  │                    │   Payment   │
│   System    │◄──────────────────►│   System     │◄──────────────────►│   Engine    │
│             │                    │              │                    │             │
└─────────────┘                    └──────────────┘                    └─────────────┘
      IBM MQ                            Translation                          Kafka
   (Queues)                                Layer                         (Topics)
      │                                        │                              │
      │ LoanIQ JSON                           │                              │ ISO 20022
      │ (Canonical)                           │                              │ (PACS.008/002/004)
      │                                        │                              │
      └────────────────────────────────────────┴──────────────────────────────┘
                             Database (Message State Tracking)
```

### High-Level Flow

**Outbound (LoanIQ → Payment Engine)**:
1. LoanIQ sends payment instruction (repayment/drawdown) → MQ Queue
2. Middleware receives from MQ → Translates to PACS.008 → Sends to Kafka
3. Payment Engine receives from Kafka and processes payment

**Inbound (Payment Engine → LoanIQ)**:
1. Payment Engine sends status/notification → Kafka Topic
2. Middleware receives from Kafka → Translates to LoanIQ format → Sends to MQ
3. LoanIQ receives from MQ and updates loan status

---

## Outbound Flow (LoanIQ → Payment Engine)

### Business Scenario

**Use Case**: A loan repayment request needs to be processed by the Payment Engine.

**Example**: Customer wants to repay $10,000 of their loan.

### Step-by-Step Flow

#### Step 1: LoanIQ Sends Payment Instruction
- **Source**: LoanIQ System
- **Destination**: IBM MQ Queue (e.g., `LOANIQ.OUTBOUND.QUEUE`)
- **Message Format**: LoanIQ Canonical JSON
- **Content**: Payment instruction details (loan ID, amount, currency, account details, etc.)

**Business Trigger**: Loan officer initiates repayment or system auto-generates drawdown request.

#### Step 2: Middleware Receives from MQ
- **Component**: MQ Consumer Service → MqMessageHandler
- **Action**: Reads message from MQ queue, validates, and saves to database
- **Validation**: Checks message format, required fields, and data validity
- **Database**: Message saved with state = `RECEIVED`, original payload stored
- **Handoff**: MQ Consumer calls `MqMessageHandler.handleMessage()` which saves `MessageEntity` to database

#### Step 3: Message Translation
- **Component**: OutboundFlowService → Translation Service (LoanIQ to PACS.008 Translator)
- **Action**: Orchestrator retrieves message from database, calls translator service
- **Translation Process**:
  - OutboundFlowService calls `translator.translate(originalPayload)` (in-memory method call)
  - Translator converts LoanIQ JSON → PACS.008 XML (happens in memory)
  - Translation Mapping:
    - Loan ID → Payment Reference
    - Amount & Currency → Payment Amount
    - Account Details → Debtor/Creditor Accounts
    - Transaction Type → PACS.008 Instruction Type
- **Database**: MessageEntity updated with translated payload, state = `TRANSLATED`, saved to database
- **Handoff**: OutboundFlowService receives `TranslationResult`, updates `MessageEntity` object, saves to database

#### Step 4: Send to Payment Engine
- **Component**: OutboundFlowService → Kafka Producer Service
- **Action**: Orchestrator calls Kafka Producer with MessageEntity (contains translated payload)
- **Publishing Process**:
  - OutboundFlowService calls `kafkaProducerService.publishMessage(messageEntity)` (in-memory method call)
  - Kafka Producer publishes translated PACS.008 XML to Kafka topic
  - Producer callback updates database state to `SENT`
- **Database**: Message state updated to `SENT` via Kafka producer callback
- **Handoff**: OutboundFlowService passes `MessageEntity` object to Kafka Producer service (in-memory)

#### Step 5: Payment Engine Processing
- **Recipient**: Payment Engine System
- **Action**: Processes payment instruction, executes payment, updates status
- **Note**: This step is outside the middleware scope

### Key Components in Outbound Flow

| Component | Function | Business Purpose |
|-----------|----------|------------------|
| **MQ Consumer** | Receives messages from LoanIQ | Gets payment instructions from LoanIQ system |
| **Message Handler** | Validates and saves messages | Ensures data quality and creates audit trail |
| **LoanIQ to PACS.008 Translator** | Converts JSON to XML format | Makes LoanIQ messages compatible with Payment Engine |
| **Kafka Producer** | Sends messages to Payment Engine | Delivers payment instructions to Payment Engine |
| **Message Repository** | Stores message state and history | Tracks all messages for audit and troubleshooting |

### Typical Input (Outbound)

**LoanIQ Canonical JSON Format**:
```json
{
  "loanId": "LOAN-12345",
  "transactionType": "REPAYMENT",
  "amount": "10000.00",
  "currency": "USD",
  "instructionId": "INSTR-001",
  "beneficiaryAccount": "ACCT-98765",
  "beneficiaryName": "Loan Servicing Account",
  "debtorAccount": "ACCT-12345",
  "debtorName": "John Doe",
  "valueDate": "2024-01-15"
}
```

### Typical Output (Outbound)

**ISO 20022 PACS.008 XML Format**:
```xml
<?xml version="1.0" encoding="UTF-8"?>
<Document xmlns="urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08">
  <FIToFICstmrCdtTrf>
    <GrpHdr>
      <MsgId>MSG-001</MsgId>
      <CreDtTm>2024-01-15T10:30:00</CreDtTm>
    </GrpHdr>
    <CdtTrfTxInf>
      <PmtId>
        <InstrId>INSTR-001</InstrId>
        <EndToEndId>LOAN-12345</EndToEndId>
      </PmtId>
      <InstdAmt Ccy="USD">10000.00</InstdAmt>
      <Dbtr>
        <Nm>John Doe</Nm>
      </Dbtr>
      <DbtrAcct>
        <Id><Othr><Id>ACCT-12345</Id></Othr></Id>
      </DbtrAcct>
      <Cdtr>
        <Nm>Loan Servicing Account</Nm>
      </Cdtr>
      <CdtrAcct>
        <Id><Othr><Id>ACCT-98765</Id></Othr></Id>
      </CdtrAcct>
    </CdtTrfTxInf>
  </FIToFICstmrCdtTrf>
</Document>
```

---

## Inbound Flow (Payment Engine → LoanIQ)

### Business Scenario

**Use Case**: Payment Engine sends status update or notification back to LoanIQ.

**Example**: Payment Engine confirms that a $10,000 repayment has been processed successfully.

### Step-by-Step Flow

#### Step 1: Payment Engine Sends Status/Notification
- **Source**: Payment Engine System
- **Destination**: Kafka Topic (e.g., `pacs.002.payment.status` or `pacs.004.payment.cancellation`)
- **Message Format**: ISO 20022 PACS.002, PACS.004, or PACS.008
- **Content**: Payment status, acceptance/rejection, cancellation, etc.

**Business Trigger**: Payment Engine completes processing, rejects payment, or receives cancellation request.

#### Step 2: Middleware Receives from Kafka
- **Component**: Kafka Consumer Service
- **Action**: Consumes message from Kafka topic
- **Validation**: Checks XML format and required fields
- **State**: Message saved to database with state = `RECEIVED`

#### Step 3: Message Translation
- **Component**: Translation Service
- **Action**: Converts ISO 20022 XML format to LoanIQ Canonical JSON
- **Translation Mapping**:
  - Payment Reference → Loan ID
  - Status Code → Transaction Status
  - Status Reason → Error/Status Details
  - Account Details → Account Information
- **State**: Message updated with state = `TRANSLATED`

#### Step 4: Send to LoanIQ
- **Component**: MQ Producer Service
- **Action**: Publishes translated message to MQ queue (e.g., `LOANIQ.INBOUND.QUEUE`)
- **Format**: LoanIQ Canonical JSON
- **State**: Message updated with state = `SENT` or `ACKNOWLEDGED`

#### Step 5: LoanIQ Processing
- **Recipient**: LoanIQ System
- **Action**: Updates loan status, processes notification, triggers workflows
- **Note**: This step is outside the middleware scope

### Key Components in Inbound Flow

| Component | Function | Business Purpose |
|-----------|----------|------------------|
| **Kafka Consumer** | Receives messages from Payment Engine | Gets payment status/notifications from Payment Engine |
| **PACS XML Parser** | Parses ISO 20022 XML messages | Extracts payment information from Payment Engine format |
| **PACS to LoanIQ Translator** | Converts XML to JSON format | Makes Payment Engine messages compatible with LoanIQ |
| **MQ Producer** | Sends messages to LoanIQ | Delivers status updates to LoanIQ system |
| **Message Repository** | Stores message state and history | Tracks all messages for audit and troubleshooting |

### Message Types (Inbound)

The Payment Engine can send three types of messages:

1. **PACS.002 - Payment Status Report**
   - **Purpose**: Confirms payment acceptance, rejection, or processing status
   - **Business Use**: LoanIQ updates loan status based on payment result

2. **PACS.004 - Payment Cancellation Request**
   - **Purpose**: Requests cancellation of a payment instruction
   - **Business Use**: LoanIQ cancels pending payment instruction

3. **PACS.008 - Payment Notification**
   - **Purpose**: Notifies about payment completion or updates
   - **Business Use**: LoanIQ receives payment completion confirmation

### Typical Input (Inbound)

**ISO 20022 PACS.002 XML Format (Payment Status)**:
```xml
<?xml version="1.0" encoding="UTF-8"?>
<Document xmlns="urn:iso:std:iso:20022:tech:xsd:pacs.002.001.10">
  <FIToFIPmtStsRpt>
    <GrpHdr>
      <MsgId>STATUS-001</MsgId>
      <CreDtTm>2024-01-15T11:00:00</CreDtTm>
    </GrpHdr>
    <TxInfAndSts>
      <OrgnlInstrId>INSTR-001</OrgnlInstrId>
      <OrgnlEndToEndId>LOAN-12345</OrgnlEndToEndId>
      <TxSts>ACSP</TxSts>
      <StsRsnInf>
        <Rsn><Cd>0000</Cd></Rsn>
        <AddtlInf>Payment processed successfully</AddtlInf>
      </StsRsnInf>
    </TxInfAndSts>
  </FIToFIPmtStsRpt>
</Document>
```

### Typical Output (Inbound)

**LoanIQ Canonical JSON Format**:
```json
{
  "instructionId": "INSTR-001",
  "transactionType": "PAYMENT_STATUS",
  "amount": "10000.00",
  "currency": "USD",
  "status": "ACCEPTED",
  "statusReason": "Payment processed successfully",
  "beneficiaryAccount": "ACCT-98765",
  "beneficiaryName": "Loan Servicing Account"
}
```

### Orchestration Mechanism: How Components Hand Off Messages

**Important**: The middleware uses a **hybrid approach** for message handoff:

1. **In-Memory Method Calls**: Components hand off messages through direct method calls and object passing
2. **Database Persistence**: Each step saves state to database for tracking, audit, and recovery

#### Detailed Flow for Outbound Processing

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         OUTBOUND FLOW ORCHESTRATION                      │
└─────────────────────────────────────────────────────────────────────────┘

Step 1: MQ Consumer → MqMessageHandler
├─ MQ Consumer receives message from IBM MQ queue
├─ Calls: mqMessageHandler.handleMessage(payload, messageId, correlationId)
├─ MqMessageHandler creates MessageEntity object
├─ Validates message
├─ Saves to Database: state = RECEIVED, originalPayload stored
└─ Returns: MessageEntity (saved to DB)

Step 2: OutboundFlowService Orchestration
├─ OutboundFlowService.processFromMqPayload() called (or processMessage() if entity exists)
├─ Step 2a: Translation
│  ├─ Calls: translator.translate(originalPayload)  ← IN-MEMORY METHOD CALL
│  ├─ Translation happens in memory (JSON → XML conversion)
│  ├─ Returns: TranslationResult with translated XML
│  ├─ Updates MessageEntity object: setTranslatedPayload(xml), setState(TRANSLATED)
│  └─ Saves to Database: state = TRANSLATED, translatedPayload stored
│
└─ Step 2b: Kafka Publishing
   ├─ Calls: kafkaProducerService.publishMessage(messageEntity)  ← IN-MEMORY METHOD CALL
   ├─ Kafka Producer receives MessageEntity object (contains translated payload)
   ├─ Publishes translated XML to Kafka topic
   ├─ Kafka callback: Updates Database state = SENT
   └─ Returns: Future<RecordMetadata>
```

#### Key Points:

1. **Database Role**:
   - **Persistence**: Stores original and translated messages
   - **State Tracking**: Records state transitions (RECEIVED → TRANSLATED → SENT)
   - **Audit Trail**: Maintains history for troubleshooting
   - **Recovery**: Enables message reprocessing if failures occur

2. **In-Memory Handoff**:
   - **MQ Consumer → Translation**: MessageEntity object passed via method calls
   - **Translation → Kafka Producer**: MessageEntity object passed via method calls
   - **No Queue Between Steps**: Components communicate directly through method invocations
   - **Synchronous Processing**: Each step completes before next step begins (within same transaction/flow)

3. **State Management**:
   - Database is updated at each stage to track progress
   - If system crashes, messages can be recovered from database based on state
   - State transitions: RECEIVED → TRANSLATED → SENT → ACKNOWLEDGED

4. **Why This Design?**:
   - **Performance**: Direct method calls are faster than database polling
   - **Reliability**: Database provides persistence and recovery capability
   - **Traceability**: Every message state change is recorded
   - **Atomicity**: Each stage can be tracked and retried independently

#### Example: Complete Handoff Sequence

```java
// Step 1: MQ Consumer receives message
MQ Consumer → mqMessageHandler.handleMessage(payload, msgId, corrId)
  → Creates MessageEntity
  → Saves to DB (state=RECEIVED)
  → Returns MessageEntity object

// Step 2: OutboundFlowService orchestrates translation
OutboundFlowService.processMessage(messageEntity)
  → translator.translate(originalPayload)  // IN-MEMORY CALL
    → Parses JSON
    → Generates XML
    → Returns TranslationResult
  → messageEntity.setTranslatedPayload(xml)
  → messageEntity.setState(TRANSLATED)
  → messageRepository.save(messageEntity)  // DB UPDATE
  → Returns updated MessageEntity object

// Step 3: OutboundFlowService orchestrates Kafka publishing
OutboundFlowService.publishToKafka(messageEntity)
  → kafkaProducerService.publishMessage(messageEntity)  // IN-MEMORY CALL
    → Gets translatedPayload from messageEntity
    → Publishes to Kafka topic
    → Kafka callback: messageRepository.updateState(SENT)  // DB UPDATE
  → Returns Future<RecordMetadata>
```

#### Summary

**Question**: Is it all in the database?

**Answer**: No. The database is used for:
- ✅ Storing message payloads (original and translated)
- ✅ Tracking message state
- ✅ Audit and recovery
- ✅ Retry mechanism

But the actual message handoff between components happens through:
- ✅ Direct method calls (in-memory)
- ✅ MessageEntity objects passed between methods
- ✅ Synchronous processing within the flow

The database serves as a **persistent record** of the flow, not the communication mechanism between components.

---

## Key Components and Their Functions

### 1. Message Queue (MQ) Components

#### MQ Consumer Service
- **Function**: Receives messages from LoanIQ via IBM MQ
- **Business Purpose**: Captures payment instructions from LoanIQ system
- **Key Features**:
  - Listens to configured MQ queue
  - Validates incoming messages
  - Handles connection failures gracefully

#### MQ Producer Service
- **Function**: Sends messages to LoanIQ via IBM MQ
- **Business Purpose**: Delivers payment status updates to LoanIQ system
- **Key Features**:
  - Publishes messages to configured MQ queue
  - Ensures message delivery
  - Handles connection failures with retries

### 2. Kafka Components

#### Kafka Consumer Service
- **Function**: Receives messages from Payment Engine via Kafka
- **Business Purpose**: Captures payment status updates from Payment Engine
- **Key Features**:
  - Subscribes to multiple Kafka topics (PACS.002, PACS.004, PACS.008)
  - Processes messages asynchronously
  - Handles consumer group coordination

#### Kafka Producer Service
- **Function**: Sends messages to Payment Engine via Kafka
- **Business Purpose**: Delivers payment instructions to Payment Engine
- **Key Features**:
  - Publishes messages to Kafka topic
  - Ensures message delivery with callbacks
  - Handles producer failures with retries

### 3. Translation Components

#### LoanIQ to PACS.008 Translator
- **Function**: Converts LoanIQ JSON format to ISO 20022 PACS.008 XML
- **Business Purpose**: Makes LoanIQ messages compatible with Payment Engine requirements
- **Translation Rules**:
  - Maps loan ID to payment reference
  - Converts transaction types (REPAYMENT/DRAWDOWN) to PACS.008 instruction types
  - Formats amounts and currencies according to ISO 20022 standards
  - Maps account details to debtor/creditor information

#### PACS to LoanIQ Translator
- **Function**: Converts ISO 20022 XML (PACS.002/004/008) to LoanIQ JSON format
- **Business Purpose**: Makes Payment Engine messages compatible with LoanIQ requirements
- **Translation Rules**:
  - Maps payment reference to loan ID
  - Converts status codes to LoanIQ status values
  - Extracts status reasons and error messages
  - Formats account and transaction information

### 4. Persistence Components

#### Message Repository
- **Function**: Stores and retrieves message state and history
- **Business Purpose**: Provides audit trail and message tracking for troubleshooting
- **Stored Information**:
  - Original message (from source system)
  - Translated message (to target system)
  - Message state (RECEIVED, TRANSLATED, SENT, ACKNOWLEDGED, FAILED)
  - Timestamps (created, updated, processed)
  - Error details (if any)
  - Retry count

#### Database
- **Function**: Persistent storage for message state
- **Technology**: PostgreSQL (production), H2 (testing)
- **Business Purpose**: Ensures no message is lost and all messages are traceable

### 5. Flow Orchestration Components

#### Outbound Flow Service
- **Function**: Orchestrates the complete outbound flow (MQ → Translation → Kafka)
- **Business Purpose**: Ensures payment instructions flow smoothly from LoanIQ to Payment Engine
- **Responsibilities**:
  - Coordinates message processing steps through direct method calls
  - Manages state transitions and database updates
  - Handles errors and retries
- **Orchestration Mechanism**:
  - Receives MessageEntity from MqMessageHandler (already saved to DB)
  - Calls Translation Service directly (in-memory method call)
  - Updates MessageEntity with translated payload, saves to DB
  - Calls Kafka Producer Service directly (in-memory method call)
  - Kafka callback updates DB state to SENT

#### Inbound Flow Service
- **Function**: Orchestrates the complete inbound flow (Kafka → Translation → MQ)
- **Business Purpose**: Ensures payment status updates flow smoothly from Payment Engine to LoanIQ
- **Responsibilities**:
  - Coordinates message processing steps through direct method calls
  - Manages state transitions and database updates
  - Handles errors and retries
- **Orchestration Mechanism**:
  - Receives MessageEntity from KafkaMessageHandler (already saved to DB)
  - Calls Translation Service directly (in-memory method call)
  - Updates MessageEntity with translated payload, saves to DB
  - Calls MQ Producer Service directly (in-memory method call)
  - MQ Producer updates DB state to SENT/ACKNOWLEDGED

### 6. Resilience Components

#### Retry Service
- **Function**: Retries failed messages with configurable policies
- **Business Purpose**: Ensures temporary failures don't cause message loss
- **Features**:
  - Exponential backoff (waits longer between retries)
  - Configurable retry limits
  - Automatic retry of failed messages

#### Dead-Letter Queue (DLQ) Service
- **Function**: Manages permanently failed messages
- **Business Purpose**: Identifies messages that need manual intervention
- **Features**:
  - Moves failed messages to DLQ after retry exhaustion
  - Allows manual reprocessing of DLQ messages
  - Provides visibility into problematic messages

#### Idempotency Handler
- **Function**: Prevents duplicate message processing
- **Business Purpose**: Ensures the same message isn't processed twice
- **Features**:
  - Checks for duplicate messages by ID or correlation ID
  - Skips already processed messages
  - Allows retry of failed messages

### 7. Monitoring Components

#### Logging Context
- **Function**: Adds correlation IDs and context to log messages
- **Business Purpose**: Enables tracing a single payment instruction through all systems
- **Features**:
  - Correlation ID tracking
  - Message ID tracking
  - Thread-safe context management

#### Message Metrics
- **Function**: Tracks message processing statistics
- **Business Purpose**: Provides visibility into system performance and health
- **Metrics Tracked**:
  - Messages received, translated, sent, failed
  - Translation success/failure rates
  - Overall success rates
  - Inbound/outbound message counts

#### Health Check Service
- **Function**: Monitors health of system components
- **Business Purpose**: Ensures all systems are operational
- **Checks**:
  - Database connectivity
  - Kafka connectivity
  - MQ connectivity
  - Overall system health status

---

## Message Formats and Examples

### LoanIQ Canonical Format (JSON)

**Structure**:
```json
{
  "loanId": "LOAN-12345",
  "transactionType": "REPAYMENT" | "DRAWDOWN" | "PAYMENT_STATUS" | "PAYMENT_CANCELLATION",
  "amount": "10000.00",
  "currency": "USD",
  "instructionId": "INSTR-001",
  "beneficiaryAccount": "ACCT-98765",
  "beneficiaryName": "Account Name",
  "debtorAccount": "ACCT-12345",
  "debtorName": "Debtor Name",
  "valueDate": "2024-01-15"
}
```

**Field Descriptions**:
- `loanId`: Unique loan identifier
- `transactionType`: Type of transaction (REPAYMENT, DRAWDOWN, etc.)
- `amount`: Payment amount (decimal string)
- `currency`: Currency code (ISO 4217)
- `instructionId`: Unique instruction identifier
- `beneficiaryAccount`: Account receiving funds
- `beneficiaryName`: Name of beneficiary account holder
- `debtorAccount`: Account sending funds
- `debtorName`: Name of debtor account holder
- `valueDate`: Date when payment should be processed

### ISO 20022 PACS.008 Format (XML)

**Structure**: ISO 20022 standard XML format with specific namespaces and structure.

**Key Elements**:
- `GrpHdr`: Group header with message ID and creation date
- `PmtId`: Payment identifier (Instruction ID, End-to-End ID)
- `InstdAmt`: Instructed amount with currency
- `Dbtr`: Debtor information (name, account)
- `Cdtr`: Creditor information (name, account)

### ISO 20022 PACS.002 Format (XML)

**Structure**: Payment status report format.

**Key Elements**:
- `TxSts`: Transaction status (ACSP = Accepted Settlement, RJCT = Rejected, etc.)
- `StsRsnInf`: Status reason information
- `OrgnlInstrId`: Original instruction ID
- `OrgnlEndToEndId`: Original end-to-end ID

### ISO 20022 PACS.004 Format (XML)

**Structure**: Payment cancellation request format.

**Key Elements**:
- `CxlStsId`: Cancellation status identifier
- `CxlRsn`: Cancellation reason
- `OrgnlInstrId`: Original instruction ID to cancel

---

## Message States and Lifecycle

### Message States

Messages move through the following states during processing:

1. **RECEIVED**
   - **Meaning**: Message has been received from source system
   - **Business Context**: Payment instruction/status has entered the middleware
   - **Next States**: TRANSLATED or FAILED

2. **TRANSLATED**
   - **Meaning**: Message has been successfully translated to target format
   - **Business Context**: Payment instruction/status is ready to be sent to destination system
   - **Next States**: SENT or FAILED

3. **SENT**
   - **Meaning**: Message has been sent to destination system
   - **Business Context**: Payment instruction/status has been delivered to Payment Engine/LoanIQ
   - **Next States**: ACKNOWLEDGED or FAILED

4. **ACKNOWLEDGED**
   - **Meaning**: Message delivery has been confirmed
   - **Business Context**: Payment instruction/status has been successfully received by destination system
   - **Next State**: Terminal state (message complete)

5. **FAILED**
   - **Meaning**: Message processing failed at some stage
   - **Business Context**: Payment instruction/status could not be processed
   - **Next States**: Can be retried (moves back to RECEIVED) or moved to DLQ

### State Transition Diagram

```
RECEIVED → TRANSLATED → SENT → ACKNOWLEDGED
   ↓            ↓          ↓
FAILED ←────────┴──────────┘
   ↓
[Retry] → RECEIVED (if retryable)
   ↓
[DLQ] (if permanently failed)
```

### Business Implications of States

- **RECEIVED**: Payment instruction/status is in the system, awaiting processing
- **TRANSLATED**: Payment instruction/status has been converted to correct format
- **SENT**: Payment instruction/status has been delivered (may still fail at destination)
- **ACKNOWLEDGED**: Payment instruction/status confirmed received by destination system
- **FAILED**: Payment instruction/status needs attention (check error details)

---

## Error Handling and Resilience

### Error Scenarios

#### 1. Translation Failures
- **Cause**: Invalid message format, missing required fields, data validation errors
- **Behavior**: Message state set to FAILED, error details saved
- **Retry**: Yes, with exponential backoff
- **Business Impact**: Payment instruction/status cannot be processed until fixed

#### 2. Connection Failures (MQ/Kafka)
- **Cause**: Network issues, system downtime, configuration errors
- **Behavior**: Message state set to FAILED, retry count incremented
- **Retry**: Yes, with exponential backoff
- **Business Impact**: Temporary delay in payment processing

#### 3. Message Validation Failures
- **Cause**: Invalid data, missing required fields, format errors
- **Behavior**: Message rejected, error details saved
- **Retry**: No (validation failures are not retried)
- **Business Impact**: Payment instruction/status needs to be corrected at source

### Retry Mechanism

- **Default Retry Policy**: 3 attempts with exponential backoff
- **Backoff Strategy**: Wait time increases exponentially between retries (1s, 2s, 4s, etc.)
- **Maximum Delay**: 30 seconds between retries
- **Retry Limit**: Configurable (typically 3-5 attempts)

### Dead-Letter Queue (DLQ)

- **Purpose**: Stores permanently failed messages
- **Trigger**: Messages that exceed retry limit
- **Business Purpose**: Manual review and intervention required
- **Actions Available**:
  - Review error details
  - Fix message format/data
  - Reprocess message manually
  - Notify business teams

### Idempotency

- **Purpose**: Prevents duplicate message processing
- **Mechanism**: Checks message ID and correlation ID
- **Business Benefit**: Ensures same payment isn't processed twice
- **Behavior**: Duplicate messages are skipped (already processed messages)

---

## Testing Guide

### Test Scenarios for UAT

#### 1. Happy Path Scenarios

##### Outbound Flow - Successful Repayment
1. **Setup**: LoanIQ sends repayment instruction
2. **Expected Result**: 
   - Message received by middleware
   - Message translated to PACS.008
   - Message sent to Payment Engine
   - Message state: ACKNOWLEDGED
3. **Verification Points**:
   - Check message in database (state = ACKNOWLEDGED)
   - Verify PACS.008 format in Kafka topic
   - Confirm all fields translated correctly

##### Inbound Flow - Successful Status Update
1. **Setup**: Payment Engine sends PACS.002 status update
2. **Expected Result**:
   - Message received by middleware
   - Message translated to LoanIQ format
   - Message sent to LoanIQ
   - Message state: ACKNOWLEDGED
3. **Verification Points**:
   - Check message in database (state = ACKNOWLEDGED)
   - Verify LoanIQ format in MQ queue
   - Confirm status translated correctly

#### 2. Error Scenarios

##### Translation Failure
1. **Setup**: Send invalid message format (missing required fields)
2. **Expected Result**:
   - Message state: FAILED
   - Error details saved
   - Retry attempted (up to limit)
3. **Verification Points**:
   - Check error details in database
   - Verify retry count incremented
   - Confirm message moved to DLQ after retry exhaustion

##### Connection Failure
1. **Setup**: Disconnect Kafka/MQ connection
2. **Expected Result**:
   - Message state: FAILED
   - Retry attempted
   - Message queued for retry
3. **Verification Points**:
   - Verify retry mechanism working
   - Check message state after reconnection
   - Confirm message processed after recovery

#### 3. Performance Scenarios

##### High Volume Processing
1. **Setup**: Send multiple payment instructions simultaneously
2. **Expected Result**:
   - All messages processed successfully
   - No message loss
   - Processing completes within acceptable time
3. **Verification Points**:
   - Check message counts (received vs. sent)
   - Verify all messages reach ACKNOWLEDGED state
   - Monitor processing times

##### Concurrent Processing
1. **Setup**: Send messages from multiple sources simultaneously
2. **Expected Result**:
   - All messages processed correctly
   - No duplicate processing
   - State consistency maintained
3. **Verification Points**:
   - Verify idempotency working
   - Check for duplicate processing
   - Confirm state transitions correct

#### 4. Integration Scenarios

##### End-to-End Outbound
1. **Setup**: Complete flow from LoanIQ to Payment Engine
2. **Expected Result**:
   - Message flows through all stages
   - Payment Engine receives correct format
   - Payment processed successfully
3. **Verification Points**:
   - Check all state transitions
   - Verify message format at each stage
   - Confirm payment processed in Payment Engine

##### End-to-End Inbound
1. **Setup**: Complete flow from Payment Engine to LoanIQ
2. **Expected Result**:
   - Message flows through all stages
   - LoanIQ receives correct format
   - Loan status updated correctly
3. **Verification Points**:
   - Check all state transitions
   - Verify message format at each stage
   - Confirm status updated in LoanIQ

### Test Data Requirements

#### Valid Test Messages

**Outbound - Repayment**:
- Valid loan ID
- Valid amount and currency
- Valid account details
- Valid instruction ID
- All required fields present

**Inbound - Status Update**:
- Valid payment reference
- Valid status code
- Valid status reason
- Valid instruction ID
- All required fields present

#### Invalid Test Messages

**For Testing Error Handling**:
- Missing required fields
- Invalid data formats
- Invalid currency codes
- Invalid account numbers
- Malformed JSON/XML

### Test Verification Steps

1. **Database Verification**:
   - Query message state table
   - Check message states
   - Verify error details (if any)
   - Check retry counts

2. **MQ Queue Verification**:
   - Check messages in MQ queues
   - Verify message format
   - Confirm message delivery

3. **Kafka Topic Verification**:
   - Check messages in Kafka topics
   - Verify message format
   - Confirm message delivery

4. **Log Verification**:
   - Check application logs
   - Verify correlation IDs
   - Check for errors/warnings

5. **Metrics Verification**:
   - Check message counts
   - Verify success rates
   - Monitor error rates

### Test Execution Checklist

- [ ] Outbound flow - Successful repayment
- [ ] Outbound flow - Successful drawdown
- [ ] Inbound flow - Payment status (PACS.002)
- [ ] Inbound flow - Payment cancellation (PACS.004)
- [ ] Inbound flow - Payment notification (PACS.008)
- [ ] Translation failure - Invalid format
- [ ] Translation failure - Missing fields
- [ ] Connection failure - MQ down
- [ ] Connection failure - Kafka down
- [ ] Retry mechanism - Temporary failure
- [ ] Dead-letter queue - Permanent failure
- [ ] Idempotency - Duplicate message
- [ ] High volume - Multiple messages
- [ ] End-to-end - Complete outbound flow
- [ ] End-to-end - Complete inbound flow

---

## Monitoring and Observability

### Key Metrics to Monitor

1. **Message Processing Metrics**:
   - Messages received (per hour/day)
   - Messages translated successfully
   - Messages sent successfully
   - Messages failed
   - Translation success rate
   - Overall success rate

2. **Performance Metrics**:
   - Average processing time
   - P95/P99 processing times
   - Throughput (messages per second)

3. **Error Metrics**:
   - Error rate by type
   - Retry count distribution
   - DLQ message count

### Health Checks

The system provides health checks for:
- **Database**: Connection and query capability
- **Kafka**: Connection and topic access
- **MQ**: Connection and queue access
- **Overall System**: Aggregated health status

### Logging

- **Correlation IDs**: Every message has a correlation ID for tracing
- **Message IDs**: Unique identifier for each message
- **Log Levels**: INFO, WARN, ERROR for different scenarios
- **Structured Logging**: JSON format for log aggregation

### Alerting (Recommended)

Set up alerts for:
- High error rates (> 5% failure rate)
- DLQ message count (> 10 messages)
- Connection failures
- Processing delays (> expected threshold)
- Translation failures

---

## Appendix

### Glossary

- **MQ (Message Queue)**: IBM MQ messaging system used by LoanIQ
- **Kafka**: Apache Kafka event streaming platform used by Payment Engine
- **PACS.008**: ISO 20022 message format for payment instructions
- **PACS.002**: ISO 20022 message format for payment status reports
- **PACS.004**: ISO 20022 message format for payment cancellations
- **Correlation ID**: Unique identifier used to trace a message across systems
- **DLQ (Dead-Letter Queue)**: Queue for permanently failed messages
- **Idempotency**: Property ensuring same operation produces same result when repeated

### Contact Information

For questions or issues:
- **Technical Support**: [Contact information]
- **Business Analysis**: [Contact information]
- **Product Management**: [Contact information]

### Document Version

- **Version**: 1.0
- **Last Updated**: [Date]
- **Author**: Development Team

---

**End of Document**

