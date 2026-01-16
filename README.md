# Clustered Data Warehouse - FX Deal Ingestion Service

[![Java](https://img.shields.io/badge/Java-17-orange)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.1-brightgreen)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)](https://docs.docker.com/compose/)

A data warehouse service for ingesting and persisting FX (Foreign Exchange) deal data via REST API.

## Features

- **CSV & JSON Import** - Bulk CSV upload or JSON single/batch endpoints
- **Row-Level Validation** - ISO 4217 currency codes, timestamps, numeric precision
- **Idempotency** - Duplicate deals are skipped without failing the batch
- **No Rollback** - Valid rows commit even if other rows fail (partial success)
- **Content-Based Validation** - Rejects binary files disguised as CSV
- **Containerized** - Docker Compose deployment ready

## Quick Start

```bash
# Start the application
make start

# Test the health endpoint
curl http://localhost:8080/api/v1/deals/health

# Upload CSV file
curl -X POST -F "file=@sample_deals.csv" http://localhost:8080/api/v1/deals/upload

# Import single deal (JSON)
curl -X POST http://localhost:8080/api/v1/deals/import \
  -H "Content-Type: application/json" \
  -d '{"dealUniqueId":"DEAL-001","fromCurrencyIsoCode":"OMR","toCurrencyIsoCode":"JOD","dealTimestamp":"2024-01-15T10:30:00","dealAmount":1500000.00}'

# Import batch (JSON)
curl -X POST http://localhost:8080/api/v1/deals/import/batch \
  -H "Content-Type: application/json" \
  -d '[{"dealUniqueId":"DEAL-001","fromCurrencyIsoCode":"OMR","toCurrencyIsoCode":"JOD","dealTimestamp":"2024-01-15T10:30:00","dealAmount":1500000.00},{"dealUniqueId":"DEAL-002","fromCurrencyIsoCode":"USD","toCurrencyIsoCode":"EUR","dealTimestamp":"2024-01-15T10:30:00","dealAmount":2400000.00}]'
```

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/v1/deals/upload` | Upload CSV file |
| `POST` | `/api/v1/deals/import` | Import single deal (JSON) |
| `POST` | `/api/v1/deals/import/batch` | Import batch (JSON array) |
| `GET` | `/api/v1/deals/health` | Health check |

## CSV Format

```csv
Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
DEAL-001,OMR,JOD,2024-01-15T10:30:00,1500000.00
```

## Validations

**File Upload Only:**
- `.csv` extension required
- Max 50MB file size
- No binary content (rejects disguised executables)
- Must contain comma separators

**All Endpoints (CSV, JSON, Batch):**
- **Duplicates**: Skipped without failing batch (idempotent)
- **Deal ID**: Format `XX-000` (2-5 uppercase letters, dash, 3-10 digits)
- **Currencies**: Valid ISO 4217 codes, must be different (no USD→USD)
- **Timestamp**: ISO format, cannot be future date
- **Amount**: Positive number

## Technology Stack

| Component | Technology |
|-----------|------------|
| Language | Java 17 |
| Framework | Spring Boot 3.2.1 |
| Database | PostgreSQL 16 |
| Build | Maven |
| Containerization | Docker Compose |

## Commands

| Command | Description |
|---------|-------------|
| `make start` | Start all services |
| `make stop` | Stop all services |
| `make test` | Run tests |
| `make logs` | View logs |
| `make db-shell` | Connect to PostgreSQL |

## Testing

```bash
make test
```

**40 tests** covering validation, service layer, and controller endpoints.

---

*Mazin Al-Maskari*
