package com.example.people;

import com.example.people.imports.ImportLock;
import com.example.people.person.model.Gender;
import com.example.people.support.IntegrationTest;
import com.example.people.support.TestPesels;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The VOLUNTEER type lives only in src/test (package types.volunteer + one migration).
 * No production class knows about it, yet every endpoint must support it exactly like the built-in types:
 * create, edit (with validation and optimistic locking), search, CSV import and the API documentation.
 */
class NewPersonTypeIntegrationTest extends IntegrationTest {

    private static final String CSV_HEADER = "TYPE,firstName,lastName,pesel,height,weight,email,other parameters\n";

    @Autowired
    private ImportLock importLock;

    private static Map<String, Object> volunteer(String firstName, String lastName, String organization, int hoursPerWeek) {
        Map<String, Object> body = person("VOLUNTEER", firstName, lastName, LocalDate.of(1995, 3, 3), Gender.FEMALE, 168);
        body.put("organization", organization);
        body.put("hoursPerWeek", hoursPerWeek);
        return body;
    }

    @Nested
    class Create {

        @Test
        void createsANewTypeThroughTheSharedEndpoint() throws Exception {
            JsonNode created = create(volunteer("Ola", "Lis", "Red Cross", 10));

            assertThat(created.get("type").asText()).isEqualTo("VOLUNTEER");
            assertThat(created.get("organization").asText()).isEqualTo("Red Cross");
            assertThat(created.get("hoursPerWeek").asInt()).isEqualTo(10);
            assertThat(created.get("version").asLong()).isZero();
            assertThat(created.get("age").asInt()).isPositive();
        }

        @Test
        void validatesTheNewTypeSpecificFields() throws Exception {
            Map<String, Object> body = volunteer("Ola", "Lis", " ", 0);

            postJson("/api/people", body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[*].field", hasItem("organization")))
                    .andExpect(jsonPath("$.errors[*].field", hasItem("hoursPerWeek")));
            assertThat(personCount()).isZero();
        }

        @Test
        void keepsPeselUniqueAcrossAllTypes() throws Exception {
            Map<String, Object> student = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");
            create(student);
            Map<String, Object> body = volunteer("Ola", "Lis", "Red Cross", 10);
            body.put("pesel", student.get("pesel"));

            postJson("/api/people", body).andExpect(status().isConflict());
        }

        @Test
        void listsTheNewTypeAmongSupportedTypes() throws Exception {
            Map<String, Object> body = volunteer("Ola", "Lis", "Red Cross", 10);
            body.put("type", "ALIEN");

            postJson("/api/people", body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("VOLUNTEER")));
        }
    }

    @Nested
    class Update {

        @Test
        void editsCommonAndTypeSpecificFieldsThroughTheSharedEndpoint() throws Exception {
            Map<String, Object> body = volunteer("Ola", "Lis", "Red Cross", 10);
            long id = create(body).get("id").asLong();

            body.put("version", 0);
            body.put("organization", "Caritas");
            body.put("hoursPerWeek", 12);
            body.put("lastName", "Lisowska");
            body.put("height", 170);
            putJson("/api/people/" + id, body)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.type").value("VOLUNTEER"))
                    .andExpect(jsonPath("$.organization").value("Caritas"))
                    .andExpect(jsonPath("$.hoursPerWeek").value(12))
                    .andExpect(jsonPath("$.lastName").value("Lisowska"))
                    .andExpect(jsonPath("$.height").value(170.0))
                    .andExpect(jsonPath("$.version").value(1));
        }

        @Test
        void rejectsInvalidDataAndStaleVersions() throws Exception {
            Map<String, Object> body = volunteer("Ola", "Lis", "Red Cross", 10);
            long id = create(body).get("id").asLong();

            body.put("version", 0);
            body.put("hoursPerWeek", 81);
            putJson("/api/people/" + id, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("hoursPerWeek"));

            body.put("hoursPerWeek", 20);
            putJson("/api/people/" + id, body).andExpect(status().isOk());

            body.put("hoursPerWeek", 30);
            putJson("/api/people/" + id, body)
                    .andExpect(status().isConflict());

            mockMvc.perform(get("/api/people?type=VOLUNTEER"))
                    .andExpect(jsonPath("$.content[0].hoursPerWeek").value(20))
                    .andExpect(jsonPath("$.content[0].version").value(1));
        }

        @Test
        void doesNotLetOneTypeBeEditedAsAnother() throws Exception {
            Map<String, Object> volunteer = volunteer("Ola", "Lis", "Red Cross", 10);
            long volunteerId = create(volunteer).get("id").asLong();
            Map<String, Object> student = student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW");
            long studentId = create(student).get("id").asLong();

            Map<String, Object> volunteerAsStudent = student("Ola", "Lis", LocalDate.of(1995, 3, 3), Gender.FEMALE, 168, "UW");
            volunteerAsStudent.put("pesel", volunteer.get("pesel"));
            volunteerAsStudent.put("version", 0);
            putJson("/api/people/" + volunteerId, volunteerAsStudent)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("is of type VOLUNTEER")));

            Map<String, Object> studentAsVolunteer = volunteer("Anna", "Kowalska", "Red Cross", 10);
            studentAsVolunteer.put("pesel", student.get("pesel"));
            studentAsVolunteer.put("version", 0);
            putJson("/api/people/" + studentId, studentAsVolunteer)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("cannot be edited as VOLUNTEER")));

            mockMvc.perform(get("/api/people?type=VOLUNTEER"))
                    .andExpect(jsonPath("$.content[0].organization").value("Red Cross"))
                    .andExpect(jsonPath("$.content[0].version").value(0));
        }
    }

    @Nested
    class Search {

        private void createSampleData() throws Exception {
            create(volunteer("Ola", "Lis", "Red Cross", 10));
            create(volunteer("Ewa", "Sowa", "Caritas", 25));
            create(student("Anna", "Kowalska", LocalDate.of(2002, 5, 10), Gender.FEMALE, 165, "UW"));
        }

        @Test
        void findsTheNewTypeByItsOwnAutomaticallyDiscoveredCriteria() throws Exception {
            createSampleData();

            expectLastNames("type=volunteer", "Lis", "Sowa");
            expectLastNames("type=VOLUNTEER,STUDENT", "Lis", "Sowa", "Kowalska");
            expectLastNames("organization=CROSS", "Lis");
            expectLastNames("hoursPerWeekFrom=10&hoursPerWeekTo=10", "Lis");
            expectLastNames("hoursPerWeekFrom=11", "Sowa");
            expectLastNames("hoursPerWeekTo=25&lastName=so", "Sowa");
            expectLastNames("organization=caritas&type=STUDENT");
        }

        @Test
        void paginatesAndSortsTheNewType() throws Exception {
            createSampleData();

            mockMvc.perform(get("/api/people?type=VOLUNTEER&size=1&page=1&sort=lastName,desc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.content[0].lastName").value("Lis"));
        }

        @Test
        void sortsByTheNewTypesFieldsWithOtherTypesLast() throws Exception {
            createSampleData();

            expectLastNamesInOrder("sort=hoursPerWeek,desc", "Sowa", "Lis", "Kowalska");
            expectLastNamesInOrder("sort=hoursPerWeek,asc", "Lis", "Sowa", "Kowalska");
            expectLastNamesInOrder("type=VOLUNTEER&sort=organization,desc", "Lis", "Sowa");
        }

        @Test
        void searchesAndSortsByAnAttributeThatSeveralTypesDeclare() throws Exception {
            createSampleData();
            Map<String, Object> mentor = person("MENTOR", "Igor", "Wilk", LocalDate.of(1980, 8, 8), Gender.MALE, 185);
            mentor.put("organization", "Amnesty");
            mentor.put("menteeCount", 3);
            create(mentor);

            expectLastNames("organization=a", "Sowa", "Wilk");
            expectLastNamesInOrder("sort=organization", "Wilk", "Sowa", "Lis", "Kowalska");
            expectLastNamesInOrder("sort=organization,desc", "Lis", "Sowa", "Wilk", "Kowalska");
        }

        private void expectLastNamesInOrder(String query, String... expected) throws Exception {
            JsonNode page = json(mockMvc.perform(get("/api/people?" + query)).andExpect(status().isOk()).andReturn());
            assertThat(page.get("content").findValuesAsText("lastName")).as(query).containsExactly(expected);
        }

        @Test
        void validatesTheNewTypeCriteria() throws Exception {
            mockMvc.perform(get("/api/people?hoursPerWeekFrom=many"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail", containsString("hoursPerWeekFrom")));
            mockMvc.perform(get("/api/people?organizationFrom=a"))
                    .andExpect(status().isBadRequest());
        }

        private void expectLastNames(String query, String... expected) throws Exception {
            JsonNode page = json(mockMvc.perform(get("/api/people?size=50&" + query)).andExpect(status().isOk()).andReturn());
            assertThat(page.get("content").findValuesAsText("lastName")).as(query).containsExactlyInAnyOrder(expected);
        }
    }

    @Nested
    class CsvImport {

        @Test
        void importsTheNewTypeTogetherWithBuiltInTypes() throws Exception {
            String csv = CSV_HEADER
                    + volunteerRow("Tom", "Kot", "Caritas", "5")
                    + "STUDENT,Anna,Kowalska," + TestPesels.of(LocalDate.of(2002, 5, 10), Gender.FEMALE)
                    + ",165,55,anna@example.com,UW,2,Computer Science,1200\n";

            JsonNode job = importAndWait(csv);

            assertThat(job.get("status").asText()).isEqualTo("COMPLETED");
            assertThat(job.get("processedRows").asLong()).isEqualTo(2);
            mockMvc.perform(get("/api/people?type=VOLUNTEER"))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.content[0].organization").value("Caritas"))
                    .andExpect(jsonPath("$.content[0].hoursPerWeek").value(5));
        }

        @Test
        void rollsBackEverythingWhenANewTypeRowIsInvalid() throws Exception {
            String csv = CSV_HEADER
                    + volunteerRow("Tom", "Kot", "Caritas", "5")
                    + volunteerRow("Jan", "Mak", "Caritas", "0");

            JsonNode job = importAndWait(csv);

            assertThat(job.get("status").asText()).isEqualTo("FAILED");
            assertThat(job.get("errorMessage").asText()).contains("hoursPerWeek");
            assertThat(personCount()).isZero();
        }

        @Test
        void checksTheColumnCountDeclaredByTheNewType() throws Exception {
            String csv = CSV_HEADER + "VOLUNTEER,Tom,Kot," + TestPesels.of(LocalDate.of(1990, 1, 1), Gender.MALE)
                    + ",180,80,tom@example.com,Caritas\n";

            JsonNode job = importAndWait(csv);

            assertThat(job.get("status").asText()).isEqualTo("FAILED");
            assertThat(job.get("errorMessage").asText()).contains("VOLUNTEER expects 9 columns");
            assertThat(personCount()).isZero();
        }

        private String volunteerRow(String firstName, String lastName, String organization, String hours) {
            return "VOLUNTEER,%s,%s,%s,180,80,%s@example.com,%s,%s\n".formatted(firstName, lastName,
                    TestPesels.of(LocalDate.of(1990, 1, 1), Gender.MALE), firstName.toLowerCase(), organization, hours);
        }

        private JsonNode importAndWait(String csv) throws Exception {
            MockMultipartFile file = new MockMultipartFile("file", "people.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
            UUID jobId = UUID.fromString(json(mockMvc.perform(multipart("/api/imports").file(file))
                    .andExpect(status().isAccepted()).andReturn()).get("id").asText());
            long deadline = System.currentTimeMillis() + 20_000;
            while (System.currentTimeMillis() < deadline) {
                JsonNode job = json(mockMvc.perform(get("/api/imports/" + jobId)).andExpect(status().isOk()).andReturn());
                String status = job.get("status").asText();
                if ((status.equals("COMPLETED") || status.equals("FAILED")) && !importLock.isHeld()) {
                    return job;
                }
                Thread.sleep(50);
            }
            throw new AssertionError("Import did not finish in time");
        }
    }

    private long personCount() {
        return jdbcTemplate.queryForObject("select count(*) from persons", Long.class);
    }
}
