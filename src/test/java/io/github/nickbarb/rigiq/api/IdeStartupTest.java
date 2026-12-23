package io.github.nickbarb.rigiq.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.info.build.location=classpath:/missing-build-info.properties")
@AutoConfigureMockMvc
class IdeStartupTest {
    @Test
    void infoAndOpenApiWorkWithoutMavenBuildMetadata(@Autowired MockMvc mvc) throws Exception {
        mvc.perform(get("/api/v1/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("RigIQ"))
                .andExpect(jsonPath("$.version").value("dev"));
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("RigIQ"))
                .andExpect(jsonPath("$.info.version").value("dev"));
    }
}
