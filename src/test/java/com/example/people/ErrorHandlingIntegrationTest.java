package com.example.people;

import com.example.people.person.model.Gender;
import com.example.people.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Every kind of error ends as an RFC 7807 problem detail with the right status.
 */
class ErrorHandlingIntegrationTest extends IntegrationTest {

    private static final int THREADS = 4;

    @Test
    void returnsProblemDetailsForMalformedRequests() throws Exception {
        mockMvc.perform(post("/api/people").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Malformed request body"));

        Map<String, Object> wrongType = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");
        wrongType.put("height", "tall");
        postJson("/api/people", wrongType)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid value for field 'height'"));

        mockMvc.perform(put("/api/people/abc").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid value 'abc' for parameter 'id'"));
    }

    @Test
    void rejectsSortingByUnknownProperty() throws Exception {
        mockMvc.perform(get("/api/people?sort=salary,desc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("salary")));
    }

    @Test
    void rejectsImportWithoutFileOrWithEmptyFile() throws Exception {
        mockMvc.perform(multipart("/api/imports"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A multipart request with a 'file' part is required"));

        mockMvc.perform(multipart("/api/imports").file(new MockMultipartFile("file", "empty.csv", "text/csv", new byte[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The uploaded file is empty"));
    }

    @Test
    void concurrentEditsOfTheSameVersionLetOnlyOneWin() throws Exception {
        Map<String, Object> body = employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000);
        long id = create(body).get("id").asLong();

        List<Integer> statuses = runConcurrently(thread -> {
            Map<String, Object> edit = withChanges(body, Map.of("version", 0, "currentSalary", 9000 + thread));
            return putJson("/api/people/" + id, edit).andReturn().getResponse().getStatus();
        });

        assertThat(statuses).containsOnly(200, 409);
        assertThat(statuses).filteredOn(s -> s == 200).hasSize(1);
        assertThat(jdbcTemplate.queryForObject("select version from persons where id = ?", Long.class, id)).isEqualTo(1);
    }

    @Test
    void concurrentCreatesWithTheSamePeselLetOnlyOneWin() throws Exception {
        Map<String, Object> body = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");

        List<Integer> statuses = runConcurrently(thread -> postJson("/api/people", body).andReturn().getResponse().getStatus());

        assertThat(statuses).containsOnly(201, 409);
        assertThat(statuses).filteredOn(s -> s == 201).hasSize(1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from persons", Long.class)).isEqualTo(1);
    }

    private interface ThreadTask {
        int run(int thread) throws Exception;
    }

    /**
     * Starts the same request on several threads at once and returns the HTTP statuses.
     */
    private static List<Integer> runConcurrently(ThreadTask task) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                int thread = i;
                Callable<Integer> call = () -> {
                    start.await();
                    return task.run(thread);
                };
                futures.add(executor.submit(call));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(30, TimeUnit.SECONDS));
            }
            return statuses;
        } finally {
            executor.shutdownNow();
        }
    }

    private static Map<String, Object> withChanges(Map<String, Object> body, Map<String, Object> changes) {
        Map<String, Object> copy = new java.util.LinkedHashMap<>(body);
        copy.putAll(changes);
        return copy;
    }
}
