package io.github.nickbarb.rigiq.api;

import io.github.nickbarb.rigiq.api.dto.Dashboard;
import io.github.nickbarb.rigiq.model.Rig;
import io.github.nickbarb.rigiq.service.DashboardService;
import io.github.nickbarb.rigiq.service.FleetFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/dashboards")
@Tag(name = "Дашборды")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Каталог дашбордов")
    public List<Dashboard.CatalogEntry> catalog() {
        return service.catalog();
    }

    @GetMapping("/rigs/{rigId}")
    @Operation(summary = "Карточка буровой установки", description = "БУ-23 в движке, БУ-17 в бурении.")
    @ApiResponse(responseCode = "200", description = "Карточка БУ", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Установка не найдена",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class)))
    public Dashboard rig(@PathVariable @Parameter(example = "BU-23") String rigId) {
        return service.rig(rigId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "БУ " + rigId + " не найдена"));
    }

    @GetMapping("/movements")
    @Operation(summary = "Дислокация и журнал движек, переездов, монтажа и демонтажа")
    public Dashboard movements() {
        return service.movements();
    }

    @GetMapping("/performance")
    @Operation(summary = "Проходка, план и баланс рабочего времени")
    public Dashboard performance() {
        return service.performance();
    }

    @GetMapping("/fleet")
    @Operation(summary = "Сводка бурового парка",
            description = "Фильтры совмещаются. Например, fieldId=north и stage=RIG_UP дают пустой список.",
            parameters = {
                @Parameter(name = "fieldId", in = ParameterIn.QUERY, description = "Месторождение",
                        schema = @Schema(type = "string")),
                @Parameter(name = "stage", in = ParameterIn.QUERY, description = "Этап работ",
                        schema = @Schema(implementation = Rig.WorkStage.class)),
                @Parameter(name = "state", in = ParameterIn.QUERY, description = "Состояние БУ",
                        schema = @Schema(implementation = Rig.RigState.class))
            })
    @ApiResponse(responseCode = "200", description = "Сводка по выбранным БУ", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Некорректный фильтр",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class)))
    public Dashboard fleet(@Parameter(hidden = true) @RequestParam MultiValueMap<String, String> query) {
        var options = service.filterOptions();
        query.forEach((key, values) -> {
            if (!options.containsKey(key)) {
                throw invalid("Неизвестный параметр " + key + ". Допустимы " + FleetFilter.KEYS);
            }
            var allowed = options.get(key).stream().map(Dashboard.Option::value).toList();
            if (values.size() != 1 || !allowed.contains(values.getFirst())) {
                if (key.equals("stage") && values.contains("REPAIR")) {
                    throw invalid("REPAIR — состояние БУ. Используйте state=REPAIR вместо stage.");
                }
                throw invalid("Укажите одно значение " + key + " из " + allowed);
            }
        });
        return service.fleet(new FleetFilter(query.getFirst("fieldId"),
                query.containsKey("stage") ? Rig.WorkStage.valueOf(query.getFirst("stage")) : null,
                query.containsKey("state") ? Rig.RigState.valueOf(query.getFirst("state")) : null));
    }

    private static ResponseStatusException invalid(String detail) {
        var error = new ResponseStatusException(HttpStatus.BAD_REQUEST, detail);
        error.getBody().setTitle("Некорректный фильтр");
        return error;
    }
}
