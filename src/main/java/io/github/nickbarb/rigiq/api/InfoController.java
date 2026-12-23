package io.github.nickbarb.rigiq.api;

import io.github.nickbarb.rigiq.repository.DemoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@Tag(name = "Сервис")
public class InfoController {
    private final BuildProperties build;
    private final DemoRepository repository;

    public InfoController(BuildProperties build, DemoRepository repository) {
        this.build = build;
        this.repository = repository;
    }

    @GetMapping("/api/v1/info")
    @Operation(summary = "Версия приложения и параметры демонстрационного набора")
    public InfoResponse info() {
        var data = repository.snapshot();
        return new InfoResponse(build.getName(), build.getVersion(), System.getProperty("java.version"),
                "MOCK", data.performance().asOf(), data.rigs().size(), repository.templates().size());
    }

    public record InfoResponse(String application, String version, String javaVersion, String dataMode,
                               LocalDate asOf, int rigsCount, int dashboardsCount) {}
}
