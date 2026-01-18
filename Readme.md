# SmartLoad Optimizer API

The **SmartLoad Optimizer** is a high-performance Java service designed to maximize truck load and revenue. It solves a multi-dimensional constrained optimization problem by selecting the most profitable combination of orders while adhering to physical truck capacities, geographical lane consistency, and hazmat isolation rules.

## Prerequisites

- Java 21
- Maven 3.9+
- Docker & Docker Compose

## How to run
```bash
git clone git@github.com:anasMtukur/smartload.git
cd smartload
docker compose up --build
```
### → Service will be available at http://localhost:8080

### Running Locally
```bash
./mvnw spring-boot:run
```

### Running with docker
```bash
docker-compose up --build
```
### → The API will be available at http://localhost:8080.

## Test Coverage & Quality
The solution includes a comprehensive test suite using JUnit 5, Mockito, and AssertJ.

OptimizerTest: Verifies the combinatorial logic, optimal packing, and strict Hazmat isolation.

LoadOptimizerServiceTest: Validates lane grouping, utilization calculations, and service orchestration.

CompatibilityUtilTest: Tests date window validation and route matching logic.

Code Coverage: Verified via JaCoCo. To generate a report locally:

```bash
./mvnw clean test
```
### → Report located at: target/site/jacoco/index.html

## API Usage

### Sample Request
```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
-H "Content-Type: application/json" \
-d '{
  "truck": { "id": "truck-123", "max_weight_lbs": 44000, "max_volume_cuft": 3000 },
  "orders": [
    {
      "id": "ord-001", "payout_cents": 250000, "weight_lbs": 18000, "volume_cuft": 1200,
      "origin": "Los Angeles, CA", "destination": "Dallas, TX",
      "pickup_date": "2025-12-05", "delivery_date": "2025-12-09", "is_hazmat": false
    },
    {
      "id": "ord-002", "payout_cents": 180000, "weight_lbs": 12000, "volume_cuft": 900,
      "origin": "Los Angeles, CA", "destination": "Dallas, TX",
      "pickup_date": "2025-12-04", "delivery_date": "2025-12-10", "is_hazmat": false
    }
  ]
}'
```

### Response Schema

- total_payout_cents: 64-bit integer (Long) to prevent rounding errors.

- utilization_weight_percent: Percentage rounded to 2 decimal places.

## Monitoring

Metrics are exposed via Spring Actuator: GET http://localhost:8080/actuator/metrics/optimizer.execution.time