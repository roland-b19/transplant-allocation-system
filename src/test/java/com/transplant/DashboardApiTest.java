package com.transplant;

import com.transplant.repository.DatabaseConnectionManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardApiTest {

    @Autowired
    private MockMvc mvc;

    @BeforeAll
    static void useTemporaryDatabase(@TempDir Path directory) {
        DatabaseConnectionManager.getInstance().setDatabaseUrl("jdbc:sqlite:" + directory.resolve("api.db"));
    }

    @BeforeEach
    void seed() throws Exception {
        mvc.perform(post("/api/reset")).andExpect(status().isOk());
        send("/api/hospitals", """
                {"id":"H1","name":"Central","region":"North","latitude":45,"longitude":25,"hasHeliport":true}
                """).andExpect(status().isCreated());
        send("/api/patients", """
                {"id":"P1","name":"Pat","bloodType":"A+","region":"North","requiredOrganType":"Heart","urgencyScore":9,"hospitalId":"H1"}
                """).andExpect(status().isCreated());
        send("/api/donors", """
                {"id":"D1","name":"Don","bloodType":"O-","region":"North","causeOfDeath":"Accident"}
                """).andExpect(status().isCreated());
    }

    @Test
    void matchesAnExtractedOrganAndRemovesThePatient() throws Exception {
        send("/api/organs", """
                {"id":"O1","type":"Heart","donorId":"D1","originHospitalId":"H1"}
                """).andExpect(status().isCreated());

        send("/api/match", """
                {"id":"O1","type":"Heart"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.id").value("P1"));

        mvc.perform(get("/api/patients")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rejectsAMatchForAnOrganThatWasNeverExtracted() throws Exception {
        send("/api/match", """
                {"id":"MISSING"}
                """).andExpect(status().isBadRequest());
    }

    @Test
    void listsAndReordersTheWaitlist() throws Exception {
        mvc.perform(put("/api/patients/P1/urgency").contentType(MediaType.APPLICATION_JSON).content("{\"score\":3}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/patients")).andExpect(jsonPath("$[0].urgencyScore").value(3));
        mvc.perform(get("/api/patients").param("region", "South")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void explainsWhyAnInvalidPatientIsRejected() throws Exception {
        send("/api/patients", """
                {"id":"P2","name":"Sam","bloodType":"X","region":"North","requiredOrganType":"Heart","urgencyScore":5,"hospitalId":"H1"}
                """).andExpect(status().isBadRequest()).andExpect(content().string(containsString("Invalid Blood Type")));
    }

    @Test
    void servesTheDashboardAndTheReport() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        mvc.perform(get("/api/report")).andExpect(content().string(containsString("Active Waitlist Size: 1")));
    }

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
