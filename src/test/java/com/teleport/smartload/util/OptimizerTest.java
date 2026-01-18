package com.teleport.smartload.util;

import com.teleport.smartload.model.Order;
import com.teleport.smartload.model.Truck;
import com.teleport.smartload.model.OptimizeResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OptimizerTest {

    private final Truck standardTruck = new Truck("truck-1", 40000, 3000);
    private final LocalDate today = LocalDate.now();

    @Test
    @DisplayName("Should select the highest payout subset within truck limits")
    void testOptimalSelection() {
        List<Order> orders = List.of(
            new Order("1", 1000, 20000, 1000, "A", "B", today, today, false),
            new Order("2", 1500, 25000, 1500, "A", "B", today, today, false),
            new Order("3", 2000, 30000, 2000, "A", "B", today, today, false)
        );

        OptimizeResult result = Optimizer.findBest(standardTruck, orders);

        // Should pick order 3 only, because 1+2 = 45000lbs (over limit), 
        // and 3 has a higher payout (2000) than 2 (1500).
        assertThat(result.totalPayout()).isEqualTo(2000);
        assertThat(result.ids()).containsExactly("3");
    }

    @Test
    @DisplayName("Should enforce Hazmat isolation (cannot mix Hazmat and Non-Hazmat)")
    void testHazmatIsolation() {
        List<Order> orders = List.of(
            new Order("H1", 5000, 10000, 500, "A", "B", today, today, true),
            new Order("N1", 3000, 10000, 500, "A", "B", today, today, false),
            new Order("N2", 3000, 10000, 500, "A", "B", today, today, false)
        );

        OptimizeResult result = Optimizer.findBest(standardTruck, orders);

        // Strategy: H1 (5000) vs N1+N2 (6000). 
        // Even though H1 is the highest single payout, N1+N2 combined is better.
        // It must NOT pick H1 + N1.
        assertThat(result.totalPayout()).isEqualTo(6000);
        assertThat(result.ids()).containsExactlyInAnyOrder("N1", "N2");
    }

    @Test
    @DisplayName("Should handle empty order list gracefully")
    void testEmptyOrders() {
        OptimizeResult result = Optimizer.findBest(standardTruck, List.of());
        assertThat(result.totalPayout()).isZero();
        assertThat(result.ids()).isEmpty();
    }
}