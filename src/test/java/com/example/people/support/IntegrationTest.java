package com.example.people.support;

import com.example.people.person.model.Gender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfig.class)
public abstract class IntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    /**
     * CASCADE also empties every table that references persons (each type's own table, positions),
     * so a new person type needs no change here.
     */
    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("truncate table persons, import_jobs cascade");
    }

    protected static Map<String, Object> person(String type, String firstName, String lastName,
                                                LocalDate birthDate, Gender gender, double height) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type);
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        body.put("pesel", TestPesels.of(birthDate, gender));
        body.put("height", height);
        body.put("weight", 70.5);
        body.put("email", firstName.toLowerCase() + "@example.com");
        return body;
    }

    protected static Map<String, Object> student(String firstName, String lastName, LocalDate birthDate, Gender gender,
                                                 double height, String university) {
        Map<String, Object> body = person("STUDENT", firstName, lastName, birthDate, gender, height);
        body.put("universityName", university);
        body.put("yearOfStudy", 2);
        body.put("fieldOfStudy", "Computer Science");
        body.put("scholarship", 1200.00);
        return body;
    }

    protected static Map<String, Object> employee(String firstName, String lastName, LocalDate birthDate, Gender gender,
                                                  double height, double salary) {
        Map<String, Object> body = person("EMPLOYEE", firstName, lastName, birthDate, gender, height);
        body.put("employmentStartDate", "2015-03-01");
        body.put("currentPosition", "Developer");
        body.put("currentSalary", salary);
        return body;
    }

    protected static Map<String, Object> retiree(String firstName, String lastName, LocalDate birthDate, Gender gender,
                                                 double height, double pension) {
        Map<String, Object> body = person("RETIREE", firstName, lastName, birthDate, gender, height);
        body.put("pension", pension);
        body.put("yearsWorked", 40);
        return body;
    }

    protected ResultActions postJson(String url, Object body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    protected ResultActions putJson(String url, Object body) throws Exception {
        return mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    protected JsonNode create(Map<String, Object> body) throws Exception {
        return json(postJson("/api/people", body).andExpect(status().isCreated()).andReturn());
    }

    protected JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
