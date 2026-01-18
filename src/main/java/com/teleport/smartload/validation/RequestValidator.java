package com.teleport.smartload.validation;

import java.util.*;

import com.teleport.smartload.exception.BadRequestException;
import com.teleport.smartload.model.OptimizeRequest;
import com.teleport.smartload.model.Order;
import com.teleport.smartload.model.Truck;

public final class RequestValidator {

    private RequestValidator() {}

    public static void validate(OptimizeRequest req) {
        if (req == null) throw new BadRequestException("Request is null");
        if (req.truck() == null) throw new BadRequestException("Truck missing");
        if (req.orders() == null) throw new BadRequestException("Orders missing");

        Truck t = req.truck();

        if (t.maxWeightLbs() <= 0) throw new BadRequestException("Invalid max weight");
        if (t.maxVolumeCuft() <= 0) throw new BadRequestException("Invalid max volume");

        Set<String> ids = new HashSet<>();

        for (Order o : req.orders()) {
            if (!ids.add(o.id())) throw new BadRequestException("Duplicate order id");

            if (o.payoutCents() < 0) throw new BadRequestException("Invalid payout");
            if (o.weightLbs() <= 0) throw new BadRequestException("Invalid weight");
            if (o.volumeCuft() <= 0) throw new BadRequestException("Invalid volume");

            if (o.origin() == null || o.destination() == null)
                throw new BadRequestException("Route missing");

            if (o.pickupDate().isAfter(o.deliveryDate()))
                throw new BadRequestException("Invalid time window");
        }
    }
}
