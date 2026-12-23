package io.github.nickbarb.rigiq.e2e;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class RigIqE2eIT {
    private final String baseUrl = System.getProperty("e2e.baseUrl",
            System.getenv().getOrDefault("E2E_BASE_URL", "http://localhost:8080")).replaceFirst("/+$", "");
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void followSkiddingRigFromFleetToCard() throws Exception {
        assertEquals("UP", get("/actuator/health").path("status").asString());
        var info = get("/api/v1/info");
        assertEquals("RigIQ", info.path("application").asString());
        assertTrue(info.path("javaVersion").asString().startsWith("25"));
        assertEquals("MOCK", info.path("dataMode").asString());

        var fleet = get("/api/v1/dashboards/fleet?stage=SKIDDING");
        var rows = widget(fleet, "rigs").path("rows");
        assertEquals(1, rows.size());
        var row = rows.get(0);
        String rigId = row.path("rigId").asString();
        assertEquals("BU-23", rigId);
        assertEquals(2540, row.path("month").asInt());

        var card = get("/api/v1/dashboards/rigs/" + rigId);
        var position = widget(card, "position");
        assertEquals(rigId, position.path("rigId").asString());
        assertEquals("SKIDDING", position.path("stage").asString());
        assertTrue(position.path("location").isNull());
        var route = position.path("movement");
        assertEquals(row.path("movement"), route);
        assertEquals("301", route.path("from").path("wellNumber").asString());
        assertEquals("302", route.path("to").path("wellNumber").asString());
        assertEquals(2540, widget(card, "meters").path("month").asInt());
    }

    private JsonNode get(String path) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json").GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path);
        return json.readTree(response.body());
    }

    private JsonNode widget(JsonNode dashboard, String id) {
        for (var widget : dashboard.path("widgets")) {
            if (id.equals(widget.path("id").asString())) {
                return widget.path("data");
            }
        }
        return fail("Missing widget " + id);
    }
}
