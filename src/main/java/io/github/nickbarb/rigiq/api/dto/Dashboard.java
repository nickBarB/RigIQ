package io.github.nickbarb.rigiq.api.dto;

import io.github.nickbarb.rigiq.model.DashboardTemplate.Layout;
import io.github.nickbarb.rigiq.model.DemoSnapshot.Crew;
import io.github.nickbarb.rigiq.model.Performance;
import io.github.nickbarb.rigiq.model.Rig;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record Dashboard(String id, String title, int schemaVersion, LocalDate asOf,
                        Map<String, String> filters, Map<String, List<Option>> filterOptions, List<Widget> widgets) {
    public record Option(String value, String label) {}
    public record Item(String code, String label, Number value) {}
    public record StageCount(String code, String label, long count) {}
    public record StageCounts(List<StageCount> items) implements Data {}
    public record Donut(String unit, List<Item> items) implements Data {}

    public record CatalogEntry(String id, String title, String path, List<String> filters) {}

    public record Widget(String id, String type, String title, Layout layout, Data data) {}

    @Schema(anyOf = {Metric.class, RigTable.class, StageCounts.class, Donut.class, Meters.class, Bar.class,
            RigCard.class, Journal.class})
    public interface Data {}

    @Schema(requiredProperties = "value")
    public record Metric(Long value, String unit, String label) implements Data {}

    @Schema(requiredProperties = "month")
    public record Meters(String unit, long daily, long month, long previousMonth,
                         long yearToDate, long previousYear, Performance.Plan monthPlan) implements Data {}

    public record Bar(String unit, String startMonth, List<Long> values) implements Data {}

    public record RigTable(List<RigRow> rows) implements Data {}

    public record RigRow(String rigId, String name, Rig.WorkStage stage, Rig.RigState state,
                         SiteView location, MovementView movement, long month, long yearToDate,
                         int daily, int previousMonth, int previousYear, Performance.Plan monthPlan,
                         Performance.Balance timeBalance) {}

    public record RigCard(String rigId, String name, Rig.Passport passport, Crew crew,
                          Rig.WorkStage stage, LocalDate stageSince, Rig.RigState state, LocalDate stateSince,
                          String reason, SiteView location, MovementView movement, WellProgress well) implements Data {}

    public record WellProgress(int targetDepthM, int currentDepthM, int remainingM, BigDecimal completionPercent,
                               int dailyMeters, LocalDate startedOn, LocalDate plannedEndOn) {}

    public record Journal(List<OperationRow> rows) implements Data {}

    public record OperationRow(String id, String rigId, Rig.WorkStage stage, SiteView from, SiteView to,
                               SiteView site, OffsetDateTime startedAt, OffsetDateTime endedAt,
                               Long durationMinutes, String status) {}

    public record SiteView(String fieldId, String fieldName, String padId, String padNumber,
                           String wellId, String wellNumber, String baseName) {}

    public record MovementView(SiteView from, SiteView to, OffsetDateTime startedAt,
                               OffsetDateTime endedAt, Long durationMinutes) {}
}
