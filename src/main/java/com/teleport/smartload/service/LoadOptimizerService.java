package com.teleport.smartload.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.teleport.smartload.model.OptimizeRequest;
import com.teleport.smartload.model.OptimizeResponse;
import com.teleport.smartload.model.OptimizeResult;
import com.teleport.smartload.model.Order;
import com.teleport.smartload.model.Truck;
import com.teleport.smartload.util.CompatibilityUtil;
import com.teleport.smartload.util.Optimizer;
import com.teleport.smartload.validation.RequestValidator;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

@Service
public class LoadOptimizerService {

    private final MeterRegistry registry;

    public LoadOptimizerService(MeterRegistry registry) {
        this.registry = registry;
    }

    public OptimizeResponse optimize(OptimizeRequest req) {
        Timer.Sample sample = Timer.start(registry);
        
        // 1. Basic Schema & Field Validation 
        RequestValidator.validate(req);

        var truck = req.truck();
        var orders = req.orders();

        if (orders.isEmpty()) {
            return empty(truck);
        }

        // 2. Performance Tracking & Optimization
        OptimizeResult bestResult = null;
        try {
            // Group orders by their route (Origin + Destination)
            Map<String, List<Order>> ordersByLane = orders.stream()
                .filter(CompatibilityUtil::isOrderValid)
                .collect(Collectors.groupingBy(o -> o.origin() + "->" + o.destination()));

            // Evaluate each lane to find the absolute maximum payout
            for (List<Order> laneOrders : ordersByLane.values()) {
                // The optimizer will now handle Hazmat and Time conflicts internally 
                // using CompatibilityUtil within the bitmask DP
                OptimizeResult currentLaneBest = Optimizer.findBest(truck, laneOrders);
                
                if (bestResult == null || currentLaneBest.totalPayout() > bestResult.totalPayout()) {
                    bestResult = currentLaneBest;
                }
            }
        } finally {
            sample.stop(Timer.builder("optimizer.execution.time")
                    .description("Time spent optimizing loads")
                    .register(registry));
        }

        if (bestResult == null) return empty(truck);

        // 3. Calculate Utilization & Format Response [cite: 76, 77, 84]
        return buildResponse(truck, bestResult);
    }

    private OptimizeResponse buildResponse(Truck truck, OptimizeResult best) {
        // Use 64-bit integers for payout as required [cite: 84, 101]
        double wUtil = (best.totalWeight() * 100.0) / truck.maxWeightLbs();
        double vUtil = (best.totalVolume() * 100.0) / truck.maxVolumeCuft();

        return new OptimizeResponse(
                truck.id(),
                best.ids(),
                best.totalPayout(),
                best.totalWeight(),
                best.totalVolume(),
                Math.round(wUtil * 100.0) / 100.0, // Format to 2 decimal places [cite: 76]
                Math.round(vUtil * 100.0) / 100.0
        );
    }

    private OptimizeResponse empty(Truck t) {
        return new OptimizeResponse(t.id(), List.of(), 0L, 0L, 0L, 0.0, 0.0);
    }
}