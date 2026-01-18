# SmartLoad Optimizer API

The **SmartLoad Optimizer** is a high-performance Java service designed to maximize truck load and revenue. It solves a multi-dimensional constrained optimization problem by selecting the most profitable combination of orders while adhering to physical truck capacities, geographical lane consistency, and hazmat isolation rules.

## 🚀 Architectural Design & Algorithms

### 1. The Optimization Problem
This is a variation of the **0/1 Knapsack Problem** with multiple constraints (Weight and Volume) and compatibility rules (Hazmat and Route). Given $N$ orders, there are $2^N$ possible combinations.

### 2. Iterative Bitmask Dynamic Programming (DP)
For the assessment constraint of $N \le 22$, we use an **Iterative Bitmask DP** approach rather than a recursive one.
* **Bitmasking:** We represent each subset of orders as an integer "mask" where the $i$-th bit represents the inclusion of the $i$-th order.
* **Complexity:** $O(N \cdot 2^N)$. With $N=22$, this results in approximately 4.1 million states—a volume easily handled by the JVM within the **800ms** limit.
* **Why Iterative?** Iterative DP avoids method call stack overhead (preventing `StackOverflowError`) and provides better CPU cache locality compared to a `HashMap`-based memoization.

### 3. High-Performance Memoization
Instead of using object-heavy structures like `Map<StateKey, Long>`, this service uses **primitive `long[]` arrays** for memoization.
* **Direct Access:** Accessing `dp[mask]` is an $O(1)$ memory offset calculation.
* **Zero GC Pressure:** By allocating the array once at the start of the optimization, we avoid creating millions of short-lived objects, preventing Garbage Collection pauses that could breach the latency SLA.

### 4. Constraint Enforcement
* **Lane Grouping:** Orders are grouped by their Origin-Destination pair. The optimizer runs on each lane independently to ensure "Headhaul Lane" consistency.
* **Hazmat Isolation:** The algorithm uses a "Leader" strategy. The first order added to a subset sets the `is_hazmat` requirement for that load. Any subsequent order with a conflicting hazmat status is pruned.

## 🛠 Prerequisites

- Java 21
- Maven 3.9+
- Docker & Docker Compose

## 🏃 How to run
```bash
git clone <your-repo>
cd smartload-planner
docker compose up --build
```
# → Service will be available at http://localhost:8080

### Running Locally
```bash
./mvnw spring-boot:run
```

### Running with docker
```bash
docker-compose up --build
```
# → The API will be available at http://localhost:8080.

## 🧪 Test Coverage & Quality
The solution includes a comprehensive test suite using JUnit 5, Mockito, and AssertJ.

OptimizerTest: Verifies the combinatorial logic, optimal packing, and strict Hazmat isolation.

LoadOptimizerServiceTest: Validates lane grouping, utilization calculations, and service orchestration.

CompatibilityUtilTest: Tests date window validation and route matching logic.

Code Coverage: Verified via JaCoCo. To generate a report locally:

```bash
./mvnw clean test
```
Report located at: target/site/jacoco/index.html

## 📖 API Usage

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

## 📈 Monitoring

Metrics are exposed via Spring Actuator: GET http://localhost:8080/actuator/metrics/optimizer.execution.time