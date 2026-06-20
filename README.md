# Product Catalog

REST API product catalog service. Built on an Event-Driven architecture implementing the Transactional Outbox pattern for consistent data synchronization between PostgreSQL and Elasticsearch via Kafka.

## Stack & Patterns

- **Core:** Java 21, Spring Boot, Maven

- **Data & Search:** PostgreSQL, Elasticsearch (Search, Facets, Autocomplete), Redis (Cache)

- **Messaging:** Kafka + Transactional Outbox (atomic write of domain entities and events with zero message loss)

- **DevOps / QA:** Docker Compose, Liquibase, OpenAPI, GitHub Actions CI


## Architecture

```mermaid
flowchart LR
    API[REST API] --> PG[(PostgreSQL)]
    API --> OUTBOX[(outbox_events)]
    OUTBOX --> RELAY[OutboxRelay]
    RELAY --> KAFKA[(Kafka product.events)]
    KAFKA --> SYNC[EsSyncListener]
    SYNC --> ES[(Elasticsearch products)]
    API --> REDIS[(Redis cache)]
    API --> ES
```

## Quick Start

**1. Full Stack (App + Infra)**

```bash
mvn package -DskipTests
docker compose up -d --build
```

**2. Local Dev (Infra only)**

```bash
docker compose up -d postgres redis elasticsearch kafka kafka-init
mvn spring-boot:run
```
