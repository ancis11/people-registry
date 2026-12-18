package com.example.people;

import com.example.people.common.error.ConflictException;
import com.example.people.person.model.Gender;
import com.example.people.support.IntegrationTest;
import com.example.people.types.employee.position.AssignPositionCommand;
import com.example.people.types.employee.position.PositionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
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
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PositionApiIntegrationTest extends IntegrationTest {

    @Autowired
    private PositionService positionService;

    @Test
    void managesPositionsWithoutOverlappingPeriods() throws Exception {
        long employeeId = create(employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000)).get("id").asLong();
        String url = "/api/employees/" + employeeId + "/positions";

        long juniorId = json(postJson(url, position("Junior Developer", 5000, "2015-03-01", "2018-12-31"))
                .andExpect(status().isCreated()).andReturn()).get("id").asLong();

        // overlaps the junior period (also when touching on the same day, the range is inclusive)
        postJson(url, position("Mid Developer", 7000, "2018-12-31", "2019-06-30")).andExpect(status().isConflict());

        // directly adjacent, open-ended: allowed and active today -> becomes the current position
        postJson(url, position("Senior Developer", 12000, "2019-01-01", null)).andExpect(status().isCreated());

        // anything after 2019 overlaps the open-ended position
        postJson(url, position("Architect", 15000, "2025-01-01", "2025-02-01")).andExpect(status().isConflict());

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Junior Developer"))
                .andExpect(jsonPath("$[1].endDate").doesNotExist());

        mockMvc.perform(get("/api/people?type=EMPLOYEE"))
                .andExpect(jsonPath("$.content[0].professionCount").value(2))
                .andExpect(jsonPath("$.content[0].currentPosition").value("Senior Developer"))
                .andExpect(jsonPath("$.content[0].currentSalary").value(12000));
        mockMvc.perform(get("/api/people?professionCountFrom=2&professionCountTo=2"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/people?professionCountFrom=3"))
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(delete(url + "/" + juniorId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/people?professionCountFrom=1&professionCountTo=1"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void validatesPositionData() throws Exception {
        long employeeId = create(employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000)).get("id").asLong();
        long studentId = create(student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW")).get("id").asLong();
        String url = "/api/employees/" + employeeId + "/positions";

        postJson(url, position("Developer", 5000, "2020-01-01", "2019-01-01")).andExpect(status().isBadRequest());
        postJson(url, position("Developer", 5000, "2010-01-01", "2011-01-01")).andExpect(status().isBadRequest());
        postJson(url, position("", -1, null, null)).andExpect(status().isBadRequest());
        postJson("/api/employees/" + studentId + "/positions", position("Developer", 5000, "2020-01-01", null))
                .andExpect(status().isNotFound());
    }

    @Test
    void concurrentAssignmentsOfOverlappingPositionsCannotBothSucceed() throws Exception {
        long employeeId = create(employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000)).get("id").asLong();
        int threads = 4;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        List<Future<Object>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            String name = "Position " + i;
            Callable<Object> task = () -> {
                start.await();
                try {
                    return positionService.assign(employeeId, new AssignPositionCommand(name, new BigDecimal("5000"),
                            LocalDate.of(2020, 1, 1), LocalDate.of(2020, 12, 31)));
                } catch (ConflictException ex) {
                    return ex;
                }
            };
            results.add(executor.submit(task));
        }
        start.countDown();

        int created = 0;
        int rejected = 0;
        for (Future<Object> result : results) {
            Object outcome = result.get(30, TimeUnit.SECONDS);
            if (outcome instanceof ConflictException) {
                rejected++;
            } else {
                created++;
            }
        }
        executor.shutdown();

        assertThat(created).isEqualTo(1);
        assertThat(rejected).isEqualTo(threads - 1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from positions", Long.class)).isEqualTo(1);
    }

    @Test
    void returnsNotFoundForUnknownEmployeesAndForeignPositions() throws Exception {
        long janId = create(employee("Jan", "Nowak", LocalDate.of(1985, 1, 20), Gender.MALE, 182, 8000)).get("id").asLong();
        long piotrId = create(employee("Piotr", "Wisniewski", LocalDate.of(1990, 3, 3), Gender.MALE, 178, 7000)).get("id").asLong();
        long janPositionId = json(postJson("/api/employees/" + janId + "/positions",
                position("Developer", 5000, "2016-01-01", "2016-12-31")).andExpect(status().isCreated()).andReturn())
                .get("id").asLong();

        mockMvc.perform(get("/api/employees/999999/positions")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/employees/999999/positions/" + janPositionId)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/employees/" + janId + "/positions/999999"))
                .andExpect(status().isNotFound());
        // a position can only be removed through its own employee
        mockMvc.perform(delete("/api/employees/" + piotrId + "/positions/" + janPositionId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/employees/" + janId + "/positions")).andExpect(jsonPath("$", hasSize(1)));
    }

    private static Map<String, Object> position(String name, double salary, String startDate, String endDate) {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("name", name);
        body.put("salary", salary);
        body.put("startDate", startDate);
        body.put("endDate", endDate);
        return body;
    }
}
