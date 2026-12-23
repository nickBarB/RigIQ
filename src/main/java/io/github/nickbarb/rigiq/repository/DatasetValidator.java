package io.github.nickbarb.rigiq.repository;

import io.github.nickbarb.rigiq.model.DemoSnapshot;
import io.github.nickbarb.rigiq.model.Operation;
import io.github.nickbarb.rigiq.model.Performance;
import io.github.nickbarb.rigiq.model.Rig.WorkStage;
import io.github.nickbarb.rigiq.model.Rig;
import io.github.nickbarb.rigiq.model.Site;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

final class DatasetValidator {
    private final DemoSnapshot data;

    DatasetValidator(DemoSnapshot data) {
        this.data = data;
    }

    void validate() {
        Set<String> padNumbers = new HashSet<>();
        data.pads().forEach((id, pad) -> check(data.fields().containsKey(pad.fieldId())
                && padNumbers.add(pad.fieldId() + "/" + pad.number()), "pads", id, "field or pad number"));
        Set<String> wellNumbers = new HashSet<>();
        data.wells().forEach((id, well) -> check(data.pads().containsKey(well.padId()) && well.targetDepthM() > 0
                && wellNumbers.add(well.padId() + "/" + well.number()), "wells", id, "pad, number or target depth"));
        data.rigs().values().forEach(this::validateRig);
        Set<String> active = new HashSet<>();
        for (Operation op : data.operations().values()) {
            validateOperation(op);
            if (op.endedAt() == null) {
                var rig = data.rigs().get(op.rigId());
                check(active.add(rig.id()) && rig.stage() == op.stage()
                        && rig.stageSince().equals(op.startedAt().toLocalDate())
                        && (op.stage().isMovement() ? op.id().equals(rig.movementId())
                                : op.site().equals(rig.location())),
                        "movements", op.id(), "active operation does not match rig");
            }
        }
        validatePerformance(data.performance());
    }

    private void validateRig(Rig rig) {
        var date = data.performance().asOf();
        check(data.crews().containsKey(rig.crewId()) && rig.passport().rigType() == Rig.RigType.ECHELON
                && rig.state() != null && !rig.stageSince().isAfter(date) && !rig.stateSince().isAfter(date),
                "rigs", rig.id(), "crew, passport, stage or state");
        if (rig.stage().isMovement()) {
            var op = data.operations().get(rig.movementId());
            check(rig.location() == null && op != null && op.endedAt() == null && op.rigId().equals(rig.id())
                    && op.stage() == rig.stage(), "rigs", rig.id(), "missing active route");
        } else {
            check(rig.movementId() == null && validSite(rig.location()), "rigs", rig.id(), "location");
            if (rig.stage() == WorkStage.DRILLING) {
                var well = data.wells().get(rig.location().wellId());
                check(well != null && well.progress() != null && well.progress().currentDepthM() >= 0
                        && well.progress().dailyMeters() >= 0 && rig.stageSince().equals(well.progress().startedOn())
                        && !well.progress().plannedEndOn().isBefore(well.progress().startedOn()),
                        "rigs", rig.id(), "well progress");
            }
        }
    }

    private boolean validSite(Site site) {
        return site != null && Stream.of(site.wellId(), site.padId(), site.baseName()).filter(Objects::nonNull)
                .count() == 1 && (data.wells().containsKey(site.wellId()) || data.pads().containsKey(site.padId())
                || (site.baseName() != null && !site.baseName().isBlank()));
    }

    private void validateOperation(Operation op) {
        var date = data.performance().asOf();
        check(data.rigs().containsKey(op.rigId()) && !op.startedAt().toLocalDate().isAfter(date)
                && (op.endedAt() == null || (op.endedAt().isAfter(op.startedAt())
                && !op.endedAt().toLocalDate().isAfter(date))), "movements", op.id(), "rig or interval");
        if (op.stage().isMovement()) {
            check(op.site() == null && validSite(op.from()) && validSite(op.to()),
                    "movements", op.id(), "route endpoints");
            var from = data.padOf(op.from());
            var to = data.padOf(op.to());
            boolean skidding = op.stage() == WorkStage.SKIDDING;
            check(from != null && to != null && from.equals(to) == skidding && !op.from().equals(op.to())
                    && (!skidding || (op.from().wellId() != null && op.to().wellId() != null)),
                    "movements", op.id(), "route does not match stage");
        } else {
            check((op.stage() == WorkStage.RIG_UP || op.stage() == WorkStage.RIG_DOWN)
                    && validSite(op.site()) && op.from() == null && op.to() == null, "movements", op.id(), "site");
        }
    }

    private void validatePerformance(Performance performance) {
        check(performance.startMonth().plusMonths(11).equals(YearMonth.from(performance.asOf())),
                "performance", "startMonth", "expected twelve months ending at asOf");
        var missing = new HashSet<>(data.rigs().keySet());
        long total = 0;
        for (var row : performance.rigs()) {
            var months = row.monthlyMeters();
            check(missing.remove(row.rigId()) && months.size() == 12 && months.stream().noneMatch(m -> m < 0)
                    && row.dailyMeters() >= 0 && row.previousYearMeters() >= months.stream()
                    .limit(12 - performance.asOf().getMonthValue()).mapToLong(Integer::longValue).sum(),
                    "performance", row.rigId(), "invalid rig or meter history");
            var b = row.timeBalance();
            var parts = java.util.List.of(b.drilling(), b.auxiliary(), b.moving(), b.assembly(), b.npt());
            check(parts.stream().noneMatch(v -> v < 0) && parts.stream().mapToInt(Integer::intValue).sum() == 100,
                    "performance", row.rigId(), "time balance must total 100%");
            validatePlan(row.rigId(), row.monthPlan(), months.getLast());
            total += months.getLast();
        }
        check(missing.isEmpty(), "performance", missing.toString(), "missing readings");
        validatePlan("fleet", performance.fleetPlan(), total);
    }

    private void validatePlan(String id, Performance.Plan plan, long actual) {
        if (plan == null) {
            return;
        }
        var percent = plan.completionPercent();
        check(plan.meters() == 0 ? percent == null : plan.meters() > 0 && percent != null
                && BigDecimal.valueOf(actual * 100).divide(BigDecimal.valueOf(plan.meters()), 1, RoundingMode.HALF_UP)
                .compareTo(percent) == 0, "performance", id, "plan completion");
    }

    private void check(boolean valid, String file, String id, String rule) {
        if (!valid) {
            throw new IllegalArgumentException(file + ".json [" + id + "]: " + rule);
        }
    }
}
