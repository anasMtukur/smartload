package com.teleport.smartload.model;

import java.util.List;

public record OptimizeResult(
    List<String> ids,
    long totalPayout,
    long totalWeight,
    long totalVolume
) {}
