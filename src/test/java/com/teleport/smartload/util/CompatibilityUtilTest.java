package com.teleport.smartload.util;

import com.teleport.smartload.model.Order;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CompatibilityUtilTest {

    private final LocalDate today = LocalDate.now();
    private final LocalDate tomorrow = today.plusDays(1);

    @Nested
    @DisplayName("isOrderValid Tests")
    class OrderValidationTests {

        @Test
        @DisplayName("Should return true for valid dates (Pickup before Delivery)")
        void testValidDates() {
            Order order = createOrder("1", "LA", "NY", today, tomorrow, false);
            assertThat(CompatibilityUtil.isOrderValid(order)).isTrue();
        }

        @Test
        @DisplayName("Should return false when Delivery is before Pickup")
        void testInvalidDates() {
            Order order = createOrder("1", "LA", "NY", tomorrow, today, false);
            assertThat(CompatibilityUtil.isOrderValid(order)).isFalse();
        }
    }

    @Nested
    @DisplayName("isCompatibleWithSelection Tests")
    class SelectionCompatibilityTests {

        @Test
        @DisplayName("Should return true when adding to an empty selection")
        void testEmptySelection() {
            Order order = createOrder("1", "LA", "NY", today, tomorrow, false);
            assertThat(CompatibilityUtil.isCompatibleWithSelection(order, List.of())).isTrue();
        }

        @Test
        @DisplayName("Should return false if origins/destinations do not match")
        void testRouteMismatch() {
            Order existing = createOrder("1", "LA", "NY", today, tomorrow, false);
            Order differentRoute = createOrder("2", "LA", "Chicago", today, tomorrow, false);
            
            assertThat(CompatibilityUtil.isCompatibleWithSelection(differentRoute, List.of(existing))).isFalse();
        }

        @Test
        @DisplayName("Should enforce Hazmat Isolation (Cannot mix Hazmat with non-Hazmat)")
        void testHazmatIsolation() {
            Order nonHazmat = createOrder("1", "LA", "NY", today, tomorrow, false);
            Order hazmat = createOrder("2", "LA", "NY", today, tomorrow, true);
            
            // Adding hazmat to non-hazmat list should fail
            assertThat(CompatibilityUtil.isCompatibleWithSelection(hazmat, List.of(nonHazmat))).isFalse();
            // Adding non-hazmat to hazmat list should fail
            assertThat(CompatibilityUtil.isCompatibleWithSelection(nonHazmat, List.of(hazmat))).isFalse();
        }

        @Test
        @DisplayName("Should return false if time windows have a logic conflict")
        void testTimeConflict() {
            // Order A: Deliver on Day 5
            Order orderA = createOrder("A", "LA", "NY", today, today.plusDays(5), false);
            // Order B: Pickup on Day 6 (No conflict)
            Order orderB = createOrder("B", "LA", "NY", today.plusDays(6), today.plusDays(10), false);
            // Order C: Pickup on Day 4 (Conflict with A's delivery)
            Order orderC = createOrder("C", "LA", "NY", today.plusDays(4), today.plusDays(8), false);

            assertThat(CompatibilityUtil.isCompatibleWithSelection(orderB, List.of(orderA))).isTrue();
            assertThat(CompatibilityUtil.isCompatibleWithSelection(orderC, List.of(orderA))).isFalse();
        }
    }

    // Helper method to keep tests clean
    private Order createOrder(String id, String origin, String dest, LocalDate p, LocalDate d, boolean hazmat) {
        return new Order(id, 1000L, 500L, 50L, origin, dest, p, d, hazmat);
    }
}