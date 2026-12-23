package io.github.nickbarb.rigiq.repository;

import io.github.nickbarb.rigiq.model.DashboardTemplate;
import io.github.nickbarb.rigiq.model.DemoSnapshot;
import io.github.nickbarb.rigiq.model.Operation;
import io.github.nickbarb.rigiq.model.Performance;
import io.github.nickbarb.rigiq.model.Rig;
import io.github.nickbarb.rigiq.model.Site;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Component
public class DemoRepository {
    private final DemoSnapshot snapshot;
    private final Map<String, DashboardTemplate> templates;

    public DemoRepository(JsonMapper mapper) {
        snapshot = new DemoSnapshot(
                index(mapper, "fields", Site.Field[].class, Site.Field::id),
                index(mapper, "pads", Site.Pad[].class, Site.Pad::id),
                index(mapper, "wells", Site.Well[].class, Site.Well::id),
                index(mapper, "crews", DemoSnapshot.Crew[].class, DemoSnapshot.Crew::id),
                index(mapper, "rigs", Rig[].class, Rig::id),
                index(mapper, "movements", Operation[].class, Operation::id),
                read(mapper, "mocks/performance.json", Performance.class));
        new DatasetValidator(snapshot).validate();
        var loaded = new LinkedHashMap<String, DashboardTemplate>();
        for (String id : List.of("fleet", "performance", "rig", "movements")) {
            // Load only dashboards served by the API, in catalogue order.
            var template = read(mapper, "dashboards/" + id + ".json", DashboardTemplate.class);
            if (!id.equals(template.id()) || template.widgets().isEmpty()) {
                throw new IllegalArgumentException("Invalid dashboard id in " + id + ".json");
            }
            loaded.put(id, template);
        }
        templates = Collections.unmodifiableMap(loaded);
    }

    public DemoSnapshot snapshot() {
        return snapshot;
    }

    public Map<String, DashboardTemplate> templates() {
        return templates;
    }

    private static <T> Map<String, T> index(JsonMapper mapper, String name, Class<T[]> type, Function<T, String> id) {
        Map<String, T> records = new LinkedHashMap<>();
        for (T row : read(mapper, "mocks/" + name + ".json", type)) {
            String key = id.apply(row);
            if (key == null || key.isBlank() || records.putIfAbsent(key, row) != null) {
                throw new IllegalStateException(name + ".json: missing or duplicate ID " + key);
            }
        }
        return Collections.unmodifiableMap(records);
    }

    private static <T> T read(JsonMapper mapper, String file, Class<T> type) {
        try (var stream = new ClassPathResource(file).getInputStream()) {
            return mapper.readValue(stream, type);
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot load " + file, ex);
        }
    }
}
