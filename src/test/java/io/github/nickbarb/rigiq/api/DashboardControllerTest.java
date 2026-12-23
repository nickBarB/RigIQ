package io.github.nickbarb.rigiq.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardControllerTest {
    private static final String ROOT = "/api/v1/dashboards";
    private static final String FLEET = ROOT + "/fleet";

    @Autowired
    private MockMvc mvc;

    private static String widget(String id) {
        return "$.widgets[?(@.id == '" + id + "')].data";
    }

    @Test
    void fleetShowsEachRigOnceAndUsesOnlyCurrentYearForYearToDate() throws Exception {
        mvc.perform(get(FLEET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schemaVersion").value(1))
                .andExpect(jsonPath("$.asOf").value("2026-06-30"))
                .andExpect(jsonPath(widget("total-rigs") + ".value", contains(7)))
                .andExpect(jsonPath(widget("month-meters") + ".value", contains(18140)))
                .andExpect(jsonPath(widget("month-meters") + ".unit", contains("m")))
                .andExpect(jsonPath(widget("ytd-meters") + ".value", contains(118240)))
                .andExpect(jsonPath(widget("rigs") + ".rows[*].rigId",
                        contains("BU-17", "BU-23", "BU-31", "BU-42", "BU-56", "BU-61", "BU-78")));
    }

    @Test
    void drillingIncludesRigsUnderRepair() throws Exception {
        mvc.perform(get(FLEET).param("stage", "DRILLING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(widget("total-rigs") + ".value", contains(4)))
                .andExpect(jsonPath(widget("month-meters") + ".value", contains(12770)))
                .andExpect(jsonPath(widget("ytd-meters") + ".value", contains(71660)))
                .andExpect(jsonPath(widget("rigs") + ".rows[?(@.state == 'REPAIR')].rigId", contains("BU-78")));
    }

    @Test
    void northIncludesDailyMetersForSelectedRigs() throws Exception {
        mvc.perform(get(FLEET).param("fieldId", "north"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(widget("daily-meters") + ".value", contains(186)));
    }

    @Test
    void emptySelectionKeepsOptionsAndWholeFleetCounts() throws Exception {
        mvc.perform(get(FLEET).param("fieldId", "north").param("stage", "RIG_UP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(widget("rigs") + ".rows[*]", hasSize(0)))
                .andExpect(jsonPath("$.filterOptions.fieldId", hasSize(3)))
                .andExpect(jsonPath(widget("stage-counts") + ".items[?(@.code == 'RIG_UP')].count", contains(1)));
    }

    @Test
    void repairIsAStateNotAStage() throws Exception {
        mvc.perform(get(FLEET).param("stage", "REPAIR"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", containsString("state")));
    }

    @Test
    void performanceShowsAnnualTotalAndTwelveMonths() throws Exception {
        mvc.perform(get(ROOT + "/performance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(widget("meters") + ".yearToDate", contains(118240)))
                .andExpect(jsonPath(widget("meters") + ".previousMonth", contains(19800)))
                .andExpect(jsonPath(widget("meters") + ".monthPlan.completionPercent", contains(98.1)))
                .andExpect(jsonPath(widget("monthly-drilling") + ".values[*]", hasSize(12)))
                .andExpect(jsonPath(widget("monthly-drilling") + ".startMonth", contains("2025-07")));
    }

    @Test
    void drillingCardReportsWellProgressIndependentlyOfMonthlyMeters() throws Exception {
        mvc.perform(get(ROOT + "/rigs/BU-17"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(widget("position") + ".well.currentDepthM", contains(2780)))
                .andExpect(jsonPath(widget("position") + ".well.remainingM", contains(720)))
                .andExpect(jsonPath(widget("position") + ".well.completionPercent", contains(79.4)))
                .andExpect(jsonPath(widget("meters") + ".month", contains(3260)));
    }

    @Test
    void unknownRigReturnsProblemDetail() throws Exception {
        mvc.perform(get(ROOT + "/rigs/BU-999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", containsString("BU-999")));
    }

    @Test
    void journalKeepsActiveRoutesAndPastOperationsSeparateFromFleetRows() throws Exception {
        var operations = widget("operations") + ".rows";
        mvc.perform(get(ROOT + "/movements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(widget("rigs") + ".rows[*]", hasSize(7)))
                .andExpect(jsonPath(operations + "[0].from.wellNumber", contains("301")))
                .andExpect(jsonPath(operations + "[0].to.wellNumber", contains("302")))
                .andExpect(jsonPath(operations + "[0].status", contains("В процессе")))
                .andExpect(jsonPath(operations + "[1].from.padNumber", contains("3")))
                .andExpect(jsonPath(operations + "[1].to.padNumber", contains("7")))
                .andExpect(jsonPath(operations + "[?(@.id == 'skid-23')].durationMinutes", contains(360)));
    }

    @Test
    void openApiIdentifiesWidgetSchemasByType() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.Widget.discriminator.propertyName").value("type"))
                .andExpect(jsonPath("$.components.schemas.Widget.oneOf", hasSize(7)))
                .andExpect(jsonPath("$.components.schemas.Metric.properties.value.oneOf[*].type",
                        contains("integer", "null")))
                .andExpect(jsonPath("$.components.schemas.RigCard.properties.location.oneOf[1].type").value("null"))
                .andExpect(jsonPath("$.paths['/api/v1/dashboards/fleet'].get.parameters", hasSize(3)))
                .andExpect(jsonPath("$.paths['/api/v1/dashboards/fleet'].get.parameters[0].schema.enum",
                        contains("north", "east", "lake")));
    }
}
