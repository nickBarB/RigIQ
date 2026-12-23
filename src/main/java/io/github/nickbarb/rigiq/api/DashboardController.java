package io.github.nickbarb.rigiq.api;

import io.github.nickbarb.rigiq.api.dto.Dashboard;
import io.github.nickbarb.rigiq.model.Rig;
import io.github.nickbarb.rigiq.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
        return service.rig(rigId);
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
                        schema = @Schema(type = "string", allowableValues = {"north", "east", "lake"})),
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
        return service.fleet(query);
    }
}
