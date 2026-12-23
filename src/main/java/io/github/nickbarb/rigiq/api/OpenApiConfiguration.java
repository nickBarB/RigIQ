package io.github.nickbarb.rigiq.api;

import io.github.nickbarb.rigiq.RigIqApplication.ApplicationMetadata;
import io.github.nickbarb.rigiq.api.dto.Dashboard;
import io.github.nickbarb.rigiq.service.DashboardService;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Discriminator;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {
    @Bean
    OpenAPI openApi(ApplicationMetadata metadata) {
        return new OpenAPI().info(new Info().title(metadata.name()).version(metadata.version())
                .description("Мониторинг бурового парка. Данные демонстрационные, доступны только для чтения."));
    }

    @Bean
    OpenApiCustomizer dashboardSchemas(DashboardService service) {
        return api -> {
            var fields = service.filterOptions().get("fieldId").stream().map(Dashboard.Option::value).toList();
            api.getPaths().get("/api/v1/dashboards/fleet").getGet().getParameters().stream()
                    .filter(parameter -> "fieldId".equals(parameter.getName()))
                    .forEach(parameter -> parameter.setSchema(new StringSchema()._enum(fields)));

            nullable(api, "Metric", "value", "label");
            nullable(api, "RigRow", "location", "movement", "monthPlan");
            nullable(api, "RigCard", "reason", "location", "movement", "well");
            nullable(api, "SiteView", "fieldId", "fieldName", "padId", "padNumber", "wellId", "wellNumber", "baseName");
            nullable(api, "MovementView", "endedAt", "durationMinutes");
            nullable(api, "OperationRow", "from", "to", "site", "endedAt", "durationMinutes");
            nullable(api, "Meters", "monthPlan");
            nullable(api, "Plan", "completionPercent");

            var metric = new ComposedSchema().addOneOfItem(ref("Metric")).addOneOfItem(ref("Meters"));
            var widget = new ComposedSchema().discriminator(new Discriminator().propertyName("type"));
            api.getComponents().addSchemas("Widget", widget);
            variant(api, widget, "metric", "MetricWidget", metric);
            variant(api, widget, "stage_counts", "StageCountsWidget", ref("StageCounts"));
            variant(api, widget, "bar", "BarWidget", ref("Bar"));
            variant(api, widget, "donut", "DonutWidget", ref("Donut"));
            variant(api, widget, "rig_table", "RigTableWidget", ref("RigTable"));
            variant(api, widget, "rig_card", "RigCardWidget", ref("RigCard"));
            variant(api, widget, "table", "JournalWidget", ref("Journal"));
        };
    }

    private static void nullable(OpenAPI api, String name, String... fields) {
        Schema<?> model = api.getComponents().getSchemas().get(name);
        for (String field : fields) {
            var original = model.getProperties().get(field);
            model.addProperty(field, new ComposedSchema()
                    .addOneOfItem(original).addOneOfItem(new Schema<>().types(Set.of("null"))));
        }
    }

    private static void variant(OpenAPI api, Schema<?> widget, String type, String name, Schema<?> data) {
        var schema = new ObjectSchema()
                .addProperty("id", new StringSchema())
                .addProperty("type", new StringSchema()._enum(List.of(type)))
                .addProperty("title", new StringSchema())
                .addProperty("layout", ref("Layout"))
                .addProperty("data", data)
                .required(List.of("id", "type", "title", "layout", "data"));
        api.getComponents().addSchemas(name, schema);
        widget.getDiscriminator().mapping(type, ref(name).get$ref());
        widget.addOneOfItem(ref(name));
    }

    private static Schema<?> ref(String name) {
        return new Schema<>().$ref("#/components/schemas/" + name);
    }
}
