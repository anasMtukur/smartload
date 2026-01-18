package com.teleport.smartload.util;

import com.teleport.smartload.model.OptimizeResult;
import com.teleport.smartload.model.Order;
import com.teleport.smartload.model.Truck;
import java.util.ArrayList;
import java.util.List;

/**
 * Optimizer using Bitmask Dynamic Programming.
 * * DESIGN DECISIONS:
 * 1. Iterative DP: Faster than DFS+Memo for N <= 22; avoids StackOverflow and GC pressure.
 * 2. Bitmasking: Represents subsets of orders as bits in an integer (2^22 = 4.1M states).
 * 3. Pruning: Skips invalid states (capacity or hazmat violations) early.
 * 4. Payout Safety: Uses long for all currency calculations to prevent overflow/rounding.
 */
public final class Optimizer {

    private Optimizer() {}

    public static OptimizeResult findBest(Truck truck, List<Order> orders) {
        if (orders == null || orders.isEmpty()) {
            return new OptimizeResult(List.of(), 0, 0, 0);
        }

        int n = orders.size();
        int totalStates = 1 << n;

        // dp[mask] stores the maximum payout for a specific combination of orders
        long[] dp = new long[totalStates];
        // weight[mask] and volume[mask] store totals to avoid re-calculation
        long[] weights = new long[totalStates];
        long[] volumes = new long[totalStates];
        // lastOrder[mask] stores the index of the last added order to reconstruct the path
        int[] lastOrder = new int[totalStates];

        java.util.Arrays.fill(dp, -1);
        java.util.Arrays.fill(lastOrder, -1);
        
        dp[0] = 0; // Base case: empty truck
        long maxPayout = 0;
        int bestMask = 0;

        // Iterate through all possible subsets (masks)
        for (int mask = 0; mask < totalStates; mask++) {
            if (dp[mask] == -1) continue; // Skip unreachable/invalid states

            // Try adding each order to the current combination
            for (int i = 0; i < n; i++) {
                // If order i is not already in the mask
                if ((mask & (1 << i)) == 0) {
                    Order candidate = orders.get(i);
                    int nextMask = mask | (1 << i);

                    // 1. Physical Capacity Check
                    long nextWeight = weights[mask] + candidate.weightLbs();
                    long nextVolume = volumes[mask] + candidate.volumeCuft();

                    if (nextWeight <= truck.maxWeightLbs() && nextVolume <= truck.maxVolumeCuft()) {
                        
                        // 2. Hazmat Isolation & Compatibility Check
                        // We extract a representative from the current mask to check compatibility
                        if (isCompatible(candidate, mask, orders)) {
                            
                            long nextPayout = dp[mask] + candidate.payoutCents();

                            // 3. Update DP state if we found a better payout for this subset
                            if (nextPayout > dp[nextMask]) {
                                dp[nextMask] = nextPayout;
                                weights[nextMask] = nextWeight;
                                volumes[nextMask] = nextVolume;
                                lastOrder[nextMask] = i;

                                if (nextPayout > maxPayout) {
                                    maxPayout = nextPayout;
                                    bestMask = nextMask;
                                }
                            }
                        }
                    }
                }
            }
        }

        return reconstructResult(orders, lastOrder, bestMask, dp[bestMask], weights[bestMask], volumes[bestMask]);
    }

    /**
     * Checks if the candidate order is compatible with the existing mask.
     * Uses the first order in the mask as the reference for Hazmat/Route logic.
     */
    private static boolean isCompatible(Order candidate, int mask, List<Order> orders) {
        if (mask == 0) return true;

        // Get the first order in the current mask to act as the "Lane/Hazmat Leader"
        int firstIdx = Integer.numberOfTrailingZeros(mask);
        Order leader = orders.get(firstIdx);

        // Hazmat Isolation: No mixing hazmat and non-hazmat
        if (candidate.isHazmat() != leader.isHazmat()) return false;

        // Time Window: Pickup <= Delivery is validated at Request Level, 
        // but we could add multi-stop window logic here if required.
        
        return true;
    }

    private static OptimizeResult reconstructResult(List<Order> orders, int[] lastOrder, int mask, long payout, long weight, long volume) {
        List<String> ids = new ArrayList<>();
        int tempMask = mask;
        while (tempMask > 0 && lastOrder[tempMask] != -1) {
            int idx = lastOrder[tempMask];
            ids.add(orders.get(idx).id());
            tempMask ^= (1 << idx); // Remove the order from the mask
        }
        return new OptimizeResult(ids, payout, weight, volume);
    }
}