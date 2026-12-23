package io.github.nickbarb.rigiq.service;

import io.github.nickbarb.rigiq.api.dto.Dashboard.Bar;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Donut;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Item;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Journal;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Meters;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Metric;
import io.github.nickbarb.rigiq.api.dto.Dashboard.MovementView;
import io.github.nickbarb.rigiq.api.dto.Dashboard.OperationRow;
import io.github.nickbarb.rigiq.api.dto.Dashboard.RigCard;
import io.github.nickbarb.rigiq.api.dto.Dashboard.RigRow;
import io.github.nickbarb.rigiq.api.dto.Dashboard.SiteView;
import io.github.nickbarb.rigiq.api.dto.Dashboard.WellProgress;
import io.github.nickbarb.rigiq.model.DemoSnapshot;
import io.github.nickbarb.rigiq.model.Operation;
import io.github.nickbarb.rigiq.model.Performance;
import io.github.nickbarb.rigiq.model.Rig;
import io.github.nickbarb.rigiq.model.Site;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

class FleetAnalytics {
    private final DemoSnapshot data;
    private final Map<String, Performance.Reading> readings;
    private final List<RigRow> rows;

    FleetAnalytics(DemoSnapshot data) {
        this.data = data;
        readings = data.performance().rigs().stream().collect(
                Collectors.toUnmodifiableMap(Performance.Reading::rigId, Function.identity()));
        rows = data.rigs().values().stream().sorted(Comparator.comparing(Rig::id)).map(this::row).toList();
    }

    List<RigRow> rows() {
        return rows;
    }

    private RigRow row(Rig rig) {
        var reading = readings.get(rig.id());
        var meters = reading.monthlyMeters();
        int firstMonth = meters.size() - data.performance().asOf().getMonthValue();
        long ytd = meters.subList(firstMonth, meters.size()).stream().mapToLong(Integer::longValue).sum();
        MovementView movement = null;
        if (rig.movementId() != null) {
            var op = data.operations().get(rig.movementId());
            movement = new MovementView(site(op.from()), site(op.to()), op.startedAt(), null, null);
        }
        return new RigRow(rig.id(), rig.name(), rig.stage(), rig.state(), site(rig.location()), movement,
                meters.getLast(), ytd, reading.dailyMeters(), meters.get(meters.size() - 2),
                reading.previousYearMeters(), reading.monthPlan(), reading.timeBalance());
    }

    Meters meters(List<RigRow> selection) {
        Performance.Plan plan = null;
        if (selection.size() == 1) {
            plan = selection.getFirst().monthPlan();
        } else if (selection.size() == rows.size()) {
            plan = data.performance().fleetPlan();
        }
        return new Meters("m", selection.stream().mapToLong(RigRow::daily).sum(),
                selection.stream().mapToLong(RigRow::month).sum(),
                selection.stream().mapToLong(RigRow::previousMonth).sum(),
                selection.stream().mapToLong(RigRow::yearToDate).sum(),
                selection.stream().mapToLong(RigRow::previousYear).sum(), plan);
    }

    Metric leader(List<RigRow> selection) {
        return selection.stream().max(Comparator.comparingLong(RigRow::month))
                .map(row -> new Metric(row.month(), "m", row.name()))
                .orElse(new Metric(null, "m", null));
    }

    Bar monthly(List<RigRow> selection) {
        var values = IntStream.range(0, selection.isEmpty() ? 0 : 12).mapToObj(i ->
                selection.stream().mapToLong(row -> readings.get(row.rigId()).monthlyMeters().get(i)).sum()).toList();
        return new Bar("m", data.performance().startMonth().toString(), values);
    }

    Donut balance(List<RigRow> selection) {
        if (selection.isEmpty()) {
            return new Donut("%", List.of());
        }
        var balances = selection.stream().map(RigRow::timeBalance).toList();
        return new Donut("%", List.of(
                average(balances, "drilling", "Бурение", Performance.Balance::drilling),
                average(balances, "auxiliary", "Вспомогательные операции", Performance.Balance::auxiliary),
                average(balances, "moving", "Движки и переезды", Performance.Balance::moving),
                average(balances, "assembly", "Монтаж и демонтаж", Performance.Balance::assembly),
                average(balances, "npt", "Непроизводительное время", Performance.Balance::npt)));
    }

    private Item average(List<Performance.Balance> balances, String code, String label,
                         ToIntFunction<Performance.Balance> category) {
        var total = BigDecimal.valueOf(balances.stream().mapToInt(category).sum());
        return new Item(code, label, total.divide(BigDecimal.valueOf(balances.size()), 1, RoundingMode.HALF_UP));
    }

    RigCard card(RigRow row) {
        var rig = data.rigs().get(row.rigId());
        WellProgress well = null;
        if (rig.stage() == Rig.WorkStage.DRILLING) {
            var target = data.wells().get(row.location().wellId());
            var progress = target.progress();
            int depth = progress.currentDepthM();
            int project = target.targetDepthM();
            var percent = BigDecimal.valueOf(100L * depth).divide(BigDecimal.valueOf(project), 1, RoundingMode.HALF_UP);
            well = new WellProgress(project, depth, Math.max(0, project - depth), percent,
                    progress.dailyMeters(), progress.startedOn(), progress.plannedEndOn());
        }
        return new RigCard(rig.id(), rig.name(), rig.passport(), data.crews().get(rig.crewId()),
                rig.stage(), rig.stageSince(), rig.state(), rig.stateSince(), rig.reason(),
                row.location(), row.movement(), well);
    }

    Journal journal() {
        var operations = data.operations().values().stream()
                .sorted(Comparator.comparing((Operation op) -> op.startedAt().toInstant()).reversed())
                .map(op -> new OperationRow(op.id(), op.rigId(), op.stage(), site(op.from()), site(op.to()),
                        site(op.site()), op.startedAt(), op.endedAt(),
                        op.endedAt() == null ? null : Duration.between(op.startedAt(), op.endedAt()).toMinutes(),
                        op.endedAt() == null ? "В процессе" : "Завершено"))
                .toList();
        return new Journal(operations);
    }

    private SiteView site(Site ref) {
        if (ref == null) {
            return null;
        }
        if (ref.baseName() != null) {
            return new SiteView(null, null, null, null, null, null, ref.baseName());
        }
        var pad = data.padOf(ref);
        var field = data.fields().get(pad.fieldId());
        var well = ref.wellId() == null ? null : data.wells().get(ref.wellId());
        return new SiteView(field.id(), field.name(), pad.id(), pad.number(), ref.wellId(),
                well == null ? null : well.number(), null);
    }
}
