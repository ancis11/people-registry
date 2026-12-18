package com.example.people;

import com.example.people.person.model.Gender;
import com.example.people.support.IntegrationTest;
import com.example.people.support.TestPesels;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The VOLUNTEER type lives only in src/test (package types.volunteer + one migration).
 * No production class knows about it, yet every endpoint supports it.
 */
class NewPersonTypeIntegrationTest extends IntegrationTest {

    @Test
    void newTypeWorksInCreateUpdateSearchAndImportWithoutChangingExistingCode() throws Exception {
        Map<String, Object> body = person("VOLUNTEER", "Ola", "Lis", LocalDate.of(1995, 3, 3), Gender.FEMALE, 168);
        body.put("organization", "Red Cross");
        body.put("hoursPerWeek", 10);

        JsonNode created = create(body);
        assertThat(created.get("type").asText()).isEqualTo("VOLUNTEER");
        assertThat(created.get("organization").asText()).isEqualTo("Red Cross");

        body.put("version", 0);
        body.put("hoursPerWeek", 12);
        putJson("/api/people/" + created.get("id").asLong(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hoursPerWeek").value(12));

        String csv = "VOLUNTEER,Tom,Kot," + TestPesels.of(LocalDate.of(1990, 1, 1), Gender.MALE)
                + ",180,80,tom@example.com,Caritas,5";
        mockMvc.perform(multipart("/api/imports").file(
                        new MockMultipartFile("file", "v.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isAccepted());
        awaitPersons(2);

        mockMvc.perform(get("/api/people?organization=red&hoursPerWeekFrom=11"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].lastName").value("Lis"));
        mockMvc.perform(get("/api/people?type=volunteer&hoursPerWeekTo=5"))
                .andExpect(jsonPath("$.content[0].organization").value("Caritas"));
    }

    private void awaitPersons(long expected) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 20_000;
        while (System.currentTimeMillis() < deadline) {
            if (jdbcTemplate.queryForObject("select count(*) from persons", Long.class) == expected) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Import did not finish in time");
    }
}
