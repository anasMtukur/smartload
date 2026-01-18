package com.teleport.smartload.validation;

import com.teleport.smartload.exception.BadRequestException;
import com.teleport.smartload.model.OptimizeRequest;
import com.teleport.smartload.model.Order;
import com.teleport.smartload.model.Truck;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestValidatorTest {

    private final Truck validTruck = new Truck("T1", 40000, 3000);
    private final LocalDate today = LocalDate.now();

    @Test
    @DisplayName("Should throw exception when request or components are null")
    void testNullChecks() {
        assertThatThrownBy(() -> RequestValidator.validate(null))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Request is null");

        assertThatThrownBy(() -> RequestValidator.validate(new OptimizeRequest(null, List.of())))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Truck missing");
    }

    @Test
    @DisplayName("Should validate truck capacity limits")
    void testTruckValidation() {
        Truck invalidTruck = new Truck("T1", 0, 3000);
        OptimizeRequest req = new OptimizeRequest(invalidTruck, List.of());

        assertThatThrownBy(() -> RequestValidator.validate(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid max weight");
    }

    @Test
    @DisplayName("Should throw error on duplicate order IDs")
    void testDuplicateIds() {
        Order o1 = createOrder("same-id", "LA", "NY", today, today, 100);
        Order o2 = createOrder("same-id", "LA", "NY", today, today, 200);
        OptimizeRequest req = new OptimizeRequest(validTruck, List.of(o1, o2));

        assertThatThrownBy(() -> RequestValidator.validate(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Duplicate order id");
    }

    @Test
    @DisplayName("Should validate order-specific fields (payout, weight, volume)")
    void testOrderFields() {
        Order invalidPayout = createOrder("1", "LA", "NY", today, today, -500);
        OptimizeRequest req = new OptimizeRequest(validTruck, List.of(invalidPayout));

        assertThatThrownBy(() -> RequestValidator.validate(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid payout");
    }

    @Test
    @DisplayName("Should throw error if pickup date is after delivery date")
    void testInvalidTimeWindow() {
        Order badWindow = new Order("1", 1000L, 500L, 50L, "LA", "NY", 
                                   today.plusDays(5), today, false);
        OptimizeRequest req = new OptimizeRequest(validTruck, List.of(badWindow));

        assertThatThrownBy(() -> RequestValidator.validate(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid time window");
    }

    @Test
    @DisplayName("Should pass for a perfectly valid request")
    void testValidRequest() {
        Order validOrder = createOrder("1", "LA", "NY", today, today.plusDays(1), 1000);
        OptimizeRequest req = new OptimizeRequest(validTruck, List.of(validOrder));
        
        // Should not throw any exception
        RequestValidator.validate(req);
    }

    private Order createOrder(String id, String origin, String dest, LocalDate p, LocalDate d, long payout) {
        return new Order(id, payout, 500L, 50L, origin, dest, p, d, false);
    }
}