package io.github.nickbarb.rigiq.service;

import io.github.nickbarb.rigiq.api.dto.Dashboard.Option;
import io.github.nickbarb.rigiq.api.dto.Dashboard.RigRow;
import io.github.nickbarb.rigiq.model.DemoSnapshot;
import io.github.nickbarb.rigiq.model.Rig.RigState;
import io.github.nickbarb.rigiq.model.Rig.WorkStage;
import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

record FleetFilter(String fieldId, WorkStage stage, RigState state) {
    static final List<String> KEYS = List.of("fieldId", "stage", "state");

    static Map<String, List<Option>> options(DemoSnapshot data) {
        return Map.of(
                "fieldId", data.fields().values().stream().map(f -> new Option(f.id(), f.name())).toList(),
                "stage", Arrays.stream(WorkStage.values()).map(s -> new Option(s.name(), s.label)).toList(),
                "state", Arrays.stream(RigState.values()).map(s -> new Option(s.name(), s.label)).toList());
    }

    static FleetFilter parse(MultiValueMap<String, String> query, Map<String, List<Option>> options) {
        query.forEach((key, values) -> {
            if (!options.containsKey(key)) {
                throw invalid("Неизвестный параметр " + key + ". Допустимы " + KEYS);
            }
            var allowed = options.get(key).stream().map(Option::value).toList();
            if (values.size() != 1 || values.getFirst() == null || !allowed.contains(values.getFirst())) {
                if (key.equals("stage") && values.contains("REPAIR")) {
                    throw invalid("REPAIR — состояние БУ. Используйте state=REPAIR вместо stage.");
                }
                throw invalid("Укажите одно значение " + key + " из " + allowed);
            }
        });
        return new FleetFilter(query.getFirst("fieldId"),
                query.containsKey("stage") ? WorkStage.valueOf(query.getFirst("stage")) : null,
                query.containsKey("state") ? RigState.valueOf(query.getFirst("state")) : null);
    }

    private static ResponseStatusException invalid(String detail) {
        var error = new ResponseStatusException(HttpStatus.BAD_REQUEST, detail);
        error.getBody().setTitle("Некорректный фильтр");
        return error;
    }

    boolean matches(RigRow row) {
        var position = row.movement() == null ? row.location() : row.movement().from();
        return (fieldId == null || fieldId.equals(position.fieldId()))
                && (stage == null || stage == row.stage()) && (state == null || state == row.state());
    }
}
