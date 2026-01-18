package com.teleport.smartload.service;

import com.teleport.smartload.model.*;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LoadOptimizerServiceTest {

    private LoadOptimizerService service;
    private final MeterRegistry registry = new SimpleMeterRegistry();

    @BeforeEach
    void setUp() {
        service = new LoadOptimizerService(registry);
    }

    @Test
    @DisplayName("Should separate orders by lane and pick the best lane group")
    void testLaneGroupingLogic() {
        Truck truck = new Truck("T1", 40000, 3000);
        LocalDate now = LocalDate.now();

        List<Order> mixedOrders = List.of(
            // Lane 1: Total 1000
            new Order("L1", 1000, 5000, 500, "NY", "LA", now, now, false),
            // Lane 2: Total 2500
            new Order("L2-A", 1500, 5000, 500, "SF", "SEA", now, now, false),
            new Order("L2-B", 1000, 5000, 500, "SF", "SEA", now, now, false)
        );

        OptimizeRequest request = new OptimizeRequest(truck, mixedOrders);
        OptimizeResponse response = service.optimize(request);

        // The service should group L2-A and L2-B together and find they pay more than Lane 1.
        assertThat(response.totalPayoutCents()).isEqualTo(2500);
        assertThat(response.selectedOrderIds()).containsExactlyInAnyOrder("L2-A", "L2-B");
    }

    @Test
    @DisplayName("Should calculate utilization percentages correctly")
    void testUtilizationFormatting() {
        Truck truck = new Truck("T1", 10000, 1000);
        List<Order> orders = List.of(
            new Order("1", 500, 5000, 250, "A", "B", LocalDate.now(), LocalDate.now(), false)
        );

        OptimizeResponse response = service.optimize(new OptimizeRequest(truck, orders));

        // Weight: 5000/10000 = 50%
        // Volume: 250/1000 = 25%
        assertThat(response.utilizationWeightPercent()).isEqualTo(50.0);
        assertThat(response.utilizationVolumePercent()).isEqualTo(25.0);
    }
}