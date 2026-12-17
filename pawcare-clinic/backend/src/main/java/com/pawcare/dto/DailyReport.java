package com.pawcare.dto;

import com.pawcare.domain.KennelType;
import java.time.LocalDate;
import java.util.Map;

public record DailyReport(LocalDate date, Map<KennelType, Capacity> capacity, long completedCount,
                          long baseRevenue, long totalFees, long totalDiscount, long netRevenue) {
    public record Capacity(long used, long available, int total) {}
}
