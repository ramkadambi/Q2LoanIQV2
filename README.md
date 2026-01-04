# Loan IQ to Payment Engine Middleware

Middleware system that bridges Loan IQ (MQ-based) and Payment Engine (Kafka-based) systems.

## Project Status

**Phase 0: Foundation & Setup** ✅ Complete

## Technology Stack

- **Java 17**
- **Gradle 8.5+**
- **Kafka** (Apache Kafka)
- **IBM MQ**
- **PostgreSQL/H2** (Database)

## Prerequisites

- Java 17 or higher
- Gradle 8.5+ (or use Gradle Wrapper)
- Docker (for Testcontainers in testing)

## Getting Started

### Initial Setup

1. **Install Gradle Wrapper** (if not already present):
   ```bash
   gradle wrapper --gradle-version 8.5
   ```

2. **Build the project**:
   ```bash
   ./gradlew build
   ```
   Or on Windows:
   ```bash
   gradlew.bat build
   ```

3. **Run tests**:
   ```bash
   ./gradlew test
   ```

4. **Run the application**:
   ```bash
   ./gradlew run
   ```

## Project Structure

```
q2-loaniq-middleware/
├── src/
│   ├── main/
│   │   ├── java/com/bank/loaniq/middleware/
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── application-dev.properties
│   │       ├── application-test.properties
│   │       ├── application-prod.properties
│   │       └── config/logback.xml
│   └── test/
│       ├── java/com/bank/loaniq/middleware/
│       └── resources/
├── build.gradle.kts
├── settings.gradle.kts
└── DEVELOPMENT_ROADMAP.md
```

## Configuration

Configuration is managed through `application.properties` files:

- `application.properties` - Base configuration
- `application-dev.properties` - Development environment
- `application-test.properties` - Test environment  
- `application-prod.properties` - Production environment (uses environment variables)

## Development Phases

See [DEVELOPMENT_ROADMAP.md](DEVELOPMENT_ROADMAP.md) for detailed phase-by-phase development plan.

**Current Phase:** Phase 0 - Foundation & Setup ✅

**Next Phase:** Phase 1 - Persistence Layer

## Building

```bash
./gradlew build
```

## Testing

```bash
./gradlew test
```

## License

Internal Bank Project

