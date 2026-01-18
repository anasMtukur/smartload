package com.teleport.smartload.model;

import java.util.List;

public record OptimizeRequest(
        Truck truck,
        List<Order> orders
) {
    
}
