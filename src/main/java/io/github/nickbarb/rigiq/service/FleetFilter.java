package io.github.nickbarb.rigiq.service;

import io.github.nickbarb.rigiq.api.dto.Dashboard.Option;
import io.github.nickbarb.rigiq.api.dto.Dashboard.RigRow;
import io.github.nickbarb.rigiq.model.DemoSnapshot;
import io.github.nickbarb.rigiq.model.Rig.RigState;
import io.github.nickbarb.rigiq.model.Rig.WorkStage;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record FleetFilter(String fieldId, WorkStage stage, RigState state) {
    public static final List<String> KEYS = List.of("fieldId", "stage", "state");

    static Map<String, List<Option>> options(DemoSnapshot data) {
        return Map.of(
                "fieldId", data.fields().values().stream().map(f -> new Option(f.id(), f.name())).toList(),
                "stage", Arrays.stream(WorkStage.values()).map(s -> new Option(s.name(), s.label)).toList(),
                "state", Arrays.stream(RigState.values()).map(s -> new Option(s.name(), s.label)).toList());
    }

    public Map<String, String> values() {
        Map<String, String> result = new LinkedHashMap<>();
        if (fieldId != null) {
            result.put("fieldId", fieldId);
        }
        if (stage != null) {
            result.put("stage", stage.name());
        }
        if (state != null) {
            result.put("state", state.name());
        }
        return result;
    }

    public boolean matches(RigRow row) {
        var position = row.movement() == null ? row.location() : row.movement().from();
        return (fieldId == null || fieldId.equals(position.fieldId()))
                && (stage == null || stage == row.stage()) && (state == null || state == row.state());
    }
}
