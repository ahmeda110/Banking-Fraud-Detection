# 🛡️ Real-Time Fraud Detection Engine

An enterprise-grade, production-ready fraud detection system built in Java 17 with Spring Boot. Designed to mirror the architecture used at real financial institutions.

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        REST API Layer                        │
│   TransactionController │ AlertController │ DashboardController │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                       Service Layer                          │
│         FraudDetectionService │ DashboardService             │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                   Fraud Detection Engine                     │
│     Concurrent rule execution │ Score aggregation            │
│     APPROVE / REVIEW / BLOCK decision                        │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│              Fraud Rules  (Strategy Pattern)                 │
│  VelocityRule      │ HighAmountRule    │ GeoAnomalyRule       │
│  TimePatternRule   │ AccountHistoryRule│ DuplicateRule        │
│  CardTestingRule   │  ... (plug in more rules easily)        │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                     Persistence Layer                        │
│  TransactionRepository │ FraudAlertRepository │ ProfileRepo  │
│                  H2 In-Memory Database                       │
└─────────────────────────────────────────────────────────────┘
```

---

## 🚀 Getting Started

### Prerequisites
- Java 17+
- Maven 3.8+

### Run the Application
```bash
mvn spring-boot:run
```

The application starts on **port 8080** and seeds demo transactions automatically.

### Explore the API
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **H2 Console**: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:frauddb`)
- **Health Check**: http://localhost:8080/actuator/health

### Run Tests
```bash
mvn test
```

---

## 📋 Fraud Detection Rules

| Rule | Description | Max Score |
|------|-------------|-----------|
| `VELOCITY_CHECK` | Detects too many transactions or too much spend in a rolling 1-hour window | 50 |
| `HIGH_AMOUNT` | Flags amounts above absolute thresholds or 5× the account's average | 45 |
| `GEO_ANOMALY` | Impossible travel detection using the Haversine formula | 50 |
| `TIME_PATTERN` | Flags online/wire transactions between 1AM–5AM | 20 |
| `ACCOUNT_HISTORY` | Elevates risk for accounts with prior fraud history | 40 |
| `DUPLICATE_TRANSACTION` | Detects identical merchant + amount combos within 5 minutes | 35 |
| `CARD_TESTING` | Detects 3+ micro-transactions (< $5) in one hour (card testing pattern) | 40 |

### Decision Thresholds

| Score Range | Decision | HTTP Status |
|-------------|----------|-------------|
| 0–49 | ✅ APPROVE | 200 OK |
| 50–79 | ⚠️ REVIEW | 202 Accepted |
| 80+ | 🚫 BLOCK | 403 Forbidden |

---

## 🔌 API Reference

### Submit a Transaction
```http
POST /api/v1/transactions
Content-Type: application/json

{
  "accountId": "ACC-12345",
  "merchantId": "MERCH-001",
  "merchantName": "Amazon",
  "amount": 250.00,
  "currency": "USD",
  "type": "PURCHASE",
  "channel": "ONLINE",
  "countryCode": "US",
  "city": "New York",
  "latitude": 40.7128,
  "longitude": -74.0060
}
```

**Example Response (APPROVE):**
```json
{
  "transactionId": "a3f2e1d4-...",
  "riskScore": 12,
  "decision": "APPROVE",
  "triggeredRules": "",
  "reasons": "",
  "processingTimeMs": 18
}
```

**Example Response (BLOCK):**
```json
{
  "transactionId": "b7c9d2e5-...",
  "riskScore": 95,
  "decision": "BLOCK",
  "triggeredRules": "GEO_ANOMALY, HIGH_AMOUNT, TIME_PATTERN",
  "reasons": "GEO_ANOMALY: Impossible travel: 5570 km in 30 minutes | HIGH_AMOUNT: $55000.00 exceeds threshold | TIME_PATTERN: WIRE at 03:15",
  "processingTimeMs": 24
}
```

### Get Active Alerts
```http
GET /api/v1/alerts
```

### Resolve an Alert
```http
POST /api/v1/alerts/{alertId}/resolve
Content-Type: application/json

{
  "resolvedBy": "analyst.jane",
  "resolution": "RESOLVED_FRAUD",
  "notes": "Confirmed stolen card used across multiple countries."
}
```

### Dashboard Metrics
```http
GET /api/v1/dashboard
```

---

## 🎨 Design Patterns

### Strategy Pattern — Fraud Rules
Every rule implements the `FraudRule` interface. Adding a new rule requires:
1. Create a new class implementing `FraudRule`
2. Annotate with `@Component`
3. Done — Spring automatically injects it into the engine

### Concurrent Rule Execution
Rules run in parallel on a dedicated thread pool (`FraudDetectionEngine`). This means:
- A transaction with 7 rules takes the time of the *slowest* rule, not the sum
- Individual rule timeouts prevent one slow rule from blocking others
- Fail-open design: a rule error contributes 0 score instead of crashing

### Context Object Pattern
`FraudAnalysisContext` is built once per transaction, fetching all DB data upfront. Rules then read from this context without issuing additional queries — clean, fast, testable.

---

## 🧪 Testing Strategy

- **Unit tests**: Each rule is tested in isolation using `ReflectionTestUtils` for config injection
- **Integration tests**: Full pipeline tested with real H2 DB (no mocks for the service layer)
- **Performance test**: Integration test asserts processing time < 500ms

---

## 🔧 Configuration

All thresholds are externalized in `application.properties`:

```properties
fraud.engine.velocity.max.transactions=10
fraud.engine.velocity.max.amount=5000.00
fraud.engine.amount.high.threshold=10000.00
fraud.engine.amount.very.high.threshold=50000.00
fraud.engine.risk.score.block.threshold=80
fraud.engine.risk.score.review.threshold=50
fraud.engine.geo.suspicious.distance.km=500
fraud.engine.thread.pool.core=4
```

---

## 📈 Extending the System

### Add a New Rule
```java
@Component
public class SuspiciousMerchantRule implements FraudRule {

    @Override
    public String getName() { return "SUSPICIOUS_MERCHANT"; }

    @Override
    public FraudRuleResult evaluate(FraudAnalysisContext context) {
        // Your logic here
        return FraudRuleResult.pass(getName());
    }
}
```

That's it. The engine auto-discovers and registers the new rule.

---

## 🏦 Real-World Relevance

This system mirrors the core components found in production fraud platforms at banks and fintechs:

| This Project | Production Equivalent |
|---|---|
| H2 in-memory DB | PostgreSQL / Oracle / Cassandra |
| Spring thread pool | Apache Kafka + Flink / Spark Streaming |
| Rule engine | Drools / custom ML scoring service |
| FraudAlert entity | Case Management System (CMS) |
| AccountProfile | Feature store for ML models |
| REST API | Internal microservice mesh |
