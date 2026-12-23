package io.github.nickbarb.rigiq.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public record Performance(LocalDate asOf, YearMonth startMonth, List<Reading> rigs, Plan fleetPlan) {
    public Performance {
        rigs = List.copyOf(rigs);
    }

    public record Reading(String rigId, List<Integer> monthlyMeters, int dailyMeters,
                          int previousYearMeters, Plan monthPlan, Balance timeBalance) {
        public Reading {
            monthlyMeters = List.copyOf(monthlyMeters);
        }
    }

    public record Plan(int meters, BigDecimal completionPercent) {}

    public record Balance(int drilling, int auxiliary, int moving, int assembly, int npt) {}
}
