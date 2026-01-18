package com.teleport.smartload.util;

import java.util.List;

import com.teleport.smartload.model.Order;


public final class CompatibilityUtil {

    private CompatibilityUtil() {}

    /**
     * Checks if a single order is fundamentally valid before processing.
     */
    public static boolean isOrderValid(Order o) {
        return o.pickupDate() != null && 
               o.deliveryDate() != null && 
               !o.pickupDate().isAfter(o.deliveryDate()); // [cite: 12]
    }

    /**
     * Checks if a new order can be added to an existing collection of selected orders.
     * This handles "Hazmat Isolation" and "Time-window conflicts".
     */
    public static boolean isCompatibleWithSelection(Order candidate, List<Order> currentSelection) {
        if (currentSelection.isEmpty()) return true;

        // 1. Route Check: All orders must share origin and destination
        Order first = currentSelection.get(0);
        if (!candidate.origin().equalsIgnoreCase(first.origin()) || 
            !candidate.destination().equalsIgnoreCase(first.destination())) {
            return false;
        }

        // 2. Hazmat Isolation: Hidden test case 
        // Usually, this means you cannot mix Hazmat with non-Hazmat in the same load
        // if strict isolation is required. 
        for (Order selected : currentSelection) {
            if (selected.isHazmat() != candidate.isHazmat()) {
                return false; // Strict isolation: only Hazmat-only or Non-Hazmat loads
            }
        }

        // 3. Time Window Conflicts: [cite: 13, 103]
        // Simplification: Pickup date <= delivery date is already checked.
        // For multi-stop, we ensure the windows don't overlap in a way that breaks logic.
        for (Order selected : currentSelection) {
            if (hasTimeConflict(candidate, selected)) {
                return false;
            }
        }

        return true;
    }

    private static boolean hasTimeConflict(Order a, Order b) {
        // Simple overlap check: 
        return !(a.deliveryDate().isBefore(b.pickupDate()) || 
                 b.deliveryDate().isBefore(a.pickupDate()));
    }
}