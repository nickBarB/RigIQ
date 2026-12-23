package io.github.nickbarb.rigiq.service;

import io.github.nickbarb.rigiq.api.dto.Dashboard.CatalogEntry;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Data;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Donut;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Item;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Metric;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Option;
import io.github.nickbarb.rigiq.api.dto.Dashboard.RigTable;
import io.github.nickbarb.rigiq.api.dto.Dashboard.StageCount;
import io.github.nickbarb.rigiq.api.dto.Dashboard.StageCounts;
import io.github.nickbarb.rigiq.api.dto.Dashboard.Widget;
import io.github.nickbarb.rigiq.api.dto.Dashboard;
import io.github.nickbarb.rigiq.model.Rig;
import io.github.nickbarb.rigiq.repository.DemoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class DashboardService {
    private final DemoRepository repository;
    private final FleetAnalytics analytics;
    private final Map<String, List<Option>> filterOptions;

    public DashboardService(DemoRepository repository) {
        this.repository = repository;
        this.analytics = new FleetAnalytics(repository.snapshot());
        this.filterOptions = FleetFilter.options(repository.snapshot());
    }

    public List<CatalogEntry> catalog() {
        return repository.templates().values().stream()
                .map(t -> new CatalogEntry(t.id(), t.title(), "dashboards/" +
                        (t.id().equals("rig") ? "rigs/{rigId}" : t.id()),
                        t.id().equals("fleet") ? FleetFilter.KEYS : List.of())).toList();
    }

    public Dashboard fleet(MultiValueMap<String, String> query) {
        var filter = FleetFilter.parse(query, filterOptions);
        var rows = analytics.rows().stream().filter(filter::matches).toList();
        var stages = Arrays.stream(Rig.WorkStage.values()).map(stage ->
                new StageCount(stage.name(), stage.label,
                        analytics.rows().stream().filter(row -> row.stage() == stage).count())).toList();
        var states = Arrays.stream(Rig.RigState.values()).map(state ->
                new Item(state.name(), state.label, rows.stream().filter(row -> row.state() == state).count()))
                .filter(item -> item.value().longValue() > 0).toList();
        var meters = analytics.meters(rows);
        return dashboard("fleet", query.toSingleValueMap(), Map.of(
                "leader", analytics.leader(rows),
                "monthly-drilling", analytics.monthly(rows),
                "time-balance", analytics.balance(rows),
                "stage-counts", new StageCounts(stages),
                "rig-states", new Donut("rig", states),
                "total-rigs", new Metric((long) rows.size(), "rig", null),
                "daily-meters", new Metric(meters.daily(), "m", null),
                "month-meters", new Metric(meters.month(), "m", null),
                "ytd-meters", new Metric(meters.yearToDate(), "m", null),
                "rigs", new RigTable(rows)));
    }

    public Dashboard movements() {
        return dashboard("movements", Map.of(), Map.of(
                "rigs", new RigTable(analytics.rows()),
                "operations", analytics.journal()));
    }

    public Dashboard performance() {
        var rows = analytics.rows();
        return dashboard("performance", Map.of(), Map.of(
                "meters", analytics.meters(rows),
                "monthly-drilling", analytics.monthly(rows),
                "time-balance", analytics.balance(rows),
                "rigs", new RigTable(rows)));
    }

    public Dashboard rig(String rigId) {
        var row = analytics.rows().stream().filter(r -> r.rigId().equals(rigId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "БУ " + rigId + " не найдена"));
        var selection = List.of(row);
        return dashboard("rig", Map.of("rigId", rigId), Map.of(
                "position", analytics.card(row),
                "meters", analytics.meters(selection),
                "monthly-drilling", analytics.monthly(selection),
                "time-balance", analytics.balance(selection)));
    }

    private Dashboard dashboard(String id, Map<String, String> filters, Map<String, Data> data) {
        var template = repository.templates().get(id);
        var widgets = template.widgets().stream().map(slot ->
                new Widget(slot.id(), slot.type(), slot.title(), slot.layout(),
                        Objects.requireNonNull(data.get(slot.id()), slot.id()))).toList();
        String title = data.get("position") instanceof Dashboard.RigCard card
                ? "Карточка " + card.name() : template.title();
        return new Dashboard(id, title, 1, repository.snapshot().performance().asOf(), filters,
                id.equals("fleet") ? filterOptions : Map.of(), widgets);
    }
}
