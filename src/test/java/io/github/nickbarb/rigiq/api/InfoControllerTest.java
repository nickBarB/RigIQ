package io.github.nickbarb.rigiq.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InfoControllerTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void reportsRunningVersionAndLoadedDemo() throws Exception {
        mvc.perform(get("/api/v1/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("RigIQ"))
                .andExpect(jsonPath("$.version", not(blankOrNullString())))
                .andExpect(jsonPath("$.javaVersion").value(System.getProperty("java.version")))
                .andExpect(jsonPath("$.dataMode").value("MOCK"))
                .andExpect(jsonPath("$.asOf").value("2026-06-30"))
                .andExpect(jsonPath("$.rigsCount").value(7))
                .andExpect(jsonPath("$.dashboardsCount").value(4));
    }
}
